package app.reelstack.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.data.model.Personalization
import app.reelstack.ui.drawnContent
import app.reelstack.ui.julekalender.testCalendar
import app.reelstack.ui.julekalender.DagensLukeCard
import app.reelstack.ui.julekalender.TestDate
import app.reelstack.data.julekalender.LukeState
import app.reelstack.ui.state.HomeUiState
import app.reelstack.ui.theme.LocalMotionEnabled
import app.reelstack.ui.theme.LocalPersonalization
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-television-xhdpi", application = app.reelstack.SheetTestApplication::class)
class HomeJulekalenderTvTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test
    @Config(qualifiers = "b+nn-w960dp-h540dp-television-xhdpi")
    fun homeNamesTheSeasonAndKeepsTheCaughtUpBadge() {
        val base = testCalendar(opened = 7)
        val calendar = base.copy(key = base.key.copy(season = 2))
        rule.setContent {
            ReelstackTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                    DagensLukeCard(calendar, TestDate, {})
                }
            }
        }
        rule.onNodeWithText("Sesong 2", substring = true, useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("Ny i morgon", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "b+nn-w960dp-h540dp-television-xhdpi")
    fun badgeDistinguishesCaughtUpMissingTomorrowAndFinished() {
        val caughtUp = testCalendar(opened = 7)
        val calendar = androidx.compose.runtime.mutableStateOf(caughtUp)
        rule.setContent {
            ReelstackTheme { CompositionLocalProvider(LocalMotionEnabled provides false) {
                DagensLukeCard(calendar.value, TestDate, {})
            } }
        }
        fun badge(text: String) = rule.onNodeWithText(text, useUnmergedTree = true)
        badge("Ny i morgon").assertIsDisplayed()
        rule.runOnIdle { calendar.value = caughtUp.copy(doors = caughtUp.doors.map {
            if (it.number == 8) it.copy(state = LukeState.MISSING, episode = null) else it
        }) }
        badge("I rute").assertIsDisplayed()
        rule.runOnIdle { calendar.value = testCalendar(opened = 24) }
        badge("Fullført").assertIsDisplayed()
        rule.runOnIdle { calendar.value = testCalendar(opened = 5, halfWatched = 7) }
        badge("Ny i morgon").assertDoesNotExist()
        badge("7").assertIsDisplayed()
    }

    @Test fun artworkIsGentlyDimmedOnlyWhileCaughtUp() {
        val waiting = testCalendar(opened = 6, halfWatched = 7)
        val caughtUp = testCalendar(opened = 7)
        val calendar = mutableStateOf(waiting)
        val date = mutableStateOf(TestDate)
        rule.setContent { ReelstackTheme { CompositionLocalProvider(LocalMotionEnabled provides false) {
            DagensLukeCard(calendar.value, date.value, {})
        } } }
        fun artworkBlue(): Int {
            val center = rule.onNodeWithTag("dagens-luke-${waiting.key.id}").fetchSemanticsNode().boundsInRoot.center
            return rule.runOnIdle {
                val bitmap = drawnContent(rule.activity)
                val pixel = bitmap.getPixel(center.x.toInt(), center.y.toInt())
                bitmap.recycle()
                android.graphics.Color.blue(pixel)
            }
        }
        val original = artworkBlue()
        rule.runOnIdle { calendar.value = caughtUp }
        val dimmed = artworkBlue()
        assertTrue("A gentle dim should leave the artwork visible ($original to $dimmed)",
            dimmed < original && dimmed > original * 0.75f)
        rule.runOnIdle {
            date.value = TestDate.plusDays(1)
            calendar.value = caughtUp.copy(doors = caughtUp.doors.map {
                if (it.number == 8) it.copy(state = LukeState.TODAY) else it
            })
        }
        assertEquals("The next available door restores the artwork", original, artworkBlue())
        rule.runOnIdle { calendar.value = caughtUp.copy(doors = caughtUp.doors.map { it.copy(state = LukeState.MISSING, episode = null) }) }
        assertEquals("A calendar with no watched episodes stays bright", original, artworkBlue())
    }

    @Test fun oneOkKeyPressOpensTheCalendarOnce() {
        val going = testCalendar(opened = 3, seriesId = "going")
        val opened = mutableListOf<String>()
        val state = HomeUiState(julekalendrar = listOf(going), julekalenderDate = LocalDate.of(2026, 12, 7))
        rule.setContent {
            val input = androidx.compose.ui.platform.LocalInputModeManager.current
            androidx.compose.runtime.SideEffect { input.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
            ReelstackTheme { CompositionLocalProvider(
            LocalMotionEnabled provides false, LocalPersonalization provides Personalization(showHero = false)) {
            HomeScreen(state, PaddingValues(0.dp), {}, {}, {}, {}, {}, {}, {}, showSearch = false,
                onJulekalenderClick = { opened += it }) } }
        }
        rule.waitForIdle()
        val card = rule.onNodeWithTag("dagens-luke-${going.key.id}")
        card.requestFocus()
        card.assertIsFocused()
        card.performKeyInput { pressKey(Key.DirectionCenter) }
        rule.waitForIdle()
        assertEquals(listOf(going.key.id), opened)
    }
}
