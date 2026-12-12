package app.reelstack.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.R
import app.reelstack.data.julekalender.Julekalender
import app.reelstack.data.model.ContentDetails
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.SeriesBrowse
import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import app.reelstack.ui.julekalender.testCalendar
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "nn-rNO-w960dp-h540dp-television-xhdpi", application = app.reelstack.SheetTestApplication::class)
class JulekalenderEntryTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val jellyfin = ServiceConnection(ServiceKind.JELLYFIN, "Jellyfin", "https://jf.example", "t", userId = "u")
    private val calendar: Julekalender = testCalendar()
    private val seriesId = calendar.key.seriesId

    private fun state(withCalendar: Boolean, id: String = seriesId): ReelstackUiState {
        val key = "jellyfin-$id"
        val episode = LibraryMedia(id = "ep1", title = "Episode 1", subtitle = "", artworkRes = 0, source = ServiceKind.JELLYFIN,
            remoteId = "remote1", episode = 1, season = 1)
        return ReelstackUiState(connections = listOf(jellyfin),
            julekalendrar = if (withCalendar) listOf(calendar) else emptyList(),
            activeSheet = AppSheet.TitleDetails(key),
            seriesBrowse = SeriesBrowse(seriesId = id, openedFor = key, nextUp = episode, episodes = listOf(episode)),
            contentDetails = ContentDetails(key, "Jul i Test", "Jellyfin", "Serie", artworkRes = R.drawable.media_placeholder,
                source = ServiceKind.JELLYFIN, mediaType = "Series", remoteId = id, overview = "Ein kort omtale."))
    }

    private fun show(state: ReelstackUiState, onOpen: (String) -> Unit = {}, onLoad: (Boolean) -> Unit = {}) {
        rule.setContent {
            val input = LocalInputModeManager.current
            SideEffect { input.requestInputMode(InputMode.Keyboard) }
            ReelstackTheme {
                Box(Modifier.size(960.dp, 540.dp)) {
                    RichTitleDetailsSheet(state, onAddMedia = {}, onSeerrAccount = {}, scroll = rememberScrollState(), entered = true,
                        onOpenJulekalender = onOpen, onLoadJulekalendrar = onLoad)
                }
            }
        }
    }

    @Test fun calendarSeriesShowsOpenCalendarFirst() {
        var opened: String? = null
        show(state(true), onOpen = { opened = it })
        rule.waitUntil(3_000) { runCatching { rule.onNodeWithTag("open-julekalender").assertIsFocused() }.isSuccess }
        rule.onNodeWithTag("open-julekalender").assertTextContains("Opne julekalenderen")
        val open = rule.onNodeWithTag("open-julekalender").fetchSemanticsNode().boundsInRoot
        val play = rule.onNodeWithTag("play-in-spole").fetchSemanticsNode().boundsInRoot
        assertTrue("open $open, play $play", open.left < play.left || open.bottom <= play.top)
        rule.onNodeWithTag("open-julekalender").performClick()
        assertEquals(calendar.key.id, opened)
        assertEquals(AppSheet.Julekalender(calendar.key.id), AppSheet.Julekalender(opened!!))
    }

    @Test fun calendarButtonBeatsSeerrRequestForStartFocus() {
        val base = state(true)
        val seerr = ServiceConnection(ServiceKind.SEERR, "Seerr", "https://seerr.example", "c", userId = "7", sessionCookie = true)
        val ask = app.reelstack.data.model.DiscoverMedia(base.contentDetails!!.key, "Jul i Test", "2026", R.drawable.media_placeholder,
            false, remoteId = 11, mediaType = "tv", seerrStatus = 1)
        show(base.copy(connections = base.connections + seerr, discover = listOf(ask),
            accounts = mapOf(ServiceKind.SEERR to app.reelstack.data.model.ServiceAccount(ServiceKind.SEERR, "7", "Ø", permissions = 8224))))
        rule.waitUntil(3_000) { runCatching { rule.onNodeWithTag("open-julekalender").assertIsFocused() }.isSuccess }
        rule.onNodeWithTag("title-request").assertExists()
        rule.waitForIdle()
        rule.onNodeWithTag("open-julekalender").assertIsFocused()
    }

    @Test fun ordinarySeriesHasNoCalendarButton() {
        show(state(true, id = "other-series"))
        rule.onNodeWithTag("open-julekalender").assertDoesNotExist()
        rule.onNodeWithTag("play-in-spole").assertExists()
    }

    @Test fun emptyCalendarListIsLoadedOnce() {
        var loads = 0
        show(state(false), onLoad = { loads++ })
        rule.waitForIdle()
        assertEquals(1, loads)
    }

    @Test fun julekalenderForMatchesSourceAndSeries() {
        val s = state(true)
        assertEquals(calendar, julekalenderFor(s, seriesId, ServiceKind.JELLYFIN))
        assertNull(julekalenderFor(s, seriesId, ServiceKind.EMBY))
        assertNull(julekalenderFor(s, null, ServiceKind.JELLYFIN))
    }
}
