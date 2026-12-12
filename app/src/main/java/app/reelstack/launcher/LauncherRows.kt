package app.reelstack.launcher

import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.model.UserProfile
import app.reelstack.data.repository.AccountRows
import app.reelstack.ui.julekalender.started
import app.reelstack.ui.screens.railArtworkUrl

/**
 * One card for Stova: what it shows, and the account `spole://open` opens it with. The picture
 * addresses carry no token; neither does anything else here.
 */
data class LauncherRowItem(
    val row: String,
    val kind: String,
    val user: String,
    val server: String,
    val id: String,
    val type: String,
    val title: String,
    val seriesName: String?,
    val season: Int?,
    val episode: Int?,
    val year: Int?,
    val runtime: Int?,
    val progress: Float?,
    val overview: String?,
    val wide: String?,
    val poster: String?,
    val backdrop: String?,
    val logo: String?,
    val community: Double?,
    val critic: Int?,
    /** The server's rating as it gives it ("15", "PG-13"); Stova keeps its hero within the profile's age with it. */
    val official: String? = null,
    /** Only on a `julekalender` row: what Stova draws the calendar with. */
    val calendar: LauncherCalendarColumns? = null,
)

/** The calendar columns of a `julekalender` row; colours are `#RRGGBB`. */
data class LauncherCalendarColumns(
    val calendar: String,
    val door: Int,
    val opened: Int,
    val behind: Int,
    val theme: String,
    val night: String,
    val mid: String,
    val accent: String,
    val warm: String,
    val text: String,
    /** Days left until 1 December; null from the first of December. */
    val daysUntil: Int?,
    /** Today's door number, 1 to 24, during advent; null before 1 December. */
    val today: Int? = null,
    /**
     * One letter per door, 1 to 24: `o` opened, `s` started but not finished, `t` today, `r` ready (an earlier door
     * still to open), `l` locked, `m` missing. Stova's hero draws the calendar's doors with it.
     */
    val doors: String? = null,
    /** The episode's own title behind [door], or null when it has none («Episode 7», the series' name again). */
    val episodeTitle: String? = null,
    /** Regular seasons visible to this account, including ones hidden from the calendar row. */
    val seasonCount: Int = 1,
)

/** The rows Stova gets, in the order it shows them. */
object LauncherRowNames {
    const val WATCHING = "continue"
    const val MOVIES = "latest_movies"
    const val SERIES = "latest_series"
    const val JULEKALENDER = "julekalender"
}

/** The profile with this account, an own or child profile before the main one, as for `spole://profile`. */
fun launcherProfileFor(kind: ServiceKind, user: String, profiles: List<UserProfile>,
    connectionsOf: (String) -> List<ServiceConnection>): UserProfile? {
    fun has(id: String) = connectionsOf(id).any { it.kind == kind && it.userId == user && it.token.isNotBlank() }
    return profiles.filterNot { it.isMain }.sortedBy { it.isKid }.firstOrNull { has(it.id) }
        ?: profiles.firstOrNull { it.isMain }?.takeIf { has("") }
}

/** The library accounts of a profile that can be asked on its behalf. */
fun launcherLibraryAccounts(connections: List<ServiceConnection>): List<ServiceConnection> = connections.filter {
    (it.kind == ServiceKind.JELLYFIN || it.kind == ServiceKind.EMBY) && it.token.isNotBlank() && it.userId.isNotBlank()
}.sortedBy { it.kind != ServiceKind.JELLYFIN }

/** One account's rows as cards for Stova. */
fun launcherRowItems(connection: ServiceConnection, rows: AccountRows): List<LauncherRowItem> =
    rows.watching.map { it.card(LauncherRowNames.WATCHING, connection) } +
        rows.recentMovies.map { it.card(LauncherRowNames.MOVIES, connection) } +
        // New episodes of one series are one series to Stova: the same picture four times said nothing.
        rows.recentSeries.distinctBy { it.seriesId ?: it.id }.map { it.card(LauncherRowNames.SERIES, connection) }

private fun LibraryMedia.card(row: String, connection: ServiceConnection): LauncherRowItem {
    val episodeLike = mediaType.equals("Episode", true) || (season != null && episode != null)
    return LauncherRowItem(
        row = row,
        kind = connection.kind.name.lowercase(),
        user = connection.userId,
        server = connection.name,
        id = remoteId ?: id.substringAfter('-'),
        type = mediaType,
        title = title,
        // Spole's cards already carry the series in the title of an episode.
        seriesName = title.takeIf { episodeLike },
        season = season,
        episode = episode,
        year = facts.firstNotNullOfOrNull { fact -> fact.takeIf { it.matches(Regex("\\d{4}")) }?.toIntOrNull() }
            ?: premiereDate?.take(4)?.toIntOrNull(),
        runtime = runtimeMinutes,
        progress = progress,
        overview = overview,
        wide = railArtworkUrl(wide = true, heroUrl, posterUrl, artworkUrl, episodeLike),
        poster = posterUrl ?: artworkUrl,
        backdrop = backdropUrl ?: heroUrl,
        logo = logoUrl,
        community = tmdbRating?.let { it / 10.0 },
        critic = criticRating,
        official = officialRating,
    )
}

/**
 * The date the calendar rows count from: the same one the app uses (debug date in debug builds, the
 * in-memory launch preview for a grown-up's profile, else the clock). A child never gets the preview.
 */
internal fun launcherJulekalenderDate(profile: UserProfile, debugDate: java.time.LocalDate?, debug: Boolean,
    zone: java.time.ZoneId): java.time.LocalDate =
    app.reelstack.ui.julekalenderToday(debugDate, debug, zone, app.reelstack.ui.JuleDatePreview.date, kids = profile.isKid)

/**
 * Everything Stova gets for one account: the ordinary rows first, then the calendar rows. The calendars are
 * cached for a few minutes (Stova asks often) and a failing calendar fetch never costs the ordinary rows.
 */
internal fun launcherRowsWithCalendars(connection: ServiceConnection, date: java.time.LocalDate, hidden: Set<String>,
    normal: (List<app.reelstack.data.julekalender.Julekalender>) -> List<LauncherRowItem>,
    calendars: () -> List<app.reelstack.data.julekalender.Julekalender>,
    cache: app.reelstack.data.julekalender.JulekalenderCache = app.reelstack.data.julekalender.JulekalenderCache.shared): List<LauncherRowItem> {
    if (!app.reelstack.data.julekalender.Advent.rowVisible(date)) return runCatching { normal(emptyList()) }.getOrNull().orEmpty()
    val known = runCatching { cache.getOrFetch(connection, date, fetch = calendars) }.getOrNull().orEmpty()
    val ordinary = runCatching { normal(known) }.getOrNull().orEmpty()
    val extra = runCatching { launcherCalendarItems(connection, known, date, hidden) }.getOrNull().orEmpty()
    return ordinary + extra
}

/**
 * Continue watching for Stova while the calendar row is up: a calendar episode not yet begun is left to that row,
 * where its door decides whether it may open, so tomorrow's door never waits here as «next». One half watched stays.
 */
internal fun launcherWatchingWithoutDoors(watching: List<LibraryMedia>,
    calendars: List<app.reelstack.data.julekalender.Julekalender>): List<LibraryMedia> =
    if (calendars.isEmpty()) watching
    else watching.filterNot { (it.progress ?: 0f) <= 0f && app.reelstack.data.julekalender.isJulekalenderEpisode(it, calendars) }

private fun Long.hex() = "#%06X".format(this and 0xFFFFFF)

/**
 * The calendar watched last comes first, the one Continue watching would name; calendars never watched keep
 * their order after those that have been.
 */
internal fun launcherCalendarOrder(calendars: List<app.reelstack.data.julekalender.Julekalender>): List<app.reelstack.data.julekalender.Julekalender> =
    calendars.sortedByDescending { calendar -> calendar.doors.mapNotNull { it.episode?.lastActivityEpochMillis }.maxOrNull() ?: Long.MIN_VALUE }

/**
 * One row per calendar for Stova, only from 24 November to 24 December. The door is the first one
 * that can be opened and has not been (today's or an earlier one); when none is left, the last door.
 * Calendars the profile has hidden are left out, as in Spole's own row.
 */
fun launcherCalendarItems(connection: ServiceConnection, calendars: List<app.reelstack.data.julekalender.Julekalender>,
    date: java.time.LocalDate, hidden: Set<String>): List<LauncherRowItem> {
    if (!app.reelstack.data.julekalender.Advent.rowVisible(date)) return emptyList()
    return launcherCalendarOrder(calendars.filter { it.key.id !in hidden }).mapNotNull { calendar ->
        // Before 1 December the first door is the one to wait for; after the last, the last.
        val luke = calendar.next(date)
            ?: calendar.doors.takeIf { app.reelstack.data.julekalender.Advent.beforeFirst(date) }?.firstOrNull { it.episode != null }
            ?: calendar.doors.lastOrNull { it.episode != null } ?: return@mapNotNull null
        val episode = luke.episode ?: return@mapNotNull null
        val palette = app.reelstack.data.julekalender.JulekalenderThemes.byKey(calendar.themeKey).palette
        LauncherRowItem(
            row = LauncherRowNames.JULEKALENDER,
            kind = connection.kind.name.lowercase(),
            user = connection.userId,
            server = connection.name,
            id = episode.remoteId ?: episode.id.substringAfter('-'),
            type = "Episode",
            title = calendar.seriesTitle,
            seriesName = calendar.seriesTitle,
            season = calendar.key.season,
            episode = luke.number,
            year = calendar.year, runtime = null, progress = null, overview = episode.overview?.takeIf { it.isNotBlank() },
            wide = calendar.thumbUrl,
            poster = episode.posterUrl ?: episode.artworkUrl,
            backdrop = calendar.backdropUrl,
            logo = calendar.seriesLogoUrl,
            community = null, critic = null,
            calendar = LauncherCalendarColumns(
                calendar = calendar.key.id, door = luke.number, opened = calendar.openedCount, behind = calendar.behind,
                theme = calendar.themeKey, night = palette.night.hex(), mid = palette.mid.hex(), accent = palette.accent.hex(),
                warm = palette.warm.hex(), text = palette.text.hex(),
                daysUntil = app.reelstack.data.julekalender.Advent.daysUntilFirst(date),
                today = app.reelstack.data.julekalender.Advent.day(date),
                seasonCount = calendar.seasonCount,
                doors = calendar.doors.joinToString("") { it.launcherCode() },
                episodeTitle = episode.title.takeUnless { app.reelstack.ui.julekalender.isNumberTitle(it) ||
                    app.reelstack.data.julekalender.stripCountryCode(it).equals(app.reelstack.data.julekalender.stripCountryCode(calendar.seriesTitle), ignoreCase = true) },
            ),
        )
    }
}

/** The door's letter in [LauncherCalendarColumns.doors]. */
private fun app.reelstack.data.julekalender.Luke.launcherCode(): String = when {
    started() -> "s"
    else -> when (state) {
        app.reelstack.data.julekalender.LukeState.OPENED -> "o"
        app.reelstack.data.julekalender.LukeState.TODAY -> "t"
        app.reelstack.data.julekalender.LukeState.READY -> "r"
        // The calendar can draw a future door before the episode arrives. Stova uses "l" to promise a new episode tomorrow.
        app.reelstack.data.julekalender.LukeState.LOCKED -> if (episode?.available == true) "l" else "m"
        app.reelstack.data.julekalender.LukeState.MISSING -> "m"
    }
}

/** What an item action from Stova ended in. Fixed words: R8 renames classes in a release. */
object LauncherActionResult {
    const val OK = "ok"
    const val FAILED = "failed"
    const val UNKNOWN = "unknown"
}

/** The actions Stova may ask for on one title. */
enum class LauncherItemAction(val word: String) {
    WATCHED("watched"),
    REMOVE_RESUME("remove_resume");

    companion object {
        fun of(word: String?): LauncherItemAction? = entries.firstOrNull { it.word == word }
    }
}
