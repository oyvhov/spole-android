package app.reelstack.player

import app.reelstack.ui.components.focusOutline
import app.reelstack.ui.components.focusRing

import androidx.compose.ui.res.stringResource
import app.reelstack.R
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.PlayerView
import androidx.media3.ui.CaptionStyleCompat
import app.reelstack.ReelstackApplication
import app.reelstack.ui.theme.ReelstackTheme
import app.reelstack.ui.components.NativeClientLauncher
import app.reelstack.ui.components.MediaArtwork
import app.reelstack.ui.components.drawTimelineHandle
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.model.readableTrackLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class JellyfinPlayerActivity : app.reelstack.localization.LocalizedActivity() {
    private var miniPlayer by mutableStateOf(false)
    private var enteringMini = false
    private var fadeOnFinish = false
    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        if (fadeOnFinish && android.os.Build.VERSION.SDK_INT < 34) overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
    internal fun openMiniPlayer() {
        if (!packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE) ||
            !::model.isInitialized || model.state.value.browsing || model.state.value.awaitingResume ||
            model.state.value.error != null || model.state.value.durationMs <= 0) return
        enteringMini = true
        val params = android.app.PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(16, 9)).build()
        if (!runCatching { enterPictureInPictureMode(params) }.getOrDefault(false)) enteringMini = false
    }
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        miniPlayer = isInPictureInPictureMode
        enteringMini = false
    }
    internal lateinit var model: JellyfinPlayerModel
        private set
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        enterFullscreen()
        model = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                JellyfinPlayerModel((application as ReelstackApplication).container) as T
        })[JellyfinPlayerModel::class.java]
        val id = intent.getStringExtra(ITEM_ID).orEmpty()
        val service = intent.getStringExtra(SERVICE_KIND)?.let { value -> ServiceKind.entries.firstOrNull { it.name == value } }
            ?: ServiceKind.JELLYFIN
        if (service !in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY)) { finish(); return }
        if (id.isBlank() || id.length > 128) { finish(); return }
        // What the title page promised. -1 is a real subtitle value ("off"), so absence has to be
        // something else; absent still means "whatever the server would have picked".
        val preferredAudio = intent.getIntExtra(AUDIO_INDEX, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }
        val preferredSubtitle = intent.getIntExtra(SUBTITLE_INDEX, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }
        val preferredSource = intent.getStringExtra(SOURCE_ID)?.takeIf { it.isNotBlank() && it.length <= 128 }
        val fromStart = intent.getBooleanExtra(FROM_START, false)
        val introArtwork = intent.getStringExtra(INTRO_ARTWORK_URL)?.takeIf { it.isNotBlank() && it.length <= 2048 }
        // Opened from the calendar: leave with a fade, so the calendar's picture can be seen shrinking back into its door.
        fadeOnFinish = introArtwork != null
        if (fadeOnFinish && android.os.Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, android.R.anim.fade_in, android.R.anim.fade_out)
        }
        val kids = (application as ReelstackApplication).container.connectionRepository.isKidMode
        model.kidsMode = kids
        model.calendarLimit = calendarLimitOf(intent)
        // Covers Back during the first frame too; the screen's menu handler takes precedence later.
        onBackPressedDispatcher.addCallback(this) { if (!model.back()) finish() }
        setContent {
            ReelstackTheme {
                LaunchedEffect(id, service) { model.open(id, preferredAudio, preferredSubtitle, preferredSource, service, fromStart) }
                val state by model.state.collectAsStateWithLifecycle()
                val adjustments by model.adjustments.collectAsStateWithLifecycle()
                DisposableEffect(state.playing, state.busy) {
                    if (state.playing || state.busy) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
                }
                PlayerScreen(state, model.player, { if (!model.back()) finish() }, model::toggle, model::seek, model::retry, model::choose,
                    model::loadChildren, model::audio, model::subtitles, model::quality,
                    kids = kids, adjustments = adjustments, onAdjust = model::adjust,
                    onExternal = {
                        // Handing the stream to another app is the back door out of kids mode.
                        if (kids || (application as ReelstackApplication).container.connectionRepository.isKidMode) return@PlayerScreen
                        model.background()
                        model.fallbackUrl()?.let { url -> NativeClientLauncher.open(this, url, NativeClientLauncher.resolve(this, url).packageName) }
                    }, onResume = model::resume, onRotate = {
                        requestedOrientation = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT)
                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
                    }, onNextEpisode = model::playNext, onCancelNextEpisode = model::cancelNextEpisode,
                    onSkipSegment = model::skipSegment, miniPlayer = miniPlayer,
                    introArtworkUrl = introArtwork, introSource = service,
                    onMiniPlayer = if (!kids && packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)) ::openMiniPlayer else null)
            }
        }
    }
    // Media3 owns seamless Surface frame-rate hints. Forcing preferredDisplayModeId here
    // also permits HDMI blanking/audio rerouting at start AND on return to the app.
    private fun enterFullscreen() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
        }
    }
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterFullscreen()
    }
    override fun onResume() { super.onResume(); if (::model.isInitialized) model.foreground() }
    // onPause also means a still-visible activity briefly lost focus (system overlays,
    // HDMI transitions, multi-window). Only onStop means playback went out of sight.
    override fun onStop() { if (::model.isInitialized && !isChangingConfigurations) model.background(); super.onStop() }
    companion object {
        private const val ITEM_ID = "jellyfin_item_id"
        private const val AUDIO_INDEX = "jellyfin_audio_index"
        private const val SUBTITLE_INDEX = "jellyfin_subtitle_index"
        private const val SOURCE_ID = "jellyfin_source_id"
        private const val SERVICE_KIND = "media_service_kind"
        private const val KIDS_MODE = "kids_mode"
        private const val CALENDAR_SERIES = "calendar_series_id"
        private const val CALENDAR_SEASON = "calendar_season"
        private const val CALENDAR_MAX_EPISODE = "calendar_max_episode"
        private const val CALENDAR_THEME = "calendar_theme"
        private const val CALENDAR_LOCKED_IDS = "calendar_locked_ids"
        private const val CALENDAR_LOCKED_DOORS = "calendar_locked_doors"

        /** The limit the calendar page passed along; absent unless all three extras are there. */
        internal fun calendarLimitOf(intent: Intent): CalendarLimit? {
            val series = intent.getStringExtra(CALENDAR_SERIES)?.takeIf { it.isNotBlank() } ?: return null
            if (!intent.hasExtra(CALENDAR_SEASON) || !intent.hasExtra(CALENDAR_MAX_EPISODE)) return null
            val ids = intent.getStringArrayExtra(CALENDAR_LOCKED_IDS).orEmpty()
            val doors = intent.getIntArrayExtra(CALENDAR_LOCKED_DOORS) ?: IntArray(0)
            val locked = ids.zip(doors.toList()).filter { (id, _) -> id.isNotBlank() }.toMap()
            return CalendarLimit(series, intent.getIntExtra(CALENDAR_SEASON, 0), intent.getIntExtra(CALENDAR_MAX_EPISODE, 0),
                intent.getStringExtra(CALENDAR_THEME).orEmpty(), locked)
        }
        private const val FROM_START = "jellyfin_from_start"
        /** A picture to hold full-screen, with no controls, until the first video frame is drawn. */
        internal const val INTRO_ARTWORK_URL = "intro_artwork_url"
        fun open(context: Context, itemId: String, audioIndex: Int? = null, subtitleIndex: Int? = null,
            sourceId: String? = null, source: ServiceKind = ServiceKind.JELLYFIN, kidsMode: Boolean = false,
            fromStart: Boolean = false, options: android.os.Bundle? = null, introArtworkUrl: String? = null,
            calendarSeriesId: String? = null, calendarSeason: Int? = null, calendarMaxEpisode: Int? = null,
            calendarTheme: String? = null, calendarLockedDoors: Map<String, Int> = emptyMap()) =
            context.startActivity(
                Intent(context, JellyfinPlayerActivity::class.java).putExtra(ITEM_ID, itemId).apply {
                    // Recreate an existing player for the new item instead of stacking players.
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(SERVICE_KIND, source.name)
                    if (kidsMode) putExtra(KIDS_MODE, true)
                    if (fromStart) putExtra(FROM_START, true)
                    introArtworkUrl?.takeIf(String::isNotBlank)?.let { putExtra(INTRO_ARTWORK_URL, it) }
                    if (calendarSeriesId != null && calendarSeason != null && calendarMaxEpisode != null) {
                        putExtra(CALENDAR_SERIES, calendarSeriesId); putExtra(CALENDAR_SEASON, calendarSeason)
                        putExtra(CALENDAR_MAX_EPISODE, calendarMaxEpisode)
                        calendarTheme?.let { putExtra(CALENDAR_THEME, it) }
                        if (calendarLockedDoors.isNotEmpty()) {
                            putExtra(CALENDAR_LOCKED_IDS, calendarLockedDoors.keys.toTypedArray())
                            putExtra(CALENDAR_LOCKED_DOORS, calendarLockedDoors.values.toIntArray())
                        }
                    }
                    audioIndex?.let { putExtra(AUDIO_INDEX, it) }
                    subtitleIndex?.let { putExtra(SUBTITLE_INDEX, it) }
                    sourceId?.takeIf(String::isNotBlank)?.let { putExtra(SOURCE_ID, it) }
                },
                options,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun PlayerScreen(
    state: PlayerScreenState, player: androidx.media3.common.Player?, onClose: () -> Unit,
    onToggle: () -> Unit, onSeek: (Long) -> Unit, onRetry: () -> Unit, onChoose: (PlayableItem) -> Unit,
    onMore: () -> Unit, onAudio: (Int) -> Unit, onSubtitle: (Int) -> Unit, onQuality: (Int) -> Unit, onExternal: () -> Unit,
    adjustments: PlaybackAdjustments = PlaybackAdjustments(),
    onAdjust: (PlaybackAdjustments) -> Unit = {},
    onResume: (Boolean) -> Unit = {},
    onRotate: () -> Unit = {},
    onNextEpisode: () -> Unit = {},
    onCancelNextEpisode: () -> Unit = {},
    onSkipSegment: () -> Unit = {},
    /** A completed private Media3 file; it must never offer a network fallback or re-download. */
    offline: Boolean = false,
    miniPlayer: Boolean = false,
    onMiniPlayer: (() -> Unit)? = null,
    /**
     * A picture held full-screen, without controls or title, until the player draws its first video
     * frame; it then cross-fades to the video. A picture that fails to load changes nothing.
     */
    introArtworkUrl: String? = null,
    introSource: ServiceKind? = null,
    /**
     * Kids mode: three controls and nothing else.
     *
     * Audio, subtitles and picture quality were set by the parent and are not a child's decision;
     * a menu of them is only a way to break the picture and then need an adult.
     */
    kids: Boolean = false,
    isTelevision: Boolean = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and
        android.content.res.Configuration.UI_MODE_TYPE_MASK) == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
) {
    if (state.bedtimeReached) {
        app.reelstack.ui.kids.BedtimeScreen(onClose = onClose, modifier = Modifier.fillMaxSize())
        return
    }
    val videoFocus = remember { FocusRequester() }
    val appearanceContext = androidx.compose.ui.platform.LocalContext.current
    val appearancePreferences = remember(appearanceContext) { app.reelstack.data.repository.AppPreferencesRepository(appearanceContext) }
    var appearance by remember { mutableStateOf(appearancePreferences.personalization) }
    DisposableEffect(appearancePreferences) {
        val stop = appearancePreferences.observePersonalization { appearance = it }
        onDispose { stop() }
    }
    val playFocus = remember { FocusRequester() }
    val optionsFocus = remember { FocusRequester() }
    var returnToOptions by remember { mutableStateOf(false) }
    val nextFocus = remember { FocusRequester() }
    var nextHasFocus by remember { mutableStateOf(false) }
    var skipHasFocus by remember { mutableStateOf(false) }
    var controlsHaveFocus by remember { mutableStateOf(false) }
    var consumedRemoteKey by remember { mutableIntStateOf(-1) }
    val showControlsLabel = stringResource(R.string.player_show_controls)
    var controls by remember { mutableStateOf(true) }
    var dismissedControls by remember { mutableStateOf(false) }
    var fillVideo by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var interaction by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf<PlayerMenu?>(null) }
    var statsVisible by remember { mutableStateOf(false) }
    val touchControls = rememberPlaybackTouchControls()
    var gestureFeedback by remember { mutableStateOf<PlaybackTouchFeedback?>(null) }
    var gestureFinished by remember { mutableIntStateOf(0) }
    var gestureActive by remember { mutableStateOf(false) }
    LaunchedEffect(gestureFinished, gestureActive) { if (!gestureActive) { delay(900); gestureFeedback = null } }
    var playerHeaderHeightPx by remember { mutableIntStateOf(0) }
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val largeTouchControls = !isTelevision && app.reelstack.ui.layout.WindowLayoutPolicy(
        configuration.screenWidthDp.toFloat(), configuration.screenHeightDp.toFloat()).useLargePlayerTimeline
    val transportSize = if (largeTouchControls) 72.dp else 56.dp
    val seekIconSize = if (largeTouchControls) 40.dp else 32.dp
    val toolSize = if (largeTouchControls) 48.dp else 40.dp
    val toolIconSize = if (largeTouchControls) 24.dp else 20.dp
    var statsTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(statsVisible) {
        while (statsVisible) { delay(500); statsTick++ }
    }
    var scrubbing by remember { mutableStateOf(false) }
    var thumbnailPosition by remember(state.itemId) { mutableStateOf<Long?>(null) }
    // The timeline's track in root coordinates: the seek picture sits above the point being sought.
    var timelineTrack by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val seekPicture = !kids && !offline && (state.trickplay != null || state.chapters.any { it.imageUrl != null })
    val scope = rememberCoroutineScope()
    var remoteSeekTargetMs by remember(state.itemId) { mutableStateOf<Long?>(null) }
    var remoteSeekJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var seekFeedback by remember(state.itemId) { mutableStateOf<TvSeekFeedback?>(null) }
    val recordSeek: (Long, Long) -> Unit = { from, to ->
        seekFeedback = tvSeekFeedback(seekFeedback, from, to, android.os.SystemClock.elapsedRealtime())
    }
    val accessibility = LocalAccessibilityManager.current
    // A seek may briefly buffer. That is not a pause and must not reveal the whole OSD.
    val canHide = (state.playing || state.busy && state.playWhenReady) &&
        state.error == null && !state.ended && !state.awaitingResume
    val finishedOffer = state.ended && (state.showNextEpisodeOffer() || state.showSeriesFinishedOffer())
    var introDone by remember { mutableStateOf(false) }
    var introFailed by remember { mutableStateOf(false) }
    val introHeld = introArtworkUrl != null && !introDone && !introFailed && state.error == null &&
        !state.browsing && !state.awaitingResume && !miniPlayer
    // Once released the picture never comes back, whatever the state does next.
    LaunchedEffect(introHeld) { if (!introHeld) introDone = true }
    PlayerIntroRelease(introArtworkUrl, player) { introDone = true }
    val showControls = !introHeld && (controls || (!canHide && !finishedOffer && !dismissedControls) || menu != null || statsVisible)
    val showNextOffer = state.showNextEpisodeOffer() && menu == null && !scrubbing
    val showSeriesFinished = state.showSeriesFinishedOffer() && menu == null && !scrubbing
    val latestShown by rememberUpdatedState(showControls)
    val latestCanHide by rememberUpdatedState(canHide && !scrubbing && menu == null && !statsVisible)
    val latestCanSeek by rememberUpdatedState(!isTelevision && !state.browsing && !state.awaitingResume &&
        state.error == null && state.durationMs > 0 && menu == null && !statsVisible &&
        (!state.busy || state.playWhenReady))
    val touchSeek by rememberUpdatedState<(Long) -> Unit> { delta ->
        val from = remoteSeekTargetMs ?: state.positionMs
        val target = touchSeekTarget(from, delta, state.durationMs)
        recordSeek(from, target)
        remoteSeekTargetMs = target
        interaction++
        onSeek(target)
        remoteSeekJob?.cancel()
        remoteSeekJob = scope.launch { delay(2200); remoteSeekTargetMs = null }
    }
    var touchFeedback by remember(state.itemId) { mutableStateOf<TvSeekFeedback?>(null) }
    val touchPulse = remember(state.itemId) { Animatable(1f) }
    val touchMotionEnabled = app.reelstack.ui.theme.LocalMotionEnabled.current
    LaunchedEffect(touchFeedback, touchMotionEnabled) {
        if (!touchMotionEnabled) touchPulse.snapTo(1f)
        else if (touchFeedback != null) {
            touchPulse.snapTo(0f)
            touchPulse.animateTo(1f, tween(420))
        }
    }
    LaunchedEffect(seekFeedback) {
        if (!isTelevision && seekFeedback != null) {
            touchFeedback = seekFeedback
            delay(1200)
            touchFeedback = null
        }
    }
    DisposableEffect(state.itemId) { onDispose { remoteSeekJob?.cancel() } }
    LaunchedEffect(canHide, finishedOffer, dismissedControls) {
        // Paused playback opens with controls, but an explicit Back must be allowed to hide them.
        if (!canHide && !dismissedControls) controls = !finishedOffer
    }
    LaunchedEffect(controls, canHide, interaction, menu, scrubbing, statsVisible) {
        if (controls && canHide && menu == null && !scrubbing && !statsVisible) {
            delay(accessibility?.calculateRecommendedTimeoutMillis(3500, containsControls = true) ?: 3500)
            controls = false
        }
    }
    LaunchedEffect(isTelevision, showControls, state.busy, state.browsing, state.awaitingResume, state.error, menu, statsVisible, skipHasFocus) {
        if (isTelevision && menu == null && !statsVisible && !state.browsing) {
            if ((showNextOffer || showSeriesFinished) && state.ended) nextFocus.requestFocus()
            else if (!showControls && !nextHasFocus && !skipHasFocus) videoFocus.requestFocus()
            else if (!state.busy && !state.awaitingResume && state.error == null && !controlsHaveFocus && !nextHasFocus && !skipHasFocus)
                if (returnToOptions && !kids) { optionsFocus.requestFocus(); returnToOptions = false } else playFocus.requestFocus()
        }
    }
    LaunchedEffect(isTelevision, showNextOffer, showSeriesFinished, state.ended) {
        if (isTelevision && (showNextOffer || showSeriesFinished)) nextFocus.requestFocus()
    }
    BackHandler {
        if (statsVisible) { statsVisible = false; controls = true; interaction++ }
        else if (menu != null) {
            // The host callback and the dialog's native Back path must unwind the same depth.
            if (menu == PlayerMenu.HOME) { menu = null; returnToOptions = true }
            else menu = PlayerMenu.HOME
            controls = true; interaction++
        }
        else if (isTelevision && showControls && !state.browsing && !state.awaitingResume && state.error == null) {
            // A paused OSD is still a layer, even though [canHide] is false. Hide it before the
            // next Back leaves the player.
            controls = false; dismissedControls = true; scrubbing = false
        }
        else if (menu != null) menu = null
        else if (showNextOffer && (!state.ended || state.nextEpisodeCountdown != null)) onCancelNextEpisode()
        else onClose()
    }
    CompositionLocalProvider(LocalContentColor provides if (isTelevision) Color.White else MaterialTheme.colorScheme.onSurface) {
    Box(Modifier.fillMaxSize().background(Color.Black).testTag("jellyfin-player")
        .onPreviewKeyEvent { event ->
            if (!isTelevision) return@onPreviewKeyEvent false
            val native = event.nativeKeyEvent
            if (native.action == android.view.KeyEvent.ACTION_UP && consumedRemoteKey == native.keyCode) {
                consumedRemoteKey = -1
                return@onPreviewKeyEvent true
            }
            if (native.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
            val key = when (native.keyCode) {
                android.view.KeyEvent.KEYCODE_DPAD_CENTER, android.view.KeyEvent.KEYCODE_ENTER,
                android.view.KeyEvent.KEYCODE_NUMPAD_ENTER, android.view.KeyEvent.KEYCODE_BUTTON_A -> RemotePlaybackKey.SELECT
                android.view.KeyEvent.KEYCODE_DPAD_UP -> RemotePlaybackKey.UP
                android.view.KeyEvent.KEYCODE_DPAD_DOWN -> RemotePlaybackKey.DOWN
                android.view.KeyEvent.KEYCODE_DPAD_LEFT -> RemotePlaybackKey.LEFT
                android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> RemotePlaybackKey.RIGHT
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> RemotePlaybackKey.TOGGLE
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> RemotePlaybackKey.PLAY
                android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> RemotePlaybackKey.PAUSE
                android.view.KeyEvent.KEYCODE_MEDIA_REWIND -> RemotePlaybackKey.REWIND
                android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> RemotePlaybackKey.FORWARD
                else -> return@onPreviewKeyEvent false
            }
            interaction++
            if (native.repeatCount > 0 && consumedRemoteKey == native.keyCode && key !in setOf(
                    RemotePlaybackKey.LEFT, RemotePlaybackKey.RIGHT, RemotePlaybackKey.REWIND, RemotePlaybackKey.FORWARD)) return@onPreviewKeyEvent true
            // Media keys are idempotent commands. Compose can still hold the previous frame after
            // pause/play; reading that snapshot could turn a second Pause into a resume.
            val playbackRequested = player?.let { it.playWhenReady && it.playbackState != androidx.media3.common.Player.STATE_ENDED }
                ?: ((state.playWhenReady || state.playing) && !state.ended)
            val action = remotePlaybackAction(key, showControls || nextHasFocus || skipHasFocus, playbackRequested,
                (state.busy && state.durationMs <= 0) || state.browsing || state.awaitingResume || state.error != null || menu != null || statsVisible)
            if (action == RemotePlaybackAction.DEFAULT) return@onPreviewKeyEvent false
            consumedRemoteKey = native.keyCode
            if (action == RemotePlaybackAction.REVEAL || action == RemotePlaybackAction.TOGGLE) controls = true
            when (action) {
                RemotePlaybackAction.TOGGLE -> onToggle()
                RemotePlaybackAction.REWIND -> {
                    val from = remoteSeekTargetMs ?: state.positionMs
                    val target = (from - 10_000).coerceAtLeast(0)
                    recordSeek(from, target)
                    remoteSeekTargetMs = target
                    remoteSeekJob?.cancel()
                    remoteSeekJob = scope.launch {
                        delay(180)
                        onSeek(target)
                        delay(2020)
                        remoteSeekTargetMs = null
                    }
                }
                RemotePlaybackAction.FORWARD -> if (state.durationMs > 0) {
                    val from = remoteSeekTargetMs ?: state.positionMs
                    val target = (from + 10_000).coerceAtMost(state.durationMs)
                    recordSeek(from, target)
                    remoteSeekTargetMs = target
                    remoteSeekJob?.cancel()
                    remoteSeekJob = scope.launch {
                        delay(180)
                        onSeek(target)
                        delay(2020)
                        remoteSeekTargetMs = null
                    }
                }
                else -> Unit
            }
            true
        }.focusRequester(videoFocus).focusable(enabled = isTelevision)) {
        if (!state.browsing && player != null) AndroidView(
            factory = { context -> PlayerView(context).apply {
                useController = false; this.player = player; setKeepContentOnPlayerReset(false)
                isFocusable = false
                descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
            } },
            update = {
                it.player = player
                it.subtitleView?.applyAppearance(appearance.subtitleStyle)
                it.resizeMode = if (!isTelevision && fillVideo) androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    else androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
            },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize().testTag("player-video"),
        )
        if (miniPlayer) return@Box
        // An ancestor receives unconsumed video taps; a sibling behind the scroll container cannot.
        Box(Modifier.fillMaxSize().testTag("player-touch-surface")
            .semantics { if (!showControls) onClick(showControlsLabel) { controls = true; interaction++; true } }
            .playbackTouchGestures(!isTelevision && !kids && latestCanSeek,
                onStart = { gestureActive = true; touchControls.start(it) },
                onLevel = { gestureFeedback = touchControls.adjust(it); interaction++ },
                onZoom = { fillVideo = it > 1f; interaction++ },
                onFinish = { gestureActive = false; gestureFinished++ })
            .pointerInput(isTelevision, state.itemId) {
                var lastTap: androidx.compose.ui.geometry.Offset? = null
                var lastUpTime = 0L
                var lastTapShown = true
                awaitEachGesture {
                    // Observe before the fading scroll layer: it may still own this touch.
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val revealing = !latestShown
                    val delta = touchSeekDelta(down.position.x, size.width.toFloat())
                    val previous = lastTap
                    val doubleTap = latestCanSeek && delta != null && previous != null &&
                        touchSeekDelta(previous.x, size.width.toFloat()) == delta &&
                        down.uptimeMillis - lastUpTime in viewConfiguration.doubleTapMinTimeMillis..viewConfiguration.doubleTapTimeoutMillis &&
                        (down.position - previous).getDistance() <= viewConfiguration.touchSlop * 4
                    // Keep the pinned Back button's original gesture intact as well.
                    if (revealing) { controls = true; interaction++ }
                    var handledByControl = false
                    var moved = false
                    var upTime = down.uptimeMillis
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        handledByControl = handledByControl || event.changes.any { it.isConsumed }
                        moved = moved || event.changes.size > 1 || event.changes.any { (it.position - down.position).getDistance() > viewConfiguration.touchSlop }
                        upTime = event.changes.firstOrNull()?.uptimeMillis ?: upTime
                    } while (event.changes.any { it.pressed })
                    if (!handledByControl && !moved && upTime - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis) {
                        if (doubleTap && latestCanSeek) {
                            touchSeek(delta)
                            controls = lastTapShown
                            lastTap = null
                        } else {
                            lastTap = down.position
                            lastUpTime = upTime
                            lastTapShown = !revealing
                            if (!revealing && latestCanHide) { controls = false; interaction++ }
                        }
                    } else {
                        lastTap = null
                    }
                }
            }) {
        if (state.browsing) {
            Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()) {
                PlayerHeader(state.title, state.subtitleLine(), onClose)
                LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("player-episodes"), contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.choices, key = { it.id }) { item ->
                        Surface(onClick = { if (!state.busy) onChoose(item) }, enabled = !state.busy,
                            shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (item.type == "Season") app.reelstack.ui.components.SpoleIcons.Movie else app.reelstack.ui.components.SpoleIcons.Play, null)
                                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                                    Text(
                        if (item.type == "Episode")
                            app.reelstack.ui.components.episodeLine(item.season, item.episode, item.subtitle)
                        else item.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                                    Text(when { item.played -> stringResource(R.string.player_watched); item.resumeMs > 0 -> stringResource(R.string.player_resume, playbackTime(item.resumeMs))
                                        else -> stringResource(R.string.player_available) }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (state.hasMore && !state.busy) item { app.reelstack.ui.components.SpoleSecondaryButton(onClick = onMore) { Text(stringResource(R.string.action_more)) } }
                    if (state.choices.isEmpty() && !state.busy && state.error == null) item { Text(stringResource(R.string.player_no_episodes)) }
                    if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    state.error?.let { error -> item { Text(error); app.reelstack.ui.components.SpoleSecondaryButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) } } }
                }
            }
        } else if (isTelevision && !state.awaitingResume && state.error == null) {
            TvPlaybackOverlay(state, showControls, remoteSeekTargetMs, playFocus, nextFocus.takeIf { showNextOffer || showSeriesFinished },
                onToggle, { from, to -> recordSeek(from, to); onSeek(to) },
                seekFeedback,
                onInteraction = { interaction++ }, onFocusWithin = { controlsHaveFocus = it },
                optionsFocus = optionsFocus, onOptions = { menu = PlayerMenu.HOME },
                onPreviewPosition = { thumbnailPosition = it }, onTimelineTrack = { timelineTrack = it }, seekPicture = seekPicture,
                showPlaybackModeLine = appearance.showPlaybackModeInOsd, kids = kids)
            val offerTopInset = if (showControls) 27.dp + with(androidx.compose.ui.platform.LocalDensity.current) {
                MaterialTheme.typography.titleMedium.lineHeight.toDp()
            } + 12.dp else 27.dp
            if (showNextOffer) NextEpisodeCard(state, onNextEpisode, onCancelNextEpisode, nextFocus,
                Modifier.align(if (showControls) Alignment.TopEnd else Alignment.BottomEnd)
                    .padding(start = 48.dp, end = 48.dp, top = offerTopInset, bottom = 27.dp)
                    .onFocusChanged { nextHasFocus = it.hasFocus })
            else if (showSeriesFinished) {
                val place = Modifier.align(if (showControls) Alignment.TopEnd else Alignment.BottomEnd)
                    .padding(start = 48.dp, end = 48.dp, top = offerTopInset, bottom = 27.dp)
                    .onFocusChanged { nextHasFocus = it.hasFocus }
                val stop = state.calendarStop
                if (stop != null) CalendarDoorCard(stop, onClose, nextFocus, place)
                else SeriesFinishedCard(onClose, nextFocus, place)
            }
            else Box(Modifier.align(Alignment.TopEnd).padding(horizontal = 48.dp, vertical = 80.dp)) {
                SkipSegmentButton(state, showControls, onSkipSegment, onFocusWithin = { skipHasFocus = it })
            }
        } else {
            Column(Modifier.fillMaxSize()
                // The controls sit a little further in from the edges on television, so the dark
                // part of the scrim has to start further in too — otherwise the bottom row ends up
                // on the brightest part of the picture instead of on the shadow meant for it.
                .background(if (showControls) Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = .72f),
                    .22f to Color.Transparent,
                    .62f to Color.Transparent,
                    .82f to Color.Black.copy(alpha = .62f),
                    1f to Color.Black.copy(alpha = .92f),
                ) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
                .safeDrawingPadding()
                .then(if (isTelevision) Modifier.padding(horizontal = 48.dp, vertical = 27.dp) else Modifier)) {
                if (showControls) PlayerHeader(
                    title = state.title,
                    subtitle = state.subtitleLine(),
                    onClose = { if (statsVisible) { statsVisible = false; controls = true; interaction++ } else onClose() },
                    showBack = !isTelevision,
                    modifier = Modifier.onSizeChanged { playerHeaderHeightPx = it.height },
                )
                if (showNextOffer) NextEpisodeCard(state, onNextEpisode, onCancelNextEpisode, nextFocus,
                    Modifier.align(Alignment.End))
                else if (showSeriesFinished) SeriesFinishedCard(onClose, nextFocus, Modifier.align(Alignment.End))
                if (!showNextOffer) SkipSegmentButton(state, showControls, onSkipSegment)
            AnimatedVisibility(visible = showControls, enter = fadeIn(tween(90)), exit = fadeOut(tween(140)),
                modifier = Modifier.weight(1f).testTag("player-controls")) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                val viewportHeight = maxHeight
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = viewportHeight)) {
                    Spacer(Modifier.weight(1f).heightIn(min = 12.dp))
                    if (state.awaitingResume) {
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Button(onClick = { onResume(false) }, modifier = Modifier.heightIn(min = 48.dp).focusRing(ButtonDefaults.shape)) {
                                Text(stringResource(R.string.player_resume, playbackTime(state.positionMs)))
                            }
                            app.reelstack.ui.components.SpoleSecondaryButton(onClick = { onResume(true) }) { Text(stringResource(R.string.player_restart)) }
                        }
                    } else if (state.error != null) {
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(app.reelstack.ui.components.SpoleIcons.Alert, null, tint = MaterialTheme.colorScheme.error)
                            Text(state.error, modifier = Modifier.padding(vertical = 12.dp))
                            Button(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp).focusRing(ButtonDefaults.shape)) {
                                Text(stringResource(R.string.action_retry))
                            }
                            if (!offline) app.reelstack.ui.components.SpoleSecondaryButton(onClick = onExternal) { Text(stringResource(R.string.player_external, state.source.displayName)) }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(onClick = {
                                    interaction++
                                    val target = ((remoteSeekTargetMs ?: state.positionMs) - 10_000).coerceAtLeast(0)
                                    remoteSeekTargetMs = target
                                    onSeek(target)
                                    remoteSeekJob?.cancel()
                                    remoteSeekJob = scope.launch {
                                        delay(2200)
                                        remoteSeekTargetMs = null
                                    }
                                }, enabled = !state.busy, modifier = Modifier.size(transportSize).remoteFocus(isTelevision).testTag("player-rewind")) {
                                    Icon(app.reelstack.ui.components.SpoleIcons.Replay10, stringResource(R.string.player_rewind),
                                        Modifier.size(seekIconSize).graphicsLayer {
                                            val scale = if ((touchFeedback?.deltaMs ?: 0) < 0) 1f + .1f * (1f - touchPulse.value) else 1f
                                            scaleX = scale; scaleY = scale
                                        }, tint = Color.White)
                                }
                            }
                            val preparingLabel = stringResource(R.string.player_preparing)
                            IconButton(onClick = { interaction++; onToggle() }, enabled = !state.busy,
                                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White,
                                    disabledContentColor = Color.White.copy(alpha = .7f)),
                                modifier = Modifier.size(transportSize)
                                    .background(Color.Black.copy(alpha = .46f), CircleShape)
                                    .remoteFocus(isTelevision).focusRequester(playFocus)
                                    .semantics { if (state.busy) stateDescription = preparingLabel }
                                    .testTag("player-toggle")) {
                                // Buffering changes only the contents of this fixed icon slot.
                                if (state.busy) app.reelstack.ui.components.SeasonalSpinner(Modifier.size(if (largeTouchControls) 32.dp else 24.dp).testTag("player-buffering"),
                                    color = Color.White, strokeWidth = 2.dp)
                                else Icon(if (state.playing || state.playWhenReady && !state.ended) app.reelstack.ui.components.SpoleIcons.Pause else app.reelstack.ui.components.SpoleIcons.PlaySimple,
                                    if (state.playing || state.playWhenReady && !state.ended) stringResource(R.string.player_pause) else stringResource(R.string.player_play), Modifier.size(if (largeTouchControls) 36.dp else 28.dp))
                            }
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(onClick = {
                                    interaction++
                                    if (state.durationMs > 0) {
                                        val target = ((remoteSeekTargetMs ?: state.positionMs) + 10_000).coerceAtMost(state.durationMs)
                                        remoteSeekTargetMs = target
                                        onSeek(target)
                                        remoteSeekJob?.cancel()
                                        remoteSeekJob = scope.launch {
                                            delay(2200)
                                            remoteSeekTargetMs = null
                                        }
                                    }
                                }, enabled = !state.busy, modifier = Modifier.size(transportSize).remoteFocus(isTelevision).testTag("player-forward")) {
                                    Icon(app.reelstack.ui.components.SpoleIcons.Forward10, stringResource(R.string.player_forward),
                                        Modifier.size(seekIconSize).graphicsLayer {
                                            val scale = if ((touchFeedback?.deltaMs ?: 0) > 0) 1f + .1f * (1f - touchPulse.value) else 1f
                                            scaleX = scale; scaleY = scale
                                        }, tint = Color.White)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f).heightIn(min = 12.dp))
                    if (!state.awaitingResume) Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) {
                        var dragging by remember(state.itemId) { mutableStateOf<Float?>(null) }
                        val largeTimeline = largeTouchControls
                        val handleSize = when {
                            largeTimeline && dragging != null -> 32.dp
                            largeTimeline -> 28.dp
                            kids -> 24.dp
                            else -> 20.dp
                        }
                        val handleSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { handleSize.toPx() }
                        val timelineColors = SliderDefaults.colors(thumbColor = Color.White,
                            activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = .28f),
                            disabledActiveTrackColor = Color.White.copy(alpha = .5f),
                            disabledInactiveTrackColor = Color.White.copy(alpha = .2f))
                        Slider(value = dragging ?: remoteSeekTargetMs?.toFloat() ?: state.positionMs.toFloat().coerceIn(0f, state.durationMs.coerceAtLeast(1).toFloat()),
                            colors = timelineColors,
                            // A visible handle inside a generous full-width drag target.
                            thumb = {
                                val handleSeason = app.reelstack.ui.components.touchSeason()
                                // Slider's own measure policy uses the thumb height, so an outer
                                // heightIn alone allocates space without enlarging its input surface.
                                Box(Modifier.width(handleSize).height(if (largeTimeline) 64.dp else 48.dp),
                                    contentAlignment = Alignment.Center) {
                                if (handleSeason == app.reelstack.data.model.Season.NONE) Box(
                                    Modifier.size(handleSize).testTag("player-timeline-handle")
                                        .background(Color.White.copy(alpha = if (state.busy) .5f else 1f), CircleShape),
                                ) else androidx.compose.foundation.Canvas(Modifier.size(handleSize)
                                    .graphicsLayer { alpha = if (state.busy) .5f else 1f }
                                    .testTag("player-timeline-handle-$handleSeason")) {
                                    drawTimelineHandle(handleSeason, center, size.minDimension / 2f)
                                }
                                }
                            },
                            track = {
                                SliderDefaults.Track(
                                    it,
                                    colors = timelineColors,
                                    modifier = Modifier.height(when {
                                        largeTimeline && dragging != null -> 14.dp
                                        largeTimeline -> 10.dp
                                        kids -> 8.dp
                                        else -> 6.dp
                                    }).testTag("player-timeline-track"),
                                    thumbTrackGapSize = 0.dp,
                                )
                            },
                            onValueChange = { remoteSeekJob?.cancel(); remoteSeekTargetMs = null; dragging = it; thumbnailPosition = it.toLong(); scrubbing = true; interaction++ },
                            onValueChangeFinished = {
                                dragging?.toLong()?.let { target ->
                                    // Keep the released position visible while Media3 catches up,
                                    // just as the skip buttons do during seek buffering.
                                    remoteSeekTargetMs = target
                                    onSeek(target)
                                    remoteSeekJob?.cancel()
                                    remoteSeekJob = scope.launch { delay(2200); remoteSeekTargetMs = null }
                                }
                                dragging = null; thumbnailPosition = null; scrubbing = false; interaction++
                            },
                            valueRange = 0f..state.durationMs.coerceAtLeast(1).toFloat(), enabled = !state.busy && state.error == null && state.durationMs > 0,
                            modifier = Modifier.fillMaxWidth().heightIn(min = if (largeTimeline) 64.dp else 48.dp)
                                .onGloballyPositioned { coordinates ->
                                    // Material's track runs between the centres of the handle at either end.
                                    val bounds = coordinates.boundsInRoot()
                                    val inset = handleSizePx / 2f
                                    timelineTrack = androidx.compose.ui.geometry.Rect(bounds.left + inset, bounds.top, bounds.right - inset, bounds.bottom)
                                }.testTag("player-timeline"))
                        Row(
                            Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val padHours = state.durationMs >= 3_600_000L
                            Text(
                                androidx.compose.ui.text.buildAnnotatedString {
                                    withStyle(androidx.compose.ui.text.SpanStyle(color = Color.White.copy(
                                        alpha = if (dragging != null) 1f else .88f))) {
                                        append(playbackTime(dragging?.toLong() ?: remoteSeekTargetMs ?: state.positionMs, padHours))
                                    }
                                    withStyle(androidx.compose.ui.text.SpanStyle(color = Color.White.copy(alpha = .6f))) {
                                        append(" / " + playbackTime(state.durationMs, padHours))
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("player-time-label"),
                                style = (if (largeTimeline) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall)
                                    .copy(fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum"),
                                color = Color.White.copy(alpha = .78f), maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (!kids) IconButton(onClick = { menu = PlayerMenu.HOME; interaction++ },
                                    modifier = Modifier.size(if (largeTouchControls) 48.dp else 48.dp).testTag("player-options")) {
                                    Icon(app.reelstack.ui.components.SpoleIcons.Tune, stringResource(R.string.player_options), Modifier.size(toolIconSize))
                                }
                            }
                        }
                        if (appearance.showPlaybackModeInOsd) Text(
                            if (offline) stringResource(R.string.offline_playback_label) else listOfNotNull(
                                stringResource(playbackModeLabel(state.mode), state.source.displayName),
                                playbackReasonFor(state)?.let { stringResource(R.string.player_reason_because, stringResource(it)) },
                            ).joinToString(". "),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.testTag("player-mode-line"),
                        )
                        state.warning?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)) }
                        if (state.subtitleUnavailable) Text(stringResource(R.string.player_subtitle_unavailable),
                            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
            }
            }
        }
        }
        if (!isTelevision && !state.browsing && menu == null) touchFeedback?.let { feedback ->
            val backwards = feedback.deltaMs < 0
            Box(Modifier.fillMaxWidth(.45f).fillMaxHeight()
                .align(if (backwards) Alignment.CenterStart else Alignment.CenterEnd)
                .drawBehind {
                    val progress = touchPulse.value
                    val radius = (48f + 48f * progress).dp.toPx()
                    val center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
                    drawCircle(Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = .10f * (1f - progress)), Color.Transparent),
                        center = center, radius = radius), radius = radius, center = center)
                }
                .testTag(if (backwards) "player-touch-seek-area-back" else "player-touch-seek-area-forward"),
                contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxSize().testTag("player-touch-seek-feedback"), contentAlignment = Alignment.Center) {
                    if (!showControls) Icon(if (backwards) app.reelstack.ui.components.SpoleIcons.Replay10
                        else app.reelstack.ui.components.SpoleIcons.Forward10, null,
                        Modifier.size(40.dp), tint = Color.White)
                }
            }
        }
        if (statsVisible && player != null && !state.browsing) {
            val _tick = statsTick
            // Reserve the measured chrome height, including large type. Neither the information
            // action nor Back is hidden behind diagnostics; the panel has its own pinned close.
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()
                .padding(horizontal = if (isTelevision) 48.dp else 16.dp,
                    vertical = if (isTelevision) 27.dp else 0.dp)) {
                val density = androidx.compose.ui.platform.LocalDensity.current
                val panelTop = if (isTelevision) 56.dp else with(density) { playerHeaderHeightPx.toDp() } + 8.dp
                val panelHeight = minOf(maxHeight * .65f, maxHeight - panelTop - 16.dp).coerceAtLeast(1.dp)
                val statsCloseFocus = remember { FocusRequester() }
                LaunchedEffect(isTelevision) {
                    if (isTelevision) { withFrameNanos { }; statsCloseFocus.requestFocus() }
                }
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(top = panelTop)
                        .widthIn(max = 560.dp).fillMaxWidth().heightIn(max = panelHeight)
                        .testTag("player-stats-overlay"),
                    color = Color.Black.copy(alpha = .78f), shape = RoundedCornerShape(8.dp),
                ) {
                    // The panel keeps its name — it is the name people search for — but everything
                    // around it is now translated, and it says which of the four things the server is
                    // doing rather than "Transcode" for three of them.
                    val unknown = stringResource(R.string.player_stats_unknown)
                    val audioTrack = state.audio.firstOrNull { it.index == state.audioIndex }
                    Column {
                        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.player_stats_title), color = Color.White,
                                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            IconButton(onClick = { statsVisible = false; controls = true; interaction++ },
                                modifier = Modifier.size(48.dp).focusRequester(statsCloseFocus)
                                    .remoteFocus(isTelevision).testTag("player-stats-close")) {
                                Icon(app.reelstack.ui.components.SpoleIcons.Close,
                                    stringResource(R.string.action_close), tint = Color.White)
                            }
                        }
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(stringResource(playbackModeLabel(state.mode), state.source.displayName), color = Color.White)
                            playbackReasonFor(state)?.let {
                                Text(stringResource(R.string.player_reason_because, stringResource(it)), color = Color.White)
                            }
                            Text("${stringResource(R.string.player_stats_video)} · ${state.videoCodec ?: unknown} · ${state.videoWidth}×${state.videoHeight} · ${state.videoBitrate.takeIf { it > 0 }?.let { "${it / 1_000_000} Mbps" } ?: unknown}", color = Color.White)
                            Text("${state.videoHdr} · ${state.videoFrameRate.takeIf { it > 0 }?.let { "%.2f fps".format(it) } ?: unknown}", color = Color.White)
                            // Source first, then what is arriving. When the server converts the audio
                            // those are two different things, and printing only the source made the panel
                            // contradict the reason printed three lines above it.
                            Text("${stringResource(R.string.player_stats_audio)} · ${audioTrack?.let { readableTrackLabel(it.label, it.language) } ?: unknown}", color = Color.White)
                            state.audioCodec?.let { codec ->
                                val channels = state.audioChannels.takeIf { it > 0 }?.let { " · $it ch" }.orEmpty()
                                Text("→ $codec$channels", color = Color.White)
                            }
                            if (state.audioDecoder.isNotBlank() || state.videoDecoder.isNotBlank()) {
                                Text(stringResource(R.string.player_stats_decoders,
                                    state.videoDecoder.ifBlank { unknown }, state.audioDecoder.ifBlank { unknown }), color = Color.White)
                            }
                            Text(stringResource(R.string.player_stats_audio_underruns, state.audioUnderruns), color = Color.White)
                            state.advertisedAudio.takeIf { it.isNotBlank() }?.let {
                                Text(stringResource(R.string.player_stats_advertised, it), color = Color.White)
                            }
                            state.advertisedVideo.takeIf { it.isNotBlank() }?.let {
                                Text(stringResource(R.string.player_stats_advertised_video, it), color = Color.White)
                            }
                            // The server's own codes, unmapped. Everywhere else these become a sentence,
                            // because CamelCase English in a nynorsk interface helps nobody — but this panel
                            // exists to say what the server said, and one mapped sentence hides the other
                            // reasons it listed alongside it.
                            state.transcodeReasons.takeIf { it.isNotEmpty() }?.let {
                                Text(stringResource(R.string.player_stats_server_codes, it.joinToString(", ")), color = Color.White)
                            }
                            // Why this stream stepped down, when it did. The server's codes say what the
                            // server decided; this says what happened on the device to make it decide that,
                            // which until now only logcat knew — and a television has no logcat.
                            state.fallback.takeIf { it.isNotBlank() }?.let {
                                Text(stringResource(R.string.player_stats_fallback, it), color = Color.White)
                            }
                            val status = when {
                                player.playbackState == androidx.media3.common.Player.STATE_BUFFERING -> R.string.player_stats_buffering
                                player.isPlaying -> R.string.player_stats_playing
                                else -> R.string.player_stats_paused
                            }
                            Text("${stringResource(R.string.player_stats_buffer)} ${player.totalBufferedDuration / 1000}s · ${player.bufferedPercentage}% · ${stringResource(status)}", color = Color.White)
                            // Dropped frames are the one number that tells you the device cannot keep up,
                            // as opposed to the network not keeping up. Worth its own line.
                            (player as? androidx.media3.exoplayer.ExoPlayer)?.videoDecoderCounters
                                ?.droppedBufferCount?.let {
                                Text(stringResource(R.string.player_stats_dropped, it), color = Color.White)
                            }
                        }
                    }
                }
            }
        }
        if (!kids && menu == null && !statsVisible && !offline) (thumbnailPosition ?: remoteSeekTargetMs)?.let { position ->
            val width = if (isTelevision) 200.dp else 168.dp
            if (showControls && timelineTrack != androidx.compose.ui.geometry.Rect.Zero) {
                // Over the point being sought, following it along the timeline.
                val fraction = if (state.durationMs > 0) position.toFloat() / state.durationMs else 0f
                SeekPreviewPlacement(timelineTrack, fraction) {
                    PlaybackSeekPreview(position, state.trickplay, state.chapters, state.source, width = width)
                }
            } else if (isTelevision) {
                // Seeking with the controls hidden: just above the small time at the bottom.
                PlaybackSeekPreview(position, state.trickplay, state.chapters, state.source,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 104.dp), width = width)
            }
        }
        gestureFeedback?.let { feedback ->
            Surface(Modifier.align(Alignment.Center).testTag("player-gesture-feedback"),
                color = Color.Black.copy(alpha = .76f), shape = RoundedCornerShape(16.dp)) {
                Text(stringResource(if (feedback.axis == PlaybackTouchAxis.BRIGHTNESS) R.string.player_brightness else R.string.player_volume) +
                    " · " + java.text.NumberFormat.getPercentInstance().format(feedback.fraction),
                    Modifier.padding(horizontal = 24.dp, vertical = 16.dp), color = Color.White)
            }
        }
        menu?.let { page ->
            PlayerOptionsMenu(page, state, adjustments, offline, isTelevision, fillVideo, appearance.subtitleStyle,
                onPage = { menu = it; interaction++ },
                onDismiss = { menu = null; controls = true; returnToOptions = true; interaction++ },
                onAudio = onAudio, onSubtitle = onSubtitle, onQuality = onQuality, onSeek = onSeek, onAdjust = onAdjust,
                onStyle = { appearancePreferences.personalization = appearance.copy(subtitleStyle = it) },
                onFrameMode = { fillVideo = !fillVideo },
                onStats = { menu = null; statsVisible = true; controls = true; interaction++ },
                onRotate = onRotate, onMiniPlayer = onMiniPlayer?.let { action -> { menu = null; action() } })
        }
        if (introArtworkUrl != null) PlayerIntro(introArtworkUrl, introSource, introHeld) { introFailed = true }
    }
    }
}

/** Ends the hold on the intro picture when the first video frame is drawn, or after a safety delay. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun PlayerIntroRelease(url: String?, player: androidx.media3.common.Player?, onRelease: () -> Unit) {
    val release by rememberUpdatedState(onRelease)
    if (url == null) return
    DisposableEffect(player) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onRenderedFirstFrame() { release() }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }
    // Never leave a picture over a player that cannot draw (audio only, a stalled start).
    LaunchedEffect(url) { delay(IntroGiveUpMs); release() }
}

private const val IntroGiveUpMs = 8_000L
private const val IntroFadeMs = 250

/**
 * The intro picture, over everything while [held]; once released it fades out over [IntroFadeMs] and
 * leaves the tree. The fade runs at its real length whatever the system's animator scale is.
 */
@Composable
private fun PlayerIntro(url: String, source: ServiceKind?, held: Boolean, onFailed: () -> Unit) {
    val alpha = remember { androidx.compose.animation.core.Animatable(1f) }
    var gone by remember { mutableStateOf(false) }
    LaunchedEffect(held) {
        if (held) { alpha.snapTo(1f); gone = false; return@LaunchedEffect }
        kotlinx.coroutines.withContext(object : androidx.compose.ui.MotionDurationScale {
            override val scaleFactor: Float get() = 1f
        }) { alpha.animateTo(0f, tween(IntroFadeMs)) }
        gone = true
    }
    if (gone) return
    Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value }.background(Color.Black).testTag("player-intro")
        .clearAndSetSemantics { }) {
        app.reelstack.ui.components.MediaArtwork(url, null, Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop, source = source, crossfadeDurationMillis = 0,
            onError = onFailed)
    }
}

/**
 * The header's second line, written the way every other screen writes it.
 *
 * When a series has no name of its own on the server the title falls back to the episode's, and the
 * line under it would then repeat the same words — so the name drops out and only the numbers stay.
 */
@Composable
private fun PlayerScreenState.subtitleLine(): String {
    if (season == null && episode == null) return subtitle
    val full = app.reelstack.ui.components.episodeLine(season, episode, subtitle)
    val name = app.reelstack.ui.components.episodeTitle(subtitle, episode)
    return if (name.isNotBlank() && title.contains(name, ignoreCase = true)) {
        app.reelstack.ui.components.episodeLine(season, episode, "")
    } else full
}

@Composable
internal fun Modifier.neutralPlayerFocus(interaction: androidx.compose.foundation.interaction.MutableInteractionSource,
    shape: androidx.compose.ui.graphics.Shape): Modifier {
    val focused by interaction.collectIsFocusedAsState()
    return border(if (focused) 2.dp else 0.dp, if (focused) Color.White else Color.Transparent, shape)
}

@Composable
private fun Modifier.remoteFocus(enabled: Boolean): Modifier {
    var focused by remember { mutableStateOf(false) }
    return if (!enabled) this else onFocusChanged { focused = it.isFocused }
        .border(if (focused) 3.dp else 0.dp, if (focused) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
}

@Composable
private fun PlayerHeader(
    title: String,
    subtitle: String,
    onClose: () -> Unit,
    showTitle: Boolean = true,
    showBack: Boolean = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK) != android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (showBack) IconButton(onClick = onClose, modifier = Modifier.size(44.dp).background(Color.Black.copy(alpha = .45f), CircleShape).testTag("player-close")) {
            Icon(app.reelstack.ui.components.SpoleIcons.ArrowBack, stringResource(R.string.action_back))
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)
            .graphicsLayer { alpha = if (showTitle) 1f else 0f }
            .then(if (showTitle) Modifier else Modifier.clearAndSetSemantics {})) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            actions()
        }
    }
}
/**
 * «Neste episode» in the corner, as in Emby and as the owner chose it: no picture, the episode's name
 * and where it is in the series, «Spel neste» and «Skjul». The countdown is calm: it fills «Spel neste»
 * from the left, from a dimmed accent to the full one, and starts the episode when the button is full.
 * No seconds are written out; the count is still spoken to TalkBack.
 */
@Composable
private fun NextEpisodeCard(state: PlayerScreenState, onPlay: () -> Unit, onCancel: () -> Unit,
    focus: FocusRequester, modifier: Modifier = Modifier) {
    val next = state.nextEpisode ?: return
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pill = RoundedCornerShape(50)
    val accent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onPrimary
    val total = state.nextEpisodeCountdownTotalSeconds.coerceAtLeast(1)
    // Elapsed share of the countdown, eased over each second so the light moves on steadily.
    val target = state.nextEpisodeCountdown?.let { (1f - it.toFloat() / total).coerceIn(0f, 1f) } ?: 1f
    val fill by androidx.compose.animation.core.animateFloatAsState(target,
        tween(if (state.nextEpisodeCountdown != null) 1_000 else 0, easing = androidx.compose.animation.core.LinearEasing),
        label = "next-episode-fill")
    val countdownText = state.nextEpisodeCountdown?.let { stringResource(R.string.next_episode_countdown, it) }
    Surface(modifier.widthIn(max = 296.dp).fillMaxWidth()
        .focusGroup().testTag("player-next-episode"), shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = .92f), contentColor = Color.White, tonalElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .06f))) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.player_next_episode), style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = .62f))
                Text(next.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(app.reelstack.ui.components.episodeLine(next.season, next.episode, next.subtitle),
                    style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = Color.White.copy(alpha = .62f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.runtime.CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                    Box(Modifier.weight(1f).heightIn(min = 44.dp).focusRequester(focus)
                        .neutralPlayerFocus(interaction, pill).clip(pill)
                        .background(androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.background, accent, .58f))
                        .clickable(interactionSource = interaction, indication = null, role = androidx.compose.ui.semantics.Role.Button,
                            onClick = onPlay)
                        .semantics { if (countdownText != null) stateDescription = countdownText }
                        .testTag("player-next-play"), contentAlignment = Alignment.CenterStart) {
                        Box(Modifier.matchParentSize()) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(accent).testTag("player-next-progress"))
                        }
                        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(app.reelstack.ui.components.SpoleIcons.PlaySimple, null, Modifier.size(16.dp), tint = ink)
                            Text(stringResource(R.string.next_episode_play), color = ink, fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    if (!state.ended || state.nextEpisodeCountdown != null) {
                        val cancelInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Box(Modifier.heightIn(min = 44.dp).neutralPlayerFocus(cancelInteraction, pill).clip(pill)
                            .background(Color.White.copy(alpha = .08f))
                            .clickable(interactionSource = cancelInteraction, indication = null,
                                role = androidx.compose.ui.semantics.Role.Button, onClick = onCancel)
                            .padding(horizontal = 18.dp).testTag("player-next-cancel"), contentAlignment = Alignment.Center) {
                            Text(stringResource(if (state.ended) R.string.next_episode_cancel else R.string.next_episode_hide),
                                style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** The last episode should close with a small decision, never a dead frame of finished video. */
@Composable
private fun SeriesFinishedCard(onClose: () -> Unit, focus: FocusRequester, modifier: Modifier = Modifier) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)
    Surface(modifier.widthIn(max = 276.dp).fillMaxWidth().focusGroup().testTag("player-series-finished"),
        shape = shape, color = Color.Black.copy(alpha = .64f), contentColor = Color.White, tonalElevation = 0.dp) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(app.reelstack.ui.components.SpoleIcons.Done, null, Modifier.size(22.dp), tint = Color.White)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.player_series_finished), style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.player_series_finished_hint), style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = .7f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = onClose, interactionSource = interaction, shape = shape,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).focusRequester(focus)
                    .neutralPlayerFocus(interaction, shape).testTag("player-series-finished-close")) {
                Text(stringResource(R.string.player_return_to_series))
            }
        }
    }
}

/**
 * "Skip the intro", when the server knows where the intro is. The same button skips a recap or a
 * preview, and at the end of credits that run to the end of the file it becomes "Next episode".
 *
 * This is the one thing people install a Jellyfin plugin for, and the marks it produces were
 * sitting on the server unused. The button only exists while the playhead is actually inside a
 * marked stretch, so it is never a control looking for something to do; most libraries have never
 * been scanned and will never see it at all. [segmentOffer] decides when it is there: for six
 * seconds from the start of the stretch, afterwards only while the controls are.
 *
 * It sits above the transport controls rather than among them, because it is an offer with a
 * deadline and not a permanent part of the player. On television it takes focus when it first
 * appears, so a remote can reach it without hunting and OK on it skips; when it only comes back
 * because the controls did, the controls keep their focus.
 */
@Composable
private fun SkipSegmentButton(state: PlayerScreenState, controlsVisible: Boolean, onSkip: () -> Unit,
    onFocusWithin: (Boolean) -> Unit = {}) {
    val offer = state.segmentOffer(controlsVisible) ?: return
    if (state.busy || state.error != null || state.awaitingResume || state.ended) return
    val action = offer.action
    val focus = remember(state.itemId, action) { FocusRequester() }
    val currentFocusCallback by androidx.compose.runtime.rememberUpdatedState(onFocusWithin)
    val fresh by androidx.compose.runtime.rememberUpdatedState(offer.fresh)
    DisposableEffect(state.itemId, action) { onDispose { currentFocusCallback(false) } }
    LaunchedEffect(state.itemId, action) {
        androidx.compose.runtime.withFrameNanos { }
        if (fresh) runCatching { focus.requestFocus() }
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
        Button(
            onClick = onSkip,
            shape = RoundedCornerShape(14.dp),
            // Dark glass over the film rather than a block of accent colour: it is an offer, not an alarm.
            colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = .66f), contentColor = Color.White),
            modifier = Modifier.heightIn(min = 48.dp).focusRing(RoundedCornerShape(14.dp)).focusRequester(focus)
                .onFocusChanged { currentFocusCallback(it.hasFocus) }.testTag("player-skip-segment"),
        ) {
            Text(stringResource(action.labelRes()))
            Icon(app.reelstack.ui.components.SpoleIcons.ChevronRight, null, Modifier.padding(start = 6.dp).size(18.dp))
        }
    }
}
