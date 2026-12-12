package app.reelstack.ui.kids

import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.performKeyInput
import androidx.compose.runtime.SideEffect
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.data.model.LibraryMedia
import app.reelstack.test.TestFixtures
import app.reelstack.ui.ReelstackUiState
import app.reelstack.ui.julekalender.JulekalenderPage
import app.reelstack.ui.julekalender.JulekalenderSheetContent
import app.reelstack.ui.julekalender.TestDate
import app.reelstack.ui.julekalender.testCalendar
import app.reelstack.ui.theme.LocalMotionEnabled
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The advent calendar inside the child shell: its row on the kids home, the page, and playback that stays in kids mode. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "b+nn-w960dp-h540dp-television-xhdpi", application = app.reelstack.SheetTestApplication::class)
class KidsJulekalenderTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun kidsSeeTheirRowAndOpenTheCalendar() {
        val calendar = testCalendar()
        var opened: String? = null
        rule.setContent {
            ReelstackTheme {
                KidsHomeScreen(
                    keepWatching = emptyList(),
                    yourShows = listOf(TestFixtures.sampleMedia(id = "show-1", title = "Pippi")),
                    julekalendrar = listOf(calendar), julekalenderDate = TestDate,
                    onJulekalender = { opened = it },
                    onPlay = {},
                )
            }
        }
        rule.onNodeWithTag("kids-julekalender").assertIsDisplayed()
        rule.onNodeWithText("Dagens luker").assertIsDisplayed()
        rule.onNodeWithTag("dagens-luke-${calendar.key.id}").performClick()
        assertEquals(calendar.key.id, opened)
    }

    @Test fun noRowOutsideAdvent() {
        rule.setContent {
            ReelstackTheme {
                KidsHomeScreen(
                    keepWatching = emptyList(),
                    yourShows = listOf(TestFixtures.sampleMedia(id = "show-1", title = "Pippi")),
                    julekalendrar = listOf(testCalendar()), julekalenderDate = null,
                    onPlay = {},
                )
            }
        }
        rule.onNodeWithTag("kids-julekalender").assertDoesNotExist()
    }

    @Test fun longPressOnALockedDoorOnlyShakesForKids() {
        val played = mutableListOf<LibraryMedia>()
        rule.setContent {
            val input = LocalInputModeManager.current
            SideEffect { input.requestInputMode(InputMode.Keyboard) }
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    JulekalenderPage(testCalendar(), TestDate, kids = true, onPlay = { played += it }, onBack = {})
                }
            }
        }
        rule.waitUntil(3_000) { runCatching { rule.onNodeWithTag("luke-7").assertIsFocused() }.isSuccess }
        repeat(2) { rule.onRoot().performKeyInput { keyDown(Key.DirectionRight); keyUp(Key.DirectionRight) }; rule.waitForIdle() }
        rule.onRoot().performKeyInput { keyDown(Key.DirectionCenter); advanceEventTime(1_000); keyUp(Key.DirectionCenter) }
        rule.waitForIdle()
        rule.onNodeWithText("Opne likevel").assertDoesNotExist()
        rule.onNodeWithText("Opne luke 9 no?").assertDoesNotExist()
        assertTrue(played.isEmpty())
        rule.onNodeWithTag("julekalender-message").assertIsDisplayed()
    }

    @Test fun kidsPlaybackUsesKidsMode() {
        val calendar = testCalendar()
        rule.setContent {
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    JulekalenderSheetContent(
                        ReelstackUiState(julekalendrar = listOf(calendar), isKidMode = true), calendar.key.id, TestDate, {}, {})
                }
            }
        }
        rule.waitUntil(3_000) { runCatching { rule.onNodeWithTag("luke-3").assertIsDisplayed() }.isSuccess }
        rule.onNodeWithTag("luke-3").performClick()
        rule.waitUntil(5_000) { shadowOf(rule.activity).peekNextStartedActivity() != null }
        val intent: Intent = shadowOf(rule.activity).nextStartedActivity
        assertTrue(intent.getBooleanExtra("kids_mode", false))
        assertEquals("remote3", intent.getStringExtra("jellyfin_item_id"))
    }

    @Test fun theKidsCardUsesTheKidsFocusAndTheAdultCardDoesNot() {
        val calendar = testCalendar()
        rule.setContent {
            val input = LocalInputModeManager.current
            SideEffect { input.requestInputMode(InputMode.Keyboard) }
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) { androidx.compose.foundation.layout.Row {
                    app.reelstack.ui.julekalender.DagensLukeCard(calendar, TestDate, {}, androidx.compose.ui.Modifier, kids = true)
                    app.reelstack.ui.julekalender.DagensLukeCard(testCalendar(seriesId = "other"), TestDate, {}, androidx.compose.ui.Modifier)
                } }
            }
        }
        rule.onNodeWithTag("kids-focus-ring", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("dagens-luke-${calendar.key.id}").requestFocus()
        rule.waitForIdle()
        rule.onNodeWithTag("kids-focus-ring", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("dagens-luke-JELLYFIN:other:1").requestFocus()
        rule.waitForIdle()
        rule.onNodeWithTag("kids-focus-ring", useUnmergedTree = true).assertDoesNotExist()
    }
}

/** The same row on a phone. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "b+nn-w390dp-h844dp-xhdpi", application = app.reelstack.SheetTestApplication::class)
class KidsJulekalenderPhoneTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun kidsSeeTheirRowOnAPhone() {
        val calendar = testCalendar()
        rule.setContent {
            ReelstackTheme {
                KidsHomeScreen(
                    keepWatching = emptyList(),
                    yourShows = listOf(TestFixtures.sampleMedia(id = "show-1", title = "Pippi")),
                    julekalendrar = listOf(calendar), julekalenderDate = TestDate,
                    onPlay = {},
                )
            }
        }
        rule.onNodeWithTag("kids-julekalender").assertIsDisplayed()
        rule.onNodeWithTag("dagens-luke-${calendar.key.id}").assertIsDisplayed()
    }
}
