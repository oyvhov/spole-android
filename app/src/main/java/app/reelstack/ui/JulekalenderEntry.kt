package app.reelstack.ui

import app.reelstack.data.julekalender.Julekalender
import app.reelstack.data.model.ServiceKind

/**
 * The calendar a series' detail page should offer, if the series holds one.
 *
 * Prefers the season picked in [ReelstackUiState.seriesBrowse] when that browse belongs to the
 * same series, otherwise the first calendar of the series.
 */
fun julekalenderFor(state: ReelstackUiState, seriesId: String?, source: ServiceKind?): Julekalender? {
    if (seriesId.isNullOrBlank() || source == null) return null
    val own = state.julekalendrar.filter { it.key.source == source && it.key.seriesId == seriesId }
    if (own.isEmpty()) return null
    val browse = state.seriesBrowse
    val selected = if (browse.seriesId == seriesId) {
        browse.seasons.firstOrNull { it.id == browse.selectedSeasonId || it.remoteId == browse.selectedSeasonId }?.season
    } else null
    return own.firstOrNull { it.key.season == selected } ?: own.first()
}
