package app.reelstack.ui

import app.reelstack.data.julekalender.Julekalender
import app.reelstack.data.julekalender.JulekalenderCache
import app.reelstack.data.julekalender.isJulekalenderEpisode
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.repository.MediaSnapshotStore
import app.reelstack.data.repository.MediaSyncRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

/**
 * Loads the advent calendars of every Jellyfin and Emby account, once per account set and day, and
 * owns opening and closing of the calendar sheet. The sheet returns to the page it was opened from.
 */
internal class JulekalenderCoordinator(
    private val _uiState: SessionUiState,
    private val operationScope: CoroutineScope,
    private val mediaSyncRepository: MediaSyncRepository,
    private val today: () -> LocalDate,
    private val zone: () -> ZoneId,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    /** The calendar ids a profile has hidden from "Dagens luker", and where a change is kept. */
    private val readHidden: (String) -> Set<String> = { emptySet() },
    private val writeHidden: (String, Set<String>) -> Unit = { _, _ -> },
    /** Drops a title from the local playback journal, as the other resume removals do. */
    private val forgetPlayback: (ServiceConnection, String) -> Unit = { _, _ -> },
    /** The text of the ordinary media-action failure, shown as a snackbar. */
    private val failureMessage: () -> String = { "" },
    /** Remembers an unstarted next episode taken out of Continue (see LocalPlaybackStore.dismissNextUp). */
    private val dismissNextUp: (ServiceConnection, String) -> Unit = { _, _ -> },
    /** Said when a calendar was taken out of Continue, and when there was nothing to take. */
    private val removedMessage: (Boolean) -> String = { "" },
    private val cache: JulekalenderCache = JulekalenderCache.shared,
    private val nowMs: () -> Long = System::currentTimeMillis,
    /**
     * Returns once Home's own refresh is done. The calendars ask the same servers for some hundred
     * things, and Home's rows matter more at start; a slow server answered both ten seconds late.
     */
    private val awaitHomeSettled: suspend () -> Unit = {},
) {
    /** When a load last failed on every server, so Home's row-visible events do not rediscover at once. */
    private var failedSignature: String? = null
    private var failedAt = 0L

    /** The account fingerprint and day last loaded, so a repeat call asks nothing. */
    private var loaded: String? = null
    private var inFlight: String? = null
    private var cameFrom: AppSheet? = null
    private var loadedProfile: String? = null
    private var generation = 0

    fun date(): LocalDate = today()

    private companion object {
        const val FailureBackoffMs = 60_000L
        const val HomeWaitMs = 20_000L
    }

    /**
     * [force] asks the server again instead of the day's copy. [urgent] is for a viewer waiting on
     * the calendars: without it, and with no calendar sheet open, Home's own refresh goes first.
     */
    fun load(force: Boolean = false, urgent: Boolean = false) {
        val state = _uiState.value
        val hidden = readHidden(state.activeProfileId)
        if (hidden != state.julekalenderHidden) _uiState.update { it.copy(julekalenderHidden = hidden) }
        val connections = state.connections.filter {
            (it.kind == ServiceKind.JELLYFIN || it.kind == ServiceKind.EMBY) && it.baseUrl.isNotBlank() && it.token.isNotBlank()
        }
        if (connections.isEmpty()) return
        val date = today()
        val zoneId = zone()
        val signature = MediaSnapshotStore.fingerprint(connections) + "|" + date + "|" + state.activeProfileId
        if (!force && (loaded == signature || inFlight == signature)) return
        if (!force && failedSignature == signature && nowMs() - failedAt in 0 until FailureBackoffMs) return
        inFlight = signature
        val generation = ++generation
        // A different profile never sees the previous one's calendars, even for the moment before its own answer.
        _uiState.update { current ->
            current.copy(julekalenderLoading = true,
                julekalendrar = if (loadedProfile == state.activeProfileId) current.julekalendrar else emptyList(),
                julekalenderError = if (loadedProfile == state.activeProfileId) current.julekalenderError else null)
        }
        loadedProfile = state.activeProfileId
        operationScope.launch {
            var done = false
            try {
                // A viewer who is waiting waits for nobody; otherwise Home goes first, but never for long.
                if (!urgent && state.activeSheet !is AppSheet.Julekalender) kotlinx.coroutines.withTimeoutOrNull(HomeWaitMs) { awaitHomeSettled() }
                // Each connection answers for itself; one that fails keeps what it showed last time.
                val previous = _uiState.value.julekalendrar
                var failures = 0
                val found = mutableListOf<Julekalender>()
                connections.forEach { connection ->
                    runCatching {
                        withContext(ioDispatcher) { cache.getOrFetch(connection, date, force) { mediaSyncRepository.julekalendrar(connection, date, zoneId) } }
                    }.onSuccess { found += it }
                        .onFailure { failures++; found += previous.filter { old -> old.key.source == connection.kind } }
                }
                fun owns(current: ReelstackUiState) =
                    current.sessionScope == state.sessionScope && current.activeProfileId == state.activeProfileId
                if (!isActive || !owns(_uiState.value)) return@launch
                val merged = dedupe(found)
                val allFailed = failures == connections.size
                _uiState.update { current ->
                    if (!owns(current)) current
                    else current.copy(julekalendrar = merged, julekalenderError = if (allFailed) "unreachable" else null)
                }
                done = failures == 0
                if (failures > 0) { failedSignature = signature; failedAt = nowMs() } else failedSignature = null
            } finally {
                if (generation == this@JulekalenderCoordinator.generation) {
                    inFlight = null
                    _uiState.update { it.copy(julekalenderLoading = false) }
                }
                if (done) loaded = signature
            }
        }
    }

    /** Takes a calendar out of "Dagens luker" for the active profile. The calendar page and the series page still work. */
    fun hide(key: String) {
        val profile = _uiState.value.activeProfileId
        val hidden = readHidden(profile) + key
        writeHidden(profile, hidden)
        _uiState.update { it.copy(julekalenderHidden = hidden) }
    }

    /** Brings a hidden calendar back into "Dagens luker". */
    fun unhide(key: String) {
        val profile = _uiState.value.activeProfileId
        val hidden = readHidden(profile) - key
        writeHidden(profile, hidden)
        _uiState.update { it.copy(julekalenderHidden = hidden) }
    }

    /** Clears the server's resume point of every started episode of one calendar. */
    fun removeFromContinue(key: String) = clearResume(_uiState.value.julekalendrar.filter { it.key.id == key })

    /** The same for every calendar. */
    fun removeAllFromContinue() = clearResume(_uiState.value.julekalendrar)

    private fun clearResume(calendars: List<Julekalender>) {
        if (calendars.isEmpty()) return
        val state = _uiState.value
        // Home's own list plus the doors the calendar knows are half-watched.
        val waiting = state.nextUp.filter { isJulekalenderEpisode(it, calendars) }
        val targets = (state.resume.filter { isJulekalenderEpisode(it, calendars) } + waiting +
            calendars.flatMap { calendar -> calendar.doors.mapNotNull { it.episode }.filter { (it.progress ?: 0f) > 0f } })
            .filter { it.remoteId != null }.distinctBy { it.source to it.remoteId }
        if (targets.isEmpty()) {
            _uiState.update { it.copy(snackbar = removedMessage(false)) }
            return
        }
        operationScope.launch {
            val cleared = mutableSetOf<String>()
            var failed = false
            targets.forEach { media ->
                val connection = state.connections.firstOrNull { it.kind == media.source && it.baseUrl.isNotBlank() && it.token.isNotBlank() } ?: return@forEach
                val started = (media.progress ?: 0f) > 0f
                val done = !started || runCatching { withContext(ioDispatcher) { mediaSyncRepository.clearResume(connection, media) } }.isSuccess
                if (done) {
                    cleared += media.id
                    runCatching { forgetPlayback(connection, media.remoteId!!) }
                    runCatching { dismissNextUp(connection, media.remoteId!!) }
                } else failed = true
            }
            if (!isActive || _uiState.value.activeProfileId != state.activeProfileId) return@launch
            _uiState.update { current ->
                current.copy(
                    resume = current.resume.filterNot { it.id in cleared },
                    nextUp = current.nextUp.filterNot { it.id in cleared },
                    libraryShelves = current.libraryShelves.copy(resume = current.libraryShelves.resume.filterNot { it.id in cleared },
                        nextUp = current.libraryShelves.nextUp.filterNot { it.id in cleared }),
                    snackbar = if (failed) failureMessage() else if (cleared.isNotEmpty()) removedMessage(true) else current.snackbar,
                )
            }
        }
    }

    fun open(key: String) {
        val current = _uiState.value.activeSheet
        if (current !is AppSheet.Julekalender) cameFrom = current
        _uiState.update { it.copy(activeSheet = AppSheet.Julekalender(key)) }
    }

    /** Back from the sheet to where it was opened. Returns false when the calendar is not the open sheet. */
    fun close(): Boolean {
        if (_uiState.value.activeSheet !is AppSheet.Julekalender) return false
        val previous = cameFrom
        cameFrom = null
        _uiState.update { it.copy(activeSheet = previous) }
        return true
    }

    /**
     * The same show and season on two servers is one calendar. The one with more doors opened wins;
     * on a tie the first connection's stays.
     */
    internal fun dedupe(all: List<Julekalender>): List<Julekalender> {
        val byIdentity = LinkedHashMap<String, Julekalender>()
        all.forEach { calendar ->
            val identity = identity(calendar)
            val existing = byIdentity[identity]
            if (existing == null || calendar.openedCount > existing.openedCount) byIdentity[identity] = calendar
        }
        return byIdentity.values.toList()
    }

    private fun identity(calendar: Julekalender): String =
        if (calendar.themeKey != "sno") "theme:${calendar.themeKey}:${calendar.key.season}"
        else "title:${calendar.seriesTitle.trim().lowercase().filter { it.isLetterOrDigit() }}:${calendar.key.season}"
}

/**
 * A preview date for the calendar, given by a launch intent extra for testing on a release build.
 * It lives in memory only, is never saved and ends with the process.
 */
/**
 * Test builds only: makes every calendar episode unwatched again, so a calendar can be tried from door 1.
 * A watched episode is marked unwatched; it and every begun one also lose their place. Returns how many were reset.
 */
internal fun resetJulekalenderWatched(calendars: List<Julekalender>, unplay: (LibraryMedia) -> Unit, clearPlace: (LibraryMedia) -> Unit): Int =
    calendars.flatMap { calendar -> calendar.doors.mapNotNull { it.episode } + calendar.extras }
        .filter { it.remoteId != null && (it.played || (it.progress ?: 0f) > 0f) }
        .distinctBy { it.source to it.remoteId }
        .onEach { episode ->
            if (episode.played) unplay(episode)
            clearPlace(episode)
        }.size

/** Whether the stored «Juledato» override is read: debug builds, and test builds made with `-Pspole.juleTestDate=true`. */
internal val juleTestDateAllowed: Boolean get() = app.reelstack.BuildConfig.DEBUG || app.reelstack.BuildConfig.JULE_TEST_DATE

internal object JuleDatePreview {
    const val EXTRA = "spole_jule_date"

    @Volatile var date: LocalDate? = null

    /** An ISO date from 15 November to 31 January of any year; anything else is ignored. */
    fun parse(text: String?): LocalDate? {
        val parsed = runCatching { LocalDate.parse(text?.trim().orEmpty()) }.getOrNull() ?: return null
        val inRange = (parsed.monthValue == 11 && parsed.dayOfMonth >= 15) || parsed.monthValue == 12 || parsed.monthValue == 1
        return parsed.takeIf { inRange }
    }

    /** Takes the extra from a launch intent, if it has one that parses; an absent or bad one changes nothing. */
    fun accept(text: String?) {
        parse(text)?.let { date = it }
    }
}

/** The date the calendar treats as today: the debug override, then a launch preview (never for a child's session), else the clock. */
internal fun julekalenderToday(debugDate: LocalDate?, debug: Boolean, zone: ZoneId, preview: LocalDate? = null, kids: Boolean = false): LocalDate =
    if (debug && debugDate != null) debugDate else (if (kids) null else preview) ?: LocalDate.now(zone)
