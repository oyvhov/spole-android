package app.reelstack.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.ui.components.softScrollEdges
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The tablet's share of the calm design: the television's menu, and lists that fade where they run on. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-xhdpi", application = app.reelstack.SheetTestApplication::class)
class TabletCalmTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun aTabletsMenuCarriesSearchAndProfileWithSettingsFixedAboveThem() {
        var searched = 0
        var switched = 0
        rule.setContent { ReelstackTheme {
            AppNavigationRail(AppTab.HOME, {}, expanded = true, shortcuts = (1..24).map { "id-$it" to "Bibliotek $it" },
                onSearch = { searched++ }, profile = RailProfile("Maya", { Box(Modifier.size(28.dp)) }) { switched++ },
                modifier = Modifier.height(800.dp))
        } }
        // However many libraries are pinned, the way to Settings and to another profile never scrolls away.
        rule.onNodeWithTag("wide-tab-SETTINGS").assertIsDisplayed()
        rule.onNodeWithTag("wide-profile").assertIsDisplayed().performClick()
        rule.onNodeWithTag("wide-search").assertIsDisplayed().performClick()
        val search = rule.onNodeWithTag("wide-search").getUnclippedBoundsInRoot()
        val home = rule.onNodeWithTag("wide-tab-HOME").getUnclippedBoundsInRoot()
        val settings = rule.onNodeWithTag("wide-tab-SETTINGS").getUnclippedBoundsInRoot()
        val profile = rule.onNodeWithTag("wide-profile").getUnclippedBoundsInRoot()
        assertTrue("search stands first", search.bottom <= home.top)
        assertTrue("settings stands over the profile", settings.bottom <= profile.top)
        rule.runOnIdle { assertEquals(1, searched); assertEquals(1, switched) }
    }

    @Test fun aListFadesOnlyAtAnEdgeItRunsPast() {
        lateinit var state: androidx.compose.foundation.ScrollState
        rule.setContent {
            state = rememberScrollState()
            Box(Modifier.size(100.dp, 200.dp).background(Color.Black).testTag("list")) {
                Column(Modifier.softScrollEdges(state).verticalScroll(state)) {
                    Box(Modifier.size(100.dp, 600.dp).background(Color.White))
                }
            }
        }
        fun light(atTop: Boolean): Float {
            val box = rule.onNodeWithTag("list").fetchSemanticsNode().boundsInRoot
            val image = rule.runOnIdle { drawnContent(rule.activity) }
            return android.graphics.Color.red(image.getPixel(box.center.x.toInt(),
                (if (atTop) box.top + 1 else box.bottom - 2).toInt())) / 255f
        }
        assertTrue("nothing is above the start, so it is whole", light(atTop = true) > .95f)
        assertTrue("more lies below, so it fades there", light(atTop = false) < .2f)
        rule.runOnIdle { state.dispatchRawDelta(100_000f) }
        assertTrue("scrolled past, the top fades", light(atTop = true) < .2f)
        assertTrue("and the end is whole", light(atTop = false) > .95f)
    }
}
