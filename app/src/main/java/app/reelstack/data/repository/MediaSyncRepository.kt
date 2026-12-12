package app.reelstack.data.repository

import app.reelstack.R
import app.reelstack.data.model.calendarIdentity
import app.reelstack.data.network.toLibraryMedia
import app.reelstack.localization.LocalizedText
import app.reelstack.data.model.ActivityEvent
import app.reelstack.data.model.DiscoverMedia
import app.reelstack.data.model.IncomingMedia
import app.reelstack.data.model.IncomingState
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.PlaybackSession
import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.model.UpcomingMedia
import app.reelstack.data.model.ViewerAccess
import app.reelstack.data.network.AccountProfileClient
import app.reelstack.data.network.MediaServerClient
import app.reelstack.data.network.RemoteDiscoverItem
import app.reelstack.data.network.RemoteMediaDetails
import app.reelstack.data.network.MediaServerFeed
import app.reelstack.data.network.RemoteLibraryItem
import app.reelstack.data.network.RemotePlayback
import app.reelstack.data.network.RemoteRequest
import app.reelstack.data.network.RemoteUpcomingItem
import app.reelstack.data.network.RemoteRecommendationItem
import app.reelstack.data.network.RecommendationsClient
import app.reelstack.data.network.SeerrFeed
import app.reelstack.data.network.SeerrServiceClient
import app.reelstack.data.network.SeerrReleaseClient
import app.reelstack.data.network.localizedFailure
import app.reelstack.data.network.serviceError
import app.reelstack.data.julekalender.newSince
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope

data class PlaybackRefreshResult(
    val sessions: List<PlaybackSession>,
    val unavailableSources: Set<ServiceKind>,
)

data class MediaSyncSnapshot(
    val sessions: List<PlaybackSession>,
    val recentMovies: List<LibraryMedia>,
    val recentSeries: List<LibraryMedia>,
    val resume: List<LibraryMedia> = emptyList(),
    val nextUp: List<LibraryMedia> = emptyList(),
    /** What this profile has starred. Empty is the normal state until someone stars something. */
    val favourites: List<LibraryMedia> = emptyList(),
    val upcoming: List<UpcomingMedia>,
    val recentReleases: List<UpcomingMedia> = emptyList(),
    val incoming: List<IncomingMedia>,
    val discover: List<DiscoverMedia>,
    val recommendations: List<DiscoverMedia> = emptyList(),
    val recommendationsError: LocalizedText? = null,
    val activity: List<ActivityEvent>,
    val successfulServices: Set<ServiceKind>,
    val errors: Map<ServiceKind, LocalizedText>,
    val refreshedAt: Instant,
    val warnings: Map<ServiceKind, List<LocalizedText>> = emptyMap(),
    val adminView: Boolean = false,
    /** Services that only answered on their alternate address, so the switch can be persisted. */
    val switchedToAlternate: Set<ServiceKind> = emptySet(),
    val upcomingError: LocalizedText? = null,
    val calendarUndated: List<app.reelstack.data.model.CalendarTitle> = emptyList(),
    val calendarHidden: Set<String> = emptySet(),
    val recentReleasesError: LocalizedText? = null,
)

/** How many calendar series are read at once; the server answers Home at the same time. */
private const val JULEKALENDER_WORKERS = 3

data class LibraryFeedUpdate(
    val source: ServiceKind,
    val resume: List<LibraryMedia>,
    val nextUp: List<LibraryMedia>,
    val recentMovies: List<LibraryMedia>,
    val recentSeries: List<LibraryMedia>,
    val favourites: List<LibraryMedia>,
)

data class CalendarFeedUpdate(
    val upcoming: List<UpcomingMedia>,
    val undated: List<app.reelstack.data.model.CalendarTitle>,
    val hidden: Set<String>,
    val error: LocalizedText?,
)

class MediaSyncRepository(
    /**
     * Only for the month and weekday names a date carries. Everything else this class says to a
     * person travels as a [LocalizedText] — a resource and its arguments — so the repository stays
     * free of a Context and its unit tests keep running on the JVM.
     */
    private val locale: Locale = Locale.getDefault(),
    /**
     * The device's own clock setting, which is not something a locale can answer: an English
     * reader in Norway may well have the 24-hour clock on, and Android keeps that as a separate
     * system switch. It arrives as a plain flag so this class still needs no Context.
     */
    private val use24HourClock: Boolean = true,
    /**
     * Turns a decision into words. The sync layer knows a title is a film released in 2024; only
     * whoever holds a Context knows whether that reads "Film · 2024" or "Movie · 2024".
     *
     * The default is for tests: it keeps whatever came from a server and drops the rest, so a test
     * can assert on the decisions without standing up Android resources.
     */
    private val words: (LocalizedText) -> String = { it.literal.orEmpty() },
    private val mediaServerClient: MediaServerClient = MediaServerClient(),
    private val seerrServiceClient: SeerrServiceClient = SeerrServiceClient(),
    private val seerrDiscoverClient: app.reelstack.data.network.SeerrDiscoverClient = app.reelstack.data.network.SeerrDiscoverClient(),
    private val recommendationsClient: RecommendationsClient = RecommendationsClient(),
    private val accountProfileClient: AccountProfileClient = AccountProfileClient(),
    private val seerrReleaseClient: SeerrReleaseClient = SeerrReleaseClient(),
    private val calendarClient: app.reelstack.data.network.PersonalCalendarClient = app.reelstack.data.network.PersonalCalendarClient(),
    private val calendarSelectionProvider: (String, ServiceConnection, String) -> app.reelstack.data.model.CalendarSelection = { _, _, _ -> app.reelstack.data.model.CalendarSelection() },
    private val clockMillis: () -> Long = { System.nanoTime() / 1_000_000 },
    private val routeProbe: (ServiceConnection) -> Boolean = { answersQuickly(it) },
) {
    private class Identities(val key: List<String>, val accounts: Map<ServiceKind, app.reelstack.data.model.ServiceAccount>, val atMillis: Long)

    /**
     * The accounts the last refresh confirmed. Frequent playback checks used to load three
     * profiles before each sessions call. The
     * server still decides what each account may see; this only avoids asking who we are again.
     */
    @Volatile private var identities: Identities? = null

    private fun identityKey(configured: List<ServiceConnection>) = configured
        .filter { it.kind in IDENTITY_SERVICES }
        .map { "${it.kind}|${it.identity}|${it.userId}|${it.token}" }.sorted()

    /** Refresh only playback, retaining the same server-verified visibility rules as a full sync. */
    suspend fun refreshPlayback(
        connections: List<ServiceConnection>,
        sources: Set<ServiceKind> = setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY),
    ): List<PlaybackSession> = refreshPlaybackResult(connections, sources).sessions

    suspend fun refreshPlaybackResult(
        connections: List<ServiceConnection>,
        sources: Set<ServiceKind> = setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY),
    ): PlaybackRefreshResult = supervisorScope {
        val configured = connections.filter { it.baseUrl.isNotBlank() && it.token.isNotBlank() }
        val key = identityKey(configured)
        val known = identities?.takeIf { it.key == key && clockMillis() - it.atMillis < IDENTITY_TTL_MILLIS }?.accounts
        val accounts = known ?: configured.filter { it.kind in IDENTITY_SERVICES }
            .map { connection -> async { runCatching { accountProfileClient.load(connection) }.getOrNull()?.let { connection.kind to it } } }
            .mapNotNull { it.await() }.toMap()
            .also { loaded -> if (loaded.size == key.size) identities = Identities(key, loaded, clockMillis()) }
        val access = ViewerAccess(configured.any { it.kind == ServiceKind.SEERR }, accounts)
        val results = configured.filter { it.kind in sources && it.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY) }
            .map { connection -> async {
                connection.kind to runCatching { mediaServerClient.sessions(connection, access).map { playbackSession(it, connection.kind) } }
                    // A refused or failed call may mean the account changed: confirm it next time.
                    .onFailure { identities = null }
            } }.awaitAll()
        val identityUnavailable = configured.any { it.kind in IDENTITY_SERVICES && accounts[it.kind] == null }
        PlaybackRefreshResult(
            sessions = results.flatMap { it.second.getOrDefault(emptyList()) }.distinctBy { it.key },
            unavailableSources = results.filter { identityUnavailable || it.second.isFailure }.mapTo(mutableSetOf()) { it.first },
        )
    }

    suspend fun refresh(
        connections: List<ServiceConnection>,
        /**
         * Whether the shared recommendation list should be fetched at all. It is the one call
         * Spole makes to a host that is not the user's own server, so switching the row off in
         * Innstillingar has to stop the request, not merely hide the result. Otherwise the privacy
         * note would be describing something the app does not do.
         */
        includeRecommendations: Boolean = true,
        onLibraryReady: (LibraryFeedUpdate) -> Unit = {},
        onCalendarReady: (CalendarFeedUpdate) -> Unit = {},
        /** Which rows and libraries Home wants; null keeps the Library-tab selection for everything. */
        homePlan: app.reelstack.data.model.HomeFetchPlan? = null,
        calendarSelection: app.reelstack.data.model.CalendarSelection = app.reelstack.data.model.CalendarSelection(),
        calendarScope: String = "",
        forceCalendar: Boolean = false,
    ): MediaSyncSnapshot = supervisorScope {
        // Choose each account's live address once, before anything is asked of it.
        val routes = connections.filter { it.baseUrl.isNotBlank() && it.token.isNotBlank() }
            .map { connection -> async(kotlinx.coroutines.Dispatchers.IO) { route(connection) } }.awaitAll()
        val configured = routes.map { it.first }
        val movedBeforeFetch = routes.filter { it.second }.mapTo(mutableSetOf()) { it.first.kind }
        // The shared list needs nothing from the user's own servers; it used to wait for all of them.
        val recommendationJob = if (!includeRecommendations) null else async(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { recommendationsClient.feed().map(::recommendationMedia) }
        }
        val profileJobs =configured.filter { it.kind in setOf(ServiceKind.SEERR, ServiceKind.JELLYFIN, ServiceKind.EMBY) }
            .associate { connection -> connection.kind to async(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { accountProfileClient.load(connection) }.getOrNull()
            } }
        val mediaJobs = configured.filter { it.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY) }
            .associate { connection -> connection.kind to async(kotlinx.coroutines.Dispatchers.IO) {
                val profile = profileJobs[connection.kind]?.await()
                val seerrJob = profileJobs[ServiceKind.SEERR]
                val identityReady = seerrJob == null || seerrJob.isCompleted
                val seerr = seerrJob?.takeIf { it.isCompleted }?.await()
                val ownAccess = ViewerAccess(true, buildMap {
                    profile?.let { put(connection.kind, it) }
                    seerr?.let { put(ServiceKind.SEERR, it) }
                })
                val delivered = java.util.concurrent.atomic.AtomicBoolean(false)
                fun deliver(feed: app.reelstack.data.network.MediaServerFeed) {
                    if (profile == null) return
                    // Seerr has usually answered while the rows loaded. Decide with what it says by
                    // now, by the same rule as above: an administrator waited for the whole refresh.
                    val readyNow = identityReady || seerrJob?.isCompleted == true
                    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
                    val seerrNow = seerr ?: seerrJob?.takeIf { it.isCompleted }?.let { runCatching { it.getCompleted() }.getOrNull() }
                    val accessNow = if (seerrNow == null || seerr != null) ownAccess
                        else ViewerAccess(true, mapOf(connection.kind to profile, ServiceKind.SEERR to seerrNow))
                    val personalReady = readyNow && accessNow.ownMediaUser(connection.kind) != null
                    fun mapped(items: List<RemoteLibraryItem>, cap: Int) =
                        homeRowForServer(items.map { libraryMedia(it, connection.kind) }, cap)
                    // Ordinary library metadata may arrive early; personal rows require the resolved link.
                    if ((personalReady || !readyNow && !profile.isAdmin) && delivered.compareAndSet(false, true))
                        onLibraryReady(LibraryFeedUpdate(connection.kind,
                            if (personalReady) mapped(feed.resume, HOME_RESUME_PER_SERVER) else emptyList(),
                            if (personalReady) mapped(feed.nextUp, HOME_ROW_PER_SERVER) else emptyList(),
                            mapped(feed.recentMovies, HOME_ROW_PER_SERVER), mapped(feed.recentSeries, HOME_ROW_PER_SERVER),
                            if (personalReady) mapped(feed.favourites, HOME_ROW_PER_SERVER) else emptyList()))
                }
                // The rows go to Home as soon as they are in; the release walk finishes behind them.
                val result = fetchWithFailover(connection, ownAccess, homePlan, onRows = ::deliver)
                (result.first.getOrNull() as? ServicePayload.Media)?.feed?.let(::deliver)
                result
            } }
        val identities = profileJobs.mapNotNull { (kind, job) -> job.await()?.let { kind to it } }.toMap()
        if (identities.size == profileJobs.size) {
            this@MediaSyncRepository.identities = Identities(identityKey(configured), identities, clockMillis())
        }
        val access = ViewerAccess(configured.any { it.kind == ServiceKind.SEERR }, identities)
        val deferred = configured.map { connection ->
            async {
                val mediaJob = mediaJobs[connection.kind]
                val result = if (mediaJob == null) fetchWithFailover(connection, access, homePlan) else {
                    val early = mediaJob.await()
                    if (access.ownMediaUser(connection.kind) == null) fetchWithFailover(connection, access, homePlan)
                    else if (access.canSeeAllSessions(connection.kind)) {
                        val payload = early.first.getOrNull() as? ServicePayload.Media
                        if (payload == null) early else Result.success<ServicePayload>(payload.copy(feed = payload.feed.copy(
                            sessions = runCatching { mediaServerClient.sessions(connection, access) }.getOrDefault(payload.feed.sessions)))) to early.second
                    } else early
                }
                connection.kind to result
            }
        }
        val awaited = deferred.map { it.await() }
        // Moving before the fetch and failing back during it cancel each other out.
        val movedDuringFetch = awaited.filter { it.second.second }.mapTo(mutableSetOf()) { it.first }
        val switchedToAlternate = (movedBeforeFetch + movedDuringFetch) - (movedBeforeFetch intersect movedDuringFetch)
        val results = awaited.map { it.first to it.second.first }
        val successful = results.filter { it.second.isSuccess }.mapTo(mutableSetOf()) { it.first }
        val errors = results.mapNotNull { (kind, result) ->
            result.exceptionOrNull()?.let { kind to friendlyError(kind, it) }
        }.toMap()

        val payloads = results.mapNotNull { it.second.getOrNull() }
        val mediaPayloads = payloads.filterIsInstance<ServicePayload.Media>()
        val warnings = mediaPayloads.mapNotNull { payload ->
            payload.feed.warnings.takeIf { it.isNotEmpty() }?.let { payload.kind to it }
        }.toMap()
        val seerr = payloads.filterIsInstance<ServicePayload.Seerr>().firstOrNull()?.feed
        val verifiedSeerr = configured.firstOrNull { it.kind == ServiceKind.SEERR && identities[ServiceKind.SEERR] != null }
        val calendarEnabled = homePlan?.layout?.isVisible(app.reelstack.data.model.HomeRowKey(app.reelstack.data.model.HomeRowKind.UPCOMING)) != false
        var calendarHidden = emptySet<String>()
        val calendarResult = verifiedSeerr?.takeIf { calendarEnabled }?.let { connection ->
            try {
                val librarySeeds = mediaPayloads.flatMap { payload ->
                    val mediaConnection = configured.first { it.kind == payload.kind }
                    (payload.feed.resume + payload.feed.nextUp + payload.feed.favourites).distinctBy { it.seriesId ?: it.id }.mapNotNull { item ->
                        val id = if (item.mediaType == "Series") item.tmdbId ?: runCatching {
                            mediaServerClient.seriesTmdbId(mediaConnection, item.id)
                        }.getOrNull() else item.seriesId?.let { seriesId ->
                            runCatching { mediaServerClient.seriesTmdbId(mediaConnection, seriesId) }.getOrNull()
                        }
                        id?.let { app.reelstack.data.model.CalendarTitle(it, "tv", item.title, item.artworkUrl) }
                    }
                }
                val user = requireNotNull(identities[ServiceKind.SEERR]).id
                var requestsFailed = false
                val personalRequests = try { seerrServiceClient.calendarRequests(connection, user) }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (e: Exception) { requestsFailed = true; seerr?.requests.orEmpty() }
                val requestSeeds = personalRequests.filter { it.ownerId == user && it.mediaStatus !in setOf(5, 6, 7) && it.status !in setOf(3, 4) }
                    .mapNotNull { item -> item.remoteId?.let { app.reelstack.data.model.CalendarTitle(it, item.mediaType, item.title.orEmpty(), item.artworkUrl) } }
                val selection = calendarSelection.titles + calendarSelectionProvider(calendarScope, connection, user).titles
                calendarHidden = selection.filter { it.hidden }.mapTo(mutableSetOf()) { it.key }
                Result.success(calendarClient.feed(connection, user, librarySeeds + requestSeeds + selection,
                    calendarScope, forceCalendar).let { it.copy(incomplete = it.incomplete || requestsFailed) })
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { Result.failure(e) }
        }
        val calendarError = when {
            calendarResult?.exceptionOrNull() is app.reelstack.data.network.CalendarAccessException -> LocalizedText(R.string.conn_session_expired)
            verifiedSeerr == null && configured.any { it.kind == ServiceKind.SEERR } ->
                errors[ServiceKind.SEERR] ?: LocalizedText(R.string.err_nokre_utgjevingsdatoar)
            calendarResult?.isFailure == true || calendarResult?.getOrNull()?.incomplete == true -> LocalizedText(R.string.err_nokre_utgjevingsdatoar)
            else -> null
        }
        onCalendarReady(CalendarFeedUpdate(
            mergeReleaseItems(calendarResult?.getOrNull()?.upcoming.orEmpty().mapNotNull(::upcomingMedia)),
            calendarResult?.getOrNull()?.undated.orEmpty(), calendarHidden, calendarError))
        val catalogueResult = verifiedSeerr?.let { connection ->
            try { Result.success(seerrReleaseClient.feed(connection, mediaPayloads.flatMap { payload ->
                payload.feed.releaseCandidates.map { app.reelstack.data.network.LibraryReleaseCandidate(it, payload.kind) }
            })) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { Result.failure(e) }
        }
        val catalogue = catalogueResult?.getOrNull()
        val upcoming = mergeReleaseItems(calendarResult?.getOrNull()?.upcoming.orEmpty().mapNotNull(::upcomingMedia))
            .sortedBy(UpcomingMedia::airDateEpochMillis)
        val recentReleases = mergeReleaseItems(mediaPayloads.flatMap { payload ->
            payload.feed.recentReleases.mapNotNull(::upcomingMedia)
        } + catalogue?.recent.orEmpty().mapNotNull(::upcomingMedia)).sortedByDescending(UpcomingMedia::airDateEpochMillis)
            // One latest episode per series keeps imported season batches from hiding new movies.
            .distinctBy { it.tmdbId?.let { id -> "${it.mediaType}:$id" } ?: it.id }
        val discover = seerr?.discover.orEmpty().map(::discoverMedia)
        val recommendationResult = recommendationJob?.await() ?: Result.success(emptyList())
        val recommendationSeed = recommendationResult.getOrDefault(emptyList())
        // The public recommendation feed deliberately contains no private Seerr state. Resolve
        // that state during refresh instead of waiting for a tap on the card. This means Home can
        // truthfully label a title as available/requested before the detail sheet opens.
        val seerrConnection = configured.firstOrNull { it.kind == ServiceKind.SEERR && it.kind in successful }
        val recommendations = if (seerrConnection != null) {
            recommendationSeed.mapIndexed { index, recommendation ->
                async {
                    if (index >= RECOMMENDATION_STATUS_LOOKUP_LIMIT) {
                        return@async recommendation
                    }
                    val remoteId = recommendation.remoteId ?: return@async recommendation
                    val mediaType = recommendation.mediaType ?: return@async recommendation
                    if (mediaType != "movie" && mediaType != "tv") return@async recommendation
                    runCatching {
                        seerrServiceClient.details(
                            connection = seerrConnection,
                            mediaType = mediaType,
                            remoteId = remoteId,
                            includeOverviewFallback = false,
                        )
                    }.fold(
                        onSuccess = { remote ->
                            val status = remote.seerrStatus
                            recommendation.copy(
                                inLibrary = status?.let { it == 5 } ?: recommendation.inLibrary,
                                requested = status?.let { it in 2..4 } ?: recommendation.requested,
                                seerrStatus = status ?: recommendation.seerrStatus,
                                artworkUrl = remote.artworkUrl ?: recommendation.artworkUrl,
                                overview = remote.overview ?: recommendation.overview,
                                facts = (remote.facts.map(words) + recommendation.facts).distinct(),
                                genres = (remote.genres + recommendation.genres).distinct(),
                            )
                        },
                        onFailure = { recommendation },
                    )
                }
            }.awaitAll()
        } else {
            recommendationSeed
        }
        val titleLookup = discover.associateBy { it.remoteId }
        val activity = buildList {
            seerr?.requests.orEmpty().forEach { add(requestActivity(it, titleLookup[it.remoteId])) }
        }.distinctBy { it.id }.take(30)

        MediaSyncSnapshot(
            sessions = mediaPayloads.flatMap { payload ->
                payload.feed.sessions.map { playbackSession(it, payload.kind) }
            },
            // Capped per server, exactly as each server's early update was, so a row keeps the
            // cards it just showed when the whole refresh lands.
            resume = interleave(mediaPayloads.map { payload ->
                homeRowForServer(payload.feed.resume.map { item -> libraryMedia(item, payload.kind) }, HOME_RESUME_PER_SERVER)
            }),
            recentMovies = interleave(mediaPayloads.map { payload ->
                homeRowForServer(payload.feed.recentMovies.map { item -> libraryMedia(item, payload.kind) }, HOME_ROW_PER_SERVER)
            }),
            nextUp = interleave(mediaPayloads.map { payload ->
                homeRowForServer(payload.feed.nextUp.map { item -> libraryMedia(item, payload.kind) }, HOME_ROW_PER_SERVER)
            }),
            favourites = interleave(mediaPayloads.map { payload ->
                homeRowForServer(payload.feed.favourites.map { item -> libraryMedia(item, payload.kind) }, HOME_ROW_PER_SERVER)
            }),
            recentSeries = interleave(mediaPayloads.map { payload ->
                homeRowForServer(payload.feed.recentSeries.map { item -> libraryMedia(item, payload.kind) }, HOME_ROW_PER_SERVER)
            }),
            upcoming = upcoming,
            recentReleases = recentReleases.take(30),
            incoming = emptyList(),
            discover = discover,
            recommendations = recommendations,
            recommendationsError = recommendationResult.exceptionOrNull()?.let { friendlyError(ServiceKind.SEERR, it) },
            activity = activity,
            successfulServices = successful,
            errors = errors,
            refreshedAt = Instant.now(),
            warnings = warnings,
            adminView = access.isAdmin,
            switchedToAlternate = switchedToAlternate,
            calendarUndated = calendarResult?.getOrNull()?.undated.orEmpty(),
            calendarHidden = calendarHidden,
            upcomingError = calendarError,
            recentReleasesError = if (catalogueResult?.isFailure == true || catalogue?.incomplete == true ||
                mediaPayloads.any { it.feed.releasesFailed } || errors.keys.any { it != ServiceKind.SEERR })
                LocalizedText(R.string.err_nokre_nye_utgjevingar) else null,
        )
    }

    /**
     * Everything one account may open, library by library, already mapped for the screen.
     *
     * The kid shell shows what the server grants and nothing else: the boundary is the account,
     * not a list the client curates. `browseLibraries` returns exactly the views this token can
     * see, so a library the parent did not grant never appears here in the first place.
     *
     * Paged, with a ceiling, because a shelf of a thousand posters is a scroll no child finishes
     * and a request no home server should have to answer at once.
     */
    fun accountLibrary(
        connection: ServiceConnection,
        perLibraryLimit: Int = 400,
        allViews: List<app.reelstack.data.network.RemoteLibraryView> = mediaServerClient.browseLibraries(connection),
    ): List<LibraryMedia> {
        val views = allViews
            // Film and series libraries only.
            //
            // A collections view ("boxsets") is not a library of its own: listing its children flat
            // returns the collections' members from across the server, including titles this
            // account has no library for. That is how adult shows appeared under a child profile —
            // not a server permission, a wrong question. Live TV, music, books and playlists are
            // likewise not grids of playable titles.
            .filter { view ->
                view.collectionType?.lowercase(java.util.Locale.ROOT) in setOf("movies", "tvshows")
            }
        // Pages within one library follow each other; the libraries themselves do not need to.
        fun library(view: app.reelstack.data.network.RemoteLibraryView): List<LibraryMedia> {
            val out = mutableListOf<LibraryMedia>()
            var offset = 0
            while (offset < perLibraryLimit) {
                // Passing the collection type is what makes this recursive and typed — Movie for a
                // film library, Series for a show library — instead of a flat list of folders.
                val page = mediaServerClient.browseLibrary(connection, view.id, offset, view.collectionType)
                out += page.map { libraryMedia(it, connection.kind).copy(libraryId = view.id) }
                if (page.size < 60) break
                offset += page.size
            }
            return out
        }
        return (if (mediaServerClient.supportsConcurrentCalls) app.reelstack.data.network.parallelMap(views, ::library)
            else views.map(::library)).flatten()
    }

    /** The newest titles in one library, already mapped for the screen. */
    fun libraryPeek(connection: ServiceConnection, view: app.reelstack.data.network.RemoteLibraryView):
        List<LibraryMedia> =
        mediaServerClient.libraryPeek(connection, view).map { libraryMedia(it, connection.kind) }

    /** The titles a smart shelf's rule gives on one server, mapped for a Home row. */
    fun smartShelfMedia(connection: ServiceConnection, shelf: app.reelstack.data.model.SmartShelf, limit: Int,
        cachedOnly: Boolean = false): List<LibraryMedia> =
        mediaServerClient.smartShelf(connection, shelf, limit = limit, cachedOnly = cachedOnly).map { libraryMedia(it, connection.kind) }

    /** One library's own shelves, already mapped for the screen. */
    fun libraryShelves(connection: ServiceConnection, view: app.reelstack.data.network.RemoteLibraryView):
        Pair<List<LibraryMedia>, List<LibraryMedia>> {
        val (resume, nextUp) = mediaServerClient.libraryShelves(connection, view)
        return resume.map { libraryMedia(it, connection.kind) } to nextUp.map { libraryMedia(it, connection.kind) }
    }

    /**
     * The three writes a card offers.
     *
     * All of them belong to the server: a local "hidden" or "favourite" list would disagree with
     * every other client and be lost on reinstall. The screen updates itself at once and the next
     * refresh reads back what the server actually stored.
     */
    fun clearResume(connection: ServiceConnection, media: LibraryMedia) =
        mediaServerClient.clearResume(connection, mediaUser(connection), requireNotNull(media.remoteId) { "title has no remote id" })

    fun setFavourite(connection: ServiceConnection, media: LibraryMedia, favourite: Boolean) =
        mediaServerClient.setFavourite(connection, mediaUser(connection), requireNotNull(media.remoteId) { "title has no remote id" }, favourite)

    fun setPlayed(connection: ServiceConnection, media: LibraryMedia, played: Boolean) =
        mediaServerClient.setPlayed(connection, mediaUser(connection), requireNotNull(media.remoteId) { "Tittelen manglar ID" }, played)

    private fun mediaUser(connection: ServiceConnection): String =
        mediaServerClient.userIdentity(connection)
            ?: serviceError(R.string.err_fann_ikkje_profilen, connection.kind.displayName)

    fun request(connection: ServiceConnection, media: DiscoverMedia, expectedUserId: String = connection.userId, seasons: Set<Int> = emptySet(),
        choice: app.reelstack.data.model.RequestChoice = app.reelstack.data.model.RequestChoice()) {
        val remoteId = requireNotNull(media.remoteId) { "title has no Seerr media id" }
        val mediaType = requireNotNull(media.mediaType) { "title has no Seerr media type" }
        seerrServiceClient.request(connection, mediaType, remoteId, expectedUserId, seasons, choice)
    }

    fun criticScore(connection: ServiceConnection, media: DiscoverMedia): Int? =
        seerrDiscoverClient.criticScore(connection, requireNotNull(media.mediaType), requireNotNull(media.remoteId))

    fun requestOptions(connection: ServiceConnection, mediaType: String, is4k: Boolean) =
        seerrDiscoverClient.requestOptions(connection, mediaType, is4k)

    fun fourKEnabled(connection: ServiceConnection, mediaType: String) = seerrDiscoverClient.fourKEnabled(connection, mediaType)

    /** One page of Seerr results plus whether another page exists. */
    data class SearchPage(
        val items: List<DiscoverMedia>,
        val page: Int,
        val hasMore: Boolean,
        val people: List<app.reelstack.data.model.DiscoverPerson> = emptyList(),
    )

    fun search(connection: ServiceConnection, query: String, page: Int = 1): SearchPage {
        val result = seerrServiceClient.search(connection, query, page)
        return SearchPage(result.items.map(::discoverMedia), result.page, result.hasMore, result.people)
    }

    fun discoverRow(connection: ServiceConnection, kind: app.reelstack.data.model.DiscoverRowKind, page: Int = 1): SearchPage =
        seerrDiscoverClient.row(connection, kind, page).let { SearchPage(it.items.map(::discoverMedia), it.page, it.hasMore) }

    fun person(connection: ServiceConnection, id: Int): app.reelstack.data.model.PersonPage {
        val person = seerrDiscoverClient.person(connection, id)
        val (owned, more) = app.reelstack.data.model.splitCredits(seerrDiscoverClient.personCredits(connection, id).map(::discoverMedia))
        return app.reelstack.data.model.PersonPage(
            app.reelstack.data.model.DiscoverPerson(person.id, person.name, person.portraitUrl, person.department),
            person.department, person.birthday, person.biography, owned, more)
    }

    fun discoverGenres(connection: ServiceConnection): List<app.reelstack.data.model.DiscoverGenre> =
        seerrDiscoverClient.genres(connection, "movie") + seerrDiscoverClient.genres(connection, "tv")

    fun discoverGenrePage(connection: ServiceConnection, genre: app.reelstack.data.model.DiscoverGenre, page: Int = 1): SearchPage =
        seerrDiscoverClient.genrePage(connection, genre, page).let { SearchPage(it.items.map(::discoverMedia), it.page, it.hasMore) }

    fun similar(connection: ServiceConnection, media: DiscoverMedia): List<DiscoverMedia> =
        seerrDiscoverClient.similar(connection, requireNotNull(media.mediaType), requireNotNull(media.remoteId)).map(::discoverMedia)

    fun recommended(connection: ServiceConnection, media: DiscoverMedia): List<DiscoverMedia> =
        seerrDiscoverClient.recommendations(connection, requireNotNull(media.mediaType), requireNotNull(media.remoteId)).map(::discoverMedia)

    fun searchLibrary(connection: ServiceConnection, query: String): List<LibraryMedia> =
        mediaServerClient.search(connection, query).map { libraryMedia(it, connection.kind) }

    fun details(connection: ServiceConnection, media: DiscoverMedia): RemoteMediaDetails =
        seerrServiceClient.details(
            connection,
            requireNotNull(media.mediaType) { "media type missing" },
            requireNotNull(media.remoteId) { "media id missing" },
        )

    fun personTitles(connection: ServiceConnection, personId: String): List<LibraryMedia> =
        mediaServerClient.personTitles(connection, personId).map { libraryMedia(it, connection.kind) }

    fun details(connection: ServiceConnection, media: LibraryMedia): RemoteMediaDetails =
        mediaServerClient.details(
            connection,
            requireNotNull(media.remoteId) { "media id missing" },
        )

    fun setPlaybackPaused(
        connections: List<ServiceConnection>,
        session: PlaybackSession,
        paused: Boolean,
    ) {
        val source = session.source ?: serviceError(R.string.err_avspelingskjelda_ikkje_tilgjengeleg)
        val sessionId = session.sessionId ?: serviceError(R.string.err_avspelingsokta_ikkje_tilgjengeleg)
        val connection = connections.firstOrNull { it.kind == source && it.baseUrl.isNotBlank() }
            ?: serviceError(R.string.err_tilkoplinga_ikkje_tilgjengeleg, source.displayName)
        val accounts = connections.filter { it.kind == source || it.kind == ServiceKind.SEERR }
            .mapNotNull { c -> runCatching { accountProfileClient.load(c) }.getOrNull()?.let { c.kind to it } }.toMap()
        val access = ViewerAccess(connections.any { it.kind == ServiceKind.SEERR && it.token.isNotBlank() }, accounts)
        if (mediaServerClient.sessions(connection, access).none { it.sessionId == sessionId }) serviceError(R.string.err_avspelingsokta_ikkje_tilgjengeleg)
        mediaServerClient.setPaused(connection, sessionId, paused)
    }

    /**
     * The address to use for this refresh, and whether it is the alternate.
     *
     * An address that does not answer costs a connect timeout on every request, the account
     * lookup included: leaving the home network meant half a minute of empty Home, and then a feed
     * without a profile. A short knock first makes it a couple of seconds. At home it costs one
     * small request, and only for accounts that have a second address at all.
     */
    private fun route(connection: ServiceConnection): Pair<ServiceConnection, Boolean> {
        if (!connection.hasAlternate || routeProbe(connection)) return connection to false
        val swapped = connection.copy(baseUrl = connection.alternateUrl, alternateUrl = connection.baseUrl)
        return if (routeProbe(swapped)) swapped to true else connection to false
    }

    /**
     * Tries the address in use, then the alternate. Only a failure pays for the second attempt.
     * Returns whether the alternate is the one that answered.
     */
    private fun fetchWithFailover(
        connection: ServiceConnection,
        access: ViewerAccess,
        homePlan: app.reelstack.data.model.HomeFetchPlan?,
        onRows: ((app.reelstack.data.network.MediaServerFeed) -> Unit)? = null,
    ): Pair<Result<ServicePayload>, Boolean> {
        val first = runCatching { fetch(connection, access, homePlan, onRows) }
        if (first.isSuccess || !connection.hasAlternate) return first to false
        val swapped = connection.copy(baseUrl = connection.alternateUrl, alternateUrl = connection.baseUrl)
        val second = runCatching { fetch(swapped, access, homePlan, onRows) }
        // Keep the original failure when neither route works: it describes the address the user set.
        return if (second.isSuccess) second to true else first to false
    }

    private fun fetch(
        connection: ServiceConnection,
        access: ViewerAccess,
        homePlan: app.reelstack.data.model.HomeFetchPlan?,
        onRows: ((app.reelstack.data.network.MediaServerFeed) -> Unit)? = null,
    ): ServicePayload = when (connection.kind) {
        ServiceKind.JELLYFIN, ServiceKind.EMBY -> ServicePayload.Media(
            connection.kind,
            mediaServerClient.feed(connection, access, homePlan?.let { plan ->
                { kind, view -> plan.includes(connection.kind, kind, view.id) }
            }, onRows),
        )
        ServiceKind.SEERR -> ServicePayload.Seerr(connection.kind, seerrServiceClient.feed(connection,
            requireNotNull(access.accounts[ServiceKind.SEERR]) { "Seerr account not confirmed" }))
    }

    private fun playbackSession(item: RemotePlayback, source: ServiceKind) = PlaybackSession(
        userName = item.userName,
        deviceName = item.deviceName,
        title = item.title,
        subtitle = item.subtitle,
        progress = item.progress,
        remainingMinutes = item.remainingMinutes,
        transcoding = item.transcoding,
        quality = item.quality,
        paused = item.paused,
        artworkUrl = item.artworkUrl,
        backdropUrl = item.backdropUrl,
        sessionId = item.sessionId,
        source = source,
        season = item.season,
        episode = item.episode,
    )

    /**
     * One account's Home rows for Stova, straight from the server and through the account's other
     * address when the first fails. Spole keeps saved rows for the active profile only, and this
     * leaves them alone: Stova asks for whichever person its own profile follows.
     */
    fun launcherRows(connection: ServiceConnection): AccountRows {
        val feed = runCatching { mediaServerClient.feed(connection) }.getOrElse { error ->
            if (!connection.hasAlternate) throw error
            mediaServerClient.feed(connection.copy(baseUrl = connection.alternateUrl, alternateUrl = connection.baseUrl))
        }
        fun List<RemoteLibraryItem>.media() = map { libraryMedia(it, connection.kind) }
        return AccountRows(app.reelstack.data.model.combinedWatching(feed.resume.media(), feed.nextUp.media()),
            feed.recentMovies.media(), feed.recentSeries.media())
    }

    private fun libraryMedia(item: RemoteLibraryItem, source: ServiceKind) = item.toLibraryMedia(source,
        R.drawable.media_placeholder, listOf(words(mediaKind(item.mediaType))) + item.facts.map(words))

    /** One series' seasons, or one season's episodes, mapped for the screen. */
    fun seasons(connection: ServiceConnection, seriesId: String): List<LibraryMedia> =
        mediaServerClient.seasons(connection, seriesId).map { libraryMedia(it, connection.kind) }

    fun episodes(connection: ServiceConnection, seriesId: String, seasonId: String): List<LibraryMedia> =
        mediaServerClient.episodes(connection, seriesId, seasonId).map { libraryMedia(it, connection.kind) }

    /**
     * Calendar seasons from the household's Christmas library and calendar folders, including a new calendar
     * whose daily episodes are still arriving. A series that failed is skipped.
     */
    fun julekalendrar(connection: ServiceConnection, date: LocalDate, zone: ZoneId): List<app.reelstack.data.julekalender.Julekalender> {
        val finds = mediaServerClient.julekalenderFinds(connection)
        val christmasWords = listOf("jul", "nisse", "christmas", "advent")
        fun known(item: RemoteLibraryItem) =
            app.reelstack.data.julekalender.JulekalenderThemes.forSeries(item.tmdbId, item.title, 1).key != "sno"
        // A series new this season may be a calendar on the air whose name says nothing of Christmas («Skimmer»).
        val seasonStart = LocalDate.of(app.reelstack.data.julekalender.Advent.seasonYear(date), 11, 1)
        fun newThisSeason(item: RemoteLibraryItem) = app.reelstack.data.julekalender.Advent.rowVisible(date) &&
            libraryMedia(item, connection.kind).newSince(seasonStart, zone)
        val candidates = finds.confident + finds.folderOnly.filter { item ->
            known(item) || christmasWords.any { item.title.lowercase(Locale.ROOT).contains(it) } || newThisSeason(item)
        }
        // A few series at a time: one after another took fifteen seconds on a slow server.
        val result = app.reelstack.data.network.parallelMapLimited(candidates.distinctBy { it.id }, JULEKALENDER_WORKERS) { item ->
            val found = mutableListOf<app.reelstack.data.julekalender.Julekalender>()
            try {
                val series = libraryMedia(item, connection.kind)
                val seasons = seasons(connection, item.id).filter { (it.episode ?: 0) > 0 }
                val seasonCount = seasons.distinctBy { it.episode }.size
                seasons.forEach { season ->
                    val number = requireNotNull(season.episode)
                    // A season that says how many episodes it has is judged without fetching them.
                    // Fewer than 22 can still be a calendar on the air during the row's days.
                    season.childCount?.let {
                        val airing = it in 1..21 && app.reelstack.data.julekalender.Advent.rowVisible(date)
                        if (!airing && !app.reelstack.data.julekalender.isCalendarSeason(number, it)) return@forEach
                    }
                    val episodes = mediaServerClient.episodes(connection, item.id, season.remoteId ?: season.id)
                    val media = episodes.map { libraryMedia(it, connection.kind) }
                    val regular = media.count { (it.episode ?: 0) >= 1 }
                    if (!app.reelstack.data.julekalender.isCalendarSeason(number, regular) &&
                        !app.reelstack.data.julekalender.isAiringCalendarSeason(number, media, date, zone)) return@forEach
                    val theme = app.reelstack.data.julekalender.JulekalenderThemes.forSeries(item.tmdbId, item.title, number)
                    val firstDoor = episodes.firstOrNull { it.episode == 1 }
                    // The episode route can return inherited series art. Only its own tagged still belongs on this card.
                    val still = firstDoor?.thumbnailUrl ?: firstDoor?.takeIf { it.artworkItemId == it.id && !it.artworkTag.isNullOrBlank() }?.artworkUrl
                    found += app.reelstack.data.julekalender.buildJulekalender(
                        series, number, media, theme.key, date, zone,
                        seasonCount = seasonCount, seasonMedia = season, firstDoorStill = still,
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // One series that does not answer must not hide the others.
            }
            found
        }.flatten()
        return result.sortedWith(
            compareBy<app.reelstack.data.julekalender.Julekalender> { if (it.openedCount > 0) 0 else 1 }
                .thenBy { if (it.themeKey == "sno") 1 else 0 }
                .thenBy { it.seriesTitle.lowercase(Locale.ROOT) },
        )
    }

    fun upcomingSeason(connection: ServiceConnection, seerr: ServiceConnection, seriesId: String, season: Int): List<LibraryMedia> {
        val tmdbId = mediaServerClient.seriesTmdbId(connection, seriesId) ?: return emptyList()
        return seerrServiceClient.upcomingSeason(seerr, tmdbId, season)
    }

    /** The one episode this series should resume on, as the server sees it. */
    fun seriesNextUp(connection: ServiceConnection, seriesId: String): LibraryMedia? =
        mediaServerClient.seriesNextUp(connection, seriesId)?.let { libraryMedia(it, connection.kind) }

    private fun upcomingMedia(item: RemoteUpcomingItem): UpcomingMedia? {
        val date = runCatching { LocalDate.parse(item.dateTime.take(10)) }.getOrNull() ?: return null
        val instant = date.atStartOfDay(ZoneId.systemDefault()).toInstant()
        return UpcomingMedia(
            id = "${item.source.name.lowercase()}-${item.id}",
            title = item.title,
            subtitle = mediaLine(item.mediaType, item.subtitle),
            dateLabel = calendarLabel(instant, item.source),
            airDateEpochMillis = instant.toEpochMilli(),
            artworkRes = R.drawable.media_placeholder,
            source = item.source,
            artworkUrl = item.artworkUrl,
            overview = item.overview,
            facts = listOf(words(mediaKind(item.mediaType))) + item.facts.map(words),
            genres = item.genres,
            mediaType = item.mediaType,
            physicalRelease = item.physicalRelease,
            tmdbId = item.tmdbId, season = item.season, episode = item.episode,
            releaseDate = item.dateTime.take(10), region = item.region,
            libraryRemoteId = item.id.takeIf { item.source == ServiceKind.JELLYFIN || item.source == ServiceKind.EMBY },
        )
    }

    private fun discoverMedia(item: RemoteDiscoverItem) = DiscoverMedia(
        id = item.id,
        title = item.title,
        metadata = item.metadata,
        artworkRes = R.drawable.media_placeholder,
        inLibrary = item.inLibrary,
        requested = item.requested,
        seerrStatus = item.seerrStatus,
        artworkUrl = item.artworkUrl,
        remoteId = item.remoteId,
        mediaType = item.mediaType,
        overview = item.overview,
        facts = listOf(words(mediaKind(item.mediaType))) + item.facts.map(words),
        genres = item.genres,
        backdropUrl = item.backdropUrl,
    )

    private fun recommendationMedia(item: RemoteRecommendationItem) = DiscoverMedia(
        id = item.id,
        title = item.title,
        metadata = mediaLine(item.mediaType, item.metadata),
        artworkRes = R.drawable.media_placeholder,
        inLibrary = false,
        requested = false,
        artworkUrl = item.artworkUrl,
        remoteId = item.remoteId,
        mediaType = item.mediaType,
        overview = item.overview,
        facts = listOf(words(mediaKind(item.mediaType))) + item.facts.map(words),
        genres = item.genres,
    )

    /**
     * What kind of thing this is, as a word.
     *
     * Every caller already carries `mediaType`, so the word is derived rather than stored — which
     * is what makes it possible to say it in a different language without re-fetching anything.
     */
    private fun mediaKind(mediaType: String?): LocalizedText = when (mediaType?.lowercase()) {
        "movie" -> LocalizedText(R.string.media_kind_movie)
        "series", "tv" -> LocalizedText(R.string.media_kind_series)
        "episode" -> LocalizedText(R.string.media_kind_episode)
        else -> LocalizedText(R.string.media_kind_video)
    }

    /** The kind, then whatever else is worth saying about it. */
    private fun mediaLine(mediaType: String?, rest: String?): String =
        listOfNotNull(words(mediaKind(mediaType)), rest?.takeIf { it.isNotBlank() }).joinToString(" · ")

    private fun requestActivity(request: RemoteRequest, discovered: DiscoverMedia?): ActivityEvent {
        val progress = app.reelstack.data.model.requestProgress(
            request.mediaStatus, request.availableSeasons, request.seasons, request.downloads, request.status,
        )
        val created = createdInstant(request.createdAt)
        return ActivityEvent(
            id = "seerr-request-${request.id}",
            title = discovered?.title ?: request.title ?: words(LocalizedText(if (request.mediaType == "movie") R.string.release_new_title_movie else R.string.release_new_title_series)),
            detail = LocalizedText(R.string.activity_detail_stage, progress.stage.label, request.requestedBy),
            stage = progress.stage,
            time = relativeTime(created),
            timeEpochMillis = created?.toEpochMilli(),
            complete = progress.stage == app.reelstack.data.model.RequestStage.AVAILABLE,
            source = ServiceKind.SEERR,
            artworkRes = R.drawable.media_placeholder,
            artworkUrl = discovered?.artworkUrl ?: request.artworkUrl,
            // Seerr requests are shown with their poster, the same as everywhere else in the app.
            mediaType = "Movie",
        )
    }

    private fun parseCalendarInstant(value: String): Instant? =
        runCatching { Instant.parse(value) }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()
            ?: runCatching {
                LocalDate.parse(value.take(10)).atStartOfDay(ZoneId.systemDefault()).toInstant()
            }.getOrNull()

    /**
     * The date itself, and nothing that expires.
     *
     * This used to bake "I dag" / "I morgon" into the label — and the label is cached, so a row
     * stored today still said "I dag" tomorrow. Today and tomorrow are a rendering decision that
     * belongs where the clock is read; the cache keeps the date. The month and weekday names now
     * follow the reader's language rather than a hardcoded nn-NO, and an episode's airtime follows
     * the device's 12/24-hour setting rather than always being written as 20:00.
     */
    private fun calendarLabel(instant: Instant, source: ServiceKind): String {
        val zone = ZoneId.systemDefault()
        val dateTime = instant.atZone(zone)
        val day = dateTime.toLocalDate().format(DateTimeFormatter.ofPattern("EEE d. MMM", locale))
        return day
    }

    private val timeFormatter: DateTimeFormatter =
        if (use24HourClock) DateTimeFormatter.ofPattern("HH:mm", locale)
        else DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT).withLocale(locale)

    private fun createdInstant(createdAt: String?): Instant? =
        createdAt?.let { runCatching { Instant.parse(it) }.getOrNull() }

    /**
     * Plural forms come from the resources, so "1 minutt" and "5 minutt" can differ per language —
     * and an English reader gets "1 minute ago" rather than "For 1 min sidan".
     */
    private fun relativeTime(instant: Instant?): LocalizedText {
        if (instant == null) return LocalizedText(R.string.time_recently)
        val duration = Duration.between(instant, Instant.now()).coerceAtLeast(Duration.ZERO)
        return when {
            duration.toMinutes() < 1 -> LocalizedText(R.string.time_just_now)
            duration.toHours() < 1 -> LocalizedText.plural(R.plurals.time_minutes_ago, duration.toMinutes().toInt())
            duration.toDays() < 1 -> LocalizedText.plural(R.plurals.time_hours_ago, duration.toHours().toInt())
            duration.toDays() == 1L -> LocalizedText(R.string.time_yesterday)
            else -> LocalizedText.plural(R.plurals.time_days_ago, duration.toDays().toInt())
        }
    }

    /**
     * What to put beside a service that did not answer.
     *
     * This used to guess, by searching the exception message for the nynorsk word "profil" or
     * "avviste" — which meant it only ever worked in one language, and stopped working entirely
     * once those messages became resource ids. A failure that was written for a person already
     * carries its own sentence; anything else is a defect, and the generic line is the honest
     * answer for it.
     */
    private fun friendlyError(kind: ServiceKind, error: Throwable): LocalizedText =
        error.localizedFailure() ?: LocalizedText(R.string.err_sync_generic, kind.displayName)

    private sealed interface ServicePayload {
        val kind: ServiceKind

        data class Media(override val kind: ServiceKind, val feed: MediaServerFeed) : ServicePayload
        data class Seerr(override val kind: ServiceKind, val feed: SeerrFeed) : ServicePayload
    }

    private companion object {
        // Keep refresh quick and predictable if the shared catalogue grows. The Home rail only
        // renders a small number of cards, while the remaining entries can still be checked when
        // the user opens them from the catalogue in a later step.
        const val RECOMMENDATION_STATUS_LOOKUP_LIMIT = 12
        val IDENTITY_SERVICES = setOf(ServiceKind.SEERR, ServiceKind.JELLYFIN, ServiceKind.EMBY)
        const val IDENTITY_TTL_MILLIS = 5 * 60_000L
    }
}

/** Prefer a verified library copy; retain distinct episodes but avoid repeated source cards. */
/**
 * Whether anything answers at this address within a couple of seconds. Any HTTP status counts,
 * a refusal included: the question is only whether the route is alive, not whether we may use it.
 */
internal fun answersQuickly(
    connection: ServiceConnection,
    transport: app.reelstack.data.network.JsonHttpTransport =
        app.reelstack.data.network.HttpTransport(connectTimeoutMs = 2_000, readTimeoutMs = 3_000),
): Boolean {
    val path = when (connection.kind) {
        ServiceKind.JELLYFIN, ServiceKind.EMBY -> "System/Info/Public"
        ServiceKind.SEERR -> "api/v1/status"
    }
    return runCatching {
        transport.get(app.reelstack.data.network.EndpointValidator.resolve(connection.baseUrl, path), emptyMap())
    }.isSuccess
}

internal fun mergeReleaseItems(items: List<UpcomingMedia>): List<UpcomingMedia> = items.distinctBy {
    it.calendarIdentity
}

/**
 * How many cards one server gives each Home row. Rows are per server, so the cap is too: a cap on
 * the merged list used to halve each server's row at the end of every refresh, just after that
 * server's own update had shown the full row (6 → 12 → 6 cards).
 */
internal const val HOME_RESUME_PER_SERVER = 12
internal const val HOME_ROW_PER_SERVER = 24

internal fun homeRowForServer(items: List<LibraryMedia>, cap: Int): List<LibraryMedia> = items.distinctBy { it.id }.take(cap)

/** One row per server, merged in the order the servers are configured, the same way every time. */
internal fun mergeHomeRows(bySource: List<List<LibraryMedia>>): List<LibraryMedia> = interleave(bySource)

/** The configured source order decides which playable copy wins once both servers have answered. */
internal fun mergeLibrarySearch(bySource: List<List<LibraryMedia>>): List<LibraryMedia> {
    val hits = interleave(bySource)
    // Keep parent IDs from every source, including copies that collapse into a single series card.
    val series = hits.filter { it.mediaType.equals("Series", ignoreCase = true) }
    val parents = series.mapTo(mutableSetOf()) { it.source to it.remoteId }
    val seriesTitles = series.mapTo(mutableSetOf()) { it.title.trim().lowercase(Locale.ROOT) }
    val unique = hits.distinctBy { item ->
        val kind = item.mediaType.lowercase(Locale.ROOT)
        when {
            item.tmdbId != null -> "$kind:tmdb:${item.tmdbId}"
            // An episode's title is its series name. Without a provider ID the local copy
            // is safer than merging distinct episodes of the same series and year.
            kind == "episode" -> item.id
            else -> "$kind:${item.title.trim().lowercase(Locale.ROOT)}:${item.premiereDate?.take(4).orEmpty()}"
        }
    }
    return unique.filterNot {
        it.mediaType.equals("Episode", ignoreCase = true) && when {
            it.seriesId != null -> (it.source to it.seriesId) in parents
            else -> it.title.trim().lowercase(Locale.ROOT) in seriesTitles
        }
    }.take(24)
}

private fun <T> interleave(groups: List<List<T>>): List<T> = buildList {
    val maxSize = groups.maxOfOrNull(List<T>::size) ?: 0
    repeat(maxSize) { index ->
        groups.forEach { group -> group.getOrNull(index)?.let(::add) }
    }
}

/** One account's Home rows as Stova shows them: «Hald fram» (part-watched, then next up), new films, new episodes. */
data class AccountRows(
    val watching: List<LibraryMedia>,
    val recentMovies: List<LibraryMedia>,
    val recentSeries: List<LibraryMedia>,
)
