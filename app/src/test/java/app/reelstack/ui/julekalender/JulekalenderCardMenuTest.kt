package app.reelstack.ui.julekalender

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "b+nn-w960dp-h540dp-television-xhdpi", application = app.reelstack.SheetTestApplication::class)
class JulekalenderCardMenuTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun oneLongPressOpensOneMenu() {
        val calendar = testCalendar()
        var opened = 0
        rule.setContent {
            ReelstackTheme {
                DagensLukeCard(calendar, TestDate, { opened++ }, onRemoveFromContinue = {}, onHide = {})
            }
        }
        rule.onNodeWithTag("dagens-luke-${calendar.key.id}").performTouchInput { longClick() }
        rule.waitForIdle()
        assertEquals(1, rule.onAllNodesWithTag("julekalender-hide").fetchSemanticsNodes().size)
        assertEquals(0, opened)
    }
}
