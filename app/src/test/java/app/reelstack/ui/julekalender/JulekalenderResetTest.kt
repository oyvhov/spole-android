package app.reelstack.ui.julekalender

import app.reelstack.ui.resetJulekalenderWatched
import org.junit.Assert.assertEquals
import org.junit.Test

/** The test builds' reset: watched episodes become unwatched, and every watched or begun one loses its place. */
class JulekalenderResetTest {
    @Test fun watchedAreUnplayedAndBegunLoseTheirPlace() {
        val unplayed = mutableListOf<String>()
        val cleared = mutableListOf<String>()
        val count = resetJulekalenderWatched(listOf(testCalendar(opened = 3, halfWatched = 7)),
            unplay = { unplayed += it.remoteId!! }, clearPlace = { cleared += it.remoteId!! })
        assertEquals(4, count)
        assertEquals(listOf("remote1", "remote2", "remote3"), unplayed)
        assertEquals(listOf("remote1", "remote2", "remote3", "remote7"), cleared)
    }

    @Test fun anUntouchedCalendarIsLeftAlone() {
        var calls = 0
        assertEquals(0, resetJulekalenderWatched(listOf(testCalendar(opened = 0)), { calls++ }, { calls++ }))
        assertEquals(0, calls)
    }
}
