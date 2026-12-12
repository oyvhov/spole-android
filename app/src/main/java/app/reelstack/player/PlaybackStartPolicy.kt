package app.reelstack.player

/**
 * Null means ask. Positions always come from the authenticated Jellyfin user's item.
 *
 * A title that is marked as watched and has a position again is being watched again: the server clears the position
 * when it marks a title watched, so a later one is new. It resumed from the start all the same, under a button that
 * said «Hald fram · 12 min att» (the Shield, 2026-12-11, a film at 88 %). Only a position in the last tenth, where
 * the server itself calls the title finished, or one with no length to measure against, still starts over.
 */
internal fun playbackStartPosition(resumeMs: Long, durationMs: Long, played: Boolean, autoResume: Boolean): Long? {
    val finished = watchedThrough(resumeMs, durationMs, played)
    val position = if (finished || resumeMs < 0 || durationMs > 0 && resumeMs >= durationMs) 0 else resumeMs
    return if (position > 0 && !autoResume) null else position
}

/**
 * A title marked watched whose saved position is in its last tenth, or unknown against its length: seen to the end.
 * One marked watched with a position earlier than that is being watched again, and that position is kept.
 */
internal fun watchedThrough(resumeMs: Long, durationMs: Long, played: Boolean): Boolean =
    played && (durationMs <= 0 || resumeMs >= durationMs / 10 * 9)
