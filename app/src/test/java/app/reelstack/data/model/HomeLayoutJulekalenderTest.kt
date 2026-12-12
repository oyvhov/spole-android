package app.reelstack.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutJulekalenderTest {
    private val calendar = HomeRowKey(HomeRowKind.JULEKALENDER)
    private val jellyfinContinue = HomeRowKey(HomeRowKind.CONTINUE_WATCHING, ServiceKind.JELLYFIN)
    private val embyContinue = HomeRowKey(HomeRowKind.CONTINUE_WATCHING, ServiceKind.EMBY)

    @Test fun theDefaultPutsTheRowRightAfterContinueWatching() {
        assertEquals(listOf(jellyfinContinue, embyContinue, calendar), HomeLayout.DEFAULT.order.take(3))
    }

    @Test fun oldLayoutsGainTheRowAfterContinueWatching() {
        val old = HomeLayout.DEFAULT.order.filterNot { it == calendar }
        val saved = HomeLayout(old).encode()
        val decoded = HomeLayout.decode(saved)!!
        val at = decoded.order.indexOf(calendar)
        assertEquals(decoded.order.indexOf(embyContinue) + 1, at)
        assertTrue(decoded.isVisible(calendar))
    }

    @Test fun theKeyParsesWithoutAServer() {
        assertEquals(calendar, HomeRowKey.parse(calendar.id))
        assertNotNull(HomeRowKey.parse("JULEKALENDER"))
        assertEquals(null, HomeRowKey.parse("JULEKALENDER:JELLYFIN"))
    }
}
