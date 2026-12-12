package app.reelstack.ui.julekalender

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.reelstack.data.julekalender.JulekalenderTheme
import app.reelstack.data.model.LibraryMedia
import app.reelstack.ui.components.MediaArtwork
import app.reelstack.ui.theme.landSpec
import app.reelstack.ui.theme.motionSpec
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The camera goes in: a gentle start so the picture is seen to grow, a soft landing at the screen's edges. */
private val WalkEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/** The leaf swings with a little overshoot: cubic-bezier(.3, 1.3, .4, 1). */
private val SwingEasing = CubicBezierEasing(0.3f, 1.3f, 0.4f, 1f)

private const val SparkCount = 22

/** The overlay's alpha while it waits: too little to see, enough to be drawn. */
private const val RestAlpha = 0.004f

/** The walk in takes this long on the clock of the wall, whatever the system's animator scale is. */
internal const val SwingMs = 320f
internal const val ZoomMs = 620f
internal const val SparkMs = 760f
internal const val WalkInMs = SwingMs + ZoomMs

/** How far the scene is pushed past while the camera goes through the opening. */
internal const val ScenePush = 0.25f
/** The shrink back into the door takes this long on the wall clock. */
internal const val BackMs = 600f

/** A number the walk moves, read in graphics layers and draw blocks only. */
@Stable
internal class WalkValue(initial: Float) {
    private val state = mutableFloatStateOf(initial)
    val value: Float get() = state.floatValue
    fun set(v: Float) { state.floatValue = v }
}

/**
 * The state of one walk into (or back out of) a door.
 *
 * Three numbers carry all of it: the leaf's [angle], the [sparks] flying out of the opening and the
 * [zoom] of the picture, from sitting in the door (0) to filling the screen (1). Composables read
 * them only in graphics layers and draw blocks.
 */
@Stable
internal class DoorWalk {
    val angle = WalkValue(0f)
    val sparks = WalkValue(0f)
    val zoom = WalkValue(0f)

    /** The door in play (0 for none), whose leaf follows [angle]. */
    var door by mutableStateOf(0)

    /** The picture's overlay is composed from the start of a walk-in until the walk back has ended. */
    var showing by mutableStateOf(false)

    /** Where that door sits, relative to the page. */
    var bounds by mutableStateOf(Rect.Zero)

    /**
     * The door in focus has a picture to walk into: the overlay is composed and drawn (all but invisibly)
     * ahead of time, so the first frame of the zoom composes, decodes and uploads nothing.
     */
    var armed by mutableStateOf(false)

    /** Gets ready to walk into [number], whose door sits at [at]; null disarms. */
    fun arm(at: Rect?) {
        if (busy) return
        armed = at != null
        if (at != null) bounds = at
    }

    /** True from the first touch of a walk until it has finished; a second press in between is ignored. */
    var busy by mutableStateOf(false)

    /** The size of the scene while the camera goes in: 1 at rest, [1 + ScenePush] at the end. */
    val sceneScale: Float get() = 1f + ScenePush * zoom.value

    /** Puts the three numbers where they are [ms] into the walk in. */
    fun applyWalkIn(ms: Float, startAngle: Float) {
        angle.set(startAngle + (WideOpenDegrees - startAngle) * SwingEasing.transform((ms / SwingMs).coerceIn(0f, 1f)))
        sparks.set((ms / SparkMs).coerceIn(0f, 1f))
        zoom.set(WalkEasing.transform(((ms - SwingMs) / ZoomMs).coerceIn(0f, 1f)))
    }

    /**
     * In: the door swings open, light and sparks come out, the picture grows to the whole screen.
     *
     * The progress comes from the frame clock, not from an animation spec, so it takes [WalkInMs] of
     * real time also when the device runs its animations at half length. With [motion] off nothing moves.
     */
    suspend fun walkIn(number: Int, from: Rect, startAngle: Float, motion: Boolean) {
        busy = true
        door = number
        bounds = from
        showing = true
        if (!motion) {
            angle.set(AjarDegrees)
            return
        }
        applyWalkIn(0f, startAngle)
        var first = -1L
        do {
            val finished = withFrameNanos { now ->
                if (first < 0L) first = now
                val ms = (now - first) / 1_000_000f
                applyWalkIn(ms, startAngle)
                ms >= WalkInMs
            }
        } while (!finished)
    }

    /** Puts the numbers where they are [ms] into the walk out, which starts from the full-screen picture. */
    fun applyWalkOut(ms: Float, fromAngle: Float) {
        val t = (ms / BackMs).coerceIn(0f, 1f)
        zoom.set(1f - WalkEasing.transform(t))
        // The leaf closes during the second half, once the picture has mostly gone into the door.
        angle.set(fromAngle * (1f - WalkEasing.transform(((t - 0.5f) * 2f).coerceIn(0f, 1f))))
    }

    /**
     * Out: the picture, still full-screen as the walk-in left it, shrinks back into the door, which
     * swings shut; the door then shows its own state again (a watched or begun door its picture). Driven by the frame clock like the walk in, so it takes [BackMs] of real time.
     */
    suspend fun walkOut(motion: Boolean) {
        if (door == 0) return
        if (!motion) {
            zoom.set(0f)
            angle.set(0f)
        } else {
            zoom.set(1f)
            val from = angle.value
            var first = -1L
            do {
                val finished = withFrameNanos { now ->
                    if (first < 0L) first = now
                    val ms = (now - first) / 1_000_000f
                    applyWalkOut(ms, from)
                    ms >= BackMs
                }
            } while (!finished)
        }
        showing = false
        busy = false
        // No door is swinging any more: each shows its own face, with nothing left ajar.
        door = 0
    }

    /** The walk-in ended without anything to walk into (the player never opened). */
    suspend fun abandon(motion: Boolean) = walkOut(motion)
}

/**
 * The window of one frame of the walk: where it sits, how big it is, and the uniform scale at which a
 * full-screen layer just covers it. One instance lives with the overlay and is refilled each frame.
 */
private class WalkWindow {
    var cw = 0f
    var ch = 0f
    var cx = 0f
    var cy = 0f
    var scale = 1f
    val path = Path()

    fun update(walk: DoorWalk, sw: Float, sh: Float, z: Float) {
        val r = walk.bounds
        cw = r.width + (sw - r.width) * z
        ch = r.height + (sh - r.height) * z
        cx = r.center.x + (sw / 2f - r.center.x) * z
        cy = r.center.y + (sh / 2f - r.center.y) * z
        scale = max(cw / sw, ch / sh)
    }
}

/**
 * The picture of the episode, growing from the door to the whole screen.
 *
 * One full-screen layer, scaled uniformly so it just covers a window that moves and grows from the
 * door's bounds to the screen's, and clipped to that window. The picture is therefore never
 * stretched, only cropped more the smaller the window is.
 */
@Composable
internal fun DoorWalkOverlay(
    walk: DoorWalk, episode: LibraryMedia?, theme: JulekalenderTheme, screen: androidx.compose.ui.unit.IntSize, modifier: Modifier = Modifier,
) {
    if (!walk.showing && !walk.armed) return
    val warm = pal(theme.palette.warm)
    val accent = pal(theme.palette.accent)
    val url = episode?.doorPictureUrl()
    val window = remember { WalkWindow() }
    Box(
        modifier.fillMaxSize()
            .graphicsLayer {
                val z = walk.zoom.value
                // Before the zoom the layer is all but invisible, not hidden: a hidden layer is not drawn,
                // and its first draw (texture upload, offscreen buffer) would then fall on the zoom's first frame.
                if (walk.bounds.isEmpty) {
                    alpha = 0f
                    return@graphicsLayer
                }
                window.update(walk, size.width, size.height, z)
                transformOrigin = TransformOrigin.Center
                scaleX = window.scale
                scaleY = window.scale
                translationX = window.cx - size.width / 2f
                translationY = window.cy - size.height / 2f
                alpha = if (z <= 0f) RestAlpha else (z / 0.12f).coerceAtMost(1f)
            }
            .drawWithContent {
                // The clip is a reused path in the layer's own (unscaled) space, centred on the layer.
                val z = walk.zoom.value
                if (walk.bounds.isEmpty) return@drawWithContent
                window.update(walk, size.width, size.height, z)
                val w = window.cw / window.scale
                val h = window.ch / window.scale
                val radius = 14.dp.toPx() * (1f - z) / window.scale
                window.path.reset()
                window.path.addRoundRect(
                    RoundRect((size.width - w) / 2f, (size.height - h) / 2f, (size.width + w) / 2f, (size.height + h) / 2f, CornerRadius(radius)),
                )
                clipPath(window.path) { this@drawWithContent.drawContent() }
            },
    ) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(warm, accent))))
        if (url != null) {
            // The request is the one [prefetchWalkImage] made, so it is answered from the memory cache.
            MediaArtwork(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                source = episode.source, crossfadeDurationMillis = 0, requestSize = screen)
        }
    }
}

/** Warm light and sparks flowing out of the opened door, in the theme's accent and warm colours. */
internal fun Modifier.doorLightAndSparks(walk: DoorWalk, theme: JulekalenderTheme): Modifier = this.drawBehind {
    val p = walk.sparks.value
    if (p <= 0f || p >= 1f || walk.door == 0) return@drawBehind
    val warm = pal(theme.palette.warm)
    val accent = pal(theme.palette.accent)
    val r = walk.bounds
    val origin = Offset(r.left + r.width * 0.18f, r.center.y)
    // Light first: it swells while the door is opening and is gone before the picture fills the screen.
    val swell = sin(p * PI.toFloat())
    drawRect(
        Brush.radialGradient(listOf(warm.a(0.5f * swell), Color.Transparent), center = origin, radius = r.height * (1.2f + 3f * p)),
    )
    val reach = r.height * 2.4f
    for (i in 0 until SparkCount) {
        val angle = (hash01(i, 11) * 1.5f - 0.75f) * PI.toFloat()
        val speed = 0.35f + 0.65f * hash01(i, 12)
        val travel = (1f - (1f - p) * (1f - p)) * speed * reach
        val at = Offset(origin.x + cos(angle) * travel, origin.y + sin(angle) * travel - p * r.height * 0.3f)
        val colour = (if (i % 2 == 0) accent else warm).a((1f - p).coerceIn(0f, 1f))
        val size = (2.5f + 3.5f * hash01(i, 13)) * (1f - p * 0.6f) * density
        if (i % 3 == 0) fourStar(at, size * 1.8f, colour) else drawCircle(colour, size * 0.6f, at)
    }
}

/** Fades the doors away while the picture takes over the screen. */
internal fun Modifier.fadeWithWalk(walk: DoorWalk): Modifier = this.graphicsLayer {
    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
    alpha = 1f - min(1f, walk.zoom.value * 1.8f)
}

/**
 * The camera push: the page (scene and doors) grows to [1 + ScenePush] about the door being walked
 * into, so the opening seems to come at the viewer. Read in the layer, so a frame recomposes nothing.
 */
internal fun Modifier.pushWithWalk(walk: DoorWalk): Modifier = this.graphicsLayer {
    val s = walk.sceneScale
    if (s == 1f) return@graphicsLayer
    val c = walk.bounds.center
    transformOrigin = TransformOrigin(c.x / size.width.coerceAtLeast(1f), c.y / size.height.coerceAtLeast(1f))
    scaleX = s
    scaleY = s
}
