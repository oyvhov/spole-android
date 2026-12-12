package app.reelstack.ui.julekalender

import android.app.ActivityOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import app.reelstack.R
import app.reelstack.data.julekalender.Advent
import app.reelstack.data.julekalender.JulekalenderThemes
import app.reelstack.player.JellyfinPlayerActivity
import app.reelstack.ui.ReelstackUiState
import app.reelstack.ui.components.SpoleSecondaryButton
import java.time.LocalDate

/**
 * The calendar sheet's body: the page for the calendar with [key], or the loading and failure states
 * while it is not there yet. Opening it asks for the calendars, which is a no-op when they are fresh.
 */
@Composable
internal fun JulekalenderSheetContent(
    state: ReelstackUiState,
    key: String,
    date: LocalDate,
    onLoad: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onRemoveFromContinue: (() -> Unit)? = null,
    onUnhide: (() -> Unit)? = null,
) {
    LaunchedEffect(key) { onLoad(false) }
    // Coming back from the player or another app: what was watched meanwhile changes the doors.
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        var paused = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) paused = true
            if (event == Lifecycle.Event.ON_RESUME && paused) { paused = false; onLoad(true) }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val calendar = state.julekalendrar.firstOrNull { it.key.id == key }
    val context = LocalContext.current
    if (calendar != null) {
        val seasons = remember(state.julekalendrar, calendar.key) {
            state.julekalendrar.map { it.key }
                .filter { it.source == calendar.key.source && it.seriesId == calendar.key.seriesId }
                .map { it.season }.toSet()
        }
        val seasonLabel = when {
            seasons.size < 2 -> calendar.cardSeason?.let { stringResource(R.string.media_season_number, it) }
            seasons.all { it in 1..seasons.size } ->
                stringResource(R.string.julekalender_season_of, calendar.key.season, seasons.size)
            else -> stringResource(R.string.media_season_number, calendar.key.season)
        }
        JulekalenderPage(
            calendar = calendar, date = date, kids = state.isKidMode, seasonLabel = seasonLabel,
            onPlay = { episode ->
                // The player fades in over the picture that has just filled the screen: no slide.
                val fade = ActivityOptions.makeCustomAnimation(context, android.R.anim.fade_in, 0).toBundle()
                JellyfinPlayerActivity.open(context, episode.remoteId ?: episode.id, source = calendar.key.source,
                    kidsMode = state.isKidMode, options = fade, introArtworkUrl = episode.doorPictureUrl(),
                    // During advent the next-episode offer must stop at today's door.
                    calendarSeriesId = calendar.key.seriesId.takeIf { Advent.day(date) != null },
                    calendarSeason = calendar.key.season.takeIf { Advent.day(date) != null },
                    calendarMaxEpisode = Advent.day(date), calendarTheme = calendar.themeKey,
                    calendarLockedDoors = lockedDoors(calendar, date))
            },
            onBack = onClose, modifier = modifier, onRemoveFromContinue = onRemoveFromContinue,
            hidden = calendar.key.id in state.julekalenderHidden, onUnhide = onUnhide,
        )
        return
    }
    Box(modifier.fillMaxSize().testTag("julekalender-pending"), contentAlignment = Alignment.Center) {
        if (state.julekalenderLoading) {
            CircularProgressIndicator()
        } else {
            val retry = remember { FocusRequester() }
            LaunchedEffect(Unit) { runCatching { retry.requestFocus() } }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.julekalender_load_failed))
                SpoleSecondaryButton(onClick = { onLoad(true) }, Modifier.focusRequester(retry)) {
                    Text(stringResource(R.string.julekalender_retry))
                }
            }
        }
    }
}

/** The doors past today's, by the server's episode id, so the player cannot reach one whatever its numbers say. */
internal fun lockedDoors(calendar: app.reelstack.data.julekalender.Julekalender, date: LocalDate): Map<String, Int> {
    val today = Advent.day(date) ?: return emptyMap()
    return calendar.doors.filter { it.number > today }
        .mapNotNull { door -> door.episode?.let { (it.remoteId ?: it.id) to door.number } }.toMap()
}
