package app.reelstack.ui.julekalender

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockedDoorsTest {
    @Test fun theDoorsPastTodayAreNamedByTheServersEpisodeId() {
        // 7 December: door 7 is today's, 8 to 24 are locked.
        val locked = lockedDoors(testCalendar(), TestDate)
        assertEquals((8..24).associateBy { "remote$it" }, locked)
    }

    @Test fun outsideAdventNoDoorIsLocked() {
        assertEquals(emptyMap<String, Int>(), lockedDoors(testCalendar(), TestDate.withDayOfMonth(26)))
    }

    @Test fun aFutureDoorWithoutAnEpisodeHasNoEarlyPlayAction() {
        val future = testCalendar().doors[7]
        val waiting = future.copy(episode = null)
        assertFalse(doorMenuHasItems(waiting, canRemove = false, canUnhide = false))
        assertFalse(doorMenuHasItems(future.copy(episode = future.episode!!.copy(available = false)), false, false))
        assertTrue(doorMenuHasItems(waiting, canRemove = true, canUnhide = false))
    }
}
