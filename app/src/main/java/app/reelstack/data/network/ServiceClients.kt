package app.reelstack.data.network

import app.reelstack.data.model.canRequest4k

import app.reelstack.R
import app.reelstack.localization.LocalizedText
import app.reelstack.BuildConfig
import app.reelstack.data.model.ConnectionTestResult
import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.model.ViewerAccess
import app.reelstack.data.model.HomeRowKind
import app.reelstack.data.model.ServiceAccount
import app.reelstack.data.model.canRequestType
import app.reelstack.data.model.isExcludedHomeLibrary
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.security.MessageDigest
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Base64
import java.util.Locale
import kotlin.system.measureTimeMillis

private data class ServiceProbe(
    val path: String,
    val headerName: String,
)

// Emby omits these scalar values from item lists unless they are explicitly requested.
// CommunityRating is the server's TMDB/IMDb/TVDB community score; the parser presents it with
// the TMDB mark when no more specific provider value is available. OfficialRating is the age
// Stova's hero keeps to; without it every Emby title had an unknown age and the hero stood empty.
private const val LIBRARY_RATING_FIELDS = "CommunityRating,CriticRating,OfficialRating"

/** One page of Seerr results, so Discover can ask for the next one instead of truncating at 20. */
data class SeerrSearchPage(
    val items: List<RemoteDiscoverItem>,
    val page: Int,
    val totalPages: Int,
    /** People Seerr found for the words; only the first page carries them. */
    val people: List<app.reelstack.data.model.DiscoverPerson> = emptyList(),
) {
    val hasMore: Boolean get() = page < totalPages
}

data class SeerrFeed(
    val discover: List<RemoteDiscoverItem>,
    val requests: List<RemoteRequest>,
)

data class MediaServerFeed(
    val sessions: List<RemotePlayback>,
    val recentMovies: List<RemoteLibraryItem>,
    val recentSeries: List<RemoteLibraryItem>,
    /** Partly watched titles, newest activity first, straight from the server's own resume list. */
    val resume: List<RemoteLibraryItem> = emptyList(),
    val nextUp: List<RemoteLibraryItem> = emptyList(),
    /** What this profile has starred, so the mark on a card leads somewhere. */
    val favourites: List<RemoteLibraryItem> = emptyList(),
    val warnings: List<LocalizedText> = emptyList(),
    val recentReleases: List<RemoteUpcomingItem> = emptyList(),
    val releasesFailed: Boolean = false,
    val releaseCandidates: List<RemoteLibraryItem> = emptyList(),
)

data class ServiceAuthentication(
    val accessToken: String,
    val userId: String,
)

data class QuickConnectChallenge(
    val secret: String,
    val code: String,
    val authenticated: Boolean,
    val cookies: String = "",
)

class JellyfinAuthenticationClient(
    private val transport: JsonHttpTransport = HttpTransport(),
    private val deviceId: String = "homereel-android",
) {
    fun authenticate(baseUrl: String, username: String, password: String): ServiceAuthentication {
        val body = buildJsonObject {
            put("Username", username)
            put("Pw", password)
        }.toString()
        val authorization = jellyfinAuthorization(deviceId)
        val response = contacting(JELLYFIN) {
            transport.post(
                EndpointValidator.resolve(baseUrl, "Users/AuthenticateByName"),
                mapOf("Authorization" to authorization),
                body,
            )
        }

        when (response.statusCode) {
            401, 403 -> serviceError(R.string.err_feil_brukarnamn_eller_passord)
            404 -> serviceError(R.string.err_fann_jellyfin_men_innlogging)
            in 200..299 -> Unit
            in 500..599 -> serviceError(R.string.err_jellyfin_okt_tenarfeil, response.statusCode)
            in 300..399 -> serviceError(redirectMessage(ServiceKind.JELLYFIN, response.location))
            else -> serviceError(R.string.err_jellyfin_svara_med_status, response.statusCode)
        }

        return parseAuthentication(response.body)
    }

    fun publicUsers(baseUrl: String): List<PublicUser> {
        val authorization = jellyfinAuthorization(deviceId)
        val response = runCatching {
            contacting(JELLYFIN) {
                transport.get(
                    EndpointValidator.resolve(baseUrl, "Users/Public"),
                    mapOf("Authorization" to authorization),
                )
            }
        }.getOrNull() ?: return emptyList()

        if (response.statusCode !in 200..299) return emptyList()
        return ServicePayloadParser.publicUsers(baseUrl, response.body)
    }

    fun initiateQuickConnect(baseUrl: String): QuickConnectChallenge {
        val response = contacting(JELLYFIN) {
            transport.post(
                EndpointValidator.resolve(baseUrl, "QuickConnect/Initiate"),
                mapOf("Authorization" to jellyfinAuthorization(deviceId)),
                "{}",
            )
        }
        when (response.statusCode) {
            in 200..299 -> Unit
            404 -> serviceError(R.string.err_denne_jellyfin_tenaren_stottar)
            401, 403 -> serviceError(R.string.err_quick_connect_ikkje_slatt)
            in 500..599 -> serviceError(R.string.err_quick_connect_ikkje_slatt_2)
            else -> serviceError(R.string.err_jellyfin_svara_med_status, response.statusCode)
        }
        return parseQuickConnect(response.body)
    }

    fun quickConnectState(baseUrl: String, secret: String): QuickConnectChallenge {
        val response = contacting(JELLYFIN) {
            transport.get(
                EndpointValidator.resolve(baseUrl, "QuickConnect/Connect?secret=${encode(secret)}"),
                mapOf("Authorization" to jellyfinAuthorization(deviceId)),
            )
        }
        when (response.statusCode) {
            in 200..299 -> Unit
            404 -> serviceError(R.string.err_quick_connect_koden_ikkje)
            401, 403 -> serviceError(R.string.err_jellyfin_avviste_quick_connect)
            else -> serviceError(R.string.err_jellyfin_svara_med_status, response.statusCode)
        }
        return parseQuickConnect(response.body)
    }

    fun authenticateWithQuickConnect(baseUrl: String, secret: String): ServiceAuthentication {
        val body = buildJsonObject { put("Secret", secret) }.toString()
        val response = contacting(JELLYFIN) {
            transport.post(
                EndpointValidator.resolve(baseUrl, "Users/AuthenticateWithQuickConnect"),
                mapOf("Authorization" to jellyfinAuthorization(deviceId)),
                body,
            )
        }
        when (response.statusCode) {
            in 200..299 -> Unit
            401, 403 -> serviceError(R.string.err_quick_connect_koden_vart)
            404 -> serviceError(R.string.err_quick_connect_koden_ikkje)
            else -> serviceError(R.string.err_jellyfin_svara_med_status, response.statusCode)
        }
        return parseAuthentication(response.body)
    }

    /** Approves Seerr's challenge only on the Jellyfin server the user just signed into. */
    fun authorizeQuickConnect(baseUrl: String, accessToken: String, code: String) {
        val response = contacting(JELLYFIN) {
            transport.post(
                EndpointValidator.resolve(baseUrl, "QuickConnect/Authorize?code=${encode(code)}"),
                mapOf("Authorization" to jellyfinAuthorization(deviceId, accessToken)), "{}",
            )
        }
        if (response.statusCode !in 200..299 || response.body.trim() != "true") {
            serviceError(R.string.err_seerr_ikkje_same_jellyfin)
        }
    }

    private fun parseAuthentication(body: String): ServiceAuthentication {
        val root = parseObject(body, R.string.err_jellyfin_ugyldig_innloggingssvar)
        val token = root["AccessToken"]?.jsonPrimitive?.contentOrNull
            ?: root["accessToken"]?.jsonPrimitive?.contentOrNull
            ?: serviceError(R.string.err_jellyfin_sende_ikkje_tilbake)
        val user = root["User"]?.jsonObject ?: root["user"]?.jsonObject
        val userId = user?.get("Id")?.jsonPrimitive?.contentOrNull
            ?: user?.get("id")?.jsonPrimitive?.contentOrNull
            ?: serviceError(R.string.err_jellyfin_sende_ikkje_tilbake_2)
        return ServiceAuthentication(accessToken = token, userId = userId)
    }

    private fun parseQuickConnect(body: String): QuickConnectChallenge {
        val root = parseObject(body, R.string.err_jellyfin_ugyldig_quick_connect)
        val secret = root["Secret"]?.jsonPrimitive?.contentOrNull
            ?: root["secret"]?.jsonPrimitive?.contentOrNull
            ?: serviceError(R.string.err_jellyfin_sende_ikkje_tilbake_3)
        val code = root["Code"]?.jsonPrimitive?.contentOrNull
            ?: root["code"]?.jsonPrimitive?.contentOrNull
            ?: serviceError(R.string.err_jellyfin_sende_ikkje_tilbake_4)
        val authenticated = root["Authenticated"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull()
            ?: root["authenticated"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull()
            ?: false
        return QuickConnectChallenge(secret = secret, code = code, authenticated = authenticated)
    }

    private fun parseObject(body: String, @androidx.annotation.StringRes message: Int) =
        runCatching { Json.parseToJsonElement(body).jsonObject }.getOrElse { serviceError(message) }

    private companion object {
        const val JELLYFIN = "Jellyfin"
    }
}

class ServiceConnectionTester(
    private val transport: JsonHttpTransport = HttpTransport(),
    private val deviceId: String = "homereel-android",
) {
    /** Probes the public server-info endpoint and distinguishes Emby from Jellyfin by product. */
    fun detectMediaServer(baseUrl: String): ServiceKind? {
        val response = runCatching {
            transport.get(EndpointValidator.resolve(baseUrl, "System/Info"), emptyMap())
        }.getOrNull() ?: return null
        if (response.statusCode !in 200..299) return null
        val product = Regex("""\"(?:ProductName|productName)\"\s*:\s*\"([^\"]+)\"""")
            .find(response.body)?.groupValues?.getOrNull(1)?.lowercase().orEmpty()
        return when {
            "emby" in product -> ServiceKind.EMBY
            "jellyfin" in product -> ServiceKind.JELLYFIN
            else -> null
        }
    }

    fun test(connection: ServiceConnection): ConnectionTestResult {
        val probe = when (connection.kind) {
            ServiceKind.JELLYFIN -> ServiceProbe("System/Info", "Authorization")
            ServiceKind.EMBY -> ServiceProbe("System/Info", "X-Emby-Token")
            ServiceKind.SEERR -> ServiceProbe("api/v1/auth/me", "X-Api-Key")
        }
        val endpoint = EndpointValidator.resolve(connection.baseUrl, probe.path)
        lateinit var response: HttpResponse
        val elapsed = measureTimeMillis {
            // A test that cannot reach the server is a result the sheet can render, not a crash
            // that surfaces `UnknownHostException`'s bare hostname in the error field.
            response = contacting(connection.kind.displayName) {
                transport.get(
                    endpoint,
                    if (connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.SEERR) {
                        headers(connection, deviceId)
                    } else {
                        mapOf(probe.headerName to connection.token)
                    },
                )
            }
        }

        return when (response.statusCode) {
            in 200..299 -> ConnectionTestResult(
                success = true,
                latencyMs = elapsed,
                message = extractVersion(response.body)
                    ?.let { LocalizedText(R.string.conn_ok_version, it) }
                    ?: LocalizedText(R.string.conn_ok),
                detectedKind = if (connection.kind in setOf(ServiceKind.EMBY, ServiceKind.JELLYFIN))
                    detectProduct(response.body) else null,
            )
            401, 403 -> ConnectionTestResult(false, elapsed, LocalizedText(
                if (connection.sessionCookie) R.string.conn_session_expired else R.string.conn_key_refused))
            404 -> ConnectionTestResult(false, elapsed, LocalizedText(R.string.conn_path_missing))
            // This is where a misconfigured address is actually discovered, so the redirect target
            // belongs here more than anywhere else: the user is standing in the very sheet that
            // holds the field they need to change.
            in 300..399 -> ConnectionTestResult(false, elapsed, redirectMessage(connection.kind, response.location))
            429 -> ConnectionTestResult(false, elapsed, busyMessage(connection.kind, response.retryAfterSeconds))
            in 500..599 -> ConnectionTestResult(false, elapsed,
                LocalizedText(R.string.err_utilgjengeleg, connection.kind.displayName))
            else -> ConnectionTestResult(false, elapsed,
                LocalizedText(R.string.conn_status, response.statusCode))
        }
    }

    private fun extractVersion(json: String): String? {
        val pattern = Regex("\\\"(?:Version|version)\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"")
        return pattern.find(json)?.groupValues?.getOrNull(1)
    }

    private fun detectProduct(json: String): ServiceKind? {
        /*
        val product = Regex("\\\"(?:ProductName|productName)\\\"\\s*:\s*\\\"([^\\\"]+)\\\"")
            .find(json)?.groupValues?.getOrNull(1)?.lowercase().orEmpty()
        */
        val product = runCatching {
            Json.parseToJsonElement(json).jsonObject["ProductName"]?.jsonPrimitive?.contentOrNull
                ?: Json.parseToJsonElement(json).jsonObject["productName"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()?.lowercase().orEmpty()
        return when {
            "emby" in product -> ServiceKind.EMBY
            "jellyfin" in product -> ServiceKind.JELLYFIN
            else -> null
        }
    }
}

class MediaServerClient(
    private val transport: JsonHttpTransport = HttpTransport(),
    private val deviceId: String = "homereel-android",
    private val includeLibrary: (ServiceConnection, RemoteLibraryView) -> Boolean = { _, view -> !isExcludedHomeLibrary(view.name) },
    /**
     * For the shelf builder's big questions. Asking a whole catalogue for its genres, or for every
     * title with a tag, can take longer than the nine seconds a Home row is given, and a question
     * that times out looks the same as a server with nothing to offer.
     */
    private val patientTransport: JsonHttpTransport = transport,
    /** The last answer to each shelf question, so a shelf is drawn at once; see [ShelfAnswerCache]. */
    private val shelfCache: ShelfAnswerCache? = null,
) {
    fun sessions(connection: ServiceConnection, access: ViewerAccess = localAccess(connection)): List<RemotePlayback> {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        val all = access.canSeeAllSessions(connection.kind) || (access.isAdmin && access.accounts[connection.kind] == null)
        val ownId = access.ownMediaUser(connection.kind)
        if (!all && ownId == null) return emptyList()
        val response = transport.get(
            EndpointValidator.resolve(connection.baseUrl, "Sessions"),
            headers(connection, deviceId),
        )
        response.requireSuccess(connection.kind)
        return ServicePayloadParser.playbackSessions(response.body)
            .filter { (all || it.userId == ownId) && it.deviceId != deviceId }.map { item ->
            item.copy(artworkUrl = item.artworkItemId?.let { artworkUrl(connection, it) },
                backdropUrl = item.backdropPath?.let { EndpointValidator.resolve(connection.baseUrl, it) })
        }
    }

    internal val supportsConcurrentCalls: Boolean get() = transport.supportsConcurrentCalls

    /** In parallel when the transport allows it, otherwise exactly in order as before. */
    private fun <T, R> concurrently(items: List<T>, block: (T) -> R): List<R> =
        if (transport.supportsConcurrentCalls) parallelMap(items, block) else items.map(block)

    private fun <T, R> concurrentlyPatient(items: List<T>, block: (T) -> R): List<R> =
        if (patientTransport.supportsConcurrentCalls) parallelMap(items, block) else items.map(block)

    private fun <A, B> concurrentPair(first: () -> A, second: () -> B): Pair<A, B> =
        if (transport.supportsConcurrentCalls) parallelPair(first, second) else first() to second()

    private fun localAccess(connection: ServiceConnection) = ViewerAccess(false,
        runCatching { AccountProfileClient(deviceId, transport).load(connection) }.getOrNull()
            ?.let { mapOf(connection.kind to it) }.orEmpty())

    /**
     * Home's rows from this server.
     *
     * [rowLibraries], when given, decides per row which libraries are read, and replaces the
     * Library-tab selection for Home. A row with no library left is not requested at all.
     */
    fun feed(
        connection: ServiceConnection,
        access: ViewerAccess = localAccess(connection),
        rowLibraries: ((HomeRowKind, RemoteLibraryView) -> Boolean)? = null,
        /**
         * Called once the library rows are in, before the release walk is done. That walk reads a
         * whole film library page by page, and on a slow server the rows waited ten seconds for it.
         * The feed it gets has no releases; the returned one has everything.
         */
        onRows: ((MediaServerFeed) -> Unit)? = null,
    ): MediaServerFeed {
        // Every request of one feed shares a small budget, however the work below is split up.
        if (transport !is LimitedTransport) {
            return MediaServerClient(LimitedTransport(transport, FEED_PARALLEL_REQUESTS), deviceId,
                if (rowLibraries == null) includeLibrary else DEFAULT_LIBRARY_FILTER)
                .feed(connection, access, rowLibraries, onRows)
        }
        fun List<RemoteLibraryView>.forRow(kind: HomeRowKind) =
            if (rowLibraries == null) this else filter { rowLibraries(kind, it) }
        val warnings = mutableListOf<LocalizedText>()
        val allowFallback = !access.seerrConfigured || access.isAdmin
        // Sessions and the profile's libraries do not depend on each other.
        val (sessionsResult, identity) = concurrentPair(
            { runCatching { sessions(connection, access) } },
            {
                val userId = access.ownMediaUser(connection.kind) ?: if (allowFallback) connection.userId.takeIf { it.isNotBlank() }
                    ?: runCatching { currentUserId(connection) }.getOrNull()
                    ?: runCatching { preferredAvailableUserId(connection) }.getOrNull() else null
                val encoded = userId?.let(::encodePathSegment)
                userId to runCatching { libraryViews(connection, requireNotNull(encoded) { "profile id missing" }) }
            },
        )
        val sessions = sessionsResult.getOrElse {
            warnings += LocalizedText(R.string.warn_sessions_unavailable)
            emptyList()
        }
        val (userId, viewsResult) = identity
        if (userId == null && !allowFallback) {
            return MediaServerFeed(sessions = sessions, recentMovies = emptyList(), recentSeries = emptyList(),
                warnings = listOf(LocalizedText(R.string.err_bibliotekprofilen_prover_igjen)))
        }

        val encodedUserId = userId?.let(::encodePathSegment)
        // Each row asks every library it covers; the rows, and the libraries inside each row, are
        // fetched at the same time. This used to be about twenty requests one after another.
        // The release walk runs beside them and the rows are handed on without waiting for it.
        // Rows first: a transport that takes one call at a time then still answers them first.
        val (rows, releasesResult) = concurrentPair(
            {
                val rows = concurrently(listOf<() -> Result<List<RemoteLibraryItem>>>(
                    { runCatching { latestAcrossLibraries(connection, encodedUserId, "Movie", false, viewsResult.getOrThrow().forRow(HomeRowKind.NEW_MOVIES)) } },
                    { runCatching { latestAcrossLibraries(connection, encodedUserId, "Episode", false, viewsResult.getOrThrow().forRow(HomeRowKind.NEW_SERIES)) } },
                    { runCatching { resume(connection, requireNotNull(encodedUserId) { "profile id missing" }, viewsResult.getOrThrow().forRow(HomeRowKind.CONTINUE_WATCHING)) } },
                    { runCatching { nextUp(connection, requireNotNull(encodedUserId), viewsResult.getOrThrow().forRow(HomeRowKind.NEXT_UP)) } },
                    { runCatching { favourites(connection, requireNotNull(encodedUserId), viewsResult.getOrThrow().forRow(HomeRowKind.FAVOURITES)) } },
                )) { it() }
                // A server that answered nothing gets no early rows: they would empty what is on screen.
                val answered = sessionsResult.isSuccess || rows[0].isSuccess || rows[1].isSuccess
                if (answered) onRows?.let { deliver ->
                    try { deliver(assembleFeed(connection, userId, sessionsResult, sessions, warnings, rows, null)) }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (_: Exception) { /* The full feed still arrives. */ }
                }
                rows
            },
            { runCatching { releasedAcrossLibraries(connection, requireNotNull(encodedUserId), viewsResult.getOrThrow().forRow(HomeRowKind.RECENT_RELEASES)) } },
        )
        return assembleFeed(connection, userId, sessionsResult, sessions, warnings, rows, releasesResult)
    }

    /** One feed from the rows; [releasesResult] is null for the early feed that has none yet. */
    private fun assembleFeed(
        connection: ServiceConnection,
        userId: String?,
        sessionsResult: Result<List<RemotePlayback>>,
        sessions: List<RemotePlayback>,
        earlierWarnings: List<LocalizedText>,
        rows: List<Result<List<RemoteLibraryItem>>>,
        releasesResult: Result<List<RemoteLibraryItem>>?,
    ): MediaServerFeed {
        val warnings = earlierWarnings.toMutableList()
        val (moviesResult, seriesResult, resumeResult) = rows

        val movies = moviesResult.getOrElse {
            warnings += LocalizedText(R.string.warn_recent_movies_unavailable)
            emptyList()
        }
        val series = seriesResult.getOrElse {
            warnings += LocalizedText(R.string.warn_recent_series_unavailable)
            emptyList()
        }
        val resume = resumeResult.getOrElse {
            warnings += LocalizedText(R.string.warn_resume_unavailable)
            emptyList()
        }
        val nextUp = rows[3].getOrElse {
            warnings += LocalizedText(R.string.warn_next_up_unavailable)
            emptyList()
        }
        // Favourites are an extra: a server that cannot answer must not cost the whole feed.
        val favourites = rows[4].getOrDefault(emptyList())

        if (userId == null && connection.kind == ServiceKind.EMBY) {
            warnings += LocalizedText(R.string.warn_emby_profile_id)
        }
        val anyFeedCallSucceeded = sessionsResult.isSuccess || moviesResult.isSuccess || seriesResult.isSuccess
        if (!anyFeedCallSucceeded && releasesResult != null) {
            verifyConnection(connection)
            warnings += LocalizedText(R.string.warn_media_parts_unavailable)
        }

        return MediaServerFeed(
            sessions = sessions,
            recentMovies = movies,
            recentSeries = series,
            resume = resume,
            nextUp = nextUp,
            favourites = favourites,
            warnings = warnings.distinct(),
            recentReleases = releasesResult?.getOrDefault(emptyList()).orEmpty().filter { it.mediaType == "Episode" }
                .mapNotNull { libraryRelease(it, connection.kind, ReleaseWindow()) },
            releasesFailed = releasesResult?.isFailure == true,
            releaseCandidates = releasesResult?.getOrDefault(emptyList()).orEmpty().filter { it.mediaType == "Movie" && it.available },
        )
    }

    /**
     * The server's own resume list. Jellyfin and Emby both track playback position, so a partly
     * watched title is theirs to report; guessing from a cached percentage would go stale the
     * moment the title is finished on another device.
     *
     * Scoped per library, because the resume list is otherwise unfiltered and would be the one
     * way an excluded children's library reappears on Home.
     */
    fun resume(
        connection: ServiceConnection,
        userId: String,
        views: List<RemoteLibraryView> = libraryViews(connection, userId),
    ): List<RemoteLibraryItem> {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        val allowed = views.filter { includeLibrary(connection, it) }
        if (allowed.isEmpty()) return emptyList()
        val query = "Limit=$RESUME_ITEM_LIMIT&Recursive=true&MediaTypes=Video" +
            // Resume is rendered as a 16:9 thumbnail rail. Asking for only one image type makes
            // Jellyfin/Emby return Primary for some titles, which is a portrait poster fitted
            // into the wide frame and therefore looks like a tiny picture in the middle.
            // Keep both Primary and Thumb available so getItems() can build the wide URL.
            // A partly watched episode represents its series here, so use the series Thumb when
            // the server provides one. The episode's own still remains the fallback.
            "&Fields=Overview,Genres,PrimaryImageAspectRatio,$LIBRARY_RATING_FIELDS&EnableImages=true&ImageTypeLimit=2" +
            "&EnableImageTypes=Primary,Thumb,Logo,Backdrop&EnableUserData=true"
        val groups = concurrently(allowed) { view ->
            val scoped = "$query&ParentId=${encodePathSegment(view.id)}"
            val paths = when (connection.kind) {
                ServiceKind.JELLYFIN -> listOf("UserItems/Resume?userId=$userId&$scoped", "Users/$userId/Items/Resume?$scoped")
                else -> listOf("Users/$userId/Items/Resume?$scoped")
            }
            runCatching { getItems(connection, paths, preferEpisodeStill = false).map { it.copy(libraryId = view.id) } }.getOrNull()
        }.filterNotNull()
        if (groups.isEmpty()) serviceError(R.string.err_kunne_ikkje_hente_hald_fram)
        return interleave(groups).distinctBy(RemoteLibraryItem::id)
            .sortedByDescending { it.lastActivityEpochMillis ?: Long.MIN_VALUE }.take(RESUME_ITEM_LIMIT)
    }

    /**
     * The titles this profile has marked as favourites.
     *
     * Spole could set the flag from a card and from a title page and then had nowhere to show the
     * result — the mark went to the server and vanished. Scoped to the chosen libraries like every
     * other feed, so a children's library that is kept off Home stays off it.
     */
    fun favourites(
        connection: ServiceConnection,
        userId: String,
        views: List<RemoteLibraryView> = libraryViews(connection, userId),
    ): List<RemoteLibraryItem> {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        val allowed = views.filter { includeLibrary(connection, it) }
        if (allowed.isEmpty()) return emptyList()
        // Episodes count too: the card menu can star one, and a mark that leads nowhere is the
        // thing this row exists to fix.
        val query = "Recursive=true&Filters=IsFavorite&IncludeItemTypes=Movie,Series,Episode&Limit=24" +
            "&SortBy=SortName&SortOrder=Ascending&EnableUserData=true&Fields=Overview,Genres,$LIBRARY_RATING_FIELDS" +
            "&EnableImages=true&ImageTypeLimit=1&EnableImageTypes=Primary,Thumb,Logo,Backdrop"
        val groups = concurrently(allowed) { view ->
            runCatching {
                getItems(connection, listOf("Items?userId=$userId&ParentId=${encodePathSegment(view.id)}&$query"))
                    .map { it.copy(libraryId = view.id) }
            }.getOrNull()
        }.filterNotNull()
        return interleave(groups).distinctBy(RemoteLibraryItem::id).take(24)
    }

    /**
     * One library's own "Continue watching" and "Next up".
     *
     * [feed] asks every library at once and interleaves twelve cards out of the lot, which is right
     * for Home and wrong for a library page: open Films and you want the films you have not
     * finished, not three of them behind two episodes from a different library. Same requests,
     * one view.
     */
    fun libraryShelves(
        connection: ServiceConnection,
        view: RemoteLibraryView,
    ): Pair<List<RemoteLibraryItem>, List<RemoteLibraryItem>> {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        val userId = userIdentity(connection)?.let(::encodePathSegment)
            ?: return emptyList<RemoteLibraryItem>() to emptyList()
        // A shelf is an extra, never a reason for the page itself to fail.
        val resume = runCatching { resume(connection, userId, listOf(view)) }.getOrDefault(emptyList())
        val next = runCatching { nextUp(connection, userId, listOf(view)) }.getOrDefault(emptyList())
        return resume to next
    }

    /**
     * The newest titles in each library, for the page that lists the libraries.
     *
     * A list of four folder tiles is a menu, not a library. What a reader wants to know standing in
     * front of it is what is *in* there — and the server already has an endpoint for exactly that
     * question, so the page costs one small request per library rather than a full listing.
     *
     * One library per call. The page asks for all of them at once and fills each row as its own
     * answer lands, so a slow library holds up its own row and nothing else.
     *
     * A library that fails answers with nothing and keeps its tile: a peek is an extra, never a
     * reason for the page not to open.
     */
    fun libraryPeek(
        connection: ServiceConnection,
        view: RemoteLibraryView,
        limit: Int = LIBRARY_PEEK_LIMIT,
    ): List<RemoteLibraryItem> {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        val userId = userIdentity(connection)?.let(::encodePathSegment) ?: return emptyList()
        val query = "ParentId=${encodePathSegment(view.id)}&Limit=$limit&EnableUserData=true" +
            "&Fields=Overview,PrimaryImageAspectRatio,$LIBRARY_RATING_FIELDS&EnableImages=true&ImageTypeLimit=1" +
            "&EnableImageTypes=Primary,Thumb,Logo,Backdrop&IsMissing=false"
        // Latest is the endpoint built for this and it answers with a bare array. Some builds only
        // have the older user-scoped spelling, and a server with neither still has the ordinary
        // item query — which is why the generic route is last rather than absent.
        val items = runCatching {
            getItems(connection, buildList {
                if (connection.kind == ServiceKind.JELLYFIN) add("UserItems/Latest?userId=$userId&$query")
                add("Users/$userId/Items/Latest?$query")
                add("Items?userId=$userId&$query&Recursive=true&SortBy=DateCreated&SortOrder=Descending" +
                    "&ExcludeItemTypes=Season,Episode,BoxSet")
            })
        }.getOrDefault(emptyList())
        return items.map { it.copy(libraryId = view.id) }
    }

    /** The signed-in profile on this server, resolved the way the feed resolves it. */
    fun userIdentity(connection: ServiceConnection): String? =
        connection.userId.takeIf(String::isNotBlank)
            ?: runCatching { currentUserId(connection) }.getOrNull()

    /** Ask the media server for the next unwatched episode in selected libraries. */
    fun nextUp(
        connection: ServiceConnection,
        userId: String,
        views: List<RemoteLibraryView> = libraryViews(connection, userId),
    ): List<RemoteLibraryItem> {
        require(connection.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY))
        val allowed = views.filter { includeLibrary(connection, it) &&
            (it.collectionType.isNullOrBlank() || it.collectionType.lowercase(java.util.Locale.ROOT) in setOf("tvshows", "mixed")) }
        if (allowed.isEmpty()) return emptyList()
        val groups = concurrently(allowed) { view ->
            runCatching {
                getItems(connection, listOf("Shows/NextUp?UserId=$userId&ParentId=${encodePathSegment(view.id)}" +
                    "&Limit=24&EnableUserData=true&EnableResumable=false" +
                    "&Fields=Overview,Genres,PrimaryImageAspectRatio,$LIBRARY_RATING_FIELDS&EnableImages=true&ImageTypeLimit=2" +
                    "&EnableImageTypes=Primary,Thumb,Logo,Backdrop"), preferEpisodeStill = true)
                    .map { it.copy(libraryId = view.id) }
            }.getOrNull()
        }.filterNotNull()
        if (groups.isEmpty()) serviceError(R.string.err_kunne_ikkje_hente_neste_episode)
        val episodes = interleave(groups).distinctBy(RemoteLibraryItem::id).take(24)
        val series = episodes.filter { it.lastActivityEpochMillis == null }.mapNotNull { it.seriesId }.distinct().take(6)
        if (series.isEmpty()) return episodes
        // An unwatched episode has no LastPlayedDate of its own. Use this profile's most
        // recently watched episode in the same series; never substitute DateCreated.
        // Bound both concurrency and elapsed time so unavailable metadata cannot hold Home.
        val pool = java.util.concurrent.Executors.newFixedThreadPool(minOf(4, series.size))
        val dates = try {
            val jobs = series.map { seriesId -> java.util.concurrent.Callable {
                seriesId to runCatching {
                    getItems(connection, listOf("Items?UserId=$userId&ParentId=${encodePathSegment(seriesId)}" +
                        "&Recursive=true&IncludeItemTypes=Episode&IsPlayed=true&SortBy=DatePlayed&SortOrder=Descending" +
                        "&Limit=1&EnableUserData=true&EnableImages=false"))
                        .firstOrNull()?.lastActivityEpochMillis
                }.getOrNull()
            } }
            pool.invokeAll(jobs, 1500, java.util.concurrent.TimeUnit.MILLISECONDS)
                .mapNotNull { runCatching { it.get() }.getOrNull() }.toMap()
        } finally { pool.shutdownNow() }
        return episodes.map { item -> item.copy(lastActivityEpochMillis =
            listOfNotNull(item.lastActivityEpochMillis, dates[item.seriesId]).maxOrNull()) }
            .sortedByDescending { it.lastActivityEpochMillis ?: Long.MIN_VALUE }
    }

    /**
     * Searches the libraries the signed-in profile can actually see. Discover only ever reached
     * Seerr, so a title already sitting in your own library was the one thing you could not find.
     */
    fun search(connection: ServiceConnection, term: String): List<RemoteLibraryItem> {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        val trimmed = term.trim()
        if (trimmed.isBlank()) return emptyList()
        val userId = ownUserId(connection)?.let(::encodePathSegment) ?: return emptyList()
        val allowed = libraryViews(connection, userId).filter { includeLibrary(connection, it) }

        if (allowed.isEmpty()) return emptyList()
        // ProviderIds is what lets the same title be recognised across two servers. Without it a
        // film held on both Jellyfin and Emby arrives as two unrelated items and is shown twice.
        val query = "searchTerm=${encode(trimmed).replace("+", "%20")}&Recursive=true" +
            "&IncludeItemTypes=Movie,Series,Episode&Limit=$SEARCH_ITEM_LIMIT" +
            "&Fields=Overview,Genres,PrimaryImageAspectRatio,ProviderIds,PremiereDate,$LIBRARY_RATING_FIELDS" +
            "&EnableImages=true&ImageTypeLimit=1" +
            "&EnableImageTypes=Primary,Thumb,Logo,Backdrop&EnableUserData=true&IsMissing=false"
        val groups = concurrently(allowed) { view ->
            val scoped = "$query&ParentId=${encodePathSegment(view.id)}"
            val paths = when (connection.kind) {
                ServiceKind.JELLYFIN -> listOf("Items?userId=$userId&$scoped", "Users/$userId/Items?$scoped")
                else -> listOf("Users/$userId/Items?$scoped")
            }
            runCatching { getItems(connection, paths) }.getOrNull()
        }.filterNotNull()
        if (groups.isEmpty()) serviceError(R.string.err_kunne_ikkje_soke_i_biblioteket)
        return interleave(groups).distinctBy(RemoteLibraryItem::id).take(SEARCH_ITEM_LIMIT)
    }

    /** Full profile-scoped browser; Home exclusions and preview limits do not apply here. */
    fun browseLibraries(connection: ServiceConnection): List<RemoteLibraryView> {
        require(connection.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY))
        val user = connection.userId.takeIf(String::isNotBlank) ?: currentUserId(connection)
        require(!user.isNullOrBlank()) { "caller must pass a profile id" }
        return libraryViews(connection, encodePathSegment(user)).map { it.copy(artworkUrl = artworkUrl(connection, it.id)) }
    }

    /** Resolve the exact user view that an external launcher obtained from /Users/{user}/Views. */
    fun launcherLibraryView(connection: ServiceConnection, libraryId: String): RemoteLibraryView? {
        require(connection.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY) && connection.userId.isNotBlank())
        val user = encodePathSegment(connection.userId)
        val response = transport.get(
            EndpointValidator.resolve(connection.baseUrl, "Users/$user/Views"),
            headers(connection, deviceId),
        )
        response.requireSuccess(connection.kind)
        return ServicePayloadParser.libraryViews(response.body).firstOrNull { it.id == libraryId }
            ?.let { it.copy(artworkUrl = artworkUrl(connection, it.id)) }
    }

    fun libraryFacets(connection: ServiceConnection, parentId: String): app.reelstack.data.model.LibraryFacets {
        require(connection.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY) && parentId.isNotBlank())
        val user = connection.userId.takeIf(String::isNotBlank) ?: currentUserId(connection)
        require(!user.isNullOrBlank())
        // Emby leaves `Items/Filters` unanswered, which is why its genre filter was missing; see serverFacets.
        val facets = serverFacets(connection,
            "userId=${encodePathSegment(user)}&ParentId=${encodePathSegment(parentId)}&Recursive=true", transport, wantTags = false)
        return app.reelstack.data.model.LibraryFacets(parentId, facets.genres.distinct().sorted(),
            facets.years.distinct().filter { it.toIntOrNull() in 1800..2200 }.sortedDescending())
    }

    private data class ServerFacets(val genres: List<String>, val tags: List<String>, val years: List<String>)

    /**
     * The genres, tags and years behind one query. Servers differ in which question they answer:
     * Jellyfin answers `Items/Filters`; Emby leaves it unanswered and answers `Items/Filters2`, and
     * its plain `Genres` and `Tags` lists. The first that gives something is used, the plain lists fill
     * in what it lacked, and when nothing answers the last reason is thrown so a caller can show it.
     */
    private fun serverFacets(connection: ServiceConnection, query: String, via: JsonHttpTransport,
        wantTags: Boolean): ServerFacets {
        var failure: Throwable? = null
        fun read(path: String): JsonObject? = runCatching {
            val response = via.get(EndpointValidator.resolve(connection.baseUrl, "$path?$query"), headers(connection, deviceId))
            if (response.statusCode !in 200..299) throw IllegalStateException("$path: HTTP ${response.statusCode}")
            Json.parseToJsonElement(response.body).jsonObject
        }.onFailure { failure = it }.getOrNull()
        fun names(root: JsonObject, key: String) = (root[key] as? kotlinx.serialization.json.JsonArray).orEmpty().mapNotNull { element ->
            when (element) {
                is kotlinx.serialization.json.JsonPrimitive -> element.content
                is JsonObject -> (element["Name"] as? kotlinx.serialization.json.JsonPrimitive)?.content
                else -> null
            }?.trim()?.takeIf(String::isNotBlank)
        }
        fun filters(path: String) = read(path)?.let { ServerFacets(names(it, "Genres"), names(it, "Tags"), names(it, "Years")) }
            ?.takeIf { it.genres.isNotEmpty() || it.tags.isNotEmpty() }
        fun plain(path: String) = read(path)?.let { names(it, "Items") }?.takeIf { it.isNotEmpty() }
        val first = filters("Items/Filters") ?: filters("Items/Filters2")
        val genres = first?.genres?.takeIf { it.isNotEmpty() } ?: plain("Genres")
        val tags = if (!wantTags) first?.tags else first?.tags?.takeIf { it.isNotEmpty() } ?: plain("Tags")
        if (genres == null && tags.isNullOrEmpty()) throw (failure ?: IllegalStateException("No genres or tags"))
        return ServerFacets(genres.orEmpty(), tags.orEmpty(), first?.years.orEmpty())
    }

    fun browseLibrary(connection: ServiceConnection, parentId: String, offset: Int = 0, collectionType: String? = null,
        filters: app.reelstack.data.model.LibraryFilters = app.reelstack.data.model.LibraryFilters()): List<RemoteLibraryItem> {
        require(connection.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY) && parentId.isNotBlank() && offset >= 0)
        val user = connection.userId.takeIf(String::isNotBlank) ?: currentUserId(connection)
        require(!user.isNullOrBlank()) { "caller must pass a profile id" }
        val catalogueType = when (collectionType?.lowercase(java.util.Locale.ROOT)) {
            "movies" -> "Movie"
            "tvshows" -> "Series"
            "boxsets" -> "BoxSet"
            else -> null
        }
        // Disable server-side collapsing as well as excluding BoxSet rows: Jellyfin can replace
        // already-filtered movies with their collections. GroupItemsIntoCollections is not the
        // Items API parameter and leaves that server preference active. Explicit collection
        // browsing still asks for BoxSet entries; their member films remain individual items.
        val browsingCollections = collectionType?.lowercase(java.util.Locale.ROOT) == "boxsets"
        val query = "userId=${encodePathSegment(user)}&ParentId=${encodePathSegment(parentId)}" +
            "&Recursive=${catalogueType != null}&StartIndex=$offset&Limit=60" + filters.query() +
            (catalogueType?.let { "&IncludeItemTypes=$it" } ?: "") +
            (if (browsingCollections) "" else "&ExcludeItemTypes=BoxSet") +
            "&CollapseBoxSetItems=false&Fields=Overview,Genres,ProviderIds,DateCreated,ChildCount,RecursiveItemCount,$LIBRARY_RATING_FIELDS" +
            "&EnableUserData=true&EnableImages=true&ImageTypeLimit=1&EnableImageTypes=Primary,Thumb,Backdrop,Logo,Banner&IsMissing=false"
        val paths = if (connection.kind == ServiceKind.EMBY)
            listOf("Users/${encodePathSegment(user)}/Items?$query", "Items?$query")
        else listOf("Items?$query")
        return getItems(connection, paths)
    }

    /**
     * A smart shelf across the selected libraries: the tagged titles first, then the
     * genres. Two queries rather than one, because the Items API combines Tags and Genres with AND
     * and a shelf means either. [limit] of each makes a shelf, not a catalogue, so the page does
     * not grow on scroll; a peek for the library page asks for a handful. The shelf's own kinds and
     * «unwatched only» narrow both answers, and so do the page's filters and sort.
     */
    /**
     * The titles a smart shelf's rule gives, in the shelf's own order. The library page's filters
     * play no part: a shelf has its own, and one left over from a library would narrow it unseen.
     * With [cachedOnly] nothing is asked: the answer is the one this device was last given for the
     * same question, or empty when there is none.
     */
    fun smartShelf(connection: ServiceConnection, shelf: app.reelstack.data.model.SmartShelf,
        limit: Int = 60, cachedOnly: Boolean = false): List<RemoteLibraryItem> {
        if (!shelf.hasRule || !shelf.appliesTo(connection)) return emptyList()
        require(connection.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY))
        val libraryIds = shelf.scope?.libraryIds?.map(String::trim)?.filter(String::isNotBlank)?.toSet()
        if (libraryIds?.isEmpty() == true) return emptyList()
        val parents: List<String?> = libraryIds?.sorted() ?: listOf(null)
        val resultLimit = limit.coerceIn(1, 200)
        val user = connection.userId.takeIf(String::isNotBlank) ?: currentUserId(connection)
        require(!user.isNullOrBlank()) { "caller must pass a profile id" }
        fun items(filter: String, parentId: String?): List<RemoteLibraryItem> {
            val query = "userId=${encodePathSegment(user)}&Recursive=true&IncludeItemTypes=${shelf.kinds.itemTypes}" +
                "&ExcludeItemTypes=BoxSet&CollapseBoxSetItems=false&StartIndex=0&Limit=$resultLimit" +
                parentId?.let { "&ParentId=${encodePathSegment(it)}" }.orEmpty() +
                shelfOrder(shelf.sort) + (if (shelf.unwatched) "&IsPlayed=false" else "") + filter +
                "&Fields=Overview,Genres,ProviderIds,DateCreated,ChildCount,RecursiveItemCount,$LIBRARY_RATING_FIELDS${releaseDateFields(connection)}" +
                "&EnableUserData=true&EnableImages=true&ImageTypeLimit=1&EnableImageTypes=Primary,Thumb,Backdrop,Logo,Banner&IsMissing=false"
            val paths = if (connection.kind == ServiceKind.EMBY)
                listOf("Users/${encodePathSegment(user)}/Items?$query", "Items?$query")
            else listOf("Items?$query")
            // The server address is part of the key; the path already names the profile and the question.
            fun key(path: String) = connection.baseUrl.trimEnd('/') + "/" + path
            if (cachedOnly) return paths.firstNotNullOfOrNull { shelfCache?.read(key(it)) }
                ?.let { runCatching { libraryItemsOf(connection, it) }.getOrNull() }.orEmpty()
            return getItems(connection, paths, via = patientTransport) { path, body -> shelfCache?.write(key(path), body) }
        }
        fun anyOf(values: List<String>) = java.net.URLEncoder.encode(values.joinToString("|"), "UTF-8")
        val mergedOrder = if (shelf.sort == app.reelstack.data.model.SmartShelfSort.RULE)
            app.reelstack.data.model.SmartShelfSort.TITLE else shelf.sort
        // The server ands its filters, so «a tag and a genre» is one question and «either» is two.
        if (shelf.requiresBoth) return parents.flatMap { parent ->
            items("&Tags=${anyOf(shelf.tags)}&Genres=${anyOf(shelf.genres)}", parent)
        }.distinctBy { it.id }.inShelfOrder(mergedOrder).take(resultLimit)
        val tagged = if (shelf.tags.isEmpty()) emptyList() else parents.flatMap { items("&Tags=${anyOf(shelf.tags)}", it) }
        val genre = if (shelf.genres.isEmpty()) emptyList() else parents.flatMap { items("&Genres=${anyOf(shelf.genres)}", it) }
        // Across libraries, Rule still means tagged first, with each group in title order.
        val combined = if (shelf.sort == app.reelstack.data.model.SmartShelfSort.RULE)
            tagged.inShelfOrder(mergedOrder) + genre.inShelfOrder(mergedOrder) else tagged + genre
        return combined.distinctBy { it.id }.inShelfOrder(shelf.sort).take(resultLimit)
    }

    private fun shelfOrder(sort: app.reelstack.data.model.SmartShelfSort): String {
        val by = sort.sortBy?.let { "$it,SortName" } ?: "SortName"
        return "&SortBy=${java.net.URLEncoder.encode(by, "UTF-8")}&SortOrder=${if (sort.descending) "Descending" else "Ascending"}"
    }

    /**
     * Every genre and tag among the films and series the profile can see, for the shelf builder.
     *
     * Asked one library at a time and all together. The same question about the whole server is one
     * request that reads every title, and on a large catalogue it outlasts any sensible timeout.
     * The server's own lists, so a shelf is put together by choosing, not by typing on a remote.
     * A library that does not answer is left out; the shelf builder only fails when none does.
     */
    fun catalogueFacets(connection: ServiceConnection, libraryIds: Set<String>? = null): app.reelstack.data.model.CatalogueFacets {
        require(connection.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY))
        val selected = libraryIds?.map(String::trim)?.filter(String::isNotBlank)?.toSet()
        if (selected?.isEmpty() == true) return app.reelstack.data.model.CatalogueFacets()
        val user = connection.userId.takeIf(String::isNotBlank) ?: currentUserId(connection)
        require(!user.isNullOrBlank())
        val libraries = if (selected != null) selected.sorted() else libraryViews(connection, encodePathSegment(user)).filter {
            it.collectionType?.lowercase(Locale.ROOT) in setOf(null, "", "movies", "tvshows", "tv", "mixed")
        }.map { it.id }
        fun facets(parentId: String?): Result<Pair<List<String>, List<String>>> = runCatching {
            val scope = parentId?.let { "&ParentId=${encodePathSegment(it)}" }.orEmpty()
            serverFacets(connection, "userId=${encodePathSegment(user)}&IncludeItemTypes=Movie,Series&Recursive=true$scope",
                patientTransport, wantTags = true).let { it.genres to it.tags }
        }
        val answers = if (libraries.isEmpty()) listOf(facets(null)) else concurrentlyPatient(libraries) { facets(it) }
        val good = answers.mapNotNull { it.getOrNull() }
        if (good.isEmpty()) answers.firstNotNullOfOrNull { it.exceptionOrNull() }?.let { throw it }
        fun merged(pick: (Pair<List<String>, List<String>>) -> List<String>) = good.flatMap(pick)
            .distinctBy { it.lowercase(Locale.ROOT) }.sortedBy { it.lowercase(Locale.ROOT) }
        return app.reelstack.data.model.CatalogueFacets(merged { it.first }, merged { it.second })
    }

    /**
     * Series that may hold Christmas calendars: [confident] from a calendar folder («Julekalendere»), which count as
     * they are; [folderOnly] from the rest of the Christmas library, which the caller still checks by id or name.
     */
    data class JulekalenderFinds(val confident: List<RemoteLibraryItem>, val folderOnly: List<RemoteLibraryItem>)

    /** The series that might hold advent calendars, without duplicates. See [julekalenderFinds]. */
    fun julekalenderSeries(connection: ServiceConnection): List<RemoteLibraryItem> =
        julekalenderFinds(connection).let { (it.confident + it.folderOnly).distinctBy(RemoteLibraryItem::id) }

    /**
     * Calendars come only from the household's Christmas collection: every series in a library whose name speaks of
     * Christmas («Julesamling»), and every series in a folder that looks like a calendar collection («Julekalendere»),
     * wherever it is. Nothing else on the server is asked about, so a 24-episode season elsewhere («Skal vi danse»)
     * never becomes a calendar. A question that fails is skipped; all failing throws. Folder search also matches
     * per-episode release folders, so only folders with at least two children are expanded, the five largest at most.
     */
    fun julekalenderFinds(connection: ServiceConnection): JulekalenderFinds {
        require(connection.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY))
        val user = connection.userId.takeIf(String::isNotBlank) ?: currentUserId(connection)
        require(!user.isNullOrBlank()) { "caller must pass a profile id" }
        fun query(filter: String): List<RemoteLibraryItem> {
            val query = "userId=${encodePathSegment(user)}&Recursive=true$filter" +
                "&ExcludeItemTypes=BoxSet&CollapseBoxSetItems=false&SortBy=SortName&SortOrder=Ascending" +
                "&Fields=Overview,Genres,ProviderIds,DateCreated,ChildCount,RecursiveItemCount,$LIBRARY_RATING_FIELDS${releaseDateFields(connection)}" +
                "&EnableUserData=true&EnableImages=true&ImageTypeLimit=1&EnableImageTypes=Primary,Thumb,Backdrop,Logo,Banner&IsMissing=false"
            val paths = if (connection.kind == ServiceKind.EMBY)
                listOf("Users/${encodePathSegment(user)}/Items?$query", "Items?$query")
            else listOf("Items?$query")
            return getItems(connection, paths, via = patientTransport)
        }
        var failure: Throwable? = null
        var answered = false
        fun <T> attempt(ask: () -> List<T>): List<T> {
            val result = runCatching(ask)
            result.exceptionOrNull()?.let {
                if (it is kotlinx.coroutines.CancellationException) throw it
                failure = it
            }
            if (result.isSuccess) answered = true
            return result.getOrDefault(emptyList())
        }
        val libraries = attempt { libraryViews(connection, user) }.filter { isChristmasLibrary(it.name) }
        val inLibraries = libraries.flatMap { attempt { query("&ParentId=${encodePathSegment(it.id)}&IncludeItemTypes=Series") } }
        val folders = attempt { query("&IncludeItemTypes=Folder&SearchTerm=julekalend") }
            .filter { (it.childCount ?: 0) >= 2 }
            .sortedByDescending { it.childCount }.take(5)
        val inFolders = folders.flatMap { attempt { query("&ParentId=${encodePathSegment(it.id)}&IncludeItemTypes=Series") } }
        if (!answered) throw requireNotNull(failure)
        // A calendar folder holds calendars, whatever they are called. The rest of the Christmas library is only a
        // candidate: the caller keeps known calendars and Christmas names, so a 26-episode children's series there
        // («Tracey McBean») stays out.
        val folderIds = inFolders.mapTo(HashSet()) { it.id }
        return JulekalenderFinds(inFolders.distinctBy { it.id }, inLibraries.distinctBy { it.id }.filter { it.id !in folderIds })
    }

    /**
     * The seasons of a series and the episodes of a season.
     *
     * A series page that can only say "choose an episode" and then hand the job to the player is a
     * dead end: the page knows which series it is and has the room to show the seasons, so it
     * shows them. `Shows/{id}/Seasons` and `Shows/{id}/Episodes` are Jellyfin's own routes for
     * exactly this and carry watched state and resume positions with them; the generic `Items`
     * query is the fallback for a server that does not answer them.
     */
    fun seasons(connection: ServiceConnection, seriesId: String): List<RemoteLibraryItem> {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        val user = encodePathSegment(requireNotNull(ownUserId(connection)) { "Profil-ID manglar" })
        val series = encodePathSegment(seriesId)
        val fields = "&EnableUserData=true&Fields=Overview,ChildCount,$LIBRARY_RATING_FIELDS${releaseDateFields(connection)}&EnableImages=true&ImageTypeLimit=1"
        return getItems(connection, listOf(
            "Shows/$series/Seasons?userId=$user$fields",
            "Items?userId=$user&ParentId=$series&IncludeItemTypes=Season&SortBy=IndexNumber$fields",
        ))
    }

    fun episodes(connection: ServiceConnection, seriesId: String, seasonId: String): List<RemoteLibraryItem> {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        val user = encodePathSegment(requireNotNull(ownUserId(connection)) { "Profil-ID manglar" })
        val lastPlayedField = if (connection.kind == ServiceKind.EMBY) ",UserDataLastPlayedDate" else ""
        val fields = "&EnableUserData=true&Fields=Overview,$LIBRARY_RATING_FIELDS${releaseDateFields(connection)}$lastPlayedField" +
            "&EnableImages=true&ImageTypeLimit=2&EnableImageTypes=Primary,Thumb,Backdrop"
        // An empty answer counts as a failure here, not as "this season is empty". `getItems` stops
        // at the first route that replies at all, and a server that answers the show-scoped route
        // with 200 and nothing in it would otherwise hide a season that the generic item query can
        // list perfectly well. A season with no episodes returns empty from both, which is right.
        var receivedAnswer = false
        var lastFailure: Throwable? = null
        listOf(
            "Shows/${encodePathSegment(seriesId)}/Episodes?userId=$user&seasonId=${encodePathSegment(seasonId)}$fields",
            "Items?userId=$user&ParentId=${encodePathSegment(seasonId)}&IncludeItemTypes=Episode" +
                "&SortBy=ParentIndexNumber,IndexNumber&SortOrder=Ascending$fields",
        ).forEach { path ->
            val result = runCatching { getItems(connection, listOf(path), preferEpisodeStill = true) }
            result.exceptionOrNull()?.let {
                if (it is kotlinx.coroutines.CancellationException) throw it
                lastFailure = it
            }
            if (result.isSuccess) receivedAnswer = true
            val items = result.getOrDefault(emptyList())
            if (items.isNotEmpty()) return items.sortedWith(compareBy(
                { it.season ?: Int.MAX_VALUE }, { it.episode ?: Int.MAX_VALUE }, { it.id },
            ))
        }
        if (!receivedAnswer) throw requireNotNull(lastFailure)
        return emptyList()
    }

    /**
     * Where this series should resume.
     *
     * Asking the server beats reasoning from a season list: Jellyfin already knows whether the
     * reader is half way through episode four or has never started, and it knows it across every
     * device they use. A series that has never been touched answers with its first episode.
     */
    fun seriesNextUp(connection: ServiceConnection, seriesId: String): RemoteLibraryItem? {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        val user = encodePathSegment(ownUserId(connection) ?: return null)
        val series = encodePathSegment(seriesId)
        val fields = "&EnableUserData=true&Fields=Overview,$LIBRARY_RATING_FIELDS&EnableImages=true&ImageTypeLimit=1"
        return listOf(
            "Shows/NextUp?userId=$user&seriesId=$series&Limit=1&EnableResumable=true$fields",
            "UserItems/Resume?userId=$user&ParentId=$series&Limit=1&MediaTypes=Video$fields",
        ).firstNotNullOfOrNull { path ->
            runCatching { getItems(connection, listOf(path), preferEpisodeStill = true) }.getOrDefault(emptyList()).firstOrNull()
        }
    }

    // Emby exposes these as optional fields. Jellyfin includes them in the standard item response.
    private fun releaseDateFields(connection: ServiceConnection) =
        if (connection.kind == ServiceKind.EMBY) ",PremiereDate,ProductionYear" else ""

    private fun ownUserId(connection: ServiceConnection): String? = connection.userId.takeIf(String::isNotBlank)
        ?: runCatching { currentUserId(connection) }.getOrNull()
        ?: runCatching { preferredAvailableUserId(connection) }.getOrNull()

    private fun releasedAcrossLibraries(
        connection: ServiceConnection,
        userId: String,
        views: List<RemoteLibraryView>,
    ): List<RemoteLibraryItem> {
        val window = ReleaseWindow()
        val relevant = views.filter { includeLibrary(connection, it) && (it.supports("Movie") || it.supports("Episode")) }

        if (relevant.isEmpty()) return emptyList()
        val groups = concurrently(relevant.flatMap { view -> listOf("Movie", "Episode").filter { view.supports(it) }.map { view to it } }) { (view, type) ->
            // Seerr only counts a film whose premiere is under a year old (see seerrReleases), so the
            // walk need not read the films before that. Half a year more covers a later local premiere.
            val dateQuery = if (type == "Episode") "&MinPremiereDate=${window.start}&MaxPremiereDate=${window.today}T23:59:59Z"
                else "&MinPremiereDate=${window.today.minusMonths(18)}"
            val query = "ParentId=${encodePathSegment(view.id)}&Recursive=true&IncludeItemTypes=$type" +
                "&SortBy=DateCreated&SortOrder=Descending&Limit=100&IsMissing=false&IsVirtualUnaired=false" + dateQuery +
                "&Fields=Overview,Genres,ProviderIds,PrimaryImageAspectRatio,$LIBRARY_RATING_FIELDS&EnableImages=true&EnableUserData=false"
            // Walk all pages. PremiereDate is theatrical for films and cannot select digital releases.
            val items = mutableListOf<RemoteLibraryItem>()
            val seen = hashSetOf<String>()
            val budget = CataloguePageBudget()
            var offset = 0
            do {
                budget.next()
                val paths = if (connection.kind == ServiceKind.JELLYFIN)
                    listOf("Items?UserId=$userId&$query&StartIndex=$offset", "Users/$userId/Items?$query&StartIndex=$offset")
                else listOf("Users/$userId/Items?$query&StartIndex=$offset")
                val page = getItems(connection, paths, preferEpisodeStill = type == "Episode")
                if (Thread.currentThread().isInterrupted) throw kotlinx.coroutines.CancellationException()
                val fresh = page.filter { seen.add(it.id) }.map { item ->
                    // A film release seed needs identity, date and artwork, not every library detail.
                    // Full details are fetched on demand; retaining all overviews caused heap pressure.
                    if (type == "Movie") item.copy(overview = null, facts = emptyList(), genres = emptyList(),
                        heroUrl = null, posterUrl = null, backdropUrl = null, thumbnailUrl = null, bannerUrl = null, logoUrl = null,
                        heroImagePath = null, posterImagePath = null, backdropImagePath = null, thumbnailImagePath = null,
                        bannerImagePath = null, logoItemId = null) else item
                }
                items += fresh
                offset += page.size
            } while (page.size >= 100 && fresh.isNotEmpty())
            items.toList()
        }.filterNotNull()
        if (groups.isEmpty()) serviceError(R.string.err_kunne_ikkje_hente_nye_utgjevingar)
        val allowed = groups.flatten().distinctBy(RemoteLibraryItem::id).filter { it.available }
        val parents = allowed.filter { it.mediaType == "Episode" }.mapNotNull { it.seriesId }.distinct()
            .associateWith { series -> runCatching { seriesTmdbId(connection, series) }.getOrNull() }
        return allowed.map { if (it.mediaType == "Episode") it.copy(tmdbId = parents[it.seriesId]) else it }
    }

    fun setPaused(connection: ServiceConnection, sessionId: String, paused: Boolean) {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        val encodedSessionId = java.net.URLEncoder.encode(sessionId, Charsets.UTF_8.name())
        val command = if (paused) "Pause" else "Unpause"
        val response = transport.post(
            EndpointValidator.resolve(connection.baseUrl, "Sessions/$encodedSessionId/Playing/$command"),
            headers(connection, deviceId),
            "{}",
        )
        response.requireSuccess(connection.kind)
    }

    /**
     * Marks a title watched or unwatched on the media server.
     *
     * Spole could already *filter* on watched state but never change it, so an episode skipped by
     * accident, or a film finished on another screen, had to be tidied up in a different client.
     * The state belongs to the server, so this writes there and lets the next refresh read it back
     * rather than keeping a local guess.
     *
     * Jellyfin 10.9 moved these to `UserPlayedItems`; Emby and older Jellyfin keep the user-scoped
     * path. Both are tried, the same way the resume list already is.
     */
    fun setPlayed(connection: ServiceConnection, userId: String, itemId: String, played: Boolean) =
        setUserItemState(connection, userId, itemId, played, "PlayedItems")

    /** Same contract as [setPlayed], for the favourite flag the library filter already reads. */
    fun setFavourite(connection: ServiceConnection, userId: String, itemId: String, favourite: Boolean) =
        setUserItemState(connection, userId, itemId, favourite, "FavoriteItems")

    private fun setUserItemState(
        connection: ServiceConnection,
        userId: String,
        itemId: String,
        enabled: Boolean,
        collection: String,
    ) {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        require(userId.isNotBlank()) { "connection has no profile id" }
        val item = encodePathSegment(itemId)
        val user = encodePathSegment(userId)
        val paths = when (connection.kind) {
            ServiceKind.JELLYFIN -> listOf("User$collection/$item", "Users/$user/$collection/$item")
            else -> listOf("Users/$user/$collection/$item")
        }
        var last: HttpResponse? = null
        paths.forEach { path ->
            val url = EndpointValidator.resolve(connection.baseUrl, path)
            val response = contacting(connection.kind.displayName) {
                if (enabled) transport.post(url, headers(connection, deviceId), "{}")
                else transport.delete(url, headers(connection, deviceId))
            }
            if (response.statusCode in 200..299) return
            // Only a missing endpoint is worth retrying on the older path. A rejected token or a
            // forbidden item means the same thing on both.
            if (response.statusCode != 404) { response.requireSuccess(connection.kind); return }
            last = response
        }
        last?.requireSuccess(connection.kind)
    }

    /**
     * Takes a title out of "Continue watching".
     *
     * The resume list is the server's, built from the saved playback position, so the only honest
     * way to remove something is to clear that position — a local "hidden" list would reappear on
     * every other client and come back on the next reinstall. Jellyfin 10.9 exposes the write as
     * user data, older Jellyfin and Emby keep the user-scoped path, and a server that knows
     * neither still accepts a stop report at position zero, which is exactly what a client that
     * played the file to the end would have sent.
     */
    fun clearResume(connection: ServiceConnection, userId: String, itemId: String) {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        require(userId.isNotBlank()) { "connection has no profile id" }
        val item = encodePathSegment(itemId)
        val user = encodePathSegment(userId)
        val cleared = buildJsonObject { put("PlaybackPositionTicks", 0L); put("PlayedPercentage", 0.0) }.toString()
        val stopped = buildJsonObject { put("ItemId", itemId); put("PositionTicks", 0L) }.toString()
        val attempts = buildList {
            if (connection.kind == ServiceKind.JELLYFIN) add("UserItems/$item/UserData" to cleared)
            add("Users/$user/Items/$item/UserData" to cleared)
            add("Sessions/Playing/Stopped" to stopped)
        }
        var last: HttpResponse? = null
        attempts.forEach { (path, payload) ->
            val response = contacting(connection.kind.displayName) {
                transport.post(EndpointValidator.resolve(connection.baseUrl, path), headers(connection, deviceId), payload)
            }
            if (response.statusCode in 200..299) return
            // Only "this server does not have that endpoint" is worth trying the next shape for.
            // A rejected token or a forbidden item means the same thing on all three.
            if (response.statusCode !in setOf(400, 404, 405)) { response.requireSuccess(connection.kind); return }
            last = response
        }
        last?.requireSuccess(connection.kind)
    }

    fun personTitles(connection: ServiceConnection, personId: String): List<RemoteLibraryItem> {
        require(personId.isNotBlank())
        val user = encodePathSegment(requireNotNull(ownUserId(connection)))
        return getItems(connection, listOf("Users/$user/Items?PersonIds=${encodePathSegment(personId)}" +
            "&Recursive=true&IncludeItemTypes=Movie,Series&SortBy=SortName&SortOrder=Ascending&Limit=60" +
            "&EnableUserData=true&Fields=Overview,$LIBRARY_RATING_FIELDS&EnableImages=true&ImageTypeLimit=1"))
    }

    fun details(connection: ServiceConnection, itemId: String): RemoteMediaDetails {
        require(connection.kind == ServiceKind.JELLYFIN || connection.kind == ServiceKind.EMBY)
        val encodedItemId = encodePathSegment(itemId)
        val userId = connection.userId.takeIf(String::isNotBlank)
            ?: runCatching { currentUserId(connection) }.getOrNull()
            ?: runCatching { preferredAvailableUserId(connection) }.getOrNull()
        val paths = buildList {
            userId?.let { add("Users/${encodePathSegment(it)}/Items/$encodedItemId") }
            add("Items/$encodedItemId")
        }
        var lastResponse: HttpResponse? = null
        paths.forEach { path ->
            val response = transport.get(
                EndpointValidator.resolve(connection.baseUrl, path),
                headers(connection, deviceId),
            )
            lastResponse = response
            if (response.statusCode in 200..299) return ServicePayloadParser.libraryDetails(response.body, connection.baseUrl)
        }
        lastResponse?.requireSuccess(connection.kind)
        serviceError(R.string.err_fekk_ikkje_henta_detaljar, connection.kind.displayName)
    }

    /** Resolve only a series the signed-in user can read. No title matching or admin key. */
    fun seriesTmdbId(connection: ServiceConnection, seriesId: String): Int? {
        val user = encodePathSegment(requireNotNull(ownUserId(connection)))
        return getItems(connection, listOf("Users/$user/Items?Ids=${encodePathSegment(seriesId)}&Fields=ProviderIds&EnableImages=false"))
            .firstOrNull { it.id == seriesId && it.mediaType == "Series" }?.tmdbId
    }

    private fun currentUserId(connection: ServiceConnection): String? {
        if (connection.kind == ServiceKind.EMBY) return connection.userId.takeIf(String::isNotBlank)
        val response = transport.get(
            EndpointValidator.resolve(connection.baseUrl, "Users/Me"),
            headers(connection, deviceId),
        )
        return if (response.statusCode in 200..299) ServicePayloadParser.currentUserId(response.body) else null
    }

    private fun preferredAvailableUserId(connection: ServiceConnection): String? {
        val response = transport.get(
            EndpointValidator.resolve(connection.baseUrl, "Users"),
            headers(connection, deviceId),
        )
        return if (response.statusCode in 200..299) {
            ServicePayloadParser.availableUserIds(response.body).firstOrNull()
        } else null
    }

    private fun libraryViews(connection: ServiceConnection, userId: String): List<RemoteLibraryView> {
        val paths = when (connection.kind) {
            ServiceKind.JELLYFIN -> listOf(
                "UserViews?userId=$userId&includeExternalContent=false&includeHidden=false",
                "Users/$userId/Views?IncludeExternalContent=false",
            )
            ServiceKind.EMBY -> listOf("Users/$userId/Views?IncludeExternalContent=false")
            else -> emptyList()
        }
        var lastResponse: HttpResponse? = null
        paths.forEach { path ->
            val response = transport.get(
                EndpointValidator.resolve(connection.baseUrl, path),
                headers(connection, deviceId),
            )
            lastResponse = response
            if (response.statusCode in 200..299) return ServicePayloadParser.libraryViews(response.body)
        }
        lastResponse?.requireSuccess(connection.kind)
        return emptyList()
    }

    private fun latestAcrossLibraries(
        connection: ServiceConnection,
        userId: String?,
        itemType: String,
        groupItems: Boolean,
        views: List<RemoteLibraryView>,
    ): List<RemoteLibraryItem> {
        if (views.isEmpty()) return emptyList()
        val relevantViews = views.filter { it.supports(itemType) && includeLibrary(connection, it) }
        // Never fall back to an unscoped query that could reintroduce excluded libraries.
        if (relevantViews.isEmpty()) return emptyList()
        val successfulGroups = concurrently(relevantViews) { view ->
            runCatching {
                    getItems(
                        connection,
                        latestPaths(connection.kind, userId, itemType, groupItems, parentId = view.id),
                        preferEpisodeStill = itemType.equals("Episode", ignoreCase = true),
                    ).map { it.copy(libraryId = view.id) }
            }.getOrNull()
        }.filterNotNull()
        if (successfulGroups.isEmpty()) serviceError(R.string.err_fekk_ikkje_oppdatert_dei)
        return interleave(successfulGroups).distinctBy(RemoteLibraryItem::id).take(LATEST_ITEM_LIMIT)
    }

    private fun getItems(connection: ServiceConnection, paths: List<String>, preferEpisodeStill: Boolean = false,
        via: JsonHttpTransport = transport, onAnswer: ((path: String, body: String) -> Unit)? = null): List<RemoteLibraryItem> {
        require(paths.isNotEmpty()) { "library request needs a profile id" }
        var lastResponse: HttpResponse? = null
        var authenticationFailure: HttpResponse? = null
        paths.forEach { path ->
            val response = via.get(
                EndpointValidator.resolve(connection.baseUrl, path),
                headers(connection, deviceId),
            )
            lastResponse = response
            when (response.statusCode) {
                in 200..299 -> {
                    onAnswer?.invoke(path, response.body)
                    return libraryItemsOf(connection, response.body, preferEpisodeStill)
                }
                401, 403 -> authenticationFailure = authenticationFailure ?: response
                else -> Unit // Try another route when this server version or profile needs one.
            }
        }
        (authenticationFailure ?: lastResponse)?.requireSuccess(connection.kind)
        return emptyList()
    }

    /** A server's item list with every image address made whole for [connection]. */
    private fun libraryItemsOf(connection: ServiceConnection, body: String, preferEpisodeStill: Boolean = false): List<RemoteLibraryItem> =
        ServicePayloadParser.libraryItems(body, preferEpisodeStill).map { item ->
            item.copy(
                artworkUrl = item.artworkItemId?.let {
                    artworkUrl(connection, it, item.artworkImageType, item.artworkTag)
                },
                heroUrl = item.heroImagePath?.let { EndpointValidator.resolve(connection.baseUrl, it) },
                backdropUrl = item.backdropImagePath?.let { EndpointValidator.resolve(connection.baseUrl, it) },
                posterUrl = item.posterImagePath?.let { EndpointValidator.resolve(connection.baseUrl, it) },
                thumbnailUrl = item.thumbnailImagePath?.let { EndpointValidator.resolve(connection.baseUrl, it) },
                bannerUrl = item.bannerImagePath?.let { EndpointValidator.resolve(connection.baseUrl, it) },
                logoUrl = item.logoItemId?.let {
                    logoUrl(connection, it, item.logoTag)
                },
            )
        }

    private fun latestPaths(
        kind: ServiceKind,
        userId: String?,
        itemType: String,
        groupItems: Boolean,
        parentId: String? = null,
    ): List<String> {
        val query = "Limit=12&Fields=Overview,Genres,PrimaryImageAspectRatio,$LIBRARY_RATING_FIELDS" +
            "&EnableImages=true&ImageTypeLimit=1&EnableImageTypes=Primary,Thumb,Logo,Backdrop" +
            "&IncludeItemTypes=$itemType&GroupItems=$groupItems" +
            parentId?.let { "&ParentId=${encodePathSegment(it)}" }.orEmpty()
        return when (kind) {
            ServiceKind.JELLYFIN -> buildList {
                userId?.let {
                    add("Items/Latest?UserId=$it&$query&EnableUserData=true")
                    add("Users/$it/Items/Latest?$query&EnableUserData=true")
                }
                add("Items/Latest?$query")
            }
            ServiceKind.EMBY -> userId?.let {
                listOf("Users/$it/Items/Latest?$query&EnableUserData=true")
            }.orEmpty()
            ServiceKind.SEERR -> emptyList()
        }
    }

    fun logoUrl(connection: ServiceConnection, itemId: String, tag: String? = null): String =
        EndpointValidator.resolve(
            connection.baseUrl,
            "Items/${encodePathSegment(itemId)}/Images/Logo?maxWidth=$DEFAULT_LOGO_MAX_WIDTH&quality=$ARTWORK_QUALITY" +
                tagParameter(tag),
        )

    /**
     * Jellyfin's image tag is a content hash, so appending it is what makes a replaced picture
     * appear. Without it the address never changes and the cached copy is served for as long as it
     * survives eviction — which is why refreshing in the app did nothing after changing art on the
     * server.
     */
    private fun tagParameter(tag: String?): String =
        tag?.takeIf(String::isNotBlank)?.let { "&tag=" + encodePathSegment(it) }.orEmpty()

    private fun artworkUrl(
        connection: ServiceConnection,
        itemId: String,
        imageType: String = "Primary",
        tag: String? = null,
    ): String =
        EndpointValidator.resolve(
            connection.baseUrl,
            if (imageType.equals("Thumb", ignoreCase = true)) {
                "Items/${encodePathSegment(itemId)}/Images/Thumb?maxWidth=$DEFAULT_THUMB_MAX_WIDTH&quality=$ARTWORK_QUALITY"
            } else {
                "Items/${encodePathSegment(itemId)}/Images/Primary?maxWidth=$DEFAULT_PRIMARY_MAX_WIDTH&quality=$ARTWORK_QUALITY"
            } + tagParameter(tag),
        )

    private fun verifyConnection(connection: ServiceConnection) {
        val response = transport.get(
            EndpointValidator.resolve(connection.baseUrl, "System/Info"),
            headers(connection, deviceId),
        )
        response.requireSuccess(connection.kind)
    }

    private fun RemoteLibraryView.supports(itemType: String): Boolean = when (collectionType) {
        null, "", "mixed" -> true
        "movies" -> itemType == "Movie"
        "tvshows", "tv" -> itemType == "Episode"
        else -> false
    }

    private fun <T> interleave(groups: List<List<T>>): List<T> = buildList {
        val largestGroup = groups.maxOfOrNull(List<T>::size) ?: 0
        repeat(largestGroup) { index ->
            groups.forEach { group -> group.getOrNull(index)?.let(::add) }
        }
    }

    private companion object {
        /** Every library except those Spole never shows on Home; used where Home has its own choice. */
        val DEFAULT_LIBRARY_FILTER: (ServiceConnection, RemoteLibraryView) -> Boolean = { _, view -> !isExcludedHomeLibrary(view.name) }
        // Speed-first defaults for first-paint. Higher values are still available in metadata and
        // fallback requests when a specific view needs a larger image.
        const val ARTWORK_QUALITY = 75
        const val DEFAULT_LOGO_MAX_WIDTH = 320
        const val DEFAULT_THUMB_MAX_WIDTH = 420
        const val DEFAULT_PRIMARY_MAX_WIDTH = 380
        const val LATEST_ITEM_LIMIT = 12
        const val RESUME_ITEM_LIMIT = 12
        const val LIBRARY_PEEK_LIMIT = 14
        const val SEARCH_ITEM_LIMIT = 24
    }
}

class SeerrServiceClient(
    private val transport: JsonHttpTransport = HttpTransport(),
    private val nanoTime: () -> Long = System::nanoTime,
) {
    // Cache only display metadata; request and availability status always come from fresh feed responses.
    private val requestMetadataCache = LinkedHashMap<RequestMetadataKey, CachedRequestMetadata>(16, 0.75f, true)

    fun search(connection: ServiceConnection, query: String, page: Int = 1): SeerrSearchPage {
        require(connection.kind == ServiceKind.SEERR)
        require(page >= 1) { "page is 1-based" }
        val encodedQuery = encode(query).replace("+", "%20")
        val response = transport.get(
            EndpointValidator.resolve(connection.baseUrl, "api/v1/search?query=$encodedQuery&page=$page&language=nb"),
            headers(connection),
        )
        response.requireSuccess(connection.kind)
        return SeerrSearchPage(
            items = ServicePayloadParser.discover(response.body),
            page = page,
            totalPages = ServicePayloadParser.totalPages(response.body),
            people = if (page == 1) ServicePayloadParser.searchPeople(response.body) else emptyList(),
        )
    }

    fun details(
        connection: ServiceConnection,
        mediaType: String,
        remoteId: Int,
        language: String = "nb",
        includeOverviewFallback: Boolean = true,
    ): RemoteMediaDetails {
        require(connection.kind == ServiceKind.SEERR)
        require(mediaType == "movie" || mediaType == "tv")
        val requestedLanguage = language.trim().ifBlank { "nb" }
        val requestHeaders = headers(connection)
        fun fetch(detailLanguage: String): RemoteMediaDetails {
            val response = transport.get(
                EndpointValidator.resolve(
                    connection.baseUrl,
                    "api/v1/$mediaType/$remoteId?language=${encode(detailLanguage)}",
                ),
                requestHeaders,
            )
            response.requireSuccess(connection.kind)
            return ServicePayloadParser.mediaDetails(response.body)
        }

        val details = fetch(requestedLanguage)
        if (!includeOverviewFallback || !details.overview.isNullOrBlank() || requestedLanguage.substringBefore('-').equals("en", ignoreCase = true)) {
            return details
        }

        // Translation enrichment is optional; keep the primary metadata and availability even if it fails.
        val englishOverview = runCatching { fetch("en").overview }.getOrNull()
            ?.takeIf { it.isNotBlank() }
        return if (englishOverview != null) details.copy(overview = englishOverview) else details
    }

    fun upcomingSeason(connection: ServiceConnection, tmdbId: Int, season: Int, language: String = "nb"): List<app.reelstack.data.model.LibraryMedia> {
        require(connection.kind == ServiceKind.SEERR && tmdbId > 0 && season >= 0)
        val response = transport.get(EndpointValidator.resolve(connection.baseUrl,
            "api/v1/tv/$tmdbId/season/$season?language=${encode(language)}"), headers(connection))
        response.requireSuccess(connection.kind)
        return parseUpcomingSeason(response.body, tmdbId, season)
    }

    fun feed(connection: ServiceConnection, actor: ServiceAccount = AccountProfileClient(transport = transport).load(connection)): SeerrFeed {
        require(connection.kind == ServiceKind.SEERR)
        val requestHeaders = headers(connection)
        val discoverResponse = transport.get(
            EndpointValidator.resolve(connection.baseUrl, "api/v1/discover/trending?page=1&language=en"),
            requestHeaders,
        )
        discoverResponse.requireSuccess(connection.kind)

        val requestsResponse = transport.get(
            EndpointValidator.resolve(connection.baseUrl, "api/v1/request?take=20&skip=0&sort=added" + if (actor.isAdmin) "" else "&requestedBy=${encode(actor.id)}"),
            requestHeaders,
        )
        requestsResponse.requireSuccess(connection.kind)
        val discover = ServicePayloadParser.discover(discoverResponse.body)
        val discoveredByMedia = discover.associateBy { it.mediaType to it.remoteId }
        val scope = RequestMetadataScope(
            endpoint = EndpointValidator.normalizeBaseUrl(connection.baseUrl),
            authFingerprint = Base64.getEncoder().encodeToString(
                MessageDigest.getInstance("SHA-256").digest(connection.token.toByteArray(Charsets.UTF_8)),
            ),
            sessionCookie = connection.sessionCookie,
            userId = connection.userId,
        )
        val parsed = ServicePayloadParser.requests(requestsResponse.body).filter { actor.isAdmin || it.ownerId == actor.id }
        fun enriched(request: RemoteRequest): RemoteRequest {
            val discovered = request.remoteId?.let { discoveredByMedia[request.mediaType to it] }
            return request.copy(
                title = request.title?.takeIf { it.isNotBlank() } ?: discovered?.title,
                artworkUrl = request.artworkUrl ?: discovered?.artworkUrl,
            )
        }
        fun needsDetails(request: RemoteRequest) = request.remoteId != null && request.mediaType in setOf("movie", "tv") &&
            enriched(request).let { it.title.isNullOrBlank() || it.artworkUrl == null }
        // Failures are deduplicated only within this refresh, so the next refresh can retry.
        val detailCache = mutableMapOf<Pair<String, Int>, RequestMetadata?>()
        val toFetch = mutableListOf<Pair<String, Int>>()
        parsed.filter(::needsDetails).map { it.mediaType to it.remoteId!! }.distinct().forEach { key ->
            val cached = cachedRequestMetadata(RequestMetadataKey(scope, key.first, key.second))
            if (cached != null) detailCache[key] = cached
            else if (toFetch.size < REQUEST_DETAIL_LIMIT) toFetch += key
        }
        // Up to twenty title lookups went one after another; they are independent of each other.
        val fetched = (if (transport.supportsConcurrentCalls) parallelMap(toFetch) { key -> requestMetadata(connection, requestHeaders, scope, key) }
            else toFetch.map { key -> requestMetadata(connection, requestHeaders, scope, key) })
        toFetch.zip(fetched).forEach { (key, metadata) -> detailCache[key] = metadata }
        val requests = parsed.map { request ->
            if (request.remoteId == null) return@map request
            val base = enriched(request)
            if (!needsDetails(request)) return@map base
            val details = detailCache[request.mediaType to request.remoteId!!]
            base.copy(
                title = base.title?.takeIf { it.isNotBlank() } ?: details?.title,
                artworkUrl = base.artworkUrl ?: details?.artworkUrl,
            )
        }
        return SeerrFeed(
            discover = discover,
            requests = requests,
        )
    }

    fun requests(connection: ServiceConnection, userId: String): List<RemoteRequest> {
        require(userId.toIntOrNull()?.let { it > 0 } == true)
        val response = transport.get(EndpointValidator.resolve(connection.baseUrl, "api/v1/request?take=100&skip=0&sort=added&requestedBy=${encode(userId)}"), headers(connection))
        response.requireSuccess(connection.kind)
        return ServicePayloadParser.requests(response.body)
    }

    /** All personal request pages are needed to seed a complete calendar. Never use the admin queue. */
    fun calendarRequests(connection: ServiceConnection, userId: String): List<RemoteRequest> {
        require(connection.kind == ServiceKind.SEERR && userId.toIntOrNull()?.let { it > 0 } == true)
        val collected = mutableListOf<RemoteRequest>()
        val seen = hashSetOf<Int>()
        val budget = CataloguePageBudget()
        var offset = 0
        do {
            budget.next()
            val response = transport.get(EndpointValidator.resolve(connection.baseUrl,
                "api/v1/request?take=100&skip=$offset&sort=added&requestedBy=${encode(userId)}"), headers(connection))
            response.requireSuccess(connection.kind)
            val page = ServicePayloadParser.requests(response.body)
            if (Thread.currentThread().isInterrupted) throw kotlinx.coroutines.CancellationException()
            val fresh = page.filter { seen.add(it.id) }
            collected += fresh
            offset += page.size
        } while (page.size >= 100 && fresh.isNotEmpty())
        return collected.filter { it.ownerId == userId }
    }

    /** Personal history is paged only on demand; the background follow poll stays bounded. */
    fun requestHistory(connection: ServiceConnection, userId: String, offset: Int = 0): RequestHistoryPage {
        require(connection.kind == ServiceKind.SEERR && connection.sessionCookie)
        require(userId.toIntOrNull()?.let { it > 0 } == true && offset >= 0)
        val response = transport.get(EndpointValidator.resolve(connection.baseUrl,
            "api/v1/request?take=20&skip=$offset&sort=added&sortDirection=desc&requestedBy=${encode(userId)}"), headers(connection))
        response.requireSuccess(connection.kind)
        return parseRequestHistoryPage(response.body, userId, offset, 20)
    }

    fun request(connection: ServiceConnection, mediaType: String, remoteId: Int, expectedUserId: String = connection.userId, seasons: Set<Int> = emptySet(),
        choice: app.reelstack.data.model.RequestChoice = app.reelstack.data.model.RequestChoice()) {
        require(connection.kind == ServiceKind.SEERR)
        require(mediaType == "movie" || mediaType == "tv")
        if (!connection.sessionCookie || expectedUserId.isBlank()) {
            serviceError(R.string.err_seerr_logg_inn_personleg_send)
        }
        val actor = AccountProfileClient(transport = transport).load(connection)
        if (!actor.isPersonal || actor.id != expectedUserId) serviceError(R.string.err_seerr_konto_endra_send)
        if (!actor.canRequestType(mediaType)) serviceError(R.string.err_seerr_medietype_ikkje_lov)
        if (choice.is4k && !actor.canRequest4k(mediaType)) serviceError(R.string.err_seerr_medietype_ikkje_lov)
        if (mediaType == "tv") {
            if (seasons.isEmpty() || seasons.any { it < 0 }) serviceError(R.string.err_vel_minst_ein_sesong)
            // 4K is its own copy with its own season states; check the edition that is asked for.
            val fresh = details(connection, mediaType, remoteId)
            val freshStatus = if (choice.is4k) fresh.status4k else fresh.seerrStatus
            val freshSeasons = if (choice.is4k) fresh.seasons4k else fresh.seasons
            if (freshStatus == 6 || seasons.any { number -> freshSeasons.none { it.number == number && it.canRequest } }) {
                serviceError(R.string.err_sesongane_er_endra)
            }
        }
        val body = buildJsonObject {
            put("mediaType", mediaType)
            put("mediaId", remoteId)
            if (mediaType == "tv") put("seasons", kotlinx.serialization.json.JsonArray(seasons.sorted().map { kotlinx.serialization.json.JsonPrimitive(it) }))
            // Only what the sheet showed is sent; anything else stays Seerr's own default.
            if (choice.is4k) put("is4k", true)
            choice.serverId?.let { put("serverId", it) }
            choice.profileId?.let { put("profileId", it) }
            choice.rootFolder?.let { put("rootFolder", it) }
        }.toString()
        val response = transport.post(
            EndpointValidator.resolve(connection.baseUrl, "api/v1/request"),
            headers(connection),
            body,
        )
        response.requireSuccess(connection.kind)
        if (response.statusCode == 202) serviceError(R.string.err_ingen_nye_sesongar)
    }

    /**
     * Withdraws one of your own pending requests. Deleting is destructive and Seerr's own
     * permissions are the last word, but the owner is confirmed here first so the app never sends
     * a delete for a request that is not yours — the same rule the submit path already follows.
     */
    fun cancelRequest(connection: ServiceConnection, requestId: Int, expectedUserId: String = connection.userId) {
        require(connection.kind == ServiceKind.SEERR)
        if (requestId <= 0) serviceError(R.string.err_forespurnad_manglar_id)
        if (!connection.sessionCookie || expectedUserId.isBlank()) {
            serviceError(R.string.err_seerr_logg_inn_personleg_trekk)
        }
        val actor = AccountProfileClient(transport = transport).load(connection)
        if (!actor.isPersonal || actor.id != expectedUserId) serviceError(R.string.err_seerr_konto_endra_hald_fram)

        val requestHeaders = headers(connection)
        val existing = transport.get(
            EndpointValidator.resolve(connection.baseUrl, "api/v1/request/$requestId"),
            requestHeaders,
        )
        if (existing.statusCode == 404) serviceError(R.string.err_forespurnaden_finst_ikkje_lenger)
        existing.requireSuccess(connection.kind)
        val owner = ServicePayloadParser.requestOwnerId(existing.body)
        if (owner != null && owner != actor.id) serviceError(R.string.err_forespurnaden_tilhoyrer_annan)

        val response = transport.delete(
            EndpointValidator.resolve(connection.baseUrl, "api/v1/request/$requestId"),
            requestHeaders,
        )
        if (response.statusCode == 404) serviceError(R.string.err_forespurnaden_var_alt_fjerna)
        response.requireSuccess(connection.kind)
    }

    private fun requestMetadata(
        connection: ServiceConnection,
        headers: Map<String, String>,
        scope: RequestMetadataScope,
        key: Pair<String, Int>,
    ): RequestMetadata? = runCatching {
        val response = transport.get(EndpointValidator.resolve(connection.baseUrl, "api/v1/${key.first}/${key.second}"), headers)
        response.requireSuccess(connection.kind)
        val details = ServicePayloadParser.mediaDetails(response.body)
        RequestMetadata(details.title?.takeIf { it.isNotBlank() }, details.artworkUrl)
            .takeIf { it.title != null || it.artworkUrl != null }
            ?.also { cacheRequestMetadata(RequestMetadataKey(scope, key.first, key.second), it) }
    }.getOrNull()

    private fun cachedRequestMetadata(key: RequestMetadataKey): RequestMetadata? = synchronized(requestMetadataCache) {
        val cached = requestMetadataCache[key] ?: return@synchronized null
        if (nanoTime() - cached.createdAtNanos >= REQUEST_METADATA_TTL_NANOS) {
            requestMetadataCache.remove(key)
            null
        } else {
            cached.metadata
        }
    }

    private fun cacheRequestMetadata(key: RequestMetadataKey, metadata: RequestMetadata) = synchronized(requestMetadataCache) {
        val now = nanoTime()
        requestMetadataCache.entries.removeAll { now - it.value.createdAtNanos >= REQUEST_METADATA_TTL_NANOS }
        requestMetadataCache[key] = CachedRequestMetadata(metadata, now)
        while (requestMetadataCache.size > REQUEST_METADATA_CACHE_LIMIT) {
            requestMetadataCache.entries.iterator().run { next(); remove() }
        }
    }

    private data class RequestMetadataScope(
        val endpoint: String,
        val authFingerprint: String,
        val sessionCookie: Boolean,
        val userId: String,
    )

    private data class RequestMetadataKey(val scope: RequestMetadataScope, val mediaType: String, val remoteId: Int)
    private data class RequestMetadata(val title: String?, val artworkUrl: String?)
    private data class CachedRequestMetadata(val metadata: RequestMetadata, val createdAtNanos: Long)

    private companion object {
        const val REQUEST_DETAIL_LIMIT = 20
        const val REQUEST_METADATA_CACHE_LIMIT = 64
        const val REQUEST_METADATA_TTL_NANOS = 600_000_000_000L
    }
}

private fun headers(
    connection: ServiceConnection,
    jellyfinDeviceId: String = "homereel-android",
): Map<String, String> = when (connection.kind) {
    ServiceKind.JELLYFIN -> mapOf(
        "Authorization" to jellyfinAuthorization(jellyfinDeviceId, connection.token),
    )
    ServiceKind.EMBY -> mapOf("X-Emby-Token" to connection.token)
    ServiceKind.SEERR -> if (connection.sessionCookie) seerrCookieHeaders(connection.token) else mapOf("X-Api-Key" to connection.token)
}

/**
 * What Jellyfin shows in Dashboard → Devices and in the active-session list. Every Spole install
 * used to report the literal string "Android", so a phone, a tablet and a Google TV on one account
 * were three identical rows and there was no way to tell which screen was playing. The id already
 * separates them; the name is what a person reads. Quotes and control characters are stripped
 * because the value goes into a quoted header field.
 */
internal fun jellyfinDeviceName(): String =
    android.os.Build.MODEL.orEmpty().filterNot { it == '"' || it == '\\' || it.isISOControl() }
        .trim().take(48).ifBlank { "Android" }

internal fun jellyfinAuthorization(deviceId: String, token: String? = null): String = buildString {
    append("MediaBrowser Client=\"Spole\", Device=\"")
    append(jellyfinDeviceName())
    append("\", ")
    append("DeviceId=\"")
    append(deviceId)
    append("\", Version=\"")
    append(BuildConfig.VERSION_NAME)
    append('"')
    token?.let {
        append(", Token=\"")
        append(it)
        append('"')
    }
}

/** Emby keeps the client identity separate from the access token header. */
internal fun embyAuthorization(deviceId: String, userId: String = ""): String =
    buildString {
        append("Emby")
        userId.takeIf(String::isNotBlank)?.let { append(" UserId=\"$it\",") }
        append(" Client=\"Spole\", Device=\"Android\", DeviceId=\"$deviceId\", Version=\"${BuildConfig.VERSION_NAME}\"")
    }

private fun encode(value: String): String = java.net.URLEncoder.encode(value, Charsets.UTF_8.name())

private fun encodePathSegment(value: String): String = encode(value).replace("+", "%20")

internal fun HttpResponse.requireSuccess(kind: ServiceKind) {
    when (statusCode) {
        in 200..299 -> Unit
        401 -> if (kind == ServiceKind.SEERR) serviceError(R.string.err_seerr_logg_inn_nytt)
            else serviceError(R.string.err_avviste_api_nokkel, kind.displayName)
        403 -> if (kind == ServiceKind.SEERR) serviceError(R.string.err_seerr_ingen_tilgang)
            else serviceError(R.string.err_avviste_api_nokkel, kind.displayName)
        404 -> serviceError(R.string.err_tilbyr_ikkje_dette_api, kind.displayName)
        408 -> serviceError(R.string.err_mellombels_oppteken, kind.displayName)
        429 -> serviceError(busyMessage(kind, retryAfterSeconds))
        in 300..399 -> serviceError(redirectMessage(kind, location))
        in 500..599 -> serviceError(R.string.err_utilgjengeleg, kind.displayName)
        else -> serviceError(R.string.err_svara_med_status_2, kind.displayName, statusCode)
    }
}

/**
 * A redirect is the most common way a working server still looks broken: a reverse proxy that
 * sends `http://` to `https://`, or a host that only answers on a different name. Redirects are
 * never followed automatically, so without this the user got "svara med status 301" and no idea
 * that the fix is one address change in Innstillingar.
 */
internal fun redirectMessage(kind: ServiceKind, location: String?): LocalizedText {
    val target = location?.let { runCatching { java.net.URI(it) }.getOrNull() }
        ?.takeIf { it.isAbsolute && !it.host.isNullOrBlank() }
        // Only scheme, host and port. The path of a redirect is not something the user types into
        // the address field, and a query string could carry a token.
        ?.let { uri -> buildString {
            append(uri.scheme.lowercase(Locale.ROOT))
            append("://")
            append(uri.host.lowercase(Locale.ROOT))
            if (uri.port != -1) append(":${uri.port}")
        } }
    return if (target != null) {
        LocalizedText(R.string.err_vidaresending_adresse, kind.displayName, target)
    } else {
        LocalizedText(R.string.err_vidaresending_ukjend, kind.displayName)
    }
}

/** Repeats the server's own `Retry-After` when it gave one, so "vent litt" has a number in it. */
internal fun busyMessage(kind: ServiceKind, retryAfterSeconds: Long?): LocalizedText = when {
    retryAfterSeconds == null || retryAfterSeconds <= 0 ->
        LocalizedText(R.string.err_mellombels_oppteken, kind.displayName)
    retryAfterSeconds < 60 ->
        LocalizedText(R.string.err_oppteken_sekund, kind.displayName, retryAfterSeconds)
    else ->
        LocalizedText(R.string.err_oppteken_minutt, kind.displayName, retryAfterSeconds / 60)
}

/** A library that holds the household's Christmas collection: its name speaks of Christmas («Julesamling», «Jul»). */
internal fun isChristmasLibrary(name: String): Boolean {
    val lower = name.lowercase(java.util.Locale.ROOT)
    return lower.contains("jul") || lower.contains("christmas")
}
