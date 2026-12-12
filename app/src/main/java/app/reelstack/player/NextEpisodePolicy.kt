package app.reelstack.player

/** Unknown runtimes never produce an early offer. Dismissal lasts for this episode. */
internal fun shouldOfferNextEpisode(
    hasNext: Boolean, enabled: Boolean, dismissed: Boolean, ended: Boolean,
    positionMs: Long, durationMs: Long, leadSeconds: Int,
): Boolean = hasNext && enabled && !dismissed && (ended ||
    (durationMs > 0 && positionMs > 0 && positionMs <= durationMs &&
        durationMs - positionMs <= leadSeconds.coerceIn(0, 300) * 1_000L))

internal fun PlayerScreenState.showNextEpisodeOffer(): Boolean = !busy && error == null &&
    !browsing && !awaitingResume && shouldOfferNextEpisode(nextEpisode != null,
        nextEpisodeOfferEnabled || (ended && nextEpisodeCountdown != null), nextEpisodeDismissed,
        ended, positionMs, durationMs, nextEpisodeLeadSeconds)

/** A final episode gets one clear way out, but only after the server confirmed there is no next one. */
internal fun PlayerScreenState.showSeriesFinishedOffer(): Boolean = ended && episode != null &&
    nextEpisodeResolved && nextEpisode == null && !busy && error == null && !browsing && !awaitingResume

/** The preview may appear near the credits, but automatic playback never cuts an episode short. */
internal fun PlayerScreenState.canCountDownNextEpisode(): Boolean = ended && !busy && error == null &&
    !browsing && !awaitingResume && shouldOfferNextEpisode(nextEpisode != null,
        true, nextEpisodeDismissed, ended, positionMs, durationMs,
        if (nextEpisodeOfferEnabled) nextEpisodeLeadSeconds else 0)

/**
 * Set when a player is opened from an advent calendar during advent: the highest door that may be opened today.
 * Next-episode autoplay must never walk past it into a locked door. [lockedDoors] names the locked doors by the
 * server's episode id, with their door number: a server whose episode or season numbers differ from the calendar's
 * doors still cannot play one.
 */
internal data class CalendarLimit(
    val seriesId: String, val season: Int, val maxEpisode: Int, val themeKey: String = "",
    val lockedDoors: Map<String, Int> = emptyMap(),
)

/**
 * Where a calendar episode ends when autoplay may go no further: [nextDoor] opens in [inDays] days,
 * or, with [nextDoor] null, the last door has been watched. [themeKey] is the calendar's look.
 */
data class CalendarStop(val nextDoor: Int?, val inDays: Int, val themeKey: String)

/**
 * The stop for the server's answer [next] after [current] under [limit]: a locked next door, the calendar's end when nothing
 * follows, and null when there is no limit or the next episode may play.
 */
internal fun calendarStop(limit: CalendarLimit?, current: PlayableItem, next: PlayableItem?): CalendarStop? {
    if (limit == null) return null
    // Nothing after it is the calendar's end only for one of its own doors.
    if (next == null) return CalendarStop(null, 0, limit.themeKey)
        .takeIf { current.seriesId == limit.seriesId && current.season == limit.season }
    if (next.withinCalendarLimit(limit)) return null
    val door = limit.lockedDoors[next.id] ?: next.episode ?: return null
    return CalendarStop(door, (door - limit.maxEpisode).coerceAtLeast(1), limit.themeKey)
}

/** False for the next episode when it lies in the limited calendar past the last openable door; always true without a limit. */
internal fun PlayableItem.withinCalendarLimit(limit: CalendarLimit?): Boolean {
    if (limit == null) return true
    if (id in limit.lockedDoors) return false
    val number = episode ?: return true
    return !(seriesId == limit.seriesId && season == limit.season && number > limit.maxEpisode)
}
