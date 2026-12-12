package app.reelstack.data.julekalender

import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.ServiceKind
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JulekalenderTest {
    private val zone = ZoneId.of("Europe/Oslo")
    private fun d(m: Int, day: Int) = LocalDate.of(2026, m, day)
    private fun millis(y: Int, m: Int, day: Int, h: Int, min: Int) =
        LocalDateTime.of(y, m, day, h, min).atZone(zone).toInstant().toEpochMilli()

    private val series = LibraryMedia(
        id = "s1", title = "Serie", subtitle = "", artworkRes = 0, source = ServiceKind.EMBY,
        premiereDate = "2001-12-01T00:00:00.0000000Z",
    )

    private fun ep(n: Int, openedAt: Long? = null) = LibraryMedia(
        id = "e$n", title = "Luke $n", subtitle = "", artworkRes = 0, source = ServiceKind.EMBY,
        season = 1, episode = n, played = openedAt != null, lastActivityEpochMillis = openedAt,
    )

    private fun build(eps: List<LibraryMedia>, date: LocalDate) =
        buildJulekalender(series, 1, eps, "theme", date, zone)

    @Test fun calendarYearFollowsTheSelectedSeasonEvenWhenDoorOneHasNoDate() {
        val episodes = listOf(
            ep(25).copy(season = 2, premiereDate = "2025-12-25"),
            ep(3).copy(season = 2, premiereDate = "2024-01-01"),
            ep(1).copy(season = 2, premiereDate = "0001-01-01"),
            ep(2).copy(season = 2, premiereDate = "2023-12-02"),
        )
        fun calendar(seasonDate: String?) = buildJulekalender(series, 2, episodes, "theme", d(12, 7), zone,
            seasonMedia = series.copy(mediaType = "Season", premiereDate = seasonDate))
        assertEquals(2022, calendar("2022-12-01").year)
        assertEquals(2023, calendar(null).year)
    }

    @Test fun anUndatedLaterSeasonNeverInheritsTheSeriesPremiere() {
        fun year(season: Int) = buildJulekalender(series, season, listOf(ep(1).copy(season = season)), "theme", d(12, 7), zone).year
        assertNull(year(2))
        assertEquals(2001, year(1))
        assertEquals(2017, year(2017))
    }

    @Test fun calendarCarriesSeriesLogoAndBackdrop() {
        val eps = (1..24).map { ep(it) }
        val plain = buildJulekalender(series, 1, eps, "theme", d(12, 7), zone)
        assertNull(plain.seriesLogoUrl)
        assertNull(plain.backdropUrl)
        val withHero = buildJulekalender(series.copy(logoUrl = "http://s/logo.png", heroUrl = "http://s/hero.jpg"), 1, eps, "theme", d(12, 7), zone)
        assertEquals("http://s/logo.png", withHero.seriesLogoUrl)
        assertEquals("http://s/hero.jpg", withHero.backdropUrl)
        val withBackdrop = buildJulekalender(series.copy(backdropUrl = "http://s/bd.jpg", heroUrl = "http://s/hero.jpg"), 1, eps, "theme", d(12, 7), zone)
        assertEquals("http://s/bd.jpg", withBackdrop.backdropUrl)
        assertNull(plain.thumbUrl)
        val withThumb = buildJulekalender(series.copy(thumbnailUrl = "http://s/thumb.jpg"), 1, eps, "theme", d(12, 7), zone)
        assertEquals("http://s/thumb.jpg", withThumb.thumbUrl)
    }

    @Test fun rampenissenMissingFirstDoorIsMissingNotLocked() {
        val cal = build((2..24).map { ep(it) }, d(12, 7))
        assertEquals(24, cal.doors.size)
        assertEquals(LukeState.MISSING, cal.doors[0].state)
        assertEquals(LukeState.TODAY, cal.doors[6].state)
    }

    @Test fun missingDoorOnTodayStaysMissingAndNextSkipsIt() {
        val opened = millis(2026, 12, 5, 20, 0)
        val eps = (1..12).map { ep(it, opened) } + (14..24).map { ep(it) }
        val cal = build(eps, d(12, 13))
        assertEquals(LukeState.MISSING, cal.doors[12].state)
        assertNull(cal.next(d(12, 13))?.number)
        assertEquals(0, cal.behind)
    }

    @Test fun openedThisYearUsesFirstOfNovember() {
        val before = build(listOf(ep(3, millis(2026, 10, 31, 23, 0))), d(12, 7))
        assertTrue(before.doors[2].state != LukeState.OPENED)
        assertTrue(before.doors[2].seenBefore)
        val after = build(listOf(ep(3, millis(2026, 11, 1, 0, 0))), d(12, 7))
        assertEquals(LukeState.OPENED, after.doors[2].state)
        assertFalse(after.doors[2].seenBefore)
    }

    @Test fun futureDoorsLockOnlyInAdvent() {
        val eps = (1..24).map { ep(it) }
        assertEquals(LukeState.LOCKED, build(eps, d(12, 7)).doors[7].state)
        val after = build(eps, d(12, 27))
        assertEquals(LukeState.READY, after.doors[7].state)
        assertTrue(after.doors.none { it.state == LukeState.TODAY })
    }

    @Test fun tomorrowRequiresAnAvailableUnopenedEpisodeAndStopsAtChristmasEve() {
        val today = d(12, 23)
        val christmasEve = d(12, 24)
        fun tomorrow(episode: LibraryMedia) = build(listOf(episode), today).hasNewDoorTomorrow(today)
        assertTrue(tomorrow(ep(24)))
        assertFalse(tomorrow(ep(24).copy(available = false)))
        assertFalse(tomorrow(ep(24, millis(2026, 12, 22, 19, 0))))
        assertFalse(build(listOf(ep(24), ep(25)), christmasEve).hasNewDoorTomorrow(christmasEve))
    }

    @Test fun everyDoorIsLockedUntilTheFirstOfDecember() {
        val eps = (1..24).map { ep(it) }
        listOf(d(11, 24), d(11, 27), d(11, 30)).forEach { date ->
            assertTrue(date.toString(), build(eps, date).doors.all { it.state == LukeState.LOCKED })
        }
        val first = build(eps, d(12, 1))
        assertEquals(LukeState.TODAY, first.doors[0].state)
        assertTrue(first.doors.drop(1).all { it.state == LukeState.LOCKED })
    }

    @Test fun aLockedDoorKnowsHowManyDaysUntilItOpens() {
        assertEquals(4, Advent.daysUntilDoor(1, d(11, 27)))
        assertEquals(10, Advent.daysUntilDoor(7, d(11, 27)))
        assertEquals(1, Advent.daysUntilDoor(1, d(11, 30)))
        assertEquals(6, Advent.daysUntilDoor(7, d(12, 1)))
        assertEquals(1, Advent.daysUntilDoor(8, d(12, 7)))
    }

    @Test fun aDoorWhoseDayHasNotComeIsLockedEvenWithoutItsEpisode() {
        val cal = build((1..5).map { ep(it) }, d(12, 5))
        assertEquals(LukeState.TODAY, cal.doors[4].state)
        assertEquals(LukeState.LOCKED, cal.doors[5].state)
        assertEquals(LukeState.LOCKED, build(emptyList(), d(11, 28)).doors[0].state)
        // A day that has come without its episode is still missing.
        assertEquals(LukeState.MISSING, build((2..5).map { ep(it) }, d(12, 5)).doors[0].state)
    }

    @Test fun aSeasonOnTheAirIsACalendarOnlyWhileItsDoorsKeepPaceAndAreNew() {
        fun aired(n: Int, year: Int = 2026) = ep(n).copy(premiereDate = "$year-12-%02dT17:00:00Z".format(n))
        val five = (1..5).map { aired(it) }
        assertTrue(isAiringCalendarSeason(1, five, d(12, 5), zone))
        // One or two days ahead of the date is allowed; three is a series released at once.
        assertTrue(isAiringCalendarSeason(1, (1..7).map { aired(it) }, d(12, 5), zone))
        assertFalse(isAiringCalendarSeason(1, (1..8).map { aired(it) }, d(12, 5), zone))
        // An old short series, one with no dates at all, and anything after the row's days are not.
        assertFalse(isAiringCalendarSeason(1, (1..4).map { aired(it, 2010) }, d(12, 5), zone))
        assertFalse(isAiringCalendarSeason(1, (1..4).map { ep(it) }, d(12, 5), zone))
        assertFalse(isAiringCalendarSeason(1, five, d(12, 27), zone))
        assertFalse(isAiringCalendarSeason(0, five, d(12, 5), zone))
        // Without an air date, arriving on the server this season is enough.
        val added = (1..3).map { ep(it).copy(addedAtEpochMillis = millis(2026, 12, it, 19, 0)) }
        assertTrue(isAiringCalendarSeason(1, added, d(12, 3), zone))
    }

    @Test fun seasonsOutsideRangeAreNotCalendars() {
        assertFalse(isCalendarSeason(0, 24))
        assertFalse(isCalendarSeason(1, 21))
        assertTrue(isCalendarSeason(2001, 24))
        assertTrue(isCalendarSeason(1, 31))
        assertFalse(isCalendarSeason(1, 32))
        assertFalse(isCalendarSeason(null, 24))
    }

    @Test fun episodesBeyondTwentyFourBecomeExtras() {
        val cal = build((1..27).map { ep(it) }, d(12, 7))
        assertEquals(24, cal.doors.size)
        assertEquals(listOf(25, 26, 27), cal.extras.map { it.episode })
    }

    @Test fun openedInDecemberStillOpenInJanuary() {
        val january = LocalDate.of(2027, 1, 5)
        val calendar = build(listOf(ep(3, millis(2026, 12, 3, 20, 0)), ep(4, millis(2026, 10, 20, 20, 0))), january)
        assertEquals(LukeState.OPENED, calendar.doors[2].state)
        assertTrue(calendar.doors[3].seenBefore)
        assertEquals(LukeState.READY, calendar.doors[3].state)
        assertEquals(2026, Advent.seasonYear(january))
        assertEquals(2026, Advent.seasonYear(d(11, 24)))
        assertEquals(2026, Advent.seasonYear(d(12, 24)))
        assertFalse(Advent.rowVisible(january))
        assertTrue(Advent.rowVisible(d(12, 24)))
        assertFalse(Advent.rowVisible(d(12, 25)))
        assertNull(Advent.daysUntilFirst(d(12, 2)))
    }

    @Test fun adventWindow() {
        assertEquals(1, Advent.day(d(12, 1)))
        assertNull(Advent.day(d(12, 25)))
        assertTrue(Advent.rowVisible(d(11, 24)))
        assertFalse(Advent.rowVisible(d(11, 23)))
        assertEquals(7, Advent.daysUntilFirst(d(11, 24)))
        assertEquals(1, Advent.daysUntilFirst(d(11, 30)))
        assertNull(Advent.daysUntilFirst(d(1, 15)))
        assertNull(Advent.daysUntilFirst(d(10, 31)))
        assertNull(Advent.daysUntilFirst(d(12, 25)))
    }

    @Test fun keyRoundTrips() {
        val key = JulekalenderKey(ServiceKind.EMBY, "1651", 2)
        assertEquals(key, JulekalenderKey.parse(key.id))
        assertNull(JulekalenderKey.parse("garbage"))
    }

    @Test fun nextAndBehindCountReadyAndToday() {
        val cal = build((1..24).map { ep(it) }, d(12, 3))
        assertEquals(3, cal.behind)
        assertEquals(1, cal.next(d(12, 3))?.number)
        assertEquals(3, cal.today(d(12, 3))?.number)
    }
}
