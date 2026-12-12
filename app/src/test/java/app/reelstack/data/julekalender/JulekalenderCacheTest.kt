package app.reelstack.data.julekalender

import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.model.ServiceKind
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** The calendars Stova gets live five minutes, unless Spole came back from watching something meanwhile. */
class JulekalenderCacheTest {
    private val connection = ServiceConnection(ServiceKind.JELLYFIN, "Test", "https://media.example", "token", userId = "me")
    private val date = LocalDate.of(2026, 12, 7)

    @Test fun anAnswerLivesUntilSpoleComesBackAndClearsIt() {
        var now = 0L
        val cache = JulekalenderCache { now }
        var fetches = 0
        fun ask() = cache.getOrFetch(connection, date) { fetches++; emptyList() }
        ask(); now += 60_000; ask()
        assertEquals(1, fetches)
        cache.clear()
        ask()
        assertEquals(2, fetches)
    }
}
