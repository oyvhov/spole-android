package app.reelstack.ui

import android.content.Context
import app.reelstack.R
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.ServiceConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Owns watched, favourite, and continue-watching writes for the current session. Created and retired by ReelstackFeatures. */
internal class MediaActionsCoordinator(
    private val _uiState: SessionUiState,
    private val operationScope: CoroutineScope,
    private val appContext: Context,
    private val localPlaybackStore: app.reelstack.data.repository.LocalPlaybackStore,
    private val mediaSyncRepository: app.reelstack.data.repository.MediaSyncRepository,
    private val invalidateLibraryPages: (ServiceConnection) -> Unit,
    private val refreshWatchedSeries: (ServiceConnection, String, Boolean) -> Unit,
    private val ioDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.IO,
) {
    fun hideFromResume(id: String) {
        writeMediaState(id) { connection, media ->
            mediaSyncRepository.clearResume(connection, media)
            media.remoteId?.let { localPlaybackStore.dismissNextUp(connection, it) }
        }
    }

    fun setMediaFavourite(id: String, favourite: Boolean) {
        writeMediaState(id, favourite = favourite, removeFromResume = false) { connection, media ->
            mediaSyncRepository.setFavourite(connection, media, favourite)
        }
    }

    /** Marking something watched also takes it off the resume shelf, the way finishing it would. */
    fun setMediaPlayed(id: String, played: Boolean) {
        writeMediaState(id, played = played, removeFromResume = played) { connection, media ->
            mediaSyncRepository.setPlayed(connection, media, played)
        }
    }

    fun clearMediaActionError() {
        if (_uiState.value.mediaActionError != null) _uiState.update { it.copy(mediaActionError = null) }
    }

    private fun writeMediaState(
        id: String,
        favourite: Boolean? = null,
        played: Boolean? = null,
        removeFromResume: Boolean = true,
        write: (ServiceConnection, LibraryMedia) -> Unit,
    ) {
        val state = _uiState.value
        if (!_uiState.isCurrent || state.contentDetails?.let { it.key == id && it.updating } == true) return
        val media = mediaActionTarget(state, id)
        if (media == null) {
            _uiState.update { it.copy(mediaActionError = appContext.getString(R.string.library_action_failed)) }
            return
        }
        val connection = state.connections.firstOrNull {
            it.kind == media.source && it.baseUrl.isNotBlank() && it.token.isNotBlank()
        }
        val remoteId = media.remoteId
        if (connection == null || remoteId.isNullOrBlank()) {
            _uiState.update { it.copy(mediaActionError = appContext.getString(R.string.library_action_failed)) }
            return
        }
        _uiState.update { current ->
            current.copy(
                mediaActionError = null,
                contentDetails = current.contentDetails?.takeIf { it.key == id }?.copy(updating = true)
                    ?: current.contentDetails,
            )
        }
        operationScope.launch {
            val result = runCatching { withContext(ioDispatcher) { write(connection, media) } }
            if (!_uiState.isCurrent || _uiState.value.activeProfileId != state.activeProfileId || _uiState.value.connections.none {
                it.kind == connection.kind && it.baseUrl == connection.baseUrl && it.token == connection.token && it.userId == connection.userId
            }) return@launch
            if (result.isFailure) {
                _uiState.update { current ->
                    current.copy(
                        mediaActionError = appContext.getString(R.string.library_action_failed),
                        contentDetails = current.contentDetails?.takeIf { it.key == id }?.copy(updating = false)
                            ?: current.contentDetails,
                    )
                }
                return@launch
            }
            val wholeSeries = played != null && media.mediaType.equals("Series", true)
            val resetProgress = removeFromResume || wholeSeries
            if (played != null || removeFromResume) localPlaybackStore.forget(connection, remoteId, includeEpisodes = wholeSeries)
            invalidateLibraryPages(connection)
            fun matches(itemId: String?, seriesId: String?, available: Boolean) =
                itemId == remoteId || wholeSeries && available && seriesId == remoteId
            fun affected(entry: LibraryMedia) =
                entry.source == media.source && matches(entry.remoteId, entry.seriesId, entry.available)
            fun update(list: List<LibraryMedia>) = list.map { entry ->
                if (!affected(entry)) entry
                else entry.copy(favourite = favourite ?: entry.favourite, played = played ?: entry.played,
                    progress = if (resetProgress) 0f else entry.progress,
                    unplayedItemCount = if (played == true) 0 else if (played == false) null else entry.unplayedItemCount)
            }
            _uiState.update { current ->
                val drop: (List<LibraryMedia>) -> List<LibraryMedia> =
                    if (resetProgress) { list -> list.filterNot(::affected) } else ::update
                // A whole series marked loses its next episodes; a card taken out of «Hald fram» goes too.
                fun nextUp(list: List<LibraryMedia>) = when {
                    wholeSeries -> list.filterNot(::affected)
                    removeFromResume && played == null -> drop(list)
                    else -> update(list)
                }
                current.copy(
                    resume = drop(current.resume),
                    nextUp = nextUp(current.nextUp),
                    recentMovies = update(current.recentMovies),
                    recentSeries = update(current.recentSeries),
                    favourites = update(current.favourites).filter { it.favourite },
                    librarySearchResults = update(current.librarySearchResults),
                    libraryDetailMedia = current.libraryDetailMedia?.let { update(listOf(it)).single() },
                    libraryPeeks = current.libraryPeeks.mapValues { update(it.value) },
                    homeShelfMedia = current.homeShelfMedia.mapValues { update(it.value) },
                    libraryEntries = if (current.librarySource != media.source) current.libraryEntries else current.libraryEntries.map { entry ->
                        if (!matches(entry.id, entry.seriesId, entry.available)) entry else entry.copy(favourite = favourite ?: entry.favourite,
                            played = played ?: entry.played, progress = if (resetProgress) 0f else entry.progress,
                            unplayedItemCount = if (played == true) 0 else if (played == false) null else entry.unplayedItemCount)
                    },
                    globalSearch = current.globalSearch.copy(libraryResults = update(current.globalSearch.libraryResults)),
                    libraryShelves = current.libraryShelves.copy(
                        resume = drop(current.libraryShelves.resume),
                        nextUp = nextUp(current.libraryShelves.nextUp),
                    ),
                    contentDetails = current.contentDetails?.takeIf { it.key == id }?.copy(
                        favourite = favourite ?: current.contentDetails.favourite,
                        played = played ?: current.contentDetails.played,
                        progress = if (wholeSeries) 0f else current.contentDetails.progress,
                        remainingMinutes = if (wholeSeries) null else current.contentDetails.remainingMinutes,
                        updating = false,
                    ) ?: current.contentDetails,
                )
            }
            if (wholeSeries) refreshWatchedSeries(connection, remoteId, requireNotNull(played))
        }
    }
}
