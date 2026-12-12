package app.reelstack.data.julekalender

import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.model.librarySizedArtwork
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Identity of one calendar: the server, the series on it and the season that holds the doors. */
data class JulekalenderKey(val source: ServiceKind, val seriesId: String, val season: Int) {
    val id: String get() = "${source.name}:$seriesId:$season"

    companion object {
        fun parse(id: String): JulekalenderKey? {
            val parts = id.split(':')
            if (parts.size < 3) return null
            val source = ServiceKind.entries.firstOrNull { it.name == parts.first() } ?: return null
            val season = parts.last().toIntOrNull() ?: return null
            val seriesId = parts.subList(1, parts.size - 1).joinToString(":")
            if (seriesId.isEmpty()) return null
            return JulekalenderKey(source, seriesId, season)
        }
    }
}

enum class LukeState { OPENED, TODAY, READY, LOCKED, MISSING }

/**
 * One door. [seenBefore] means the episode was watched, but not this year, so the door still
 * counts as unopened while the screen can hint that it is a re-watch.
 */
data class Luke(
    val number: Int,
    val episode: LibraryMedia?,
    val state: LukeState,
    val seenBefore: Boolean,
)

data class Julekalender(
    val key: JulekalenderKey,
    val seriesTitle: String,
    /** The original release year of this particular season, when the library knows it. */
    val year: Int?,
    val themeKey: String,
    val doors: List<Luke>,
    val extras: List<LibraryMedia>,
    /** The series' clear logo can be used with any season. */
    val seriesLogoUrl: String? = null,
    /** Scenery for this calendar, with room for the logo and season number. */
    val backdropUrl: String? = null,
    /** A wide thumbnail for this calendar, usually with the title printed on it. */
    val thumbUrl: String? = null,
    val seasonCount: Int = 1,
) {
    val cardSeason: Int? get() = seasonForCard(key.season, seasonCount)
    val openedCount: Int get() = doors.count { it.state == LukeState.OPENED }

    /** Doors that can be opened today or earlier but have not been opened this year. */
    val behind: Int get() = doors.count { it.state == LukeState.READY || it.state == LukeState.TODAY }

    fun today(date: LocalDate): Luke? {
        val day = Advent.day(date) ?: return null
        return doors.firstOrNull { it.number == day }
    }

    fun hasNewDoorTomorrow(date: LocalDate): Boolean {
        val day = Advent.day(date) ?: return false
        return doors.any { it.number == day + 1 && it.state == LukeState.LOCKED && it.episode?.available == true }
    }

    /** The first door, in number order, that can be opened now and has not been. */
    @Suppress("UNUSED_PARAMETER")
    fun next(date: LocalDate): Luke? =
        doors.firstOrNull { it.state == LukeState.TODAY || it.state == LukeState.READY }
}

object Advent {
    /** The year the season belongs to: November and December are this year's, January still belongs to the year before. */
    fun seasonYear(date: LocalDate): Int = if (date.monthValue >= 11) date.year else date.year - 1

    /** The advent day, 1 to 24, or null outside 1-24 December. */
    fun day(date: LocalDate): Int? =
        if (date.monthValue == 12 && date.dayOfMonth in 1..24) date.dayOfMonth else null

    /** Home and Stova show the calendar row from 24 November to 24 December. */
    fun rowVisible(date: LocalDate): Boolean {
        val start = LocalDate.of(seasonYear(date), 11, 24)
        val end = LocalDate.of(seasonYear(date), 12, 24)
        return !date.isBefore(start) && !date.isAfter(end)
    }

    /** November of the season, before the first door: every door is still locked. */
    fun beforeFirst(date: LocalDate): Boolean = date.monthValue == 11

    /** Days until door [number] opens, at least 1: counted from today's door in Advent, or from 1 December in November. */
    fun daysUntilDoor(number: Int, date: LocalDate): Int {
        val untilFirst = daysUntilFirst(date)
        return (if (untilFirst != null) untilFirst + number - 1 else number - (day(date) ?: 0)).coerceAtLeast(1)
    }

    /** Days left until 1 December: only meaningful in November (the row starts 24 November); null from 1 December and outside November. */
    fun daysUntilFirst(date: LocalDate): Int? {
        if (date.monthValue != 11) return null
        return ChronoUnit.DAYS.between(date, LocalDate.of(date.year, 12, 1)).toInt()
    }
}

/** A season is a calendar when it is a real season holding 22 to 31 regular episodes. */
fun isCalendarSeason(season: Int?, regularEpisodes: Int): Boolean =
    season != null && season >= 1 && regularEpisodes in 22..31

/**
 * A calendar still on the air, like a new one from NRK: its doors come one a day, so until Christmas Eve the
 * season holds fewer than 22. It counts during the row's days when every regular episode is a door from 1 to 24,
 * no door is more than two days ahead of today's, and every episode is new this season: first aired from
 * 1 November, or, with no air date on the server, added to it from then. An older short series never qualifies.
 */
fun isAiringCalendarSeason(season: Int?, episodes: List<LibraryMedia>, date: LocalDate, zone: ZoneId): Boolean {
    if (season == null || season < 1 || !Advent.rowVisible(date)) return false
    val doors = episodes.filter { (it.episode ?: 0) >= 1 }
    if (doors.isEmpty() || doors.size >= 22) return false
    val last = (Advent.day(date) ?: 0) + 2
    if (doors.any { it.episode!! > minOf(last, DOORS) }) return false
    val since = LocalDate.of(Advent.seasonYear(date), 11, 1)
    return doors.all { it.newSince(since, zone) }
}

/** First aired on or after [since], or, with no air date, added to the server on or after it. */
fun LibraryMedia.newSince(since: LocalDate, zone: ZoneId): Boolean {
    val aired = premiereDate?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.takeIf { it.year in 1800..2200 }
    if (aired != null) return !aired.isBefore(since)
    val added = addedAtEpochMillis ?: return false
    return !java.time.Instant.ofEpochMilli(added).atZone(zone).toLocalDate().isBefore(since)
}

/** The server can label the same episode with a different season in Next Up and in the calendar. */
fun isJulekalenderEpisode(item: LibraryMedia, calendars: List<Julekalender>): Boolean {
    val id = item.remoteId ?: item.id
    return calendars.any { calendar ->
        calendar.key.source == item.source && (
            (calendar.key.seriesId == item.seriesId && (item.season == null || item.season == calendar.key.season)) ||
                calendar.doors.any { door -> door.episode?.let { (it.remoteId ?: it.id) == id } == true }
        )
    }
}

/** The list without calendar episodes during the Home row's days, when the doors have a row of their own; otherwise unchanged. */
fun withoutCalendarEpisodes(items: List<LibraryMedia>, calendars: List<Julekalender>, date: LocalDate?): List<LibraryMedia> =
    if (date == null || !Advent.rowVisible(date) || calendars.isEmpty()) items
    else items.filterNot { isJulekalenderEpisode(it, calendars) }

private const val DOORS = 24

private fun Int?.asMediaYear(): Int? = this?.takeIf { it in 1800..2200 }
private fun LibraryMedia.premiereYear(): Int? = premiereDate?.substringBefore('-')?.toIntOrNull().asMediaYear()

private fun calendarYear(series: LibraryMedia, season: Int, seasonMedia: LibraryMedia?, doors: List<Luke>): Int? {
    val sources = listOfNotNull(seasonMedia) + doors.mapNotNull { it.episode }
    // A recorded air date takes precedence over a production year. Doors are in episode order.
    return sources.firstNotNullOfOrNull { it.premiereYear() }
        ?: sources.firstNotNullOfOrNull { it.productionYear.asMediaYear() }
        ?: season.asMediaYear()
        ?: if (season == 1) series.premiereYear() ?: series.productionYear.asMediaYear() else null
}

private fun seasonForCard(number: Int, count: Int) = number.takeIf { count > 1 || it > 1 }

private val CountryCodeSuffix = Regex("""\s*\((?:NO|SE|DK|FI|DE|US|UK|GB)\)\s*$""")

/** «The Julekalender (NO)» is «The Julekalender»: a trailing country code seen in server titles (NO, SE, DK, FI, DE, US, UK, GB) is not part of the name. */
fun stripCountryCode(title: String): String = title.replace(CountryCodeSuffix, "").ifBlank { title }

fun buildJulekalender(
    series: LibraryMedia,
    season: Int,
    episodes: List<LibraryMedia>,
    themeKey: String,
    date: LocalDate,
    zone: ZoneId,
    seasonCount: Int = 1,
    seasonMedia: LibraryMedia? = null,
    firstDoorStill: String? = null,
): Julekalender {
    val numbered = episodes.filter { it.episode != null }
    val byNumber = numbered.filter { it.episode!! in 1..DOORS }.groupBy { it.episode!! }
    val extras = numbered.filter { it.episode!! > DOORS }.sortedBy { it.episode }
    val openedSince = LocalDate.of(Advent.seasonYear(date), 11, 1).atStartOfDay(zone).toInstant().toEpochMilli()
    val day = Advent.day(date)

    val doors = (1..DOORS).map { number ->
        val episode = byNumber[number]?.first()
        // A door whose day has not come is locked even before its episode is on the server: a calendar on the air.
        if (episode == null) return@map Luke(number, null,
            if (Advent.beforeFirst(date) || day != null && number > day) LukeState.LOCKED else LukeState.MISSING, seenBefore = false)
        val openedThisYear = episode.played &&
            (episode.lastActivityEpochMillis ?: Long.MIN_VALUE) >= openedSince
        val state = when {
            openedThisYear -> LukeState.OPENED
            // The days of the row before 1 December: every door is still shut.
            day == null && Advent.beforeFirst(date) -> LukeState.LOCKED
            day == null -> LukeState.READY
            number == day -> LukeState.TODAY
            number < day -> LukeState.READY
            else -> LukeState.LOCKED
        }
        Luke(number, episode, state, seenBefore = episode.played && !openedThisYear)
    }

    // A series thumbnail can have another season's number printed on it. Only use it for a lone season one.
    val separateSeason = seasonForCard(season, seasonCount) != null
    val thumb = if (separateSeason) seasonMedia?.thumbnailUrl else series.thumbnailUrl
    val backdrop = if (separateSeason) {
        seasonMedia?.heroUrl?.takeUnless { it == thumb } ?: librarySizedArtwork(firstDoorStill, 1280)
    } else {
        series.backdropUrl ?: series.heroUrl
    }
    return Julekalender(
        key = JulekalenderKey(series.source, series.remoteId ?: series.id, season),
        seriesTitle = stripCountryCode(series.title),
        year = calendarYear(series, season, seasonMedia, doors),
        themeKey = themeKey,
        doors = doors,
        extras = extras,
        seriesLogoUrl = series.logoUrl,
        backdropUrl = backdrop,
        thumbUrl = thumb,
        seasonCount = seasonCount,
    )
}
