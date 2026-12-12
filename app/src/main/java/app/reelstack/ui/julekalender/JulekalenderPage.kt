package app.reelstack.ui.julekalender

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.reelstack.R
import app.reelstack.data.julekalender.Advent
import app.reelstack.data.julekalender.Julekalender
import app.reelstack.data.julekalender.JulekalenderThemes
import app.reelstack.data.julekalender.Luke
import app.reelstack.data.julekalender.LukeState
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.isEpisodePlaceholder
import app.reelstack.data.model.librarySizedArtwork
import app.reelstack.ui.components.MediaArtwork
import app.reelstack.ui.components.SpoleIcons
import app.reelstack.ui.components.SpoleSecondaryButton
import app.reelstack.ui.components.isTelevision
import app.reelstack.ui.theme.LocalMotionEnabled
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val DoorCount = 24

/** How long the page waits for the player to take the screen before it walks back out of the door. */
private const val PlayerStartMs = 6_000L
private const val MessageMs = 2_600L
private const val StartFocusFrames = 40
private const val ResumeWaitMs = 1_000L
private const val ResumeHoldMs = 200L

/** How long focus must rest on a door before its walk picture is fetched and its overlay prepared. */
internal const val WalkRestMs = 250L

/**
 * Puts focus on door [target] when the page opens, and keeps it there against the system's own first focus.
 *
 * The page lives in a dialog window: a request made before the window has focus can "land" and then be
 * overtaken when the window gains focus and the first door is focused instead. So it (1) waits until
 * [windowReady] (for at most [WindowWaitFrames] frames), (2) asks each frame until a request lands,
 * and (3) keeps watching for [WatchNanos] of frame time: if focus has gone to another door
 * ([currentFocus]) it asks again, at most [MaxRetargets] times. A direction key-down ([userMoved]) ends it at once.
 * It always asks for [target], never for whichever door has focus at the moment.
 */
internal suspend fun landStartFocus(
    target: Int, request: (Int) -> Boolean, currentFocus: () -> Int, userMoved: () -> Boolean,
    windowReady: () -> Boolean = { true }, frames: Int = StartFocusFrames, guard: Boolean = true, nextFrame: suspend () -> Long,
) {
    var waited = 0
    while (guard && !windowReady() && waited++ < WindowWaitFrames) nextFrame()
    var landed = false
    var tries = 0
    while (tries++ < frames) {
        if (userMoved()) return
        if (request(target)) { landed = true; break }
        nextFrame()
    }
    // Only a television has the dialog's late focus to guard against; a phone's user may tap at once.
    if (!landed || !guard) return
    val start = nextFrame()
    var retargets = 0
    while (nextFrame() - start < WatchNanos) {
        if (userMoved()) return
        if (currentFocus() != target && retargets < MaxRetargets) { retargets++; request(target) }
    }
}

private const val WindowWaitFrames = 60
private const val WatchNanos = 800_000_000L
private const val MaxRetargets = 5

/** Where focus starts: the door walked into before, otherwise today's door (or the first that is ready, or 1). */
internal fun startFocusTarget(returnDoor: Int, startNumber: Int): Int = if (returnDoor > 0) returnDoor else startNumber

/** Only a D-pad direction going down is the user steering focus; the OK that opened the page, its key-up and Back are not. */
internal fun androidx.compose.ui.input.key.KeyEvent.isDirectionKeyDown(): Boolean =
    type == androidx.compose.ui.input.key.KeyEventType.KeyDown &&
        key in setOf(androidx.compose.ui.input.key.Key.DirectionLeft, androidx.compose.ui.input.key.Key.DirectionRight,
            androidx.compose.ui.input.key.Key.DirectionUp, androidx.compose.ui.input.key.Key.DirectionDown)

/**
 * The page's picture: the series' own backdrop over the whole screen, dimmed, darker
 * on the left where the words are, with a soft vignette. Slow, sparse snow falls over it. Without a picture,
 * a calm gradient in the theme's night colour.
 */
@Composable
private fun CalendarBackdrop(calendar: Julekalender, theme: app.reelstack.data.julekalender.JulekalenderTheme, modifier: Modifier = Modifier) {
    val night = pal(theme.palette.night)
    val config = LocalConfiguration.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val size = remember(config.screenWidthDp, config.screenHeightDp, density.density) {
        androidx.compose.ui.unit.IntSize((config.screenWidthDp * density.density).toInt().coerceAtLeast(1),
            (config.screenHeightDp * density.density).toInt().coerceAtLeast(1))
    }
    Box(modifier.background(Brush.verticalGradient(listOf(night.mix(Color.White, 0.06f), night)))) {
        calendar.backdropUrl?.let { url ->
            MediaArtwork(
                url = librarySizedArtwork(url, size.width), contentDescription = null,
                modifier = Modifier.fillMaxSize().testTag("julekalender-backdrop"),
                contentScale = ContentScale.Crop, source = calendar.key.source, protectAspectRatio = false,
                crossfadeDurationMillis = 700, requestSize = size,
            )
        }
        // Dimmed all over, then darker towards the words and the foot of the screen.
        Spacer(Modifier.fillMaxSize().background(Color.Black.a(0.48f)))
        Spacer(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to Color.Black.a(0.62f), 0.42f to Color.Black.a(0.30f), 1f to Color.Black.a(0.22f))))
        Spacer(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0.55f to Color.Transparent, 1f to Color.Black.a(0.45f))))
        JuleSnow(SnowFlakes, Modifier.fillMaxSize())
    }
}

/** Few flakes: snow that is noticed, not watched. */
private const val SnowFlakes = 28

/**
 * One advent calendar: 24 doors on the theme's scene, a panel for the door in focus, and the walk into
 * the episode behind a door. [onPlay] is called once the picture fills the screen (at once with motion
 * off); the caller opens the player. When the page is shown again after a play, the picture shrinks
 * back into the door.
 */
@Composable
fun JulekalenderPage(
    calendar: Julekalender,
    date: LocalDate,
    kids: Boolean,
    onPlay: (LibraryMedia) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** Clears this calendar's started episodes from Continue watching; the button shows only when given. */
    onRemoveFromContinue: (() -> Unit)? = null,
    /** Whether the calendar is hidden from Dagens luker, and the way back; the button shows only when hidden. */
    hidden: Boolean = false,
    onUnhide: (() -> Unit)? = null,
    seasonLabel: String? = null,
) {
    val theme = remember(calendar.themeKey) { JulekalenderThemes.byKey(calendar.themeKey) }
    val motion = LocalMotionEnabled.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // Resolved in composition, so the callbacks below carry no Context lookups.
    val resources = androidx.compose.ui.platform.LocalResources.current
    val missingText = stringResource(R.string.julekalender_missing)
    val opensInText = { number: Int, days: Int -> resources.getQuantityString(R.plurals.julekalender_opens_in, days, number, days) }
    val windowInfo = androidx.compose.ui.platform.LocalWindowInfo.current
    val television = isTelevision()
    val locale = LocalConfiguration.current.locales[0]
    val doors = calendar.doors
    val todayNumber = Advent.day(date)
    val count = doors.size.coerceAtMost(DoorCount)
    val walk = remember { DoorWalk() }
    val requesters = remember { List(DoorCount) { FocusRequester() } }
    val bounds = remember { HashMap<Int, Rect>() }
    val origin = remember { floatArrayOf(0f, 0f) }
    // Set by the first key press, so the start focus never overrides the user.
    val userMoved = remember { booleanArrayOf(false) }
    val startNumber = remember(calendar.key) { (calendar.today(date) ?: calendar.next(date))?.number ?: 1 }
    var focusedNumber by rememberSaveable { mutableIntStateOf(startNumber) }
    var shake by remember { mutableStateOf(0 to 0) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<Luke?>(null) }
    var menuFor by remember { mutableStateOf<Luke?>(null) }
    // 0 idle, 1 the player was asked for, 2 this page has been stopped behind it.
    var phase by remember { mutableIntStateOf(0) }
    // Doors walked into during this visit (bit n), so they stay ajar when another door is walked into.
    var ajarMask by rememberSaveable { mutableIntStateOf(0) }
    // The door last walked into (0 on a fresh open): where focus belongs again when the page is rebuilt or shown again.
    var returnDoor by rememberSaveable { mutableIntStateOf(0) }

    fun say(text: String) { message = text }

    fun walkBack() {
        scope.launch {
            // The page comes back under the player's fade. The picture is still full-screen; wait until the
            // window is in front again, and a beat more, so the shrink is seen and not played behind the fade.
            if (motion) {
                kotlinx.coroutines.withTimeoutOrNull(ResumeWaitMs) { snapshotFlow { windowInfo.isWindowFocused }.first { it } }
                delay(ResumeHoldMs)
            }
            walk.walkOut(motion)
            phase = 0
            runCatching { requesters[(startFocusTarget(returnDoor, focusedNumber) - 1).coerceIn(0, DoorCount - 1)].requestFocus() }
        }
    }

    fun start(luke: Luke) {
        val episode = luke.episode ?: return
        if (walk.busy) return
        returnDoor = luke.number
        scope.launch {
            walk.walkIn(luke.number, bounds[luke.number] ?: Rect.Zero,
                when {
                    luke.state == LukeState.OPENED || ajarMask and (1 shl luke.number) != 0 -> AjarDegrees
                    luke.started() -> StartedDegrees
                    else -> 0f
                }, motion)
            ajarMask = ajarMask or (1 shl luke.number)
            phase = 1
            onPlay(episode)
        }
    }

    fun activate(luke: Luke) {
        if (walk.busy) return
        when (luke.state) {
            LukeState.MISSING -> say(missingText)
            LukeState.LOCKED -> {
                shake = luke.number to (shake.second + 1)
                val days = Advent.daysUntilDoor(luke.number, date)
                say(opensInText(luke.number, days))
            }
            else -> start(luke)
        }
    }

    // The player takes the screen when this page stops; showing it again walks back out of the door.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if ((event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) && phase == 1) phase = 2
            if (event == Lifecycle.Event.ON_RESUME && phase == 2) walkBack()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    // A player that never opened must not leave the screen filled with a picture.
    LaunchedEffect(phase) {
        if (phase == 1) {
            delay(PlayerStartMs)
            if (phase == 1) walkBack()
        }
    }
    LaunchedEffect(message) {
        if (message != null) {
            delay(MessageMs)
            message = null
        }
    }
    // The doors are laid out after this effect first runs (they live in a sub-composition), so the first
    // requests find nothing to focus; ask again each frame until one lands, or the system's own first
    // focus (door 1) would win over today's.
    // The target never comes from [focusedNumber]: the dialog's default focus lands on door 1 in the first
    // frame, and onFocusChanged has set it to 1 before this effect runs.
    LaunchedEffect(Unit) {
        val target = startFocusTarget(returnDoor, startNumber)
        landStartFocus(target, { n -> runCatching { requesters[(n - 1).coerceIn(0, DoorCount - 1)].requestFocus() }.getOrDefault(false) },
            { focusedNumber }, { userMoved[0] }, { windowInfo.isWindowFocused }, guard = television) { withFrameNanos { it } }
    }

    BoxWithConstraints(modifier.fillMaxSize().onPreviewKeyEvent { if (it.isDirectionKeyDown()) userMoved[0] = true; false }
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial); userMoved[0] = true } }.onGloballyPositioned {
        val at = it.positionInRoot()
        origin[0] = at.x
        origin[1] = at.y
    }) {
        val wide = maxWidth >= 840.dp
        val columns = if (wide) 6 else 4
        val rows = DoorCount / columns
        val tv = isTelevision()
        val density = androidx.compose.ui.platform.LocalDensity.current
        val screenPx = remember(maxWidth, maxHeight, density.density) {
            androidx.compose.ui.unit.IntSize((maxWidth.value * density.density).toInt().coerceAtLeast(1),
                (maxHeight.value * density.density).toInt().coerceAtLeast(1))
        }
        val shown = doors.getOrNull(focusedNumber - 1) ?: doors.firstOrNull()
        // The door in focus is the one most likely walked into next: decode its picture now, and keep the
        // overlay ready, so the walk's first zoom frame has nothing left to do.
        val walkable = shown?.takeIf { it.state != LukeState.MISSING && it.state != LukeState.LOCKED }
        val walkUrl = walkable?.episode?.doorPictureUrl()
        // Only a door that has been rested on is prepared; stepping across the grid fetches nothing.
        LaunchedEffect(walkUrl, screenPx) {
            delay(WalkRestMs)
            if (walkUrl != null) prefetchWalkImage(context, walkUrl, walkable?.episode?.source, screenPx)
        }
        LaunchedEffect(walkUrl, focusedNumber) {
            walk.arm(null)
            delay(WalkRestMs)
            // The door's bounds arrive with its first layout; wait for them.
            var at: Rect? = null
            repeat(30) { if (at == null) { at = walkable?.let { bounds[it.number] }; if (at == null) withFrameNanos { } } }
            walk.arm(if (walkUrl != null) at else null)
        }

        // The camera push: scene and doors grow together about the door being walked into.
        Box(Modifier.fillMaxSize().pushWithWalk(walk)) {
        CalendarBackdrop(calendar, theme, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().fadeWithWalk(walk)) {
            val grid: @Composable (Modifier) -> Unit = { gridModifier ->
                // A soft shadow under the doors keeps them readable, and a free band at the bottom
                // leaves the scene's foreground in view. The gaps have room for a door that has grown.
                Column(gridModifier, verticalArrangement = Arrangement.spacedBy(if (wide) 14.dp else 12.dp)) {
                    for (row in 0 until rows) {
                        val first = row * columns + 1
                        val rowZ = if (focusedNumber in first until first + columns) 1f else 0f
                        Row(Modifier.weight(1f).fillMaxWidth().zIndex(rowZ), horizontalArrangement = Arrangement.spacedBy(if (wide) 16.dp else 12.dp)) {
                            for (col in 0 until columns) {
                                val index = row * columns + col
                                val luke = doors.getOrNull(index) ?: continue
                                val number = luke.number
                                val focusModifier = Modifier
                                    .focusRequester(requesters[index])
                                    .focusProperties {
                                        left = if (index > 0) requesters[index - 1] else FocusRequester.Cancel
                                        right = if (index < count - 1) requesters[index + 1] else FocusRequester.Cancel
                                        up = if (index - columns >= 0) requesters[index - columns] else FocusRequester.Cancel
                                        down = if (index + columns <= count - 1) requesters[index + columns] else FocusRequester.Cancel
                                    }
                                    .onFocusChanged { if (it.hasFocus) focusedNumber = number }
                                LukeDoor(
                                    luke = luke, theme = theme, focused = focusedNumber == number && tv,
                                    today = number == todayNumber,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    swing = if (walk.door == number) ({ walk.angle.value }) else null,
                                    ajar = ajarMask and (1 shl number) != 0,
                                    shakeKey = if (shake.first == number) shake.second else 0,
                                    numberScale = if (kids) 1.25f else 1f,
                                    focusModifier = focusModifier,
                                    onBounds = { bounds[number] = it.translate(-origin[0], -origin[1]) },
                                    onClick = { focusedNumber = number; activate(luke) },
                                    onLongClick = if (!kids && doorMenuHasItems(luke, onRemoveFromContinue != null, hidden && onUnhide != null)) ({ menuFor = luke }) else null,
                                )
                            }
                        }
                    }
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize().padding(start = 48.dp, end = 40.dp, top = 36.dp, bottom = 32.dp)) {
                    Column(Modifier.width(380.dp).fillMaxHeight()) {
                        Spacer(Modifier.weight(0.6f))
                        Header(calendar, theme, seasonLabel, big = true)
                        if (shown != null) InfoPanel(calendar, shown, date, theme, locale, big = true)
                        Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.width(40.dp))
                    grid(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.weight(1f)) { Header(calendar, theme, seasonLabel, big = false) }
                        IconButton(onClick = onBack, Modifier.size(48.dp)) {
                            Icon(SpoleIcons.Close, stringResource(R.string.action_close), tint = pal(theme.palette.text))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (shown != null) InfoPanel(calendar, shown, date, theme, locale, big = false)
                    Spacer(Modifier.height(12.dp))
                    grid(Modifier.weight(1f).fillMaxWidth())
                }
            }
            message?.let { text ->
                Box(Modifier.fillMaxSize().padding(bottom = 28.dp), contentAlignment = Alignment.BottomCenter) {
                    Text(text, Modifier.background(Color.Black.a(0.55f), RoundedCornerShape(50))
                        .border(1.dp, Color.White.a(0.10f), RoundedCornerShape(50))
                        .padding(horizontal = 22.dp, vertical = 11.dp).testTag("julekalender-message"),
                        color = Color.White.a(0.92f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        }
        val playing = doors.getOrNull(walk.door - 1)
        DoorWalkOverlay(walk, if (walk.showing) playing?.episode else shown?.episode, theme, screenPx)
    }

    menuFor?.let { luke ->
        DoorMenu(
            luke = luke,
            onOpenNow = if (luke.canOpenEarly()) ({ menuFor = null; start(luke) }) else null,
            onRemoveFromContinue = onRemoveFromContinue?.let { remove -> { menuFor = null; remove() } },
            onUnhide = if (hidden) onUnhide?.let { unhide -> { menuFor = null; unhide() } } else null,
            onDismiss = { menuFor = null },
        )
    }
    confirm?.let { luke ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(stringResource(R.string.julekalender_open_anyway_title, luke.number)) },
            confirmButton = {
                SpoleSecondaryButton(onClick = { confirm = null; start(luke) }) {
                    Text(stringResource(R.string.julekalender_open_anyway))
                }
            },
            dismissButton = {
                SpoleSecondaryButton(onClick = { confirm = null }) { Text(stringResource(R.string.julekalender_wait)) }
            },
        )
    }
}

/** Whether a door's menu (long press) has anything to offer: open early, take out of Continue, show in Dagens luker again. */
internal fun doorMenuHasItems(luke: Luke, canRemove: Boolean, canUnhide: Boolean): Boolean =
    luke.canOpenEarly() || canRemove || canUnhide

private fun Luke.canOpenEarly(): Boolean = state == LukeState.LOCKED && episode?.available == true

/** A door's few actions, opened with a long press. Focus starts on the first, so the remote shows where it is. */
@Composable
private fun DoorMenu(luke: Luke, onOpenNow: (() -> Unit)?, onRemoveFromContinue: (() -> Unit)?, onUnhide: (() -> Unit)?, onDismiss: () -> Unit) {
    val first = remember { FocusRequester() }
    val firstAction = when {
        onOpenNow != null -> 0
        onRemoveFromContinue != null -> 1
        else -> 2
    }
    fun Modifier.startHere(index: Int): Modifier = if (index == firstAction) this.focusRequester(first) else this
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.julekalender_door_title, luke.number)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onOpenNow != null) SpoleSecondaryButton(onClick = onOpenNow, Modifier.fillMaxWidth().startHere(0).testTag("luke-menu-open")) {
                    Text(stringResource(R.string.julekalender_open_anyway))
                }
                if (onRemoveFromContinue != null) SpoleSecondaryButton(onClick = onRemoveFromContinue,
                    Modifier.fillMaxWidth().startHere(1).testTag("julekalender-remove-resume")) {
                    Text(stringResource(R.string.library_remove_resume))
                }
                if (onUnhide != null) SpoleSecondaryButton(onClick = onUnhide, Modifier.fillMaxWidth().startHere(2).testTag("julekalender-unhide")) {
                    Text(stringResource(R.string.julekalender_show_todays))
                }
            }
        },
        confirmButton = {},
        dismissButton = { SpoleSecondaryButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
    LaunchedEffect(Unit) {
        repeat(10) {
            if (runCatching { first.requestFocus() }.isSuccess) return@LaunchedEffect
            withFrameNanos { }
        }
    }
}

@Composable
private fun Header(calendar: Julekalender, theme: app.reelstack.data.julekalender.JulekalenderTheme, seasonLabel: String?, big: Boolean) {
    val year = calendar.year
    val caption = when {
        year == null -> seasonLabel
        seasonLabel == null -> year.toString()
        calendar.key.season == year -> seasonLabel
        else -> stringResource(R.string.julekalender_season_year, seasonLabel, year)
    }
    Column {
        JulekalenderTitle(calendar, maxHeight = if (big) 96.dp else 72.dp)
        if (caption != null) {
            Text(caption, Modifier.padding(top = if (big) 8.dp else 4.dp),
                color = pal(theme.palette.text), fontWeight = FontWeight.Medium,
                fontSize = if (big) 19.sp else 15.sp)
        }
    }
}

/** A title the server made up from the number («Episode 7», «Luke 7», «Del 7»): says nothing the door does not. */
internal fun isNumberTitle(title: String?): Boolean =
    title.isNullOrBlank() || Regex("""^\s*(episode|episod|ep\.?|luke|del|part|e)\s*\d+\s*$""", RegexOption.IGNORE_CASE).matches(title)

/**
 * The box beside the doors, about the focused one: a small line with its number and state («LUKE 7 · I DAG»), the
 * episode's own title and what it is about (or the surprise, for a door still locked), its length or how much is
 * left of it, and at the foot how far the calendar has come.
 */
@Composable
private fun InfoPanel(
    calendar: Julekalender,
    luke: Luke,
    date: LocalDate,
    theme: app.reelstack.data.julekalender.JulekalenderTheme,
    locale: java.util.Locale,
    big: Boolean,
) {
    val text = pal(theme.palette.text)
    val warm = pal(theme.palette.warm)
    // In January the doors still belong to the December before.
    val adventYear = Advent.seasonYear(date)
    val doorDate = LocalDate.of(adventYear, 12, luke.number)
    val daysAway = java.time.temporal.ChronoUnit.DAYS.between(date, doorDate).toInt()
    val started = luke.started()
    val locked = luke.state == LukeState.LOCKED
    val missing = luke.state == LukeState.MISSING
    val state = when {
        luke.state == LukeState.TODAY -> stringResource(R.string.julekalender_today_tag)
        started -> stringResource(R.string.julekalender_state_started)
        luke.state == LukeState.OPENED -> stringResource(R.string.julekalender_state_opened)
        luke.state == LukeState.READY -> stringResource(R.string.julekalender_state_ready)
        locked -> if (daysAway <= 1) stringResource(R.string.julekalender_headline_tomorrow_part)
            else pluralStringResource(R.plurals.julekalender_headline_in_days, daysAway, daysAway)
        else -> null
    }
    val doorTitle = stringResource(R.string.julekalender_door_title, luke.number)
    val episode = luke.episode
    // The episode's own title when it has one; one made from the number, or the series' name again, is no title.
    val ownTitle = episode?.title?.takeUnless { locked || missing || isEpisodePlaceholder(it) || isNumberTitle(it) ||
        app.reelstack.data.julekalender.stripCountryCode(it).equals(calendar.seriesTitle, ignoreCase = true) }
    val title = ownTitle ?: doorTitle
    // «LUKE 7 · I DAG» over an episode title; over «Luke 7» itself only the state, so the number is said once.
    val kicker = (if (ownTitle != null) listOfNotNull(doorTitle, state).joinToString(" · ") else state)?.uppercase(locale)
    val about = when {
        missing -> stringResource(R.string.julekalender_missing)
        locked -> stringResource(R.string.julekalender_surprise)
        else -> episode?.overview?.takeUnless(::isEpisodePlaceholder)
    }
    val minutes = episode?.runtimeMinutes?.takeIf { !locked && it > 0 }
    val progress = episode?.progress?.coerceIn(0f, 1f) ?: 0f
    val left = if (started && minutes != null) ((1f - progress) * minutes).toInt().coerceAtLeast(1) else null
    val opened = calendar.openedCount
    val ready = calendar.behind
    val progressText = when {
        ready > 0 -> pluralStringResource(R.plurals.julekalender_doors_ready, ready, ready)
        opened > 0 && calendar.hasNewDoorTomorrow(date) ->
            stringResource(R.string.julekalender_progress_tomorrow, opened)
        else -> stringResource(R.string.julekalender_progress, opened)
    }
    val kickerSize = if (big) 13.sp else 12.sp
    val headSize = if (big) 26.sp else 22.sp
    val bodySize = if (big) 16.sp else 14.sp
    val smallSize = if (big) 14.sp else 13.sp
    val progressSize = if (big) 18.sp else 15.sp
    Column(Modifier.fillMaxWidth().padding(top = if (big) 28.dp else 16.dp).testTag("julekalender-info")) {
        if (kicker != null) Text(kicker, color = if (luke.state == LukeState.TODAY || started) warm.mix(Color.White, 0.25f) else text.a(0.62f),
            fontSize = kickerSize, fontWeight = FontWeight.Medium, letterSpacing = 1.6.sp, maxLines = 1,
            modifier = Modifier.padding(bottom = 8.dp).testTag("julekalender-kicker"))
        Text(title, color = text.a(0.96f), fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium,
            fontSize = headSize, lineHeight = headSize * 1.18f, maxLines = if (ownTitle != null) 2 else 1, overflow = TextOverflow.Ellipsis)
        if (about != null) {
            Text(about, Modifier.padding(top = 10.dp).testTag("julekalender-about"), color = text.a(0.68f), fontSize = bodySize,
                lineHeight = bodySize * 1.45f, maxLines = if (big) 3 else 2, overflow = TextOverflow.Ellipsis)
        }
        if (left != null) {
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(72.dp).height(3.dp).background(text.a(0.18f), RoundedCornerShape(2.dp))) {
                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(warm.mix(Color.White, 0.25f), RoundedCornerShape(2.dp)))
                }
                Text(stringResource(R.string.julekalender_minutes_left, left), Modifier.padding(start = 10.dp), color = text.a(0.78f),
                    fontSize = smallSize)
            }
        } else if (minutes != null) {
            Text(stringResource(R.string.julekalender_minutes, minutes), Modifier.padding(top = 10.dp), color = text.a(0.78f), fontSize = smallSize)
        }
        Text(progressText, Modifier.fillMaxWidth().padding(top = 18.dp), color = text.a(0.96f), fontSize = progressSize,
            lineHeight = progressSize * 1.25f, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * The series' title: its clear logo (fitted, at most [maxHeight] tall and 8:3 wide) when the server has
 * one, otherwise, and while the logo loads or if it fails, the title in the serif face. The Home card
 * uses the same composable.
 */
@Composable
fun JulekalenderTitle(
    calendar: Julekalender,
    modifier: Modifier = Modifier,
    maxHeight: Dp = 120.dp,
    /** False when the caller writes the name itself; it is told through [onLogo] whether a logo shows instead. */
    showText: Boolean = true,
    onLogo: ((Boolean) -> Unit)? = null,
) {
    val theme = remember(calendar.themeKey) { JulekalenderThemes.byKey(calendar.themeKey) }
    val big = maxHeight >= 100.dp
    val logo = calendar.seriesLogoUrl
    var state by remember(logo) { mutableStateOf(if (logo == null) LogoState.NONE else LogoState.LOADING) }
    val latestOnLogo by androidx.compose.runtime.rememberUpdatedState(onLogo)
    LaunchedEffect(state) { latestOnLogo?.invoke(state == LogoState.LOADED) }
    if (showText && state != LogoState.LOADED) {
        // A long name steps down in size until it fits in two lines, rather than being cut.
        androidx.compose.foundation.text.BasicText(calendar.seriesTitle, modifier.testTag("julekalender-title-text"),
            style = androidx.compose.ui.text.TextStyle(color = pal(theme.palette.text), fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium, lineHeight = 1.18.em),
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
                minFontSize = if (big) 20.sp else 16.sp, maxFontSize = if (big) 34.sp else 26.sp, stepSize = 1.sp))
    }
    if (logo != null) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val request = remember(maxHeight, density.density) {
            androidx.compose.ui.unit.IntSize((maxHeight.value * 8f / 3f * density.density).toInt(), (maxHeight.value * density.density).toInt())
        }
        // Kept in the tree even on failure (at no size) so the state never flips the tree under a running load.
        val frame = when (state) {
            LogoState.LOADED -> modifier.widthIn(max = maxHeight * 8f / 3f).fillMaxWidth().height(maxHeight)
            LogoState.LOADING -> Modifier.size(1.dp)
            else -> Modifier.size(0.dp)
        }
        MediaArtwork(
            url = librarySizedArtwork(logo, request.width), contentDescription = calendar.seriesTitle,
            modifier = frame.testTag("julekalender-logo"), contentScale = ContentScale.Fit,
            source = calendar.key.source, protectAspectRatio = false, crossfadeDurationMillis = 0,
            alignment = Alignment.CenterStart, requestSize = request,
            onError = { state = LogoState.FAILED },
            onAspectRatio = { state = LogoState.LOADED },
        )
    }
}

private enum class LogoState { NONE, LOADING, LOADED, FAILED }
