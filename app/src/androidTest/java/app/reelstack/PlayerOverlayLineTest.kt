package app.reelstack

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.reelstack.player.PlayerScreenState
import app.reelstack.player.TvPlaybackOverlay
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The television player keeps everything under the timeline on one line, so the film keeps the rest of the picture. */
class PlayerOverlayLineTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun timeLeftAndOptionsShareOneLineUnderTheTimeline() {
        val play = FocusRequester()
        val options = FocusRequester()
        rule.setContent { ReelstackTheme { Box(Modifier.fillMaxSize().testTag("player-review")) {
            Image(painterResource(R.drawable.session_still), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            TvPlaybackOverlay(PlayerScreenState(title = "Severance", subtitle = "Helsingar frå Cold Harbor", season = 2, episode = 3,
                busy = false, playing = true, playWhenReady = true, positionMs = 1_530_000, durationMs = 3_120_000),
                true, null, play, null, {}, { _, _ -> }, null, {}, {}, options, {})
        } } }
        rule.waitForIdle()
        val timeline = rule.onNodeWithTag("player-timeline").getUnclippedBoundsInRoot()
        val left = rule.onNodeWithTag("player-time-remaining").getUnclippedBoundsInRoot()
        val optionsRow = rule.onNodeWithTag("player-options").getUnclippedBoundsInRoot()
        val leftMiddle = (left.top.value + left.bottom.value) / 2
        val optionsMiddle = (optionsRow.top.value + optionsRow.bottom.value) / 2
        assertTrue("$left / $optionsRow", kotlin.math.abs(leftMiddle - optionsMiddle) <= 1f)
        assertTrue("$left / $optionsRow", left.right <= optionsRow.left)
        assertTrue("$timeline / $optionsRow", optionsRow.top >= timeline.bottom)
        saveTvReview("osd-line", rule.onNodeWithTag("player-review").captureToImage())
    }
}
