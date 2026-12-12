package app.reelstack.ui

import app.reelstack.data.julekalender.Julekalender
import app.reelstack.data.julekalender.JulekalenderKey
import app.reelstack.data.julekalender.Luke
import app.reelstack.data.julekalender.LukeState
import app.reelstack.data.julekalender.isJulekalenderEpisode
import app.reelstack.data.julekalender.withoutCalendarEpisodes
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.network.HttpResponse
import app.reelstack.data.network.JsonHttpTransport
import app.reelstack.data.network.MediaServerClient
import app.reelstack.data.repository.MediaSyncRepository
import app.reelstack.data.repository.SessionScope
import app.reelstack.ui.julekalender.dagensLukeSelection
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class JulekalenderRemovalTest {
    private val jellyfin = ServiceConnection(ServiceKind.JELLYFIN, "Jelly", "https://jelly.example", "token", userId = "me")
    private val calendar = Julekalender(JulekalenderKey(ServiceKind.JELLYFIN, "blafjell", 1), "Blåfjell", 2020, "sno", emptyList(), emptyList())
    private val other = Julekalender(JulekalenderKey(ServiceKind.JELLYFIN, "snofall", 1), "Snøfall", 2021, "sno", emptyList(), emptyList())

    private fun episode(id: String, seriesId: String?, season: Int? = 1, source: ServiceKind = ServiceKind.JELLYFIN, progress: Float? = 0.4f) =
        LibraryMedia(id = "jf-$id", title = id, subtitle = "", progress = progress, artworkRes = 0, source = source,
            remoteId = id, mediaType = "Episode", season = season, episode = 3, seriesId = seriesId)

    private val movie = LibraryMedia(id = "jf-m", title = "Film", subtitle = "", progress = 0.5f, artworkRes = 0,
        source = ServiceKind.JELLYFIN, remoteId = "m", mediaType = "Movie")

    @Test fun calendarEpisodesLeaveContinueWatchingDuringAdvent() {
        val items = listOf(episode("e3", "blafjell"), movie)
        val shown = withoutCalendarEpisodes(items, listOf(calendar), LocalDate.of(2026, 12, 7))
        assertEquals(listOf(movie), shown)
    }

    @Test fun calendarEpisodesReturnAfterTheWindow() {
        val items = listOf(episode("e3", "blafjell"), movie)
        assertEquals(items, withoutCalendarEpisodes(items, listOf(calendar), LocalDate.of(2026, 12, 27)))
        assertEquals(items, withoutCalendarEpisodes(items, listOf(calendar), null))
    }

    @Test fun aFutureDoorCannotReturnToContinueWatchingWithADifferentSeasonNumber() {
        val door = episode("door7", "snofall", season = 2, progress = null).copy(episode = 7)
        val second = other.copy(key = other.key.copy(season = 2), doors = listOf(Luke(7, door, LukeState.LOCKED, false)))
        val next = door.copy(season = 1)
        val otherSource = next.copy(source = ServiceKind.EMBY)
        val date = LocalDate.of(2026, 12, 6)
        assertEquals(listOf(otherSource), withoutCalendarEpisodes(listOf(next, otherSource), listOf(second), date))
        assertTrue(isJulekalenderEpisode(next.copy(seriesId = null), listOf(second)))
    }

    @Test fun matchingIsBySeriesSourceAndSeason() {
        assertTrue(isJulekalenderEpisode(episode("a", "blafjell"), listOf(calendar)))
        assertFalse(isJulekalenderEpisode(episode("a", "other"), listOf(calendar)))
        assertFalse(isJulekalenderEpisode(episode("a", "blafjell", source = ServiceKind.EMBY), listOf(calendar)))
        assertFalse(isJulekalenderEpisode(episode("a", "blafjell", season = 2), listOf(calendar)))
        assertFalse(isJulekalenderEpisode(episode("a", null), listOf(calendar)))
        assertFalse(isJulekalenderEpisode(movie, listOf(calendar)))
    }

    @Test fun hiddenCalendarLeavesTheRow() = runTest {
        assertEquals(2, dagensLukeSelection(listOf(calendar, other)).size)
        assertEquals(listOf(other), dagensLukeSelection(listOf(calendar, other), hidden = setOf(calendar.key.id)))
        val stored = HashMap<String, Set<String>>()
        val state = MutableStateFlow(ReelstackUiState(sessionScope = SessionScope("", "fixture", 1), connections = listOf(jellyfin),
            activeProfileId = "adult", julekalendrar = listOf(calendar, other)))
        val coordinator = coordinator(state, Recorder(), stored)
        coordinator.hide(calendar.key.id)
        assertEquals(setOf(calendar.key.id), state.value.julekalenderHidden)
        assertEquals(setOf(calendar.key.id), stored["adult"])
        // Another profile has its own list.
        assertEquals(null, stored["kid"])
    }

    private class Recorder : JsonHttpTransport {
        var status = 204
        val posts = mutableListOf<String>()
        override fun get(url: String, headers: Map<String, String>) = HttpResponse(500, "")
        override fun post(url: String, headers: Map<String, String>, jsonBody: String): HttpResponse {
            posts += url
            return HttpResponse(status, "")
        }
    }

    private fun TestScope.coordinator(state: MutableStateFlow<ReelstackUiState>, server: Recorder, stored: MutableMap<String, Set<String>>) =
        JulekalenderCoordinator(SessionUiState(state), backgroundScope,
            MediaSyncRepository(mediaServerClient = MediaServerClient(server)),
            today = { LocalDate.of(2026, 12, 7) }, zone = { ZoneId.of("Europe/Oslo") },
            ioDispatcher = StandardTestDispatcher(testScheduler), failureMessage = { "failed" },
            readHidden = { stored[it].orEmpty() }, writeHidden = { profile, keys -> stored[profile] = keys })

    @Test fun removeAllCallsRemoveResumeForEveryCalendarEpisode() = runTest {
        val server = Recorder()
        val resume = listOf(episode("e3", "blafjell"), episode("s5", "snofall"), movie)
        val state = MutableStateFlow(ReelstackUiState(sessionScope = SessionScope("", "fixture", 1), connections = listOf(jellyfin),
            julekalendrar = listOf(calendar, other), resume = resume))
        coordinator(state, server, HashMap()).removeAllFromContinue()
        runCurrent()
        assertTrue(server.posts.any { it.contains("UserItems/e3/UserData") })
        assertTrue(server.posts.any { it.contains("UserItems/s5/UserData") })
        assertFalse(server.posts.any { it.contains("/m/") })
        assertEquals(listOf(movie), state.value.resume)
    }

    @Test fun removeOneCalendarLeavesTheOthers() = runTest {
        val server = Recorder()
        val resume = listOf(episode("e3", "blafjell"), episode("s5", "snofall"))
        val state = MutableStateFlow(ReelstackUiState(sessionScope = SessionScope("", "fixture", 1), connections = listOf(jellyfin),
            julekalendrar = listOf(calendar, other), resume = resume))
        coordinator(state, server, HashMap()).removeFromContinue(calendar.key.id)
        runCurrent()
        assertEquals(1, server.posts.count { it.contains("UserItems/") })
        assertEquals(listOf(resume[1]), state.value.resume)
    }

    @Test fun hiddenCalendarEpisodesReturnToContinue() {
        val hidden = setOf(calendar.key.id)
        val visible = listOf(calendar, other).filter { it.key.id !in hidden }
        val items = listOf(episode("e3", "blafjell"), episode("s5", "snofall"), movie)
        assertEquals(listOf(episode("e3", "blafjell"), movie), withoutCalendarEpisodes(items, visible, LocalDate.of(2026, 12, 7)))
    }

    @Test fun unhideBringsTheCalendarBack() = runTest {
        val stored = hashMapOf("adult" to setOf(calendar.key.id, other.key.id))
        val state = MutableStateFlow(ReelstackUiState(sessionScope = SessionScope("", "fixture", 1), connections = listOf(jellyfin),
            activeProfileId = "adult", julekalendrar = listOf(calendar, other), julekalenderHidden = stored.getValue("adult")))
        val coordinator = coordinator(state, Recorder(), stored)
        coordinator.unhide(calendar.key.id)
        assertEquals(setOf(other.key.id), state.value.julekalenderHidden)
        assertEquals(setOf(other.key.id), stored["adult"])
        assertEquals(listOf(calendar), dagensLukeSelection(listOf(calendar, other), state.value.julekalenderHidden).filter { it == calendar })
    }

    @Test fun aFailedClearShowsTheOrdinaryError() = runTest {
        val server = Recorder().apply { status = 500 }
        val state = MutableStateFlow(ReelstackUiState(sessionScope = SessionScope("", "fixture", 1), connections = listOf(jellyfin),
            julekalendrar = listOf(calendar), resume = listOf(episode("e3", "blafjell"))))
        coordinator(state, server, HashMap()).removeAllFromContinue()
        runCurrent()
        assertEquals("failed", state.value.snackbar)
        assertEquals(1, state.value.resume.size)
    }

    @Test fun calendarsLeftOutOfTheRowKeepTheirEpisodesInContinueAndNextUp() {
        // Six calendars, none started: the row shows four, so the other two have no card.
        val all = (1..6).map { Julekalender(JulekalenderKey(ServiceKind.JELLYFIN, "s$it", 1), "Kalender $it", 2020, "sno", emptyList(), emptyList()) }
        val shown = dagensLukeSelection(all, emptySet())
        assertEquals(4, shown.size)
        val left = all.first { it !in shown }
        val items = listOf(episode("a", shown.first().key.seriesId), episode("b", left.key.seriesId))
        val filtered = withoutCalendarEpisodes(items, shown, LocalDate.of(2026, 12, 7))
        assertEquals(listOf("b"), filtered.map { it.remoteId })
    }
}
