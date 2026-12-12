package app.reelstack.data.repository

import android.content.Context
import app.reelstack.R
import app.reelstack.data.model.*
import app.reelstack.player.PlayableItem
import app.reelstack.player.playbackNearEnd
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.*

/** A small account-scoped journal. Server latency must not erase progress from this device. */
/** How many dismissed next episodes an account remembers. */
private const val MaxDismissed = 200

class LocalPlaybackStore(
    context: Context,
    private val onForget: (ServiceConnection, String) -> Unit = { _, _ -> },
) {
    /** Do not turn the first play event at position zero into a visible local resume item. */
    private val minimumResumePositionMs = 10_000L
    private val prefs = context.getSharedPreferences("local_playback", Context.MODE_PRIVATE)
    private val revision = MutableStateFlow(0L)
    val changes = revision.asStateFlow()
    private fun key(c: ServiceConnection) = MediaSnapshotStore.fingerprint(listOf(c))

    @Synchronized fun record(c: ServiceConnection, item: PlayableItem, position: Long, duration: Long, completed: Boolean): String? {
        if (c.token.isBlank() || item.id.isBlank() || duration <= 0) return null
        // A first start is invisible, but a rewind to the beginning must replace older progress.
        if (!completed && position < minimumResumePositionMs && entries(c).none { it.text("id") == item.id }) return null
        val now = System.currentTimeMillis()
        val journalId = java.util.UUID.randomUUID().toString()
        val entry = buildJsonObject {
            put("id", item.id); put("title", item.title); put("subtitle", item.subtitle); put("type", item.type)
            put("art", item.artworkUrl); put("logo", item.logoUrl); put("series", item.seriesId)
            put("season", item.season); put("episode", item.episode)
            put("position", position.coerceIn(0, duration)); put("duration", duration)
            put("updated", now); put("completed", completed)
            put("journalId", journalId)
        }
        val rows = (listOf(entry) + entries(c).filter { it.text("id") != item.id }).take(20)
        // apply updates the in-process value immediately and serialises disk writes in order.
        prefs.edit().putString(key(c), JsonArray(rows).toString()).apply()
        revision.value++
        return journalId
    }

    /** Only acknowledge this exact record: a delayed report must not overwrite a newer seek or rewatch. */
    @Synchronized fun confirm(c: ServiceConnection, itemId: String, journalId: String, positionMs: Long, played: Boolean) {
        val rows = entries(c)
        val row = rows.firstOrNull { it.text("id") == itemId && it.text("journalId") == journalId } ?: return
        val confirmed = JsonObject(row + mapOf(
            "position" to JsonPrimitive(if (played) 0L else positionMs.coerceAtLeast(0)),
            "completed" to JsonPrimitive(played), "serverConfirmed" to JsonPrimitive(true),
        ))
        prefs.edit().putString(key(c), JsonArray(rows.map { if (it === row) confirmed else it }).toString()).apply()
        revision.value++
    }

    @Synchronized private fun entries(c: ServiceConnection): List<JsonObject> {
        if (c.token.isBlank()) return emptyList()
        val cutoff = System.currentTimeMillis() - 24 * 60 * 60_000L
        return runCatching { Json.parseToJsonElement(prefs.getString(key(c), "[]")!!).jsonArray
            .mapNotNull { it as? JsonObject }.filter { it.number("updated") >= cutoff } }.getOrDefault(emptyList())
    }

    fun resume(c: ServiceConnection, item: PlayableItem, fromServer: Boolean = false): PlayableItem {
        if (fromServer) retireConfirmed(c, item.id)
        val row = entries(c).firstOrNull { it.text("id") == item.id } ?: return item
        if ((item.lastPlayedEpochMillis ?: 0) > row.number("updated")) return item
        return item.copy(resumeMs = if (row.done()) 0 else row.number("position"), played = row.done())
    }

    fun merge(c: ServiceConnection, server: List<LibraryMedia>, fromServer: Boolean = false): List<LibraryMedia> {
        if (fromServer) retireConfirmed(c)
        val result = server.toMutableList()
        for (row in entries(c)) {
            val id = "${c.kind.name.lowercase(java.util.Locale.ROOT)}-${row.text("id")}"
            val existing = result.firstOrNull { it.source == c.kind && it.id == id }
            if ((existing?.lastActivityEpochMillis ?: 0) > row.number("updated")) continue
            result.removeAll { it.source == c.kind && it.id == id }
            if (row.done() || row.number("position") < minimumResumePositionMs) continue
            val media = existing ?: LibraryMedia(id, row.text("title").orEmpty(), row.text("subtitle").orEmpty(),
                artworkRes = R.drawable.media_placeholder, source = c.kind, remoteId = row.text("id"),
                artworkUrl = row.text("art"), logoUrl = row.text("logo"), mediaType = row.text("type").orEmpty(),
                seriesId = row.text("series"), season = row.text("season")?.toIntOrNull(), episode = row.text("episode")?.toIntOrNull())
            result += media.copy(progress = (row.number("position").toFloat() / row.number("duration").coerceAtLeast(1)).coerceIn(0f, 1f),
                runtimeMinutes = (row.number("duration") / 60_000).toInt(), played = false,
                lastActivityEpochMillis = row.number("updated"))
        }
        return result.sortedByDescending { it.lastActivityEpochMillis ?: Long.MIN_VALUE }
    }

    fun nextUp(c: ServiceConnection, server: List<LibraryMedia>, fromServer: Boolean = false): List<LibraryMedia> {
        if (fromServer) retireConfirmed(c)
        val recent = entries(c).associateBy { "${c.kind.name.lowercase(java.util.Locale.ROOT)}-${it.text("id")}" }
        return withoutDismissed(c, server).filter { item ->
            val row = recent[item.id]
            item.source != c.kind || row == null || (item.lastActivityEpochMillis ?: 0) > row.number("updated") ||
                row.text("serverConfirmed") == "true" && row.number("position") == 0L && !row.done()
        }
    }

    /** Acknowledged records bridge cache/latency only until the next successful server read.
     * LastPlayedDate and device clocks cannot reliably order a seek from another device.
     * Retiring the record also prevents later cache merges from reviving the old position. */
    @Synchronized private fun retireConfirmed(c: ServiceConnection, itemId: String? = null) {
        val rows = entries(c)
        val pending = rows.filterNot { it.text("serverConfirmed") == "true" && (itemId == null || it.text("id") == itemId) }
        if (pending.size == rows.size) return
        prefs.edit().putString(key(c), JsonArray(pending).toString()).apply()
        revision.value++
    }

    @Synchronized fun clear() { prefs.edit().clear().apply(); revision.value++ }

    /**
     * A next episode taken out of «Hald fram». Jellyfin and Emby have no way to hide one (only a started
     * episode has a position to clear), so the account remembers it here. It shows again once it is started,
     * and a later episode taking its place is not affected. The last [MaxDismissed] are kept.
     */
    @Synchronized fun dismissNextUp(c: ServiceConnection, remoteId: String) {
        val kept = (dismissed(c) - remoteId).toList().takeLast(MaxDismissed - 1) + remoteId
        prefs.edit().putString(dismissedKey(c), JsonArray(kept.map { JsonPrimitive(it) }).toString()).apply()
        revision.value++
    }

    /** [items] without the unstarted next episodes this account has taken out of «Hald fram». */
    fun withoutDismissed(c: ServiceConnection, items: List<LibraryMedia>): List<LibraryMedia> {
        val gone = dismissed(c)
        if (gone.isEmpty()) return items
        return items.filterNot { it.source == c.kind && it.remoteId in gone && (it.progress ?: 0f) <= 0f }
    }

    @Synchronized private fun dismissed(c: ServiceConnection): LinkedHashSet<String> =
        runCatching { Json.parseToJsonElement(prefs.getString(dismissedKey(c), "[]")!!).jsonArray
            .mapNotNullTo(LinkedHashSet()) { (it as? JsonPrimitive)?.contentOrNull } }.getOrDefault(LinkedHashSet())

    private fun dismissedKey(c: ServiceConnection) = "dismissed_next_up:" + key(c)
    @Synchronized fun forget(c: ServiceConnection, id: String, includeEpisodes: Boolean = false) {
        val (removed, kept) = entries(c).partition { it.text("id") == id || includeEpisodes && it.text("series") == id }
        (setOf(id) + removed.mapNotNull { it.text("id") }).forEach { onForget(c, it) }
        prefs.edit().putString(key(c), JsonArray(kept).toString()).apply()
        revision.value++
    }
    private fun JsonObject.text(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.number(key: String) = text(key)?.toLongOrNull() ?: 0L
    // Also normalise old journals, so an upgrade removes previously stuck end-of-episode entries.
    private fun JsonObject.done() = text("completed") == "true" ||
        text("serverConfirmed") != "true" && playbackNearEnd(number("position"), number("duration"))
}
