package app.reelstack.ui.julekalender

import app.reelstack.data.julekalender.Julekalender
import app.reelstack.data.julekalender.buildJulekalender
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.ServiceKind
import java.time.LocalDate
import java.time.ZoneId

internal val TestZone: ZoneId = ZoneId.of("UTC")
internal val TestDate: LocalDate = LocalDate.of(2026, 12, 7)

internal fun testEpisode(number: Int, progress: Float? = null, played: Boolean = false) = LibraryMedia(
    id = "ep$number", title = "Episode $number", subtitle = "", artworkRes = 0, source = ServiceKind.JELLYFIN,
    remoteId = "remote$number", episode = number, season = 1, runtimeMinutes = 24, progress = progress, played = played,
    lastActivityEpochMillis = if (played) LocalDate.of(2026, 12, 1).atStartOfDay(TestZone).toInstant().toEpochMilli() else null,
)

/** 7 December: doors 1-5 opened, 6 ready, 7 today, 8-24 locked. */
internal fun testCalendar(themeKey: String = "blafjell", halfWatched: Int? = null, logoUrl: String? = null, opened: Int = 5, seriesId: String = "series", title: String = "Jul i Test"): Julekalender {
    val series = LibraryMedia(id = seriesId, title = title, subtitle = "", artworkRes = 0, source = ServiceKind.JELLYFIN,
        premiereDate = "1999-12-01", mediaType = "Series", logoUrl = logoUrl)
    val episodes = (1..24).map { n ->
        testEpisode(n, progress = if (n == halfWatched) 0.4f else null, played = n <= opened)
    }
    return buildJulekalender(series, 1, episodes, themeKey, TestDate, TestZone)
}
