package app.reelstack.player

import android.os.Looper
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.data.model.ServiceKind
import app.reelstack.ui.theme.ReelstackTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A player that does nothing but let a test say when the first video frame has been drawn. */
private class SilentPlayer : ForwardingPlayer(object : SimpleBasePlayer(Looper.getMainLooper()) {
    override fun getState(): State = State.Builder().build()
}) {
    private val listeners = mutableListOf<Player.Listener>()
    override fun addListener(listener: Player.Listener) { listeners += listener }
    override fun removeListener(listener: Player.Listener) { listeners -= listener }
    fun drawFirstFrame() = listeners.toList().forEach { it.onRenderedFirstFrame() }
    val listenerCount get() = listeners.size
}

/** The picture that holds the screen between the calendar door and the first frame of the episode. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = app.reelstack.SheetTestApplication::class)
class PlayerIntroTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private fun screen(player: Player, intro: String?) = rule.setContent { ReelstackTheme {
        PlayerScreen(PlayerScreenState(title = "Episode 7", busy = true), player, {}, {}, {}, {}, {}, {}, {}, {}, {}, {},
            isTelevision = false, introArtworkUrl = intro, introSource = ServiceKind.JELLYFIN)
    } }

    @Test fun walkHoldsTheStillUntilFirstFrame() {
        val player = SilentPlayer()
        screen(player, "http://localhost/Items/ep7/Images/Primary")
        rule.waitForIdle()
        rule.onNodeWithTag("player-intro").assertExists()
        rule.onAllNodes(hasTestTag("player-controls")).assertCountEquals(0)

        rule.runOnUiThread { player.drawFirstFrame() }
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        rule.onAllNodes(hasTestTag("player-intro")).assertCountEquals(0)
        rule.onNodeWithTag("player-controls").assertExists()
    }

    @Test fun withoutAnIntroPictureNothingChanges() {
        val player = SilentPlayer()
        screen(player, null)
        rule.waitForIdle()
        rule.onAllNodes(hasTestTag("player-intro")).assertCountEquals(0)
        rule.onNodeWithTag("player-controls").assertExists()
    }
}
