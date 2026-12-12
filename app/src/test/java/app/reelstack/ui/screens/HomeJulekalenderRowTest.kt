package app.reelstack.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.data.model.Personalization
import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import app.reelstack.ui.julekalender.testCalendar
import app.reelstack.ui.state.HomeUiState
import app.reelstack.ui.theme.LocalMotionEnabled
import app.reelstack.ui.theme.LocalPersonalization
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import app.reelstack.data.julekalender.Julekalender

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "b+nn-w411dp-h891dp-xxhdpi", application = app.reelstack.SheetTestApplication::class)
class HomeJulekalenderRowTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private fun show(calendars: List<Julekalender>, date: LocalDate, opened: MutableList<String> = mutableListOf(), visible: MutableList<Int> = mutableListOf()) {
        val state = HomeUiState(
            connections = listOf(ServiceConnection(ServiceKind.JELLYFIN, "Jellyfin", "https://example.com", "fixture", userId = "u")),
            julekalendrar = calendars, julekalenderDate = date)
        rule.setContent { ReelstackTheme { CompositionLocalProvider(
            LocalMotionEnabled provides false, LocalPersonalization provides Personalization(showHero = false)) {
            HomeScreen(state, PaddingValues(0.dp), {}, {}, {}, {}, {}, {}, {}, showSearch = false,
                onJulekalenderClick = { opened += it }, onJulekalenderVisible = { visible += 1 }) } } }
        rule.waitForIdle()
    }

    @Test fun rowIsHiddenOutsideTheWindow() {
        val visible = mutableListOf<Int>()
        show(listOf(testCalendar()), LocalDate.of(2026, 11, 23), visible = visible)
        rule.onAllNodes(androidx.compose.ui.test.hasTestTag("home-julekalender")).assertCountEquals(0)
        assertEquals("nothing is read out of season", 0, visible.size)
    }

    @Test fun accountWithoutCalendarsShowsNoRowAndNoError() {
        show(emptyList(), LocalDate.of(2026, 12, 7))
        rule.onAllNodes(androidx.compose.ui.test.hasTestTag("home-julekalender")).assertCountEquals(0)
        rule.onAllNodes(androidx.compose.ui.test.hasText("Fekk ikkje", substring = true)).assertCountEquals(0)
    }

    @Test fun rowShowsCalendarsInProgressFirst() {
        val idle = testCalendar(opened = 0, seriesId = "idle")
        val going = testCalendar(opened = 3, seriesId = "going")
        show(listOf(idle, going), LocalDate.of(2026, 12, 7))
        rule.onNodeWithTag("home-julekalender").assertIsDisplayed()
        rule.onNodeWithTag("dagens-luke-${going.key.id}").assertExists()
        rule.onAllNodes(androidx.compose.ui.test.hasTestTag("dagens-luke-${idle.key.id}")).assertCountEquals(0)
    }

    @Test fun homeCardShowsOneTitleAndStripsCountryCode() {
        val calendar = testCalendar(opened = 3, title = "The Julekalender (NO)")
        show(listOf(calendar), LocalDate.of(2026, 12, 7))
        rule.onAllNodes(androidx.compose.ui.test.hasTestTag("dagens-luke-title"), useUnmergedTree = true).assertCountEquals(1)
        rule.onAllNodes(androidx.compose.ui.test.hasText("The Julekalender"), useUnmergedTree = true).assertCountEquals(1)
        rule.onAllNodes(androidx.compose.ui.test.hasText("(NO)", substring = true), useUnmergedTree = true).assertCountEquals(0)
        rule.onAllNodes(androidx.compose.ui.test.hasTestTag("julekalender-logo"), useUnmergedTree = true).assertCountEquals(0)
        rule.onNodeWithTag("dagens-luke-glyph", useUnmergedTree = true).assertExists()
        rule.onAllNodes(androidx.compose.ui.test.hasText("Luke 7 er klar"), useUnmergedTree = true).assertCountEquals(1)
    }

    @Test fun homeCardAsksForTheSeriesThumbnail() {
        val calendar = testCalendar(opened = 3).copy(thumbUrl = "https://example.com/Items/s/Images/Thumb?maxWidth=640&quality=90")
        show(listOf(calendar), LocalDate.of(2026, 12, 7))
        rule.onNodeWithTag("dagens-luke-picture", useUnmergedTree = true).assertExists()
        // Until the picture has loaded the scene and our own title stand in.
        rule.onAllNodes(androidx.compose.ui.test.hasTestTag("dagens-luke-title"), useUnmergedTree = true).assertCountEquals(1)
    }

    @Test fun homeCardWithoutPictureKeepsTheScene() {
        show(listOf(testCalendar(opened = 3)), LocalDate.of(2026, 12, 7))
        rule.onAllNodes(androidx.compose.ui.test.hasTestTag("dagens-luke-picture"), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun theLastCardShowsEveryCalendar() {
        val going = testCalendar(opened = 3, seriesId = "going")
        val idle = testCalendar(opened = 0, seriesId = "idle")
        show(listOf(going, idle), LocalDate.of(2026, 12, 7))
        rule.onAllNodes(androidx.compose.ui.test.hasTestTag("dagens-luke-${idle.key.id}")).assertCountEquals(0)
        rule.onNodeWithTag("dagens-luke-all").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("dagens-luke-${idle.key.id}").assertExists()
    }

    @Test fun aHiddenRowReadsNothing() {
        val visible = mutableListOf<Int>()
        val state = HomeUiState(julekalendrar = listOf(testCalendar()), julekalenderDate = LocalDate.of(2026, 12, 7),
            homeLayout = app.reelstack.data.model.HomeLayout.DEFAULT.withVisible(app.reelstack.data.model.HomeLayout.JULEKALENDER_KEY, false))
        rule.setContent { ReelstackTheme { CompositionLocalProvider(LocalMotionEnabled provides false) {
            HomeScreen(state, PaddingValues(0.dp), {}, {}, {}, {}, {}, {}, {}, showSearch = false, onJulekalenderVisible = { visible += 1 }) } } }
        rule.waitForIdle()
        assertEquals(0, visible.size)
        rule.onAllNodes(androidx.compose.ui.test.hasTestTag("home-julekalender")).assertCountEquals(0)
    }

    @Test fun okOnACardOpensItsCalendar() {
        val going = testCalendar(opened = 3, seriesId = "going")
        val opened = mutableListOf<String>()
        val visible = mutableListOf<Int>()
        show(listOf(going), LocalDate.of(2026, 12, 7), opened, visible)
        rule.onNodeWithTag("dagens-luke-${going.key.id}").performClick()
        assertEquals(listOf(going.key.id), opened)
        assertEquals(1, visible.size)
    }
}
