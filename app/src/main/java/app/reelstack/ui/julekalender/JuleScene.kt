package app.reelstack.ui.julekalender

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.model.librarySizedArtwork
import app.reelstack.ui.components.MediaArtwork
import androidx.compose.ui.unit.LayoutDirection
import app.reelstack.data.julekalender.JulePalette
import app.reelstack.data.julekalender.JulekalenderTheme
import app.reelstack.data.julekalender.SceneKind
import app.reelstack.ui.theme.LocalMotionEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Where the ambient clock stands when motion is off: a pleasant, fixed moment instead of an empty layer. */
internal const val StillMillis = 7_300L

/** Throttle for the ambient clock: 30 frames a second is plenty for slow motion and spares a slow television. */
private const val AmbientFrameNanos = 33_000_000L

/**
 * The drawn scene behind a calendar's doors.
 *
 * The still picture is painted once per size into a bitmap held by `drawWithCache`; the one calm
 * motion of the theme ([drawAmbient]) lives on a separate layer that reads a frame clock only when
 * [animate] is true. With motion off nothing moves: the ambient layer is drawn once at a fixed time.
 */
@Composable
fun JuleSceneBackground(
    theme: JulekalenderTheme,
    modifier: Modifier = Modifier,
    animate: Boolean = LocalMotionEnabled.current,
    backdropUrl: String? = null,
    backdropSource: ServiceKind? = null,
) {
    val density = LocalDensity.current
    // Interiors have no sky to look through, so they never load the picture.
    val backdrop = backdropUrl?.takeIf { theme.scene.hasSky }
    val time = if (animate) rememberAmbientClock() else null
    Box(modifier) {
        if (backdrop != null) SeriesBackdrop(backdrop, backdropSource, theme, time)
        Spacer(
            Modifier.fillMaxSize().drawWithCache {
                val w = size.width.toInt().coerceAtLeast(1)
                val h = size.height.toInt().coerceAtLeast(1)
                val bitmap = ImageBitmap(w, h)
                CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), Size(w.toFloat(), h.toFloat())) {
                    drawJuleScene(theme, overBackdrop = backdrop != null)
                }
                onDrawBehind { drawImage(bitmap) }
            },
        )
        if (time != null) {
            Spacer(Modifier.fillMaxSize().drawBehind { drawAmbient(theme, time.value) })
        } else {
            Spacer(Modifier.fillMaxSize().drawBehind { drawAmbient(theme, StillMillis) })
        }
    }
}

/**
 * The series' own background picture behind the scene. It is scaled up 7 % so a pan of +-3 % of the
 * width (one 40 s sine period) never shows an edge; the pan is a graphicsLayer translation read from the
 * ambient clock in the layer block, so nothing recomposes per frame. Without motion it stands still.
 */
@Composable
private fun SeriesBackdrop(url: String, source: ServiceKind?, theme: JulekalenderTheme, time: State<Long>?) {
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val size = remember(config.screenWidthDp, config.screenHeightDp, density.density) {
        IntSize((config.screenWidthDp * density.density).toInt().coerceAtLeast(1),
            (config.screenHeightDp * density.density).toInt().coerceAtLeast(1))
    }
    val sized = remember(url, size.width) { librarySizedArtwork(url, size.width) }
    // Solid night under the picture: the translucent sky must never show what lies behind while it loads or fails.
    Spacer(Modifier.fillMaxSize().background(pal(theme.palette.night)))
    // Only the top of the screen, washed in the theme's own colour, so it reads as part of the scene
    // and not as a picture pasted on it.
    Box(Modifier.fillMaxWidth().fillMaxHeight(BackdropHeight).clipToBounds()) {
        MediaArtwork(
            url = sized, contentDescription = null,
            modifier = Modifier.fillMaxSize().testTag("julekalender-backdrop").graphicsLayer {
                scaleX = BackdropScale
                scaleY = BackdropScale
                val t = time?.value ?: 0L
                translationX = sin(2.0 * PI * t / BackdropPeriodMs).toFloat() * BackdropPan * this.size.width
            },
            contentScale = ContentScale.Crop, source = source, protectAspectRatio = false,
            crossfadeDurationMillis = 600, requestSize = size,
        )
        val night = pal(theme.palette.night)
        Spacer(Modifier.fillMaxSize().background(night.a(BackdropWash)))
        Spacer(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, night))))
    }
}

/** How much of the screen's height the series' picture covers, and how much of the theme's night is laid over it. */
internal const val BackdropHeight = 0.45f
internal const val BackdropWash = 0.55f

private const val BackdropScale = 1.07f
private const val BackdropPan = 0.03f
private const val BackdropPeriodMs = 40_000.0

/** Falling snow for a whole page, at most [MaxFlakes] flakes (the television's limit). */
@Composable
fun JuleSnow(count: Int, modifier: Modifier = Modifier) {
    val still = !LocalMotionEnabled.current
    val n = count.coerceIn(0, MaxFlakes)
    if (n == 0) return
    if (still) {
        Spacer(modifier.drawBehind { drawSnow(n, StillMillis, Color.White) })
    } else {
        val time = rememberAmbientClock()
        Spacer(modifier.drawBehind { drawSnow(n, time.value, Color.White) })
    }
}

/** A millisecond clock fed by the frame clock at 30 Hz; reading it in a draw block invalidates only that draw. */
@Composable
internal fun rememberAmbientClock(): androidx.compose.runtime.State<Long> {
    val state = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = androidx.compose.runtime.withFrameNanos { it }
        var last = start
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (now - last >= AmbientFrameNanos) {
                    last = now
                    state.longValue = (now - start) / 1_000_000L
                }
            }
        }
    }
    return state
}

/** The still picture of [theme]: the scene and the small motifs, no motion. */
fun DrawScope.drawJuleScene(theme: JulekalenderTheme, overBackdrop: Boolean = false) {
    val p = theme.palette
    drawSceneKind(theme, p, overBackdrop)
    vignette(pal(p.night))
    placeOrnaments(theme)
}

private fun DrawScope.drawSceneKind(theme: JulekalenderTheme, p: JulePalette, overBackdrop: Boolean) {
    when (theme.scene) {
        SceneKind.BLUE_MOUNTAINS -> blueMountains(p, overBackdrop)
        SceneKind.SHOP_STREET -> shopStreet(p, overBackdrop)
        SceneKind.OLD_PARLOUR -> oldParlour(p)
        SceneKind.PLAYROOM -> playroom(p, overBackdrop)
        SceneKind.SNOWY_FARM -> snowyFarm(p, overBackdrop)
        SceneKind.MOON_PEAK -> moonPeak(p, overBackdrop)
        SceneKind.FJORD_FERRY -> fjordFerry(p, overBackdrop)
        SceneKind.HILLSIDE_CAVE -> hillsideCave(p, overBackdrop)
        SceneKind.CASTLE_COURTYARD -> castleCourtyard(p, overBackdrop)
        SceneKind.CASTLE_NIGHT -> castleNight(p, overBackdrop)
        SceneKind.PIGSTY -> pigsty(p)
        SceneKind.BARN_WALL -> barnWall(p)
        SceneKind.SNOW_FOREST_PORTAL -> snowForestPortal(p, overBackdrop)
        SceneKind.VIDDA -> vidda(p, overBackdrop)
        SceneKind.ICE_DOMES -> iceDomes(p, overBackdrop)
        SceneKind.COSY_ROOM -> cosyRoom(p, overBackdrop)
        SceneKind.JUNKYARD -> junkyard(p, overBackdrop)
        SceneKind.INN_CORRIDOR -> innCorridor(p)
        SceneKind.KITCHEN_TABLE -> kitchenTable(p)
        SceneKind.BARN_CELLAR -> barnCellar(p)
        SceneKind.PETROL_STATION -> petrolStation(p, overBackdrop)
        SceneKind.PRESENTS_PARLOUR -> presentsParlour(p)
        SceneKind.SNOW_FOREST -> snowForest(p, overBackdrop)
    }
}

/**
 * Where the small motifs go, as square boxes. They are props of the scene, not badges: in landscape they hang
 * from the top edge (y <= 0.14) or stand on the ground (y >= 0.80), only right of x = 0.36 so the title and
 * info column stays clear; in portrait they stand along the ground (y >= 0.86) spread across the width.
 */
fun ornamentSlots(width: Float, height: Float, count: Int): List<Rect> {
    if (count <= 0) return emptyList()
    if (height > width) {
        val slot = width * 0.9f / count
        val s = minOf(slot * 0.85f, height * 0.1f)
        return List(count) { i ->
            val cx = width * 0.05f + slot * (i + 0.5f)
            Rect(cx - s / 2f, height * 0.87f, cx + s / 2f, height * 0.87f + s)
        }
    }
    val top = count / 2
    val ground = count - top
    val x0 = width * 0.36f
    val span = width * 0.62f
    val out = ArrayList<Rect>(count)
    for (i in 0 until count) {
        val hangs = i % 2 == 1
        val n = if (hangs) top else ground
        val slot = span / n
        val s = minOf(slot * 0.85f, height * 0.12f)
        val cx = x0 + slot * (i / 2 + 0.5f)
        val y = if (hangs) height * 0.015f else height * 0.84f
        out += Rect(cx - s / 2f, y, cx + s / 2f, y + s)
    }
    return out
}

private fun DrawScope.placeOrnaments(theme: JulekalenderTheme) {
    val p = theme.palette
    val slots = ornamentSlots(size.width, size.height, theme.ornaments.size)
    theme.ornaments.forEachIndexed { i, id ->
        val r = slots[i]
        val hangs = r.top < size.height * 0.5f
        if (hangs) {
            drawLine(pal(p.text).a(0.55f), Offset(r.center.x, 0f), Offset(r.center.x, r.top + r.height * 0.1f), strokeWidth = px * 1.4f)
        } else {
            drawOval(Color.Black.a(0.28f), Offset(r.left, r.bottom - r.height * 0.06f), Size(r.width, r.height * 0.12f))
        }
        drawOrnament(id, r.center, r.width, p)
    }
}

/** Darkens the corners a little so the middle, where the doors are, carries the light. */
private fun DrawScope.vignette(night: Color) {
    val c = Offset(size.width / 2f, size.height * 0.5f)
    val r = size.width * 0.72f
    drawRect(Brush.radialGradient(listOf(Color.Transparent, night.a(0.5f)), c, r))
}

// ---------------------------------------------------------------------------------------------
// Scenes. Each draws the whole canvas in back-to-front order.
// ---------------------------------------------------------------------------------------------

private fun DrawScope.blueMountains(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.35f), 0.55f to n.mix(m, 0.35f), 1f to m.mix(n, 0.3f))
    aurora(listOf(pal(0xFF5FE3B0), ac, pal(0xFF9B8CF0)), 0.14f, 0.04f, seed = 1)
    stars(80, h * 0.55f, tx)
    ridge(0.60f, 0.26f, 1, m.mix(n, 0.5f), snow = tx.a(0.85f), rim = ac.a(0.35f))
    ridge(0.77f, 0.17f, 3, m.mix(n, 0.7f), snow = tx.a(0.7f))
    // Røros-style timber houses in the valley
    for (i in 0 until 7) {
        val x = w * (0.035f + 0.14f * i + hash01(i, 4) * 0.02f)
        val bw = w * (0.075f + 0.02f * hash01(i, 5))
        val top = h * (0.875f - 0.01f * hash01(i, 6))
        gable(x, h * 0.96f, bw, top, wm.mix(n, 0.78f).mix(pal(0xFF5A2E1E), 0.25f), n.darker(0.5f), tx.a(0.9f), rise = h * 0.035f)
        windowPane(x + bw * 0.2f, top + h * 0.018f, bw * 0.2f, h * 0.026f, wm, 0.9f, n.darker(0.6f))
        windowPane(x + bw * 0.6f, top + h * 0.018f, bw * 0.2f, h * 0.026f, wm, 0.7f, n.darker(0.6f))
    }
    snowGround(h * 0.94f, tx.a(0.92f), ac.mix(m, 0.5f), seed = 3, bumps = 0.01f)
    pines(0.0f, 1f, 11, h * 0.99f, h * 0.17f, n.mix(pal(0xFF0E3B33), 0.45f), tx.a(0.85f), seed = 2)
}

private fun DrawScope.shopStreet(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.55f), 0.6f to n.darker(0.2f), 1f to n.mix(m, 0.2f))
    stars(45, h * 0.3f, tx, seed = 4)
    ShopHouses.forEachIndexed { i, s ->
        val x = s.x * w; val bw = s.w * w
        val top = h * (1f - s.h) - h * 0.08f
        val base = h * 0.92f
        gable(x, base, bw, top, n.mix(m, if (i % 2 == 0) 0.22f else 0.12f), n.darker(0.35f), tx.a(0.8f))
        // shopfront: striped awning over a warm window and a door
        val sy = top + h * 0.27f
        if (base - sy > h * 0.05f) {
            val ah = h * 0.03f
            val stripes = 6
            for (k in 0 until stripes) drawRect(if (k % 2 == 0) ac.mix(m, 0.2f) else tx.a(0.9f), Offset(x + bw * 0.08f + k * bw * 0.84f / stripes, sy), Size(bw * 0.84f / stripes + 1f, ah))
            drawRect(wm.a(0.18f), Offset(x + bw * 0.12f, sy + ah), Size(bw * 0.5f, base - sy - ah))
            drawRect(wm.mix(Color.White, 0.2f).a(0.55f), Offset(x + bw * 0.14f, sy + ah + 3f * px), Size(bw * 0.46f, base - sy - ah - 8f * px))
            drawRoundRect(n.darker(0.5f), Offset(x + bw * 0.68f, sy + ah + 4f * px), Size(bw * 0.2f, base - sy - ah - 4f * px), CornerRadius(bw * 0.08f, bw * 0.08f))
            drawCircle(wm, 1.8f * px, Offset(x + bw * 0.84f, base - (base - sy) * 0.35f))
        }
    }
    forEachShopWindow { x, y, ww, hh, i, k ->
        windowPane(x, y, ww, hh, wm, 0.55f + 0.35f * hash01(i * 4 + k, 3), n.darker(0.55f), tx.a(0.75f))
    }
    // cobbles and a snow edge
    drawRect(Brush.verticalGradient(listOf(n.mix(m, 0.25f), n.darker(0.2f)), startY = h * 0.92f, endY = h), Offset(0f, h * 0.92f), Size(w, h * 0.08f))
    for (row in 0 until 5) {
        var x = (row % 2) * w * 0.02f
        while (x < w) {
            drawRoundRect(tx.a(0.06f + 0.05f * hash01((x / 7).toInt(), row)), Offset(x, h * (0.935f + 0.014f * row)), Size(w * 0.032f, h * 0.011f), CornerRadius(3f * px, 3f * px))
            x += w * 0.04f
        }
    }
    drawRect(tx.a(0.9f), Offset(0f, h * 0.915f), Size(w, h * 0.012f))
    for (fx in ShopLamps) lampPost(w * fx, h * 0.6f, h * 0.92f, n.darker(0.6f), wm.lighter(0.2f))
}

private fun DrawScope.oldParlour(p: JulePalette) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    val wood = pal(0xFF4A2A1A)
    parlour(h * 0.66f, m.darker(0.38f), ac, wood, ac)
    floorBoards(h * 0.88f, wood.darker(0.15f), n.darker(0.6f), seed = 2)
    // two framed hills on the wall
    for ((fx, fy, fw) in listOf(Triple(0.47f, 0.13f, 0.1f), Triple(0.6f, 0.2f, 0.07f))) {
        val x = w * fx; val y = h * fy; val fh = w * fw * 1.2f
        drawRect(ac, Offset(x - 5f * px, y - 5f * px), Size(w * fw + 10f * px, fh + 10f * px))
        drawRect(n.mix(wm, 0.35f), Offset(x, y), Size(w * fw, fh))
        poly(wm.mix(n, 0.5f), Offset(x, y + fh), Offset(x + w * fw * 0.35f, y + fh * 0.45f), Offset(x + w * fw * 0.7f, y + fh * 0.8f), Offset(x + w * fw, y + fh * 0.55f), Offset(x + w * fw, y + fh))
    }
    // tiled stove on the right
    val sx = w * 0.78f; val sw = w * 0.15f; val sy = h * 0.3f
    drawRoundRect(tx.mix(wm, 0.15f), Offset(sx, sy), Size(sw, h * 0.58f), CornerRadius(8f * px, 8f * px))
    for (r in 1..10) drawLine(wm.mix(n, 0.4f).a(0.55f), Offset(sx, sy + r * h * 0.052f), Offset(sx + sw, sy + r * h * 0.052f), strokeWidth = px * 1.4f)
    for (c in 1..4) drawLine(wm.mix(n, 0.4f).a(0.55f), Offset(sx + c * sw / 5f, sy), Offset(sx + c * sw / 5f, sy + h * 0.58f), strokeWidth = px * 1.4f)
    drawRect(n.darker(0.5f), Offset(sx - 6f * px, sy - 8f * px), Size(sw + 12f * px, 10f * px))
    glow(Offset(sx + sw / 2, sy + h * 0.42f), sw * 1.2f, wm, 0.4f)
    drawRoundRect(n.darker(0.7f), Offset(sx + sw * 0.28f, sy + h * 0.36f), Size(sw * 0.44f, h * 0.12f), CornerRadius(5f * px, 5f * px))
    drawRoundRect(wm, Offset(sx + sw * 0.33f, sy + h * 0.38f), Size(sw * 0.34f, h * 0.08f), CornerRadius(4f * px, 4f * px))
    // pine garland swag with gold baubles and red bows
    val garland = Path().apply {
        moveTo(0f, h * 0.02f)
        var x = 0f
        while (x <= w) { lineTo(x, h * 0.03f + (1f - cos(x / w * 2f * PI.toFloat() * 3f)) * h * 0.025f); x += 6f }
    }
    drawPath(garland, wm.mix(Color.Black, 0.1f), style = Stroke(h * 0.035f, cap = StrokeCap.Round))
    drawPath(garland, wm.lighter(0.12f), style = Stroke(h * 0.012f, cap = StrokeCap.Round))
    for (i in 0..6) {
        val x = w * (i / 6f)
        val y = h * 0.03f + (1f - cos(x / w * 2f * PI.toFloat() * 3f)) * h * 0.025f
        drawCircle(ac, 4.5f * px, Offset(x + 14f * px, y + 5f * px))
        poly(m.lighter(0.1f), Offset(x, y), Offset(x - 12f * px, y - 7f * px), Offset(x - 12f * px, y + 8f * px))
        poly(m.lighter(0.1f), Offset(x, y), Offset(x + 12f * px, y - 7f * px), Offset(x + 12f * px, y + 8f * px))
        drawCircle(m.darker(0.2f), 3f * px, Offset(x, y))
    }
    glow(Offset(w * 0.2f, h * 0.55f), w * 0.4f, wm, 0.14f)
}

private fun DrawScope.playroom(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.1f), 1f to n.mix(m, 0.35f))
    val confetti = listOf(m, ac, wm, tx.a(0.9f))
    for (i in 0 until 46) {
        val c = Offset(hash01(i, 1) * w, hash01(i, 2) * h * 0.8f)
        drawCircle(confetti[i % 4].a(0.2f + 0.15f * hash01(i, 3)), (6f + 16f * hash01(i, 4)) * px, c)
    }
    // bunting across the top
    val line = Path().apply { moveTo(0f, h * 0.02f); quadraticTo(w * 0.5f, h * 0.17f, w, h * 0.02f) }
    drawPath(line, tx.a(0.7f), style = Stroke(px * 2f))
    for (i in 1..14) {
        val t = i / 15f
        val x = w * t
        val y = h * 0.02f + 2f * (1f - 0.0f) * 0f + (h * 0.15f) * 2f * t * (1f - t) * 1f
        poly(confetti[i % 4], Offset(x - 13f * px, y), Offset(x + 13f * px, y), Offset(x, y + 28f * px))
    }
    // balloons
    for (i in 0 until 5) {
        val x = w * (0.04f + 0.055f * i); val y = h * (0.2f + 0.05f * hash01(i, 8))
        drawOval(confetti[(i + 1) % 4], Offset(x - 16f * px, y - 21f * px), Size(32f * px, 42f * px))
        drawOval(Color.White.a(0.35f), Offset(x - 9f * px, y - 15f * px), Size(8f * px, 13f * px))
        drawLine(tx.a(0.6f), Offset(x, y + 21f * px), Offset(x + 4f * px, y + h * 0.18f), strokeWidth = px)
    }
    // toy shelf with blocks
    val sy = h * 0.8f
    drawRect(pal(0xFF8A5A33), Offset(0f, sy), Size(w, 8f * px))
    for (i in 0 until 16) {
        val bw = w * (0.03f + 0.014f * hash01(i, 5)); val bh = bw * (0.8f + 0.6f * hash01(i, 6))
        val x = w * (0.02f + 0.0625f * i)
        drawRect(confetti[i % 4], Offset(x, sy - bh), Size(bw, bh))
        drawRect(Color.White.a(0.25f), Offset(x, sy - bh), Size(bw, bh * 0.14f))
    }
    // striped rug
    for (i in 0 until 12) drawRect(confetti[i % 4], Offset(w * i / 12f, h * 0.9f), Size(w / 12f + 1f, h * 0.1f))
    drawRect(Color.Black.a(0.18f), Offset(0f, h * 0.9f), Size(w, h * 0.012f))
    // glitter dust, still
    for (i in 0 until 40) fourStar(Offset(hash01(i, 11) * w, hash01(i, 12) * h * 0.78f), (2.5f + 3.5f * hash01(i, 13)) * px, ac.a(0.7f))
}

private fun DrawScope.snowyFarm(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.25f), 0.6f to n.mix(m, 0.4f), 1f to m.mix(wm, 0.28f))
    stars(30, h * 0.4f, tx, seed = 6)
    ridge(0.68f, 0.09f, 2, m.mix(n, 0.45f), snow = tx.a(0.75f), steps = 12)
    pines(0.0f, 0.34f, 6, h * 0.76f, h * 0.2f, n.mix(pal(0xFF123A2E), 0.4f), tx.a(0.85f), seed = 3)
    // red barn
    val bx = w * 0.62f; val bw = w * 0.2f; val by = h * 0.82f; val bh = h * 0.17f
    drawRect(ac.darker(0.1f), Offset(bx, by - bh), Size(bw, bh))
    poly(n.darker(0.35f), Offset(bx - 8f * px, by - bh), Offset(bx + bw * 0.5f, by - bh - h * 0.1f), Offset(bx + bw + 8f * px, by - bh))
    poly(tx.a(0.88f), Offset(bx - 10f * px, by - bh + 2f * px), Offset(bx + bw * 0.5f, by - bh - h * 0.105f), Offset(bx + bw + 10f * px, by - bh + 2f * px), Offset(bx + bw * 0.5f, by - bh - h * 0.085f))
    drawRect(tx.a(0.9f), Offset(bx + bw * 0.3f, by - bh * 0.62f), Size(bw * 0.4f, bh * 0.62f))
    drawLine(ac.darker(0.1f), Offset(bx + bw * 0.3f, by - bh * 0.62f), Offset(bx + bw * 0.7f, by), strokeWidth = 4f * px)
    drawLine(ac.darker(0.1f), Offset(bx + bw * 0.7f, by - bh * 0.62f), Offset(bx + bw * 0.3f, by), strokeWidth = 4f * px)
    windowPane(bx + bw * 0.42f, by - bh - h * 0.055f, bw * 0.16f, h * 0.045f, wm, 1f, n.darker(0.5f))
    windowPane(bx + bw * 0.08f, by - bh * 0.7f, bw * 0.14f, bh * 0.22f, wm, 1f, tx.a(0.9f))
    // fence with snow caps
    snowGround(h * 0.8f, tx.a(0.93f), m.mix(tx, 0.35f), seed = 5)
    for (i in 0 until 22) {
        val x = w * (i / 21f)
        drawRect(n.mix(pal(0xFF5A3C28), 0.5f), Offset(x - 3f * px, h * 0.86f), Size(6f * px, h * 0.11f))
        drawRoundRect(tx.a(0.95f), Offset(x - 4.5f * px, h * 0.855f), Size(9f * px, 4f * px), CornerRadius(2f * px, 2f * px))
    }
    drawRect(n.mix(pal(0xFF5A3C28), 0.5f), Offset(0f, h * 0.885f), Size(w, 4f * px))
    drawRect(n.mix(pal(0xFF5A3C28), 0.5f), Offset(0f, h * 0.93f), Size(w, 4f * px))
    drawRect(tx.a(0.6f), Offset(0f, h * 0.883f), Size(w, 1.8f * px))
}

private fun DrawScope.moonPeak(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.2f), 0.5f to m.mix(n, 0.5f), 0.82f to m.mix(ac, 0.28f), 1f to ac.mix(n, 0.5f))
    stars(70, h * 0.5f, tx, seed = 8)
    moon(Offset(w * 0.78f, h * 0.2f), h * 0.075f, tx.mix(wm, 0.25f))
    // main peak with a lit and a shaded face
    val px0 = w * 0.3f; val py0 = h * 0.2f
    poly(m.mix(n, 0.55f), Offset(px0, py0), Offset(px0 - w * 0.34f, h * 0.85f), Offset(px0 + w * 0.42f, h * 0.85f))
    poly(m.mix(n, 0.78f), Offset(px0, py0), Offset(px0 + w * 0.05f, h * 0.52f), Offset(px0 + w * 0.42f, h * 0.85f))
    poly(tx.a(0.92f), Offset(px0, py0), Offset(px0 - w * 0.075f, h * 0.38f), Offset(px0 - w * 0.03f, h * 0.35f), Offset(px0 + w * 0.0f, h * 0.405f), Offset(px0 + w * 0.04f, h * 0.36f), Offset(px0 + w * 0.085f, h * 0.4f))
    ridge(0.72f, 0.11f, 4, m.mix(n, 0.62f), snow = tx.a(0.7f), rim = ac.a(0.3f), steps = 12)
    ridge(0.86f, 0.09f, 7, n.mix(m, 0.18f), steps = 12)
    // red evening light on the horizon
    glow(Offset(w * 0.5f, h * 0.9f), w * 0.55f, ac, 0.28f)
    // blueberry heath in the foreground
    drawRect(Brush.verticalGradient(listOf(n.darker(0.2f), n.darker(0.6f)), startY = h * 0.9f, endY = h), Offset(0f, h * 0.9f), Size(w, h * 0.1f))
    for (i in 0 until 40) {
        val x = w * hash01(i, 1); val y = h * (0.92f + 0.07f * hash01(i, 2))
        drawCircle(pal(0xFF3B5BA8).a(0.9f), (2.2f + 2.4f * hash01(i, 3)) * px, Offset(x, y))
        drawCircle(Color.White.a(0.35f), 0.9f * px, Offset(x - px, y - px))
    }
}

private fun DrawScope.fjordFerry(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.3f), 0.2f to n.mix(m, 0.3f), 1f to n)
    stars(40, h * 0.17f, tx, seed = 9)
    ridge(0.2f, 0.09f, 3, m.mix(n, 0.7f), snow = tx.a(0.6f), steps = 12)
    val top = h * 0.2f; val water = h * 0.7f
    hull(top, water, m.darker(0.28f), ac, tx)
    // deck rail posts
    for (i in 0 until 40) drawRect(tx.a(0.6f), Offset(w * i / 39f - px, top - 12f * px), Size(2f * px, 12f * px))
    drawRect(tx.a(0.7f), Offset(0f, top - 13f * px), Size(w, 2f * px))
    // under water
    drawRect(Brush.verticalGradient(listOf(m.mix(n, 0.2f).a(0.95f), n.darker(0.45f)), startY = water, endY = h), Offset(0f, water), Size(w, h - water))
    for (i in 0 until 7) {
        val x = w * (0.05f + 0.15f * i)
        poly(tx.a(0.05f), Offset(x, water), Offset(x + w * 0.05f, water), Offset(x + w * 0.16f, h), Offset(x + w * 0.07f, h))
    }
    val wave = Path().apply {
        moveTo(0f, water)
        var x = 0f
        while (x <= w) { lineTo(x, water + sin(x / w * 21f) * 4f * px); x += 6f }
    }
    drawPath(wave, tx.a(0.7f), style = Stroke(3f * px))
    drawPath(wave, ac.a(0.4f), style = Stroke(1f * px))
    for (i in 0 until 30) drawCircle(tx.a(0.22f), (1.5f + 3.5f * hash01(i, 1)) * px, Offset(hash01(i, 2) * w, water + (h - water) * (0.1f + 0.85f * hash01(i, 3))), style = Stroke(px))
    // wreck treasure: scattered gold stars on the seabed
    for (i in 0 until 9) fiveStar(Offset(w * (0.05f + 0.11f * i + 0.02f * hash01(i, 4)), h * (0.95f + 0.03f * hash01(i, 5))), (5f + 4f * hash01(i, 6)) * px, wm)
    glow(Offset(w * 0.5f, h), w * 0.4f, wm, 0.22f)
    // seaweed
    for (i in 0 until 10) {
        val x = w * (0.02f + 0.1f * i)
        val sw = Path().apply {
            moveTo(x, h)
            cubicTo(x - 12f * px, h * 0.96f, x + 12f * px, h * 0.92f, x, h * 0.88f)
        }
        drawPath(sw, m.mix(wm, 0.2f).a(0.5f), style = Stroke(3f * px, cap = StrokeCap.Round))
    }
}

private fun DrawScope.hillsideCave(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.3f), 0.7f to n.mix(m, 0.3f), 1f to m.mix(n, 0.4f))
    stars(60, h * 0.5f, tx, seed = 10)
    moon(Offset(w * 0.15f, h * 0.15f), h * 0.05f, tx.mix(wm, 0.3f), crescent = false)
    cave(h * 0.4f, m.mix(n, 0.35f), m.mix(tx, 0.08f), n.darker(0.7f), wm, listOf(0.22f to 0.62f, 0.45f to 0.55f, 0.68f to 0.64f, 0.88f to 0.58f))
    // farmhouse on the crest
    gable(w * 0.58f, h * 0.45f, w * 0.07f, h * 0.38f, ac.darker(0.1f), n.darker(0.4f), null, rise = h * 0.04f)
    windowPane(w * 0.595f, h * 0.395f, w * 0.015f, h * 0.026f, wm, 1f, n.darker(0.6f))
    // potato rows converging to the horizon
    val ground = h * 0.78f
    drawRect(Brush.verticalGradient(listOf(ac.mix(n, 0.55f), ac.mix(n, 0.8f)), startY = ground, endY = h), Offset(0f, ground), Size(w, h - ground))
    for (i in -9..9) {
        val vx = w * 0.5f + i * w * 0.012f
        val bx = w * 0.5f + i * w * 0.12f
        poly(ac.mix(n, 0.4f).a(0.85f), Offset(vx - 2f * px, ground), Offset(vx + 2f * px, ground), Offset(bx + w * 0.04f, h), Offset(bx - w * 0.04f, h))
    }
    for (i in 0 until 40) {
        val t = hash01(i, 1)
        val y = ground + (h - ground) * (0.15f + 0.8f * t)
        val x = w * (0.5f + (hash01(i, 2) - 0.5f) * (0.3f + 1.2f * t))
        drawOval(wm.mix(ac, 0.5f).a(0.55f), Offset(x, y), Size((4f + 8f * t) * px, (3f + 5f * t) * px))
    }
}

private fun DrawScope.castleCourtyard(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.3f), 0.7f to n.mix(m, 0.35f), 1f to m.mix(n, 0.3f))
    stars(50, h * 0.3f, tx, seed = 11)
    ridge(0.38f, 0.1f, 5, m.mix(n, 0.7f), steps = 12)
    // towers and curtain wall
    wall(0f, h * 0.33f, w, h * 0.5f, m.darker(0.05f), n.darker(0.45f), seed = 3)
    for (i in 0 until 25) drawRect(m.darker(0.05f), Offset(w * i / 25f, h * 0.285f), Size(w * 0.026f, h * 0.05f))
    for ((tx0, tw) in listOf(0.0f to 0.1f, 0.9f to 0.1f)) {
        wall(w * tx0, h * 0.2f, w * tw, h * 0.63f, m.lighter(0.04f), n.darker(0.45f), seed = 7, rows = 12)
        poly(ac.mix(n, 0.5f), Offset(w * tx0 - 6f * px, h * 0.2f), Offset(w * (tx0 + tw / 2), h * 0.07f), Offset(w * (tx0 + tw) + 6f * px, h * 0.2f))
        drawLine(wm, Offset(w * (tx0 + tw / 2), h * 0.07f), Offset(w * (tx0 + tw / 2), h * 0.03f), strokeWidth = 2f * px)
        poly(ac, Offset(w * (tx0 + tw / 2), h * 0.03f), Offset(w * (tx0 + tw / 2) + 26f * px, h * 0.045f), Offset(w * (tx0 + tw / 2), h * 0.06f))
    }
    // arched windows, lit
    for (i in 0 until 5) {
        val cx = w * (0.2f + 0.15f * i); val cy = h * 0.5f
        val arch = Path().apply {
            moveTo(cx - 12f * px, cy + 40f * px); lineTo(cx - 12f * px, cy)
            quadraticTo(cx, cy - 28f * px, cx + 12f * px, cy); lineTo(cx + 12f * px, cy + 40f * px); close()
        }
        glow(Offset(cx, cy + 14f * px), 60f * px, wm, 0.3f)
        drawPath(arch, wm.a(0.85f))
        drawPath(arch, n.darker(0.5f), style = Stroke(3.5f * px))
    }
    // gate with portcullis
    val gx = w * 0.5f
    val gate = Path().apply {
        moveTo(gx - w * 0.06f, h * 0.83f); lineTo(gx - w * 0.06f, h * 0.65f)
        quadraticTo(gx, h * 0.53f, gx + w * 0.06f, h * 0.65f); lineTo(gx + w * 0.06f, h * 0.83f); close()
    }
    drawPath(gate, n.darker(0.7f))
    for (i in -2..2) drawLine(m.mix(n, 0.5f), Offset(gx + i * w * 0.02f, h * 0.58f), Offset(gx + i * w * 0.02f, h * 0.83f), strokeWidth = 2.5f * px)
    for (j in 0..4) drawLine(m.mix(n, 0.5f), Offset(gx - w * 0.06f, h * 0.64f + j * h * 0.04f), Offset(gx + w * 0.06f, h * 0.64f + j * h * 0.04f), strokeWidth = 2.5f * px)
    // cobbled yard and torches
    drawRect(Brush.verticalGradient(listOf(m.mix(n, 0.55f), n.darker(0.2f)), startY = h * 0.83f, endY = h), Offset(0f, h * 0.83f), Size(w, h * 0.17f))
    for (r in 0 until 6) {
        var x = (r % 2) * w * 0.02f
        while (x < w) { drawRoundRect(tx.a(0.05f + 0.05f * hash01((x / 9).toInt(), r)), Offset(x, h * (0.845f + 0.027f * r)), Size(w * 0.036f, h * 0.02f), CornerRadius(4f * px, 4f * px)); x += w * 0.045f }
    }
    for (fx in listOf(0.2f, 0.8f)) {
        drawRect(n.darker(0.6f), Offset(w * fx - 2f * px, h * 0.62f), Size(4f * px, h * 0.2f))
        glow(Offset(w * fx, h * 0.6f), h * 0.12f, wm, 0.7f)
        poly(wm.lighter(0.1f), Offset(w * fx - 7f * px, h * 0.62f), Offset(w * fx, h * 0.55f), Offset(w * fx + 7f * px, h * 0.62f))
    }
}

private fun DrawScope.castleNight(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.3f), 0.55f to n.mix(m, 0.35f), 1f to m.mix(n, 0.2f))
    stars(60, h * 0.5f, tx, seed = 12)
    moon(Offset(w * 0.72f, h * 0.2f), h * 0.09f, tx.mix(wm, 0.15f), crescent = false)
    for (i in 0 until 5) drawOval(n.mix(m, 0.4f).a(0.55f), Offset(w * (0.1f + 0.2f * i), h * (0.18f + 0.07f * hash01(i, 2))), Size(w * 0.22f, h * 0.035f))
    ridge(0.55f, 0.08f, 6, m.mix(n, 0.55f), steps = 10)
    // the castle: keep, towers with conical roofs, lit windows
    val dark = n.darker(0.55f)
    fun tower(cx: Float, bw: Float, top: Float, roof: Float) {
        drawRect(dark, Offset(cx - bw / 2, top), Size(bw, h * 0.9f - top))
        poly(dark.mix(m, 0.2f), Offset(cx - bw * 0.62f, top), Offset(cx, top - roof), Offset(cx + bw * 0.62f, top))
        windowPane(cx - bw * 0.14f, top + h * 0.05f, bw * 0.28f, h * 0.05f, wm, 1f, dark)
        windowPane(cx - bw * 0.14f, top + h * 0.17f, bw * 0.28f, h * 0.05f, wm, 0.7f, dark)
    }
    drawRect(dark, Offset(w * 0.22f, h * 0.5f), Size(w * 0.5f, h * 0.4f))
    for (i in 0 until 14) drawRect(dark, Offset(w * (0.22f + i * 0.0385f), h * 0.47f), Size(w * 0.02f, h * 0.035f))
    tower(w * 0.2f, w * 0.07f, h * 0.36f, h * 0.14f)
    tower(w * 0.47f, w * 0.09f, h * 0.24f, h * 0.17f)
    tower(w * 0.74f, w * 0.07f, h * 0.4f, h * 0.12f)
    for (i in 0 until 6) windowPane(w * (0.27f + 0.065f * i), h * 0.62f, w * 0.018f, h * 0.045f, wm, 0.5f + 0.4f * hash01(i, 3), dark)
    // lake with a reflection and a mine mouth in the hill
    drawRect(Brush.verticalGradient(listOf(m.mix(n, 0.4f), n.darker(0.5f)), startY = h * 0.9f, endY = h), Offset(0f, h * 0.9f), Size(w, h * 0.1f))
    for (i in 0 until 5) drawLine(wm.a(0.14f), Offset(w * (0.25f + 0.1f * i), h * 0.92f), Offset(w * (0.25f + 0.1f * i), h * 0.99f), strokeWidth = 4f * px)
    val mine = Path().apply {
        moveTo(w * 0.86f, h * 0.9f); lineTo(w * 0.86f, h * 0.8f); quadraticTo(w * 0.9f, h * 0.72f, w * 0.94f, h * 0.8f); lineTo(w * 0.94f, h * 0.9f); close()
    }
    glow(Offset(w * 0.9f, h * 0.84f), w * 0.07f, wm, 0.3f)
    drawPath(mine, n.darker(0.8f)); drawPath(mine, pal(0xFF5A3C28), style = Stroke(5f * px))
    drawRect(Color.Black.a(0.35f), Offset(0f, h * 0.88f), Size(w, h * 0.12f))
}

private fun DrawScope.pigsty(p: JulePalette) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    planks(0f, 0f, w, h * 0.78f, m.mix(n, 0.55f), n.darker(0.6f), count = 18, seed = 3)
    // straw floor
    drawRect(Brush.verticalGradient(listOf(ac.mix(n, 0.35f), ac.mix(n, 0.65f)), startY = h * 0.78f, endY = h), Offset(0f, h * 0.78f), Size(w, h * 0.22f))
    for (i in 0 until 220) {
        val x = hash01(i, 1) * w; val y = h * (0.78f + 0.22f * hash01(i, 2)); val l = (8f + 14f * hash01(i, 3)) * px
        val a = hash01(i, 4) * 3.14f
        drawLine(ac.mix(tx, 0.2f).a(0.5f), Offset(x, y), Offset(x + cos(a) * l, y + sin(a) * l * 0.4f), strokeWidth = 1.4f * px)
    }
    // two sagging strings of fairy lights, bulbs unlit here
    for (s in 0 until 2) {
        val y0 = h * (0.08f + 0.1f * s)
        val wire = Path().apply {
            moveTo(0f, y0)
            var x = 0f
            while (x <= w) { lineTo(x, y0 + (1f - cos(x / w * 2f * PI.toFloat() * 2f)) * h * 0.035f); x += 6f }
        }
        drawPath(wire, n.darker(0.6f), style = Stroke(2f * px))
        for (i in 0 until FairyBulbs) {
            val x = w * i / (FairyBulbs - 1f)
            val y = y0 + (1f - cos(x / w * 2f * PI.toFloat() * 2f)) * h * 0.035f
            drawCircle(fairyColor(i + s, p).a(0.6f), 5f * px, Offset(x, y + 8f * px))
        }
    }
    // a pen rail in front
    for (r in 0..1) drawRect(pal(0xFF5A3C28), Offset(0f, h * (0.84f + 0.07f * r)), Size(w, 6f * px))
    for (i in 0 until 12) drawRect(pal(0xFF4A2E1E), Offset(w * (0.03f + 0.09f * i), h * 0.8f), Size(8f * px, h * 0.2f))
}

internal const val FairyBulbs = 18
internal fun fairyColor(i: Int, p: JulePalette): Color = when (i % 3) {
    0 -> pal(p.warm); 1 -> pal(0xFFFF4F9A); else -> pal(p.accent)
}

private fun DrawScope.barnWall(p: JulePalette) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    planks(0f, 0f, w, h, m.mix(n, 0.45f), n.darker(0.5f), count = 20, seed = 5)
    // cross beam and a hayloft opening
    drawRect(n.mix(pal(0xFF3C2616), 0.6f), Offset(0f, h * 0.1f), Size(w, h * 0.035f))
    drawRect(n.mix(pal(0xFF3C2616), 0.6f), Offset(0f, h * 0.82f), Size(w, h * 0.035f))
    val lx = w * 0.7f; val ly = h * 0.22f; val lw = w * 0.2f; val lh = h * 0.3f
    drawRect(n.darker(0.7f), Offset(lx, ly), Size(lw, lh))
    drawRect(ac.mix(n, 0.45f), Offset(lx, ly + lh * 0.55f), Size(lw, lh * 0.45f))
    for (i in 0 until 40) {
        val x = lx + lw * hash01(i, 1); val y = ly + lh * (0.5f + 0.5f * hash01(i, 2))
        val a = hash01(i, 3) * 3f
        drawLine(ac.mix(tx, 0.3f).a(0.8f), Offset(x, y), Offset(x + cos(a) * 10f * px, y - sin(a) * 9f * px), strokeWidth = 1.5f * px)
    }
    drawRect(pal(0xFF3C2616), Offset(lx - 7f * px, ly - 7f * px), Size(lw + 14f * px, 7f * px))
    drawRect(pal(0xFF3C2616), Offset(lx - 7f * px, ly + lh), Size(lw + 14f * px, 7f * px))
    drawRect(pal(0xFF3C2616), Offset(lx - 7f * px, ly), Size(7f * px, lh))
    drawRect(pal(0xFF3C2616), Offset(lx + lw, ly), Size(7f * px, lh))
    // lantern light cone from the left
    val cone = Path().apply { moveTo(w * 0.2f, h * 0.16f); lineTo(w * 0.02f, h); lineTo(w * 0.42f, h); close() }
    drawPath(cone, Brush.verticalGradient(listOf(wm.a(0.3f), wm.a(0.0f)), startY = h * 0.16f, endY = h))
    drawRect(n.darker(0.6f), Offset(w * 0.2f - px, 0f), Size(2f * px, h * 0.12f))
    glow(Offset(w * 0.2f, h * 0.16f), h * 0.2f, wm, 0.55f)
    drawRoundRect(n.darker(0.5f), Offset(w * 0.2f - 9f * px, h * 0.12f), Size(18f * px, 26f * px), CornerRadius(4f * px, 4f * px))
    drawRoundRect(wm.lighter(0.3f), Offset(w * 0.2f - 6f * px, h * 0.125f + 4f * px), Size(12f * px, 18f * px), CornerRadius(3f * px, 3f * px))
    // stencilled bands and the hay-strewn floor
    drawRect(Brush.verticalGradient(listOf(ac.mix(n, 0.5f), ac.mix(n, 0.75f)), startY = h * 0.9f, endY = h), Offset(0f, h * 0.9f), Size(w, h * 0.1f))
    for (i in 0 until 90) {
        val x = hash01(i, 1) * w; val y = h * (0.9f + 0.1f * hash01(i, 2)); val a = hash01(i, 3) * 3f
        drawLine(ac.mix(tx, 0.25f).a(0.55f), Offset(x, y), Offset(x + cos(a) * 14f * px, y + sin(a) * 4f * px), strokeWidth = 1.5f * px)
    }
}

private fun DrawScope.snowForestPortal(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.35f), 0.6f to n.mix(m, 0.18f), 1f to m.mix(n, 0.55f))
    aurora(listOf(ac, m.lighter(0.15f), pal(0xFF8AF0C0)), 0.12f, 0.035f, seed = 2)
    stars(70, h * 0.45f, tx, seed = 13)
    ridge(0.58f, 0.12f, 8, m.mix(n, 0.7f), snow = tx.a(0.65f), steps = 12)
    pines(0f, 1f, 16, h * 0.7f, h * 0.2f, n.mix(pal(0xFF0F3A36), 0.5f), tx.a(0.75f), seed = 5)
    pines(0f, 1f, 11, h * 0.82f, h * 0.3f, n.mix(pal(0xFF0F3A36), 0.3f), tx.a(0.9f), seed = 7)
    snowGround(h * 0.84f, tx.a(0.92f), m.mix(tx, 0.3f), seed = 4)
    // the great trunk with a glowing portal ring
    val tx0 = w * 0.18f
    val trunk = Path().apply {
        moveTo(tx0 - w * 0.07f, h); cubicTo(tx0 - w * 0.03f, h * 0.7f, tx0 - w * 0.045f, h * 0.3f, tx0 - w * 0.025f, 0f)
        lineTo(tx0 + w * 0.03f, 0f); cubicTo(tx0 + w * 0.05f, h * 0.3f, tx0 + w * 0.035f, h * 0.7f, tx0 + w * 0.075f, h); close()
    }
    drawPath(trunk, Brush.horizontalGradient(listOf(n.darker(0.6f), n.mix(pal(0xFF3C2616), 0.45f), n.darker(0.6f)), startX = tx0 - w * 0.07f, endX = tx0 + w * 0.075f))
    glow(Offset(tx0, h * 0.54f), h * 0.2f, ac, 0.5f)
    drawCircle(ac.a(0.3f), h * 0.085f, Offset(tx0, h * 0.54f))
    drawCircle(ac.lighter(0.4f), h * 0.085f, Offset(tx0, h * 0.54f), style = Stroke(5f * px))
    drawCircle(tx.a(0.85f), h * 0.085f, Offset(tx0, h * 0.54f), style = Stroke(1.6f * px))
}

private fun DrawScope.vidda(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.3f), 0.5f to n.mix(m, 0.4f), 0.75f to m.mix(wm, 0.22f), 1f to m)
    aurora(listOf(ac, pal(0xFF8AF0C0), m.lighter(0.2f)), 0.1f, 0.03f, seed = 5, strength = 0.3f)
    stars(50, h * 0.4f, tx, seed = 14)
    ridge(0.7f, 0.06f, 9, m.mix(n, 0.4f), snow = tx.a(0.6f), steps = 16)
    snowGround(h * 0.72f, tx.a(0.88f), m.mix(tx, 0.35f), seed = 6, bumps = 0.012f)
    snowGround(h * 0.82f, tx.a(0.96f), m.mix(tx, 0.4f), seed = 9, bumps = 0.016f)
    // wind streaks and a sledge track bending toward the horizon
    for (i in 0 until 24) {
        val y = h * (0.74f + 0.24f * hash01(i, 1)); val x = w * hash01(i, 2); val l = w * (0.06f + 0.1f * hash01(i, 3))
        drawLine(tx.a(0.28f), Offset(x, y), Offset(x + l, y - 2f * px), strokeWidth = 1.6f * px, cap = StrokeCap.Round)
    }
    for (side in listOf(-1f, 1f)) {
        val track = Path().apply {
            moveTo(w * 0.52f + side * 14f * px, h)
            cubicTo(w * 0.5f + side * 8f * px, h * 0.9f, w * 0.62f, h * 0.84f, w * 0.7f, h * 0.76f)
        }
        drawPath(track, m.mix(n, 0.4f).a(0.5f), style = Stroke(3f * px, cap = StrokeCap.Round))
    }
}

private fun DrawScope.iceDomes(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.3f), 0.6f to n.mix(m, 0.45f), 1f to m.mix(ac, 0.15f))
    aurora(listOf(ac, pal(0xFF7A8CF0), pal(0xFF8AF0D4)), 0.14f, 0.035f, seed = 3, strength = 0.3f)
    stars(130, h * 0.6f, tx, seed = 15)
    glow(Offset(w * 0.62f, h * 0.16f), h * 0.2f, wm, 0.4f)
    fourStar(Offset(w * 0.62f, h * 0.16f), h * 0.07f, wm.lighter(0.3f), waist = 0.18f)
    ridge(0.74f, 0.08f, 10, m.mix(n, 0.5f), snow = tx.a(0.55f), steps = 14)
    snowGround(h * 0.8f, tx.a(0.9f), ac.mix(m, 0.5f), seed = 2, bumps = 0.01f)
    val ice = ac.mix(m, 0.45f)
    for ((fx, fr) in listOf(0.1f to 0.075f, 0.3f to 0.105f, 0.54f to 0.09f, 0.75f to 0.12f, 0.93f to 0.07f)) {
        dome(w * fx, h * 0.86f, h * fr * 2.2f, ice, tx, wm)
    }
    for (i in 0 until 30) drawCircle(tx.a(0.5f), (1.2f + 1.5f * hash01(i, 2)) * px, Offset(hash01(i, 1) * w, h * (0.86f + 0.12f * hash01(i, 3))))
}

private fun DrawScope.cosyRoom(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    // green wall with a wooden wainscot
    verticalSky(over, 0f to n.darker(0.35f), 1f to n)
    var x = 0f
    while (x < w) { drawRect(tx.a(0.05f), Offset(x, 0f), Size(w * 0.01f, h * 0.7f)); x += w * 0.05f }
    drawRect(Brush.verticalGradient(listOf(wm.lighter(0.05f), wm.darker(0.35f)), startY = h * 0.7f, endY = h), Offset(0f, h * 0.7f), Size(w, h * 0.3f))
    drawRect(ac.mix(wm, 0.4f), Offset(0f, h * 0.7f - 4f * px), Size(w, 8f * px))
    floorBoards(h * 0.86f, wm.darker(0.2f), n.darker(0.7f), seed = 6)
    // a window with snow outside
    val wx = w * 0.05f; val wy = h * 0.1f; val ww = w * 0.2f; val wh = h * 0.24f
    drawRect(wm.darker(0.1f), Offset(wx - 8f * px, wy - 8f * px), Size(ww + 16f * px, wh + 16f * px))
    drawRect(Brush.verticalGradient(listOf(pal(0xFF16243F), pal(0xFF2B4268)), startY = wy, endY = wy + wh), Offset(wx, wy), Size(ww, wh))
    for (i in 0 until 26) drawCircle(tx.a(0.7f), (1.1f + 1.4f * hash01(i, 2)) * px, Offset(wx + ww * hash01(i, 1), wy + wh * hash01(i, 3)))
    drawRect(wm.darker(0.1f), Offset(wx + ww / 2 - 3f * px, wy), Size(6f * px, wh))
    drawRect(wm.darker(0.1f), Offset(wx, wy + wh / 2 - 3f * px), Size(ww, 6f * px))
    drawRoundRect(tx.a(0.92f), Offset(wx - 12f * px, wy + wh + 6f * px), Size(ww + 24f * px, 10f * px), CornerRadius(5f * px, 5f * px))
    glow(Offset(w * 0.15f, h * 0.22f), w * 0.2f, pal(0xFF9BB8F0), 0.12f)
    // garland with red bows
    val g = Path().apply {
        moveTo(0f, h * 0.03f)
        var gx = 0f
        while (gx <= w) { lineTo(gx, h * 0.03f + (1f - cos(gx / w * 2f * PI.toFloat() * 2.5f)) * h * 0.02f); gx += 6f }
    }
    drawPath(g, n.mix(Color.Black, 0.3f), style = Stroke(h * 0.04f, cap = StrokeCap.Round))
    drawPath(g, n.lighter(0.15f), style = Stroke(h * 0.014f, cap = StrokeCap.Round))
    for (i in 0..4) {
        val bx = w * (0.1f + 0.2f * i)
        val by = h * 0.03f + (1f - cos(bx / w * 2f * PI.toFloat() * 2.5f)) * h * 0.02f
        poly(m, Offset(bx, by), Offset(bx - 14f * px, by - 8f * px), Offset(bx - 14f * px, by + 9f * px))
        poly(m, Offset(bx, by), Offset(bx + 14f * px, by - 8f * px), Offset(bx + 14f * px, by + 9f * px))
        drawCircle(m.darker(0.25f), 3.5f * px, Offset(bx, by))
    }
    // a rug and the warm lamp light
    drawRoundRect(m.mix(n, 0.3f), Offset(w * 0.1f, h * 0.91f), Size(w * 0.8f, h * 0.07f), CornerRadius(10f * px, 10f * px))
    drawRoundRect(ac.a(0.7f), Offset(w * 0.11f, h * 0.925f), Size(w * 0.78f, h * 0.04f), CornerRadius(8f * px, 8f * px), style = Stroke(2f * px))
    // a shelf with jars and a small tree by the wall, so the room is lived in
    val shelfY = h * 0.52f
    drawRoundRect(wm.darker(0.05f), Offset(w * 0.5f, shelfY), Size(w * 0.46f, 9f * px), CornerRadius(3f * px, 3f * px))
    for (i in 0 until 7) {
        val jx = w * (0.53f + 0.06f * i); val jh = h * (0.07f + 0.03f * hash01(i, 4)); val jw = w * 0.03f
        drawRoundRect(listOf(ac, m, tx.a(0.85f), wm.lighter(0.2f))[i % 4], Offset(jx, shelfY - jh), Size(jw, jh), CornerRadius(5f * px, 5f * px))
        drawRect(wm.darker(0.3f), Offset(jx - px, shelfY - jh - 4f * px), Size(jw + 2f * px, 5f * px))
    }
    for (i in 0 until 5) drawCircle(tx.a(0.85f), 3.2f * px, Offset(w * (0.5f + 0.115f * i), shelfY + 24f * px + 8f * px * (i % 2)))
    pine(w * 0.9f, h * 0.88f, h * 0.34f, n.lighter(0.12f), tx.a(0.7f))
    for (i in 0 until 9) drawCircle(if (i % 2 == 0) ac else m.lighter(0.15f), 3.2f * px, Offset(w * 0.9f + (hash01(i, 6) - 0.5f) * h * 0.14f, h * (0.6f + 0.2f * hash01(i, 7))))
    glow(Offset(w * 0.75f, h * 0.55f), w * 0.4f, wm.mix(ac, 0.5f), 0.12f)
}

private fun DrawScope.junkyard(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.4f), 0.7f to n.mix(m, 0.2f), 1f to n.mix(m, 0.38f))
    stars(30, h * 0.3f, tx, seed = 16)
    ridge(0.5f, 0.12f, 11, n.mix(tx, 0.12f), snow = tx.a(0.4f), steps = 12)
    // the luxury hotel above the yard
    val hx = w * 0.55f; val hy = h * 0.14f; val hw = w * 0.38f; val hh = h * 0.42f
    drawRect(n.mix(tx, 0.08f), Offset(hx, hy), Size(hw, hh))
    drawRect(ac.a(0.9f), Offset(hx, hy), Size(hw, 7f * px))
    for (r in 0 until 6) for (c in 0 until 14) {
        val lit = hash01(r * 14 + c, 3) > 0.35f
        drawRect(if (lit) wm.a(0.65f + 0.3f * hash01(r + c, 4)) else n.darker(0.5f), Offset(hx + hw * (0.04f + 0.068f * c), hy + hh * (0.1f + 0.14f * r)), Size(hw * 0.042f, hh * 0.08f))
    }
    glow(Offset(hx + hw / 2, hy), hw * 0.6f, wm, 0.12f)
    // the yard: heap of scrap, fence, hazard stripe
    scrap(0f, h * 0.55f, w, h * 0.45f, n.darker(0.7f), m.mix(tx, 0.18f), m.mix(ac, 0.2f), seed = 4)
    for (i in 0 until 26) drawLine(n.darker(0.5f), Offset(w * i / 25f, h * 0.52f), Offset(w * i / 25f, h * 0.7f), strokeWidth = 2f * px)
    drawLine(n.darker(0.5f), Offset(0f, h * 0.52f), Offset(w, h * 0.52f), strokeWidth = 3f * px)
    for (i in 0 until 30) drawOval(tx.a(0.8f), Offset(w * hash01(i, 1), h * (0.6f + 0.2f * hash01(i, 2))), Size(w * 0.03f, 6f * px))
    val sy = h * 0.93f
    drawRect(ac, Offset(0f, sy), Size(w, h * 0.04f))
    var hx0 = -h * 0.04f
    while (hx0 < w) { poly(n.darker(0.7f), Offset(hx0, sy + h * 0.04f), Offset(hx0 + h * 0.02f, sy), Offset(hx0 + h * 0.04f, sy), Offset(hx0 + h * 0.02f, sy + h * 0.04f)); hx0 += h * 0.08f }
    drawRect(n.darker(0.6f), Offset(0f, h * 0.97f), Size(w, h * 0.03f))
}

private fun DrawScope.innCorridor(p: JulePalette) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    val vp = Offset(w * 0.5f, h * 0.47f)
    corridor(vp, m.mix(n, 0.45f), m.darker(0.3f), n.mix(pal(0xFF3C2616), 0.5f), n.darker(0.7f))
    // doors on both walls, shrinking toward the end
    val vtop = vp.y - h * 0.06f; val vbot = vp.y + h * 0.06f; val lxv = vp.x - w * 0.1f; val rxv = vp.x + w * 0.1f
    for (side in 0..1) {
        for (k in 0 until 4) {
            val f0 = 0.14f + k * 0.2f; val f1 = f0 + 0.13f
            fun px0(f: Float) = if (side == 0) lxv * f else w - (w - rxv) * f
            val x0 = px0(f0); val x1 = px0(f1)
            // wall top runs from 0 at the viewer to vtop at the end: y = vtop * f; wall bottom from h to vbot: y = h + (vbot - h) * f
            fun wt(f: Float) = vtop * f
            fun wb(f: Float) = h + (vbot - h) * f
            fun at(f: Float, t: Float) = wt(f) + (wb(f) - wt(f)) * t
            poly(pal(0xFF3C2616), Offset(x0, at(f0, 0.22f)), Offset(x1, at(f1, 0.22f)), Offset(x1, at(f1, 0.9f)), Offset(x0, at(f0, 0.9f)))
            poly(pal(0xFF5A3C28), Offset(x0 + (x1 - x0) * 0.1f, at(f0 + (f1 - f0) * 0.1f, 0.3f)), Offset(x0 + (x1 - x0) * 0.9f, at(f0 + (f1 - f0) * 0.9f, 0.3f)), Offset(x0 + (x1 - x0) * 0.9f, at(f0 + (f1 - f0) * 0.9f, 0.88f)), Offset(x0 + (x1 - x0) * 0.1f, at(f0 + (f1 - f0) * 0.1f, 0.88f)))
            val plate = Offset(x0 + (x1 - x0) * 0.5f, at((f0 + f1) / 2, 0.44f))
            drawCircle(ac.lighter(0.2f), 6f * px * (1f - f0 * 0.6f), plate)
            drawCircle(wm.a(0.5f), 9f * px * (1f - f0 * 0.6f), Offset(x0 + (x1 - x0) * 0.2f, at((f0 + f1) / 2, 0.58f)))
            if (hash01(k + side * 7, 2) > 0.4f) glow(Offset(plate.x, at(f1, 0.93f)), h * 0.05f, wm, 0.25f)
        }
    }
    // the warm door at the end of the corridor, with a wreath
    val ex = vp.x - w * 0.045f; val ew = w * 0.09f
    glow(vp, w * 0.2f, wm, 0.45f)
    drawRoundRect(wm.a(0.85f), Offset(ex, vp.y - h * 0.05f), Size(ew, h * 0.11f), CornerRadius(ew * 0.4f, ew * 0.4f))
    drawCircle(pal(0xFF2E4A3A), h * 0.025f, Offset(vp.x, vp.y - h * 0.005f), style = Stroke(5f * px))
    // hanging lanterns
    for (f in listOf(0.34f, 0.62f)) {
        val x = vp.x; val y = vtop * (1f - f) * 0.9f + h * 0.02f
        drawLine(n.darker(0.7f), Offset(x, 0f), Offset(x, y), strokeWidth = 2f * px)
        glow(Offset(x, y + 12f * px), h * 0.09f * (1f - 0.4f * f), wm, 0.6f)
        drawRoundRect(wm.lighter(0.3f), Offset(x - 7f * px, y), Size(14f * px, 22f * px), CornerRadius(4f * px, 4f * px))
    }
}

private fun DrawScope.kitchenTable(p: JulePalette) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    // tiled back wall
    drawRect(Brush.verticalGradient(listOf(n.darker(0.2f), n.mix(m, 0.2f)), startY = 0f, endY = h * 0.56f), Offset.Zero, Size(w, h * 0.56f))
    var ty = 0f; var row = 0
    while (ty < h * 0.56f) {
        drawLine(tx.a(0.07f), Offset(0f, ty), Offset(w, ty), strokeWidth = 1.5f * px)
        var tx0 = (row % 2) * w * 0.03f
        while (tx0 < w) { drawLine(tx.a(0.07f), Offset(tx0, ty), Offset(tx0, ty + h * 0.05f), strokeWidth = 1.5f * px); tx0 += w * 0.06f }
        ty += h * 0.05f; row++
    }
    // the table with a checked cloth
    val top = h * 0.56f
    drawRect(Brush.verticalGradient(listOf(m, m.darker(0.35f)), startY = top, endY = h), Offset(0f, top), Size(w, h - top))
    var yy = top; var step = h * 0.03f; var r = 0
    while (yy < h) {
        var xx = 0f; var c = 0
        val cw = w * 0.04f * (1f + (yy - top) / h * 1.4f)
        while (xx < w) { if ((r + c) % 2 == 0) drawRect(tx.a(0.14f), Offset(xx, yy), Size(cw, step)); xx += cw; c++ }
        yy += step; step *= 1.2f; r++
    }
    drawRect(ac.mix(wm, 0.4f), Offset(0f, top), Size(w, 5f * px))
    // knitted border along the bottom edge
    val ky = h * 0.93f
    drawRect(m.darker(0.1f), Offset(0f, ky), Size(w, h * 0.07f))
    var kx = 0f
    while (kx < w) {
        poly(tx.a(0.85f), Offset(kx, ky + h * 0.015f), Offset(kx + 9f * px, ky + h * 0.035f), Offset(kx, ky + h * 0.055f), Offset(kx - 9f * px, ky + h * 0.035f))
        poly(ac, Offset(kx + 9f * px, ky + h * 0.015f), Offset(kx + 18f * px, ky + h * 0.035f), Offset(kx + 9f * px, ky + h * 0.055f), Offset(kx, ky + h * 0.035f))
        kx += 18f * px
    }
    // gingerbread house and a ring of advent candles
    gingerbread(w * 0.45f, h * 0.8f, w * 0.12f, h * 0.12f, pal(0xFFB0773F), tx, m.lighter(0.2f))
    for (i in 0 until 4) {
        val x = w * (0.72f + 0.05f * i); val ch = h * (0.1f + 0.012f * i)
        drawRect(if (i % 2 == 0) m.lighter(0.15f) else tx, Offset(x, h * 0.78f - ch), Size(w * 0.016f, ch))
        drawOval(n.darker(0.5f), Offset(x - 4f * px, h * 0.78f - 3f * px), Size(w * 0.016f + 8f * px, 7f * px))
        glow(Offset(x + w * 0.008f, h * 0.78f - ch - 8f * px), h * 0.07f, wm, 0.6f)
        poly(wm.lighter(0.4f), Offset(x + w * 0.008f, h * 0.78f - ch - 18f * px), Offset(x + w * 0.008f - 5f * px, h * 0.78f - ch), Offset(x + w * 0.008f + 5f * px, h * 0.78f - ch))
    }
}

private fun DrawScope.barnCellar(p: JulePalette) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    planks(0f, 0f, w, h * 0.78f, n.mix(m, 0.3f), n.darker(0.7f), count = 16, seed = 8)
    wall(0f, h * 0.7f, w, h * 0.12f, n.mix(tx, 0.1f), n.darker(0.7f), seed = 2, rows = 2)
    floorBoards(h * 0.82f, ac.mix(n, 0.45f), n.darker(0.7f), seed = 3)
    // a small high window and its shaft of light
    drawRect(n.darker(0.8f), Offset(w * 0.78f, h * 0.08f), Size(w * 0.1f, h * 0.11f))
    drawRect(tx.a(0.75f), Offset(w * 0.785f, h * 0.085f), Size(w * 0.09f, h * 0.1f))
    drawLine(n.darker(0.8f), Offset(w * 0.83f, h * 0.085f), Offset(w * 0.83f, h * 0.185f), strokeWidth = 3f * px)
    val shaft = Path().apply { moveTo(w * 0.785f, h * 0.19f); lineTo(w * 0.875f, h * 0.19f); lineTo(w * 0.62f, h * 0.88f); lineTo(w * 0.38f, h * 0.88f); close() }
    drawPath(shaft, Brush.verticalGradient(listOf(tx.a(0.22f), tx.a(0.02f)), startY = h * 0.19f, endY = h * 0.88f))
    // hay bales stacked on the left, sacks on the right
    for (i in 0 until 3) for (j in 0 until (3 - i)) {
        val x = w * 0.01f + j * w * 0.12f + i * w * 0.06f; val y = h * 0.82f - (i + 1) * h * 0.09f
        drawRect(ac.mix(tx, 0.25f), Offset(x, y), Size(w * 0.115f, h * 0.088f))
        for (s in 0 until 7) drawLine(ac.mix(n, 0.5f).a(0.6f), Offset(x + w * 0.115f * (0.1f + 0.12f * s), y), Offset(x + w * 0.115f * (0.1f + 0.12f * s), y + h * 0.088f), strokeWidth = 1.4f * px)
        drawRect(n.darker(0.5f), Offset(x + w * 0.03f, y), Size(3f * px, h * 0.088f))
        drawRect(n.darker(0.5f), Offset(x + w * 0.08f, y), Size(3f * px, h * 0.088f))
    }
    for (i in 0 until 3) {
        val x = w * (0.88f + 0.03f * i - 0.04f * (i % 2)); val y = h * 0.86f
        drawOval(tx.mix(ac, 0.35f), Offset(x, y - h * 0.12f), Size(w * 0.06f, h * 0.14f))
        drawRect(n.darker(0.6f), Offset(x + w * 0.018f, y - h * 0.125f), Size(w * 0.024f, 8f * px))
    }
    // a floor hatch and the bare bulb
    val hx = w * 0.4f; val hy = h * 0.9f
    poly(n.mix(pal(0xFF3C2616), 0.6f), Offset(hx, hy), Offset(hx + w * 0.2f, hy), Offset(hx + w * 0.22f, h * 0.99f), Offset(hx - w * 0.02f, h * 0.99f))
    drawLine(n.darker(0.7f), Offset(hx + w * 0.1f, hy), Offset(hx + w * 0.11f, h * 0.99f), strokeWidth = 2f * px)
    drawCircle(ac, 6f * px, Offset(hx + w * 0.1f, hy + h * 0.045f), style = Stroke(2.4f * px))
    drawLine(n.darker(0.8f), Offset(w * 0.45f, 0f), Offset(w * 0.45f, h * 0.2f), strokeWidth = 2f * px)
    glow(Offset(w * 0.45f, h * 0.24f), h * 0.3f, wm, 0.55f)
    drawCircle(wm.lighter(0.5f), 9f * px, Offset(w * 0.45f, h * 0.235f))
}

private fun DrawScope.petrolStation(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n.darker(0.4f), 0.7f to n.mix(m, 0.3f), 1f to m.mix(n, 0.3f))
    stars(60, h * 0.3f, tx, seed = 17)
    ridge(0.62f, 0.17f, 12, m.mix(n, 0.6f), snow = tx.a(0.5f), steps = 12)
    forecourt(h * 0.72f, n.mix(m, 0.18f), m.mix(n, 0.5f), wm, wm)
    // the little shop on the right, windows dark except one
    val sx = w * 0.68f; val sw = w * 0.28f; val sy = h * 0.38f
    drawRect(m.mix(n, 0.45f), Offset(sx, sy), Size(sw, h * 0.34f))
    drawRect(tx.a(0.85f), Offset(sx - 6f * px, sy - 8f * px), Size(sw + 12f * px, 12f * px))
    drawRect(n.darker(0.6f), Offset(sx + sw * 0.08f, sy + h * 0.08f), Size(sw * 0.5f, h * 0.17f))
    drawRect(wm.a(0.15f), Offset(sx + sw * 0.09f, sy + h * 0.09f), Size(sw * 0.48f, h * 0.15f))
    drawRect(n.darker(0.6f), Offset(sx + sw * 0.68f, sy + h * 0.08f), Size(sw * 0.22f, h * 0.26f))
    // two pumps
    for (fx in listOf(0.22f, 0.45f)) {
        val x = w * fx; val y = h * 0.72f
        drawRoundRect(tx.mix(ac, 0.15f), Offset(x - w * 0.025f, y - h * 0.2f), Size(w * 0.05f, h * 0.22f), CornerRadius(4f * px, 4f * px))
        drawRect(n.darker(0.5f), Offset(x - w * 0.018f, y - h * 0.18f), Size(w * 0.036f, h * 0.06f))
        drawRect(ac, Offset(x - w * 0.025f, y - h * 0.09f), Size(w * 0.05f, 6f * px))
        drawRect(n.darker(0.4f), Offset(x - w * 0.03f, y + h * 0.015f), Size(w * 0.06f, h * 0.012f))
        drawLine(n.darker(0.6f), Offset(x + w * 0.025f, y - h * 0.13f), Offset(x + w * 0.04f, y - h * 0.05f), strokeWidth = 3f * px, cap = StrokeCap.Round)
    }
    // the neon sign on a pole: bars where letters would be, no text
    val nx = w * 0.12f; val ny = h * 0.32f
    drawRect(n.darker(0.6f), Offset(nx - 2f * px, ny), Size(4f * px, h * 0.4f))
    drawRoundRect(ac.a(0.25f), Offset(nx - w * 0.055f, ny - h * 0.07f), Size(w * 0.11f, h * 0.09f), CornerRadius(8f * px, 8f * px))
    drawRoundRect(ac, Offset(nx - w * 0.055f, ny - h * 0.07f), Size(w * 0.11f, h * 0.09f), CornerRadius(8f * px, 8f * px), style = Stroke(3f * px))
    for (i in 0 until 4) drawLine(ac.lighter(0.4f), Offset(nx - w * 0.036f + i * w * 0.024f, ny - h * 0.05f), Offset(nx - w * 0.036f + i * w * 0.024f, ny - h * 0.01f), strokeWidth = 3f * px, cap = StrokeCap.Round)
    // snow piled on the kerb
    drawRect(tx.a(0.9f), Offset(0f, h * 0.715f), Size(w, 6f * px))
}

private fun DrawScope.presentsParlour(p: JulePalette) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    val wood = pal(0xFF2C3A4A)
    parlour(h * 0.68f, n.mix(ac, 0.12f), tx, wood, wm)
    floorBoards(h * 0.88f, wood.darker(0.1f), n.darker(0.7f), seed = 4)
    // bunting
    val line = Path().apply { moveTo(0f, h * 0.03f); quadraticTo(w * 0.5f, h * 0.18f, w, h * 0.03f) }
    drawPath(line, tx.a(0.6f), style = Stroke(2f * px))
    for (i in 1..16) {
        val t = i / 17f
        val x = w * t; val y = h * 0.03f + h * 0.15f * 2f * t * (1f - t)
        poly(if (i % 2 == 0) ac else m, Offset(x - 12f * px, y), Offset(x + 12f * px, y), Offset(x, y + 24f * px))
    }
    // the tree
    val cx = w * 0.17f
    pine(cx, h * 0.9f, h * 0.72f, m.mix(n, 0.4f), null)
    for (i in 0 until 26) {
        val t = hash01(i, 1)
        val y = h * (0.28f + 0.55f * t)
        val x = cx + (hash01(i, 2) - 0.5f) * 2f * (0.07f + 0.15f * t) * h * 0.9f
        drawCircle(if (i % 3 == 0) wm else if (i % 3 == 1) ac else tx.a(0.9f), (3f + 2f * hash01(i, 3)) * px, Offset(x, y))
    }
    fiveStar(Offset(cx, h * 0.2f), h * 0.04f, wm)
    glow(Offset(cx, h * 0.2f), h * 0.1f, wm, 0.5f)
    // the heap of blue and green gifts
    presents(w * 0.05f, h * 0.92f, w * 0.34f, listOf(ac, m, ac.darker(0.15f), m.lighter(0.1f)), wm, seed = 5)
    presents(w * 0.62f, h * 0.92f, w * 0.34f, listOf(m, ac, m.darker(0.1f)), tx, seed = 9)
    drawRoundRect(ac.mix(n, 0.4f), Offset(w * 0.35f, h * 0.93f), Size(w * 0.3f, h * 0.05f), CornerRadius(8f * px, 8f * px))
}

private fun DrawScope.snowForest(p: JulePalette, over: Boolean) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height
    verticalSky(over, 0f to n, 0.6f to n.mix(m, 0.35f), 1f to m.mix(n, 0.2f))
    stars(70, h * 0.5f, tx, seed = 18)
    glow(Offset(w * 0.78f, h * 0.2f), h * 0.4f, tx.mix(wm, 0.3f), 0.18f)
    drawCircle(tx.mix(wm, 0.2f).a(0.92f), h * 0.04f, Offset(w * 0.78f, h * 0.2f))
    ridge(0.6f, 0.1f, 14, m.mix(n, 0.55f), snow = tx.a(0.4f), steps = 12)
    pines(0f, 1f, 18, h * 0.68f, h * 0.2f, m.mix(n, 0.55f), tx.a(0.55f), seed = 3)
    pines(0f, 1f, 13, h * 0.8f, h * 0.3f, m.mix(n, 0.3f), tx.a(0.75f), seed = 5)
    snowGround(h * 0.83f, tx.a(0.9f), m.mix(tx, 0.35f), seed = 7)
    pines(0f, 1f, 8, h * 1.02f, h * 0.5f, n.mix(m, 0.2f), tx.a(0.9f), seed = 9)
    // a lantern on a post, left of the doors
    val lx = w * 0.24f
    drawRect(n.darker(0.6f), Offset(lx - 2.5f * px, h * 0.62f), Size(5f * px, h * 0.32f))
    glow(Offset(lx, h * 0.6f), h * 0.16f, ac, 0.55f)
    drawRoundRect(n.darker(0.5f), Offset(lx - 9f * px, h * 0.575f), Size(18f * px, 30f * px), CornerRadius(4f * px, 4f * px))
    drawRoundRect(wm.lighter(0.2f), Offset(lx - 6f * px, h * 0.58f + 4f * px), Size(12f * px, 20f * px), CornerRadius(3f * px, 3f * px))
}
