package app.reelstack.ui.julekalender

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.ui.theme.LocalMotionEnabled
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** On a phone the doors stand four to a row, six rows down. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "b+nn-w411dp-h891dp-xxhdpi", application = app.reelstack.SheetTestApplication::class)
class JulekalenderPagePhoneTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun phoneGridHasFourColumns() {
        rule.setContent {
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    JulekalenderPage(testCalendar(), TestDate, kids = false, onPlay = {}, onBack = {})
                }
            }
        }
        rule.waitForIdle()
        fun bounds(n: Int) = rule.onNodeWithTag("luke-$n").fetchSemanticsNode().boundsInRoot
        val one = bounds(1)
        val two = bounds(2)
        val five = bounds(5)
        assertTrue("door 2 stands beside door 1", abs(two.top - one.top) < 2f && two.left > one.right - 2f)
        assertTrue("door 5 stands under door 1", five.top >= one.bottom - 2f && abs(five.left - one.left) < 2f)
    }

    @Test fun aTapRightAfterOpeningStaysOnTheTappedDoor() {
        rule.setContent {
            ReelstackTheme {
                CompositionLocalProvider(LocalMotionEnabled provides false) {
                    JulekalenderPage(testCalendar(), TestDate, kids = false, onPlay = {}, onBack = {})
                }
            }
        }
        rule.onNodeWithTag("luke-3").performClick()
        // Well past the television's 800 ms guard: nothing pulls focus back to today's door (7).
        rule.mainClock.advanceTimeBy(1_500)
        rule.waitForIdle()
        rule.onNodeWithText("OPNA").assertExists()
        rule.onNodeWithText("Luke 3").assertExists()
    }
}
