package app.reelstack.ui

import app.reelstack.data.julekalender.Julekalender
import app.reelstack.data.julekalender.JulekalenderCache
import app.reelstack.data.julekalender.JulekalenderKey
import app.reelstack.data.julekalender.Luke
import app.reelstack.data.julekalender.LukeState
import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.network.HttpResponse
import app.reelstack.data.network.JsonHttpTransport
import app.reelstack.data.network.MediaServerClient
import app.reelstack.data.repository.MediaSyncRepository
import app.reelstack.data.repository.SessionScope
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class JulekalenderCoordinatorTest {
    private val owner = SessionScope("", "fixture", 1)
    private val zone = ZoneId.of("Europe/Oslo")
    private val jellyfin = ServiceConnection(ServiceKind.JELLYFIN, "Jelly", "https://jelly.example", "token", userId = "me")
    private val emby = ServiceConnection(ServiceKind.EMBY, "Emby", "https://emby.example", "token", userId = "me")

    private class Server : JsonHttpTransport {
        var discoveries = 0
        var failing = false
        var failHost: String? = null
        var played: Set<String> = emptySet()
        override fun get(url: String, headers: Map<String, String>): HttpResponse {
            if (url.contains("UserViews")) discoveries++
            if (failing || failHost?.let { url.contains(it) } == true) return HttpResponse(500, "")
            return when {
                url.contains("Views") -> items("""{"Id":"jul","Name":"Julesamling","Type":"CollectionFolder"}""")
                url.contains("ParentId=jul") -> items("""{"Id":"s","Name":"Snofall","Type":"Series","ProviderIds":{"Tmdb":"68913"}}""")
                url.contains("SearchTerm=julekalend") -> items()
                url.contains("Shows/s/Seasons") -> items("""{"Id":"s1","Name":"Sesong 1","Type":"Season","IndexNumber":1,"ChildCount":24}""")
                url.contains("seasonId=s1") -> items(*(1..24).map {
                    """{"Id":"e$it","Name":"Luke $it","Type":"Episode","ParentIndexNumber":1,"IndexNumber":$it,"UserData":{"Played":${"e$it" in played},"LastPlayedDate":"2026-11-20T10:00:00.0000000Z"}}"""
                }.toTypedArray())
                else -> HttpResponse(500, "")
            }
        }
        override fun post(url: String, headers: Map<String, String>, jsonBody: String): HttpResponse = error("read only")
        private fun items(vararg e: String) = HttpResponse(200, """{"Items":[${e.joinToString(",")}]}""")
    }

    private fun state(vararg connections: ServiceConnection) =
        MutableStateFlow(ReelstackUiState(sessionScope = owner, connections = connections.toList()))

    private var nowMs = 1_000_000L

    private fun TestScope.coordinator(state: MutableStateFlow<ReelstackUiState>, server: Server, day: () -> LocalDate) =
        JulekalenderCoordinator(SessionUiState(state), backgroundScope,
            MediaSyncRepository(mediaServerClient = MediaServerClient(server)), today = day, zone = { zone },
            ioDispatcher = StandardTestDispatcher(testScheduler),
            cache = JulekalenderCache { nowMs }, nowMs = { nowMs })

    @Test fun waitsForHomeToFinishItsRefreshFirst() = runTest {
        val state = state(jellyfin)
        val server = Server()
        val homeDone = kotlinx.coroutines.CompletableDeferred<Unit>()
        val coordinator = JulekalenderCoordinator(SessionUiState(state), backgroundScope,
            MediaSyncRepository(mediaServerClient = MediaServerClient(server)), today = { LocalDate.of(2026, 12, 5) }, zone = { zone },
            ioDispatcher = StandardTestDispatcher(testScheduler), cache = JulekalenderCache { nowMs }, nowMs = { nowMs },
            awaitHomeSettled = { homeDone.await() })
        coordinator.load(); runCurrent()
        assertEquals(0, server.discoveries)
        homeDone.complete(Unit); runCurrent()
        assertEquals(1, server.discoveries)
        assertEquals(1, state.value.julekalendrar.size)
    }

    @Test fun aForcedLoadAtStartStillLetsHomeGoFirst() = runTest {
        // Home's live refresh forces a new calendar read as well; that is no reason to jump the queue.
        val state = state(jellyfin)
        val server = Server()
        val coordinator = JulekalenderCoordinator(SessionUiState(state), backgroundScope,
            MediaSyncRepository(mediaServerClient = MediaServerClient(server)), today = { LocalDate.of(2026, 12, 5) }, zone = { zone },
            ioDispatcher = StandardTestDispatcher(testScheduler), cache = JulekalenderCache { nowMs }, nowMs = { nowMs },
            awaitHomeSettled = { kotlinx.coroutines.awaitCancellation() })
        coordinator.load(force = true); runCurrent()
        assertEquals(0, server.discoveries)
    }

    @Test fun aViewerWaitingOnTheCalendarDoesNotWaitForHome() = runTest {
        val server = Server()
        fun TestScope.waiting(state: MutableStateFlow<ReelstackUiState>) = JulekalenderCoordinator(SessionUiState(state), backgroundScope,
            MediaSyncRepository(mediaServerClient = MediaServerClient(server)), today = { LocalDate.of(2026, 12, 5) }, zone = { zone },
            ioDispatcher = StandardTestDispatcher(testScheduler), cache = JulekalenderCache { nowMs }, nowMs = { nowMs },
            awaitHomeSettled = { kotlinx.coroutines.awaitCancellation() })
        waiting(state(jellyfin)).load(force = true, urgent = true); runCurrent()
        assertEquals(1, server.discoveries)
        val sheetOpen = MutableStateFlow(ReelstackUiState(sessionScope = owner, connections = listOf(jellyfin),
            activeSheet = AppSheet.Julekalender("jellyfin:s:1")))
        waiting(sheetOpen).load(); runCurrent()
        assertEquals(2, server.discoveries)
    }

    @Test fun loadsOncePerAccountAndDay() = runTest {
        val state = state(jellyfin)
        val server = Server()
        var day = LocalDate.of(2026, 12, 5)
        val coordinator = coordinator(state, server) { day }
        coordinator.load(); runCurrent()
        coordinator.load(); runCurrent()
        assertEquals(1, server.discoveries)
        assertEquals(1, state.value.julekalendrar.size)
        day = LocalDate.of(2026, 12, 6)
        coordinator.load(); runCurrent()
        assertEquals(2, server.discoveries)
    }

    @Test fun aSlowServerNeverBlocksAndFailureKeepsTheOldList() = runTest {
        val state = state(jellyfin)
        val server = Server()
        var day = LocalDate.of(2026, 12, 5)
        val coordinator = coordinator(state, server) { day }
        coordinator.load()
        assertTrue(state.value.julekalenderLoading)
        runCurrent()
        val first = state.value.julekalendrar
        assertEquals(1, first.size)
        server.failing = true
        day = LocalDate.of(2026, 12, 6)
        coordinator.load(); runCurrent()
        assertEquals(first, state.value.julekalendrar)
        assertNotNull(state.value.julekalenderError)
        assertFalse(state.value.julekalenderLoading)
    }

    @Test fun openSetsTheSheetAndCloseReturns() = runTest {
        val state = state(jellyfin)
        val coordinator = coordinator(state, Server()) { LocalDate.of(2026, 12, 5) }
        state.value = state.value.copy(activeSheet = AppSheet.TitleDetails("jellyfin-x"))
        coordinator.open("JELLYFIN:s:1")
        assertEquals(AppSheet.Julekalender("JELLYFIN:s:1"), state.value.activeSheet)
        assertTrue(coordinator.close())
        assertEquals(AppSheet.TitleDetails("jellyfin-x"), state.value.activeSheet)
        coordinator.open("JELLYFIN:s:1")
        state.value = state.value.copy(activeSheet = null)
        assertFalse(coordinator.close())
        coordinator.open("JELLYFIN:s:1")
        assertTrue(coordinator.close())
        assertNull(state.value.activeSheet)
    }

    @Test fun backStepForTheSheetIsInShellBack() {
        val open = ReelstackUiState(activeSheet = AppSheet.Julekalender("JELLYFIN:s:1"))
        assertEquals(ShellBack.CLOSE_JULEKALENDER, shellBack(open, AppTab.HOME))
    }

    @Test fun debugDateWinsOnlyInDebug() = runTest {
        val override = LocalDate.of(2026, 12, 7)
        val state = state(jellyfin)
        val coordinator = coordinator(state, Server()) { julekalenderToday(override, debug = true, zone = zone) }
        assertEquals(override, coordinator.date())
        assertEquals(LocalDate.now(zone), julekalenderToday(override, debug = false, zone = zone))
        assertEquals(LocalDate.now(zone), julekalenderToday(null, debug = true, zone = zone))
    }

    @Test fun launchPreviewDateOnlyAcceptsLateAutumnToJanuary() {
        assertEquals(LocalDate.of(2026, 12, 7), JuleDatePreview.parse("2026-12-07"))
        assertEquals(LocalDate.of(2026, 11, 15), JuleDatePreview.parse(" 2026-11-15 "))
        assertEquals(LocalDate.of(2031, 1, 31), JuleDatePreview.parse("2031-01-31"))
        assertNull(JuleDatePreview.parse("2026-11-14"))
        assertNull(JuleDatePreview.parse("2026-02-01"))
        assertNull(JuleDatePreview.parse("2026-07-01"))
        assertNull(JuleDatePreview.parse("not a date"))
        assertNull(JuleDatePreview.parse(null))
    }

    @Test fun launchPreviewIsUsedWhenThereIsNoDebugOverrideAndBadOnesChangeNothing() {
        val preview = LocalDate.of(2026, 12, 7)
        JuleDatePreview.date = null
        try {
            JuleDatePreview.accept("2026-12-07")
            assertEquals(preview, JuleDatePreview.date)
            JuleDatePreview.accept("garbage")
            JuleDatePreview.accept(null)
            assertEquals(preview, JuleDatePreview.date)
            assertEquals(preview, julekalenderToday(null, debug = false, zone = zone, preview = JuleDatePreview.date))
            val debugDay = LocalDate.of(2026, 12, 20)
            assertEquals(debugDay, julekalenderToday(debugDay, debug = true, zone = zone, preview = preview))
            assertEquals(preview, julekalenderToday(debugDay, debug = false, zone = zone, preview = preview))
        } finally {
            JuleDatePreview.date = null
        }
    }

    @Test fun launchPreviewNeverAppliesToAChildsSession() {
        val preview = LocalDate.of(2026, 12, 20)
        assertEquals(LocalDate.now(zone), julekalenderToday(null, debug = false, zone = zone, preview = preview, kids = true))
        assertEquals(preview, julekalenderToday(null, debug = false, zone = zone, preview = preview, kids = false))
    }

    @Test fun openAndCloseLeaveReturnToCalendarAlone() = runTest {
        val state = state(jellyfin)
        val coordinator = coordinator(state, Server()) { LocalDate.of(2026, 12, 5) }
        state.value = state.value.copy(activeSheet = AppSheet.TitleDetails("jellyfin-x"), returnToCalendar = true)
        coordinator.open("JELLYFIN:s:1")
        assertTrue(state.value.returnToCalendar)
        coordinator.close()
        assertTrue(state.value.returnToCalendar)
        assertEquals(AppSheet.TitleDetails("jellyfin-x"), state.value.activeSheet)
    }

    @Test fun switchingProfileMidLoadWritesNothingAndTheNewProfileStartsEmpty() = runTest {
        val state = state(jellyfin)
        val server = Server()
        val coordinator = coordinator(state, server) { LocalDate.of(2026, 12, 5) }
        coordinator.load(); runCurrent()
        assertEquals(1, state.value.julekalendrar.size)
        state.value = state.value.copy(activeProfileId = "kid")
        coordinator.load()
        assertTrue(state.value.julekalendrar.isEmpty())
        // The adult's answer arrives after the switch.
        state.value = state.value.copy(activeProfileId = "adult2")
        runCurrent()
        assertTrue(state.value.julekalendrar.isEmpty())
    }

    @Test fun oneServerDownStillShowsTheOther() = runTest {
        val state = state(jellyfin, emby)
        val server = Server()
        val coordinator = coordinator(state, server) { LocalDate.of(2026, 12, 5) }
        coordinator.load(); runCurrent()
        // Both serve the same Snofall calendar, which shows once.
        assertEquals(1, state.value.julekalendrar.size)
        assertNull(state.value.julekalenderError)
        server.failHost = "emby.example"
        coordinator.load(force = true); runCurrent()
        assertEquals(1, state.value.julekalendrar.size)
        assertNull(state.value.julekalenderError)
        server.failHost = "jelly.example"
        coordinator.load(force = true); runCurrent()
        assertEquals(1, state.value.julekalendrar.size)
        server.failing = true
        coordinator.load(force = true); runCurrent()
        assertNotNull(state.value.julekalenderError)
        assertEquals(1, state.value.julekalendrar.size)
    }

    private fun calendar(source: ServiceKind, opened: Int, theme: String = "blafjell", title: String = "Blafjell", season: Int = 1) =
        Julekalender(JulekalenderKey(source, "id-${source.name}", season), title, null, theme,
            (1..24).map { Luke(it, null, if (it <= opened) LukeState.OPENED else LukeState.READY, false) }, emptyList())

    @Test fun sameCalendarOnTwoServersShowsOnce() = runTest {
        val coordinator = coordinator(state(jellyfin, emby), Server()) { LocalDate.of(2026, 12, 5) }
        val merged = coordinator.dedupe(listOf(calendar(ServiceKind.JELLYFIN, 0), calendar(ServiceKind.EMBY, 3)))
        assertEquals(1, merged.size)
        assertEquals(ServiceKind.EMBY, merged.single().key.source)
        // A tie keeps the first connection's calendar.
        val tie = coordinator.dedupe(listOf(calendar(ServiceKind.JELLYFIN, 2), calendar(ServiceKind.EMBY, 2)))
        assertEquals(ServiceKind.JELLYFIN, tie.single().key.source)
        // Another season, or another untagged show, is a different calendar.
        assertEquals(2, coordinator.dedupe(listOf(calendar(ServiceKind.JELLYFIN, 0), calendar(ServiceKind.EMBY, 0, season = 2))).size)
        val plain = listOf(calendar(ServiceKind.JELLYFIN, 0, "sno", "Nissefar pa tur"), calendar(ServiceKind.EMBY, 1, "sno", "Nissefar på tur!".replace("å", "a")),
            calendar(ServiceKind.EMBY, 0, "sno", "Annen serie"))
        assertEquals(2, coordinator.dedupe(plain).size)
    }

    @Test fun aForcedReloadAfterWatchingChangesTheDoors() = runTest {
        val state = state(jellyfin)
        val server = Server()
        val coordinator = coordinator(state, server) { LocalDate.of(2026, 12, 5) }
        coordinator.load(); runCurrent()
        val before = state.value.julekalendrar.single()
        // The same signature is a no-op.
        coordinator.load(); runCurrent()
        assertEquals(1, server.discoveries)
        server.played = setOf("e1", "e2")
        coordinator.load(force = true); runCurrent()
        assertEquals(2, server.discoveries)
        val after = state.value.julekalendrar.single()
        assertEquals(0, before.openedCount)
        assertEquals(2, after.openedCount)
        assertFalse(state.value.julekalenderLoading)
    }

    @Test fun aDownServerIsNotRediscoveredWithinAMinute() = runTest {
        val state = state(jellyfin)
        val server = Server().apply { failing = true }
        val coordinator = coordinator(state, server) { LocalDate.of(2026, 12, 5) }
        coordinator.load(); runCurrent()
        val first = server.discoveries
        assertTrue(first > 0)
        coordinator.load(); runCurrent()
        assertEquals(first, server.discoveries)
        nowMs += 61_000
        coordinator.load(); runCurrent()
        assertTrue(server.discoveries > first)
    }
}
