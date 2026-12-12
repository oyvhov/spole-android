package app.reelstack.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A next episode taken out of «Hald fram» stays out on this account until it is started or replaced. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class DismissedNextUpTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val emby = ServiceConnection(ServiceKind.EMBY, "Emby", "https://emby.test", "token", "first-user")
    private val other = ServiceConnection(ServiceKind.EMBY, "Emby", "https://emby.test", "token", "second-user")
    private fun store() = LocalPlaybackStore(context)
    private fun episode(remoteId: String, progress: Float? = null) =
        LibraryMedia("emby-$remoteId", "Julekongen", "", progress = progress, artworkRes = 0, source = ServiceKind.EMBY, remoteId = remoteId)

    @Before fun reset() { store().clear() }

    @Test fun aDismissedNextEpisodeIsLeftOut() {
        store().dismissNextUp(emby, "e22")
        val shown = store().nextUp(emby, listOf(episode("e22"), episode("x1")))
        assertEquals(listOf("emby-x1"), shown.map { it.id })
    }

    @Test fun theNextEpisodeAfterItShowsAgain() {
        store().dismissNextUp(emby, "e22")
        assertEquals(listOf("emby-e23"), store().nextUp(emby, listOf(episode("e23"))).map { it.id })
    }

    @Test fun aStartedEpisodeIsNeverHidden() {
        store().dismissNextUp(emby, "e22")
        assertEquals(listOf("emby-e22"), store().withoutDismissed(emby, listOf(episode("e22", progress = 0.3f))).map { it.id })
    }

    @Test fun anotherAccountIsNotAffected() {
        store().dismissNextUp(emby, "e22")
        assertEquals(listOf("emby-e22"), store().withoutDismissed(other, listOf(episode("e22"))).map { it.id })
    }
}
