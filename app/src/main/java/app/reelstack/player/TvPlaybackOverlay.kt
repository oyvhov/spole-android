package app.reelstack.player

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import app.reelstack.R
import app.reelstack.ui.components.SpoleIcons
import app.reelstack.ui.components.drawTimelineHandle
import app.reelstack.ui.components.focusOutline
import app.reelstack.ui.components.animateFocusScale

/** One transport row, one timeline and one tools row, with explicit vertical remote paths. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoxScope.TvPlaybackOverlay(state: PlayerScreenState, shown: Boolean, seekPreview: Long?,
    playFocus: FocusRequester, nextFocus: FocusRequester?, onToggle: () -> Unit, onSeek: (Long, Long) -> Unit,
    seekFeedback: TvSeekFeedback?,
    onInteraction: () -> Unit, onFocusWithin: (Boolean) -> Unit,
    optionsFocus: FocusRequester, onOptions: () -> Unit,
    onPreviewPosition: (Long?) -> Unit = {}, onTimelineTrack: (androidx.compose.ui.geometry.Rect) -> Unit = {},
    /** A seek picture is shown with its own time: no «+10 s» badge on top of it. */
    seekPicture: Boolean = false,
    showPlaybackModeLine: Boolean = false,
    /** Kids mode: no tools row, parental defaults. */
    kids: Boolean = false) {
    val tools = optionsFocus
    val wantsPlayback = state.playing || state.playWhenReady && !state.ended
    var timelineFocused by remember { mutableStateOf(false) }
    var target by remember(state.itemId) { mutableStateOf<Long?>(null) }
    LaunchedEffect(target) { onPreviewPosition(target) }
    LaunchedEffect(target) { if (target != null) { kotlinx.coroutines.delay(1600); target = null } }
    val position = (target ?: seekPreview ?: state.positionMs).coerceIn(0, state.durationMs.coerceAtLeast(0))
    val padHours = state.durationMs >= 3_600_000L

    val seek: (Long) -> Unit = { delta ->
        if (state.durationMs > 0) {
            val from = (target ?: seekPreview ?: state.positionMs).coerceIn(0, state.durationMs)
            val value = (from + delta).coerceIn(0, state.durationMs)
            target = value; onInteraction(); onSeek(from, value)
        }
    }
    var feedbackVisible by remember(state.itemId) { mutableStateOf(false) }
    var displayedFeedback by remember { mutableStateOf<TvSeekFeedback?>(null) }
    val motion = app.reelstack.ui.theme.LocalMotionEnabled.current
    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            displayedFeedback = seekFeedback
            feedbackVisible = true
            kotlinx.coroutines.delay(1200)
            feedbackVisible = false
        }
    }

    // One number, number-free direction glyphs, and a quiet fade. Keep the last value through exit.
    val transientIndicator = @Composable {
        AnimatedVisibility(
            visible = feedbackVisible && !seekPicture,
            enter = fadeIn(tween(if (motion) 120 else 0)),
            exit = fadeOut(tween(if (motion) 240 else 0)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            val delta = displayedFeedback?.deltaMs ?: 0L
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .testTag("player-seek-transient-indicator")
                    .background(Color.Black.copy(alpha = .72f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Icon(
                    imageVector = if (delta > 0) SpoleIcons.SeekForward else SpoleIcons.SeekBack,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = (if (delta > 0) "+" else "−") +
                        kotlin.math.ceil(kotlin.math.abs(delta) / 1000.0).toLong() + " s",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("player-seek-delta"),
                )
            }
        }
    }

    if (!shown) {
        if (state.busy) app.reelstack.ui.components.SeasonalSpinner(Modifier.align(Alignment.Center).size(28.dp),
            color = Color.White.copy(alpha = .7f), strokeWidth = 2.dp)
        if (seekPreview != null) Surface(Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp)
            .testTag("player-seek-feedback"), shape = RoundedCornerShape(12.dp), color = Color.Black.copy(alpha = .76f)) {
            Text(playbackTime(position, padHours) + " / " + playbackTime(state.durationMs, padHours),
                Modifier.padding(horizontal = 24.dp, vertical = 12.dp), color = Color.White)
        }
        transientIndicator()
        return
    }
    Box(Modifier.matchParentSize().background(Brush.verticalGradient(
        // The picture keeps its middle: the shade is as deep as the words need and eases out, with no visible edge.
        0f to Color.Black.copy(alpha = .62f), .12f to Color.Black.copy(alpha = .30f), .28f to Color.Transparent,
        .60f to Color.Transparent, .80f to Color.Black.copy(alpha = .48f), 1f to Color.Black.copy(alpha = .86f))).testTag("player-controls"))
    Column(Modifier.align(Alignment.TopStart).padding(horizontal = 60.dp, vertical = 27.dp)
        .fillMaxWidth(if (nextFocus == null) .76f else .46f)) {
        var logoFailed by remember(state.logoUrl) { mutableStateOf(false) }
        if (state.logoUrl != null && !logoFailed) {
            app.reelstack.ui.components.MediaArtwork(state.logoUrl, state.title,
                Modifier.width(240.dp).height(72.dp).testTag("player-clearlogo"),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                alignment = Alignment.CenterStart,
                trimTransparent = true,
                source = state.source, onError = { logoFailed = true })
        } else Text(state.title, style = MaterialTheme.typography.titleLarge, color = Color.White,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(app.reelstack.ui.components.episodeLine(state.season, state.episode, state.subtitle),
            modifier = Modifier.padding(top = 8.dp).testTag("player-episode-label"),
            style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = .72f),
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    PlayerOsdClock(Modifier.align(Alignment.TopEnd).padding(horizontal = 60.dp, vertical = 27.dp))
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().onFocusChanged { onFocusWithin(it.hasFocus) }.focusGroup()
        .padding(horizontal = 48.dp, vertical = 27.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val progress = if (state.durationMs > 0) position.toFloat() / state.durationMs else 0f
        val timelineLabel = stringResource(R.string.player_timeline)
        val trackInset = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }
        Box(Modifier.fillMaxWidth().height(48.dp).focusRequester(playFocus)
            .onGloballyPositioned { coordinates ->
                // The visible track runs inside the 12 dp padding at either end of this box.
                val bounds = coordinates.boundsInRoot()
                onTimelineTrack(androidx.compose.ui.geometry.Rect(bounds.left + trackInset, bounds.top, bounds.right - trackInset, bounds.bottom))
            }
            .focusProperties {
                up = nextFocus ?: FocusRequester.Default
                down = if (!kids) tools else FocusRequester.Default
            }
            .onFocusChanged { timelineFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (native.action == android.view.KeyEvent.ACTION_DOWN) {
                    when (native.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
                            seek(-10_000)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            seek(10_000)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER,
                        android.view.KeyEvent.KEYCODE_NUMPAD_ENTER,
                        android.view.KeyEvent.KEYCODE_BUTTON_A -> {
                            onInteraction()
                            onToggle()
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                onInteraction()
                onToggle()
            }
            .semantics {
                contentDescription = timelineLabel
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                setProgress { fraction -> onSeek(position, (fraction.coerceIn(0f, 1f) * state.durationMs).toLong()); true }
            }.focusable(state.durationMs > 0)
            .padding(horizontal = 12.dp).testTag("player-timeline"), contentAlignment = Alignment.CenterStart) {
            val trackHeight = if (kids) (if (timelineFocused) 9.dp else 7.dp) else (if (timelineFocused) 8.dp else 6.dp)
            Box(Modifier.fillMaxWidth().height(trackHeight).background(Color.White.copy(alpha = .28f), RoundedCornerShape(4.dp)))
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(trackHeight).background(Color.White, RoundedCornerShape(4.dp)))
            val handleSeason = app.reelstack.ui.components.touchSeason()
            Canvas(Modifier.matchParentSize().testTag("player-timeline-handle-$handleSeason")) {
                val radius = if (kids) (if (timelineFocused) 12.dp.toPx() else 10.dp.toPx())
                    else (if (timelineFocused) 11.dp.toPx() else 6.dp.toPx())
                drawTimelineHandle(handleSeason, androidx.compose.ui.geometry.Offset(
                    (size.width * progress).coerceIn(radius, size.width.coerceAtLeast(radius * 2) - radius), size.height / 2), radius)
            }
        }
        // One line under the timeline: where you are, what is left, and the one way on to sound, text and the rest.
        Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(playbackTime(position, padHours), style = MaterialTheme.typography.titleSmall, color = Color.White)
            Spacer(Modifier.weight(1f))
            if (state.durationMs > 0) Text(
                stringResource(R.string.player_time_remaining, playbackTime(playbackRemainingMs(state.durationMs, position))),
                modifier = Modifier.testTag("player-time-remaining"),
                style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = .72f))
            Spacer(Modifier.width(12.dp))
            if (!kids) TvPlayerAction(SpoleIcons.Tune, stringResource(R.string.player_options), "player-options",
                Modifier.focusRequester(optionsFocus).focusProperties { up = playFocus },
                labelVisible = true) { onInteraction(); onOptions() }
        }
        if (showPlaybackModeLine) Text(
            listOfNotNull(
                stringResource(playbackModeLabel(state.mode), state.source.displayName),
                playbackReasonFor(state)?.let { stringResource(R.string.player_reason_because, stringResource(it)) },
            ).joinToString(". "),
            style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = .65f),
            modifier = Modifier.testTag("player-mode-line"),
        )
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Color.White, trackColor = Color.White.copy(alpha = .15f))
        state.warning?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = .72f)) }
        if (state.subtitleUnavailable) Text(stringResource(R.string.player_subtitle_unavailable),
            style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = .72f))
    }
    transientIndicator()
}

/** The clock follows the OSD and the device's locale and 12/24-hour preference. */
@Composable
private fun PlayerOsdClock(modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(60_000L - now % 60_000L)
        }
    }
    Text(android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(now)),
        modifier.testTag("player-osd-clock"), color = Color.White.copy(alpha = .85f),
        style = MaterialTheme.typography.titleMedium)
}

@Composable
internal fun TvPlayerAction(icon: ImageVector, label: String, tag: String, modifier: Modifier = Modifier,
    enabled: Boolean = true, labelVisible: Boolean = false, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    // No tooltip over the video: a floating name on a television only covers the picture. The
    // name stays the button's description for TalkBack.
    val shape = RoundedCornerShape(14.dp)
    // The transport row used to draw its own 1.5 dp edge while every card in the app used
    // `focusOutline` — two different answers to the same question, and the weaker one sat over
    // moving video where contrast is worst. One treatment now, plus the same lift the rails have.
    val scale by animateFocusScale(focused, pressed = false, card = false)
    Surface(onClick,
        modifier.size(48.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .focusOutline(interaction, shape)
            .testTag(tag).semantics(mergeDescendants = true) { contentDescription = label; role = Role.Button },
        enabled = enabled, shape = shape, interactionSource = interaction,
        color = if (focused) Color.White.copy(alpha = .20f) else Color.Transparent,
        contentColor = Color.White.copy(alpha = if (enabled) 1f else .38f)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(if (labelVisible) 22.dp else 28.dp))
        }
    }
}
