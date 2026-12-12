package app.reelstack.launcher

import android.app.Application
import android.net.Uri
import app.reelstack.R
import app.reelstack.data.julekalender.LukeState
import app.reelstack.data.julekalender.buildJulekalender
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.model.UserProfile
import app.reelstack.data.repository.AccountRows
import app.reelstack.ui.julekalender.TestZone
import app.reelstack.ui.julekalender.dagensLukeSelection
import app.reelstack.ui.julekalender.testEpisode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A Stova profile that follows a Spole person shows that person's rows, which Spole fetches with its
 * own sign-in: Eilev's Emby rows in Stova without Eilev's password there.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class LauncherRowsTest {
    private val jellyfin = ServiceConnection(ServiceKind.JELLYFIN, "Midttunet", "http://jf.local:8096", "secret-jf", userId = "oyvind")
    private val emby = ServiceConnection(ServiceKind.EMBY, "Heime", "http://emby.local:8096", "secret-emby", userId = "eilev")
    private val profiles = listOf(UserProfile("", "Øyvind", false), UserProfile("emby-eilev", "Eilev", false), UserProfile("kid", "Barn", true))
    private val connections = mapOf("" to listOf(emby, jellyfin), "emby-eilev" to listOf(emby),
        "kid" to listOf(ServiceConnection(ServiceKind.JELLYFIN, "Midttunet", "http://jf.local:8096", "secret-kid", userId = "child")))

    @Test fun thePersonIsFoundAsSelectProfileFindsThem() {
        fun find(kind: ServiceKind, user: String) = launcherProfileFor(kind, user, profiles) { connections[it].orEmpty() }?.id
        // Eilev's own profile before the main one that also has his account.
        assertEquals("emby-eilev", find(ServiceKind.EMBY, "eilev"))
        assertEquals("", find(ServiceKind.JELLYFIN, "oyvind"))
        assertEquals("kid", find(ServiceKind.JELLYFIN, "child"))
        assertNull(find(ServiceKind.JELLYFIN, "nobody"))
    }

    @Test fun onlySignedInLibraryAccountsAreAsked() {
        val seerr = ServiceConnection(ServiceKind.SEERR, "Seerr", "http://seerr.local", "secret-seerr", userId = "1")
        val signedOut = emby.copy(token = "")
        assertEquals(listOf(jellyfin, emby), launcherLibraryAccounts(listOf(seerr, emby, signedOut, jellyfin)))
    }

    @Test fun cardsCarryWhatStovaShowsAndNoSecret() {
        val episode = LibraryMedia("emby-ep1", "Pingu", "S1 E2 · Pingu and the Ghost", progress = .4f,
            artworkRes = R.drawable.media_placeholder, source = ServiceKind.EMBY, remoteId = "ep1", mediaType = "Episode",
            season = 1, episode = 2, runtimeMinutes = 5, facts = listOf("Episode", "1990"),
            heroUrl = "http://emby.local:8096/Items/s1/Images/Thumb?maxWidth=1920&quality=90&tag=t",
            backdropUrl = "http://emby.local:8096/Items/s1/Images/Backdrop/0?tag=b", logoUrl = "http://emby.local:8096/Items/s1/Images/Logo",
            tmdbRating = 72f)
        val film = LibraryMedia("emby-f1", "Oppdrag Nemo", "2003", artworkRes = R.drawable.media_placeholder, source = ServiceKind.EMBY,
            remoteId = "f1", mediaType = "Movie", posterUrl = "http://emby.local:8096/Items/f1/Images/Primary", criticRating = 99, officialRating = "6")
        val cards = launcherRowItems(emby, AccountRows(listOf(episode), listOf(film), emptyList()))
        assertEquals(listOf("continue", "latest_movies"), cards.map { it.row })
        val first = cards[0]
        assertEquals("emby", first.kind)
        assertEquals("eilev", first.user)
        assertEquals("Heime", first.server)
        assertEquals("ep1", first.id)
        assertEquals("Pingu", first.seriesName)
        assertEquals(1990, first.year)
        assertEquals(7.2, first.community!!, .001)
        // The wide card asks for the hero art at card size, as Spole's own shelf does.
        assertEquals("http://emby.local:8096/Items/s1/Images/Thumb?maxWidth=1080&quality=85&tag=t", first.wide)
        assertNull(cards[1].seriesName)
        assertEquals(99, cards[1].critic)
        // The rating as the server gives it, so Stova's hero can keep to the profile's age.
        assertEquals("6", cards[1].official)
        assertEquals(null, first.official)
        assertFalse(cards.toString().contains("secret"))
        // Four new episodes of one series are one card in Stova's new-series row.
        val turtles = (1..4).map { n -> episode.copy(id = "emby-t$n", remoteId = "t$n", seriesId = "tmnt", progress = null) }
        assertEquals(listOf("t1"), launcherRowItems(emby, AccountRows(emptyList(), emptyList(), turtles)).map { it.id })
    }

    @Test fun nobodyButStovaGetsRowsOrActions() {
        val provider = Robolectric.setupContentProvider(LauncherProfilesProvider::class.java, "app.reelstack.launcher")
        provider.query(Uri.parse("content://app.reelstack.launcher/rows?kind=emby&user=eilev"), null, null, null, null)!!.use {
            assertEquals(listOf("row", "kind", "user", "server", "id", "type", "title", "series", "season", "episode",
                "year", "runtime", "progress", "overview", "wide", "poster", "backdrop", "logo", "community", "critic", "official",
                "calendar", "door", "opened", "behind", "theme", "night", "mid", "accent", "warm", "text", "days_until", "today", "doors", "episode_title", "season_count"), it.columnNames.toList())
            assertEquals(0, it.count)
        }
        val extras = android.os.Bundle().apply {
            putString("kind", "emby"); putString("user", "eilev"); putString("item", "ep1"); putString("action", "watched")
        }
        assertNull(provider.call("item_action", null, extras))
    }

    @Test fun onlyTheTwoActionsExist() {
        assertEquals(LauncherItemAction.WATCHED, LauncherItemAction.of("watched"))
        assertEquals(LauncherItemAction.REMOVE_RESUME, LauncherItemAction.of("remove_resume"))
        assertNull(LauncherItemAction.of("delete"))
        assertNull(LauncherItemAction.of(null))
    }

    private val advent = java.time.LocalDate.of(2026, 12, 7)

    @Test fun bothHomesShowACalendarOnTheAirAsCaughtUpWhileTomorrowIsUnavailable() {
        val today = advent.minusDays(1)
        val series = LibraryMedia(id = "skimmer", title = "Skimmer", subtitle = "", artworkRes = 0,
            source = jellyfin.kind, mediaType = "Series")
        val episodes = (1..6).map { testEpisode(it, played = true) }
        val calendar = buildJulekalender(series, 1, episodes, "sno", today, TestZone)
        assertEquals("Skimmer", dagensLukeSelection(listOf(calendar)).single().seriesTitle)
        assertEquals(6, calendar.openedCount)
        assertEquals(0, calendar.behind)
        assertEquals(LukeState.LOCKED, calendar.doors[6].state)
        assertFalse(calendar.hasNewDoorTomorrow(today))

        val row = launcherCalendarItems(jellyfin, listOf(calendar), today, emptySet()).single()
        assertEquals("Skimmer", row.title)
        assertEquals("oooooo" + "m".repeat(18), row.calendar!!.doors)
    }

    @Test fun theCalendarWatchedLastComesFirst() {
        fun watchedAt(calendar: app.reelstack.data.julekalender.Julekalender, at: Long?) = calendar.copy(doors = calendar.doors.map { luke ->
            luke.copy(episode = luke.episode?.copy(lastActivityEpochMillis = if (luke.number == 1) at else null))
        })
        val never = watchedAt(app.reelstack.ui.julekalender.testCalendar(seriesId = "a", title = "A"), null)
        val older = watchedAt(app.reelstack.ui.julekalender.testCalendar(seriesId = "b", title = "B"), 1_000)
        val newest = watchedAt(app.reelstack.ui.julekalender.testCalendar(seriesId = "c", title = "C"), 2_000)
        assertEquals(listOf("C", "B", "A"), launcherCalendarOrder(listOf(never, older, newest)).map { it.seriesTitle })
    }

    @Test fun julekalenderRowsCarryThemeAndDoor() {
        // Doors 1-5 opened on 7 December: 6 is the first unopened, and 6 and 7 are behind.
        val calendar = app.reelstack.ui.julekalender.testCalendar()
        val rows = launcherCalendarItems(jellyfin, listOf(calendar), advent, emptySet())
        assertEquals(1, rows.size)
        val row = rows.single()
        assertEquals("julekalender", row.row)
        assertEquals("jellyfin", row.kind)
        assertEquals("oyvind", row.user)
        assertEquals("remote6", row.id)
        assertEquals("Jul i Test", row.title)
        val columns = row.calendar!!
        assertEquals("JELLYFIN:series:1", columns.calendar)
        assertEquals(6, columns.door)
        assertEquals(5, columns.opened)
        assertEquals(2, columns.behind)
        assertEquals("blafjell", columns.theme)
        assertEquals("#8EC5F0", columns.accent)
        assertEquals("#0B1F4A", columns.night)
        assertNull(columns.daysUntil)
        assertEquals(7, columns.today)
        // One letter per door: opened, ready, today, locked. «Episode 6» is no title of its own.
        assertEquals("ooooort" + "l".repeat(17), columns.doors)
        assertNull(columns.episodeTitle)
    }

    @Test fun julekalenderRowsMarkAStartedDoorAndCarryTheEpisodesOwnTitle() {
        val plain = app.reelstack.ui.julekalender.testCalendar(halfWatched = 6)
        val calendar = plain.copy(doors = plain.doors.map {
            if (it.number == 6) it.copy(episode = it.episode!!.copy(title = "Snerk kjem", overview = "Snerk finn ei dør.")) else it })
        val row = launcherCalendarItems(jellyfin, listOf(calendar), advent, emptySet()).single()
        assertEquals("ooooost" + "l".repeat(17), row.calendar!!.doors)
        assertEquals("Snerk kjem", row.calendar!!.episodeTitle)
        assertEquals("Snerk finn ei dør.", row.overview)
        // The series' own name is no episode title either.
        val named = calendar.copy(doors = calendar.doors.map { if (it.number == 6) it.copy(episode = it.episode!!.copy(title = "Jul i Test (NO)")) else it })
        assertNull(launcherCalendarItems(jellyfin, listOf(named), advent, emptySet()).single().calendar!!.episodeTitle)
    }

    @Test fun julekalenderRowsCarryNoTokenInPictureUrls() {
        val base = testCalendarWithArtwork()
        val row = launcherCalendarItems(jellyfin, listOf(base), advent, emptySet()).single()
        listOf(row.poster, row.backdrop, row.logo, row.wide).forEach { assertEquals(true, it != null) }
        val text = row.toString().lowercase()
        listOf("secret", "api_key", "apikey", "token", "x-emby").forEach { assertFalse(it, text.contains(it)) }
    }

    private fun testCalendarWithArtwork(): app.reelstack.data.julekalender.Julekalender {
        val plain = app.reelstack.ui.julekalender.testCalendar(logoUrl = "http://jf.local:8096/Items/series/Images/Logo?tag=l")
        val episode = plain.doors.first { it.number == 6 }.episode!!.copy(posterUrl = "http://jf.local:8096/Items/remote6/Images/Primary?tag=p")
        return plain.copy(
            doors = plain.doors.map { if (it.number == 6) it.copy(episode = episode) else it },
            backdropUrl = "http://jf.local:8096/Items/series/Images/Backdrop/0?tag=b",
            thumbUrl = "http://jf.local:8096/Items/series/Images/Thumb?tag=t",
        )
    }

    @Test fun julekalenderDaysUntilBeforeTheFirstAndHiddenCalendarsLeftOut() {
        val calendar = app.reelstack.ui.julekalender.testCalendar(opened = 0)
        val early = java.time.LocalDate.of(2026, 11, 27)
        val earlyRow = launcherCalendarItems(jellyfin, listOf(calendar), java.time.LocalDate.of(2026, 11, 28), emptySet()).single().calendar!!
        assertEquals(3, earlyRow.daysUntil)
        assertEquals(1, earlyRow.door)
        assertNull(earlyRow.today)
        assertEquals(4, launcherCalendarItems(jellyfin, listOf(calendar), early, emptySet()).single().calendar!!.daysUntil)
        assertEquals(emptyList<LauncherRowItem>(), launcherCalendarItems(jellyfin, listOf(calendar), advent, setOf(calendar.key.id)))
    }

    @Test fun beforeTheFirstTheCardWaitsForDoorOne() {
        val november = java.time.LocalDate.of(2026, 11, 27)
        val series = app.reelstack.data.model.LibraryMedia(id = "s", title = "Jul i Test", subtitle = "", artworkRes = 0,
            source = app.reelstack.data.model.ServiceKind.JELLYFIN, mediaType = "Series")
        val calendar = app.reelstack.data.julekalender.buildJulekalender(series, 1, (1..24).map { app.reelstack.ui.julekalender.testEpisode(it) },
            "blafjell", november, java.time.ZoneId.of("UTC"))
        assertEquals(1, launcherCalendarItems(jellyfin, listOf(calendar), november, emptySet()).single().calendar!!.door)
    }

    @Test fun noJulekalenderRowsOutsideTheWindow() {
        val calendar = app.reelstack.ui.julekalender.testCalendar()
        listOf(java.time.LocalDate.of(2026, 11, 23), java.time.LocalDate.of(2026, 12, 25), java.time.LocalDate.of(2027, 3, 1)).forEach {
            assertEquals(it.toString(), emptyList<LauncherRowItem>(), launcherCalendarItems(jellyfin, listOf(calendar), it, emptySet()))
        }
        assertEquals(1, launcherCalendarItems(jellyfin, listOf(calendar), java.time.LocalDate.of(2026, 11, 24), emptySet()).size)
        assertEquals(1, launcherCalendarItems(jellyfin, listOf(calendar), java.time.LocalDate.of(2026, 12, 24), emptySet()).size)
    }

    @Test fun theLaunchPreviewDatesAGrownUpsRowsButNeverAChilds() {
        val zone = java.time.ZoneId.of("UTC")
        val before = app.reelstack.ui.JuleDatePreview.date
        app.reelstack.ui.JuleDatePreview.date = advent
        try {
            val grownUp = UserProfile("", "Øyvind", false)
            val child = UserProfile("kid", "Barn", true)
            val calendar = app.reelstack.ui.julekalender.testCalendar()
            // The clock may say 23 November (no rows); the preview makes a grown-up's date 7 December.
            val adultDate = launcherJulekalenderDate(grownUp, null, false, zone)
            assertEquals(advent, adultDate)
            assertEquals(1, launcherCalendarItems(jellyfin, listOf(calendar), adultDate, emptySet()).size)
            // A child's date is the clock's, whatever the preview says.
            val childDate = launcherJulekalenderDate(child, null, false, zone)
            assertEquals(java.time.LocalDate.now(zone), childDate)
            assertFalse(childDate == advent)
            // With the real day 23 November and a preview, the grown-up gets rows and the child none.
            val realDay = java.time.LocalDate.of(2026, 11, 23)
            assertEquals(emptyList<LauncherRowItem>(), launcherCalendarItems(jellyfin, listOf(calendar), realDay, emptySet()))
        } finally {
            app.reelstack.ui.JuleDatePreview.date = before
        }
    }

    @Test fun calendarRowsAreCachedForFiveMinutesAndFollowTheOrdinaryRows() {
        var now = 0L
        val cache = app.reelstack.data.julekalender.JulekalenderCache { now }
        val calendar = app.reelstack.ui.julekalender.testCalendar()
        var fetches = 0
        fun query() = launcherRowsWithCalendars(jellyfin, advent, emptySet(), { emptyList() }, { fetches++; listOf(calendar) }, cache)
        assertEquals(1, query().size)
        now += 4 * 60_000
        assertEquals(1, query().size)
        assertEquals(1, fetches)
        now += 2 * 60_000
        query()
        assertEquals(2, fetches)
    }

    @Test fun aFailingCalendarFetchLeavesTheOrdinaryRows() {
        val cache = app.reelstack.data.julekalender.JulekalenderCache { 0L }
        val ordinary = launcherCalendarItems(jellyfin, listOf(app.reelstack.ui.julekalender.testCalendar()), advent, emptySet())
        val rows = launcherRowsWithCalendars(jellyfin, advent, emptySet(), { ordinary }, { error("down") }, cache)
        assertEquals(ordinary, rows)
    }

    @Test fun stovaContinueKeepsAHalfWatchedDoorButNotTomorrowsDoor() {
        val calendar = app.reelstack.ui.julekalender.testCalendar()
        fun episode(id: String, series: String, progress: Float?) = LibraryMedia(id = "jellyfin-$id", title = "Jul", subtitle = "",
            artworkRes = 0, source = ServiceKind.JELLYFIN, remoteId = id, mediaType = "Episode",
            seriesId = series, season = 1, episode = 2, progress = progress)
        val nextDoor = episode("door2", calendar.key.seriesId, null)
        val halfWatched = episode("door1", calendar.key.seriesId, 0.4f)
        val other = episode("other", "another-series", null)
        assertEquals(listOf(halfWatched, other), launcherWatchingWithoutDoors(listOf(nextDoor, halfWatched, other), listOf(calendar)))
        // Without calendars, nothing goes.
        assertEquals(listOf(nextDoor, other), launcherWatchingWithoutDoors(listOf(nextDoor, other), emptyList()))
    }

    @Test fun theOrdinaryRowsAreGivenTheCalendarsDuringAdvent() {
        val cache = app.reelstack.data.julekalender.JulekalenderCache { 0L }
        val calendar = app.reelstack.ui.julekalender.testCalendar()
        var seen: List<app.reelstack.data.julekalender.Julekalender>? = null
        launcherRowsWithCalendars(jellyfin, advent, emptySet(), { seen = it; emptyList() }, { listOf(calendar) }, cache)
        assertEquals(listOf(calendar), seen)
    }
}
