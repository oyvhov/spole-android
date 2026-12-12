package app.reelstack.data.julekalender

import app.reelstack.data.model.ServiceConnection
import app.reelstack.data.repository.MediaSnapshotStore
import java.time.LocalDate

/**
 * A short, process-wide memory of the calendars one account found, so Home and Stova (which asks on every
 * row query) do not rediscover them from the server each time. Keyed by the account's fingerprint and the
 * date; an answer lives five minutes. A failed fetch is never stored.
 */
class JulekalenderCache(private val clock: () -> Long = System::currentTimeMillis) {

    private class Entry(val at: Long, val calendars: List<Julekalender>)

    private val entries = HashMap<String, Entry>()

    private fun key(connection: ServiceConnection, date: LocalDate) =
        MediaSnapshotStore.fingerprint(listOf(connection)) + "|" + date

    /**
     * The cached calendars of [connection] for [date], else [fetch]'s answer, which is then kept.
     * [force] skips the read but still stores the fresh answer. [fetch] may throw; nothing is stored then.
     */
    fun getOrFetch(connection: ServiceConnection, date: LocalDate, force: Boolean = false, fetch: () -> List<Julekalender>): List<Julekalender> {
        val key = key(connection, date)
        val now = clock()
        if (!force) synchronized(entries) { entries[key]?.takeIf { now - it.at in 0 until TTL_MS } }?.let { return it.calendars }
        val fresh = fetch()
        synchronized(entries) { entries[key] = Entry(clock(), fresh) }
        return fresh
    }

    /**
     * Forgets every answer. Spole calls this when it comes back to the front (from its player, say): what was
     * watched meanwhile changes the doors, and Stova's next question must not get the answer from before it.
     */
    fun clear() {
        synchronized(entries) { entries.clear() }
    }

    companion object {
        const val TTL_MS = 5 * 60 * 1000L

        /** The one Home, the calendar sheet and Stova's rows share. */
        val shared = JulekalenderCache()
    }
}
