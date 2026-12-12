package app.reelstack.ui.julekalender

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Building blocks the scenes are put together from. Everything here is drawn with plain DrawScope
 * calls and fractions of the canvas, so a scene looks the same on a phone and on a television.
 * These run once per size (the static layer is cached), so they may allocate; the ambient layer in
 * JuleAmbient.kt may not.
 */

internal fun Color.a(alpha: Float): Color = copy(alpha = alpha)
internal fun Color.mix(other: Color, t: Float): Color = lerp(this, other, t.coerceIn(0f, 1f))
internal fun Color.darker(t: Float): Color = lerp(this, Color.Black, t.coerceIn(0f, 1f))
internal fun Color.lighter(t: Float): Color = lerp(this, Color.White, t.coerceIn(0f, 1f))
internal fun pal(v: Long): Color = Color(v)

/** Deterministic noise in [0, 1): the same index and salt always give the same number. */
internal fun hash01(i: Int, salt: Int = 0): Float {
    var x = i * 374761393 + salt * 668265263 + 1013904223
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0xFFFFFF) / 16777216f
}

/** Pixel size of one 1/540 of the height: strokes and dots scale with the canvas. */
internal val DrawScope.px: Float get() = size.height / 540f

/** A coordinate grid around [c] where 100 units is the ornament's size. */
internal class Grid(val c: Offset, val k: Float) {
    operator fun invoke(x: Number, y: Number) = Offset(c.x + x.toFloat() * k, c.y + y.toFloat() * k)
    fun s(v: Number) = v.toFloat() * k
}

internal fun DrawScope.polyOf(color: Color, pts: List<Offset>) {
    val p = Path()
    pts.forEachIndexed { i, o -> if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }
    p.close()
    drawPath(p, color)
}

internal fun DrawScope.poly(color: Color, a: Offset, b: Offset, c: Offset) = polyOf(color, listOf(a, b, c))
internal fun DrawScope.poly(color: Color, a: Offset, b: Offset, c: Offset, d: Offset) = polyOf(color, listOf(a, b, c, d))
internal fun DrawScope.poly(color: Color, a: Offset, b: Offset, c: Offset, d: Offset, e: Offset) = polyOf(color, listOf(a, b, c, d, e))
internal fun DrawScope.poly(color: Color, a: Offset, b: Offset, c: Offset, d: Offset, e: Offset, f: Offset) = polyOf(color, listOf(a, b, c, d, e, f))
internal fun DrawScope.poly(color: Color, a: Offset, b: Offset, c: Offset, d: Offset, e: Offset, f: Offset, g: Offset) = polyOf(color, listOf(a, b, c, d, e, f, g))

internal const val SkyTopAlpha = 0.35f
internal const val SkySolidAt = 0.6f

/**
 * The scene's sky. With [overBackdrop] it fades in from [SkyTopAlpha] at the top to full cover at
 * [SkySolidAt] of the height, so the series' picture behind the static layer shows through the upper sky.
 */
internal fun DrawScope.verticalSky(overBackdrop: Boolean, vararg stops: Pair<Float, Color>) {
    if (!overBackdrop) {
        drawRect(Brush.verticalGradient(*stops, startY = 0f, endY = size.height))
        return
    }
    fun colorAt(t: Float): Color {
        val hi = stops.indexOfFirst { it.first >= t }
        if (hi <= 0) return stops.first().second
        val a = stops[hi - 1]; val b = stops[hi]
        return lerp(a.second, b.second, ((t - a.first) / (b.first - a.first)).coerceIn(0f, 1f))
    }
    fun alphaAt(t: Float) = SkyTopAlpha + (1f - SkyTopAlpha) * (t / SkySolidAt).coerceIn(0f, 1f)
    val positions = (stops.map { it.first } + SkySolidAt).distinct().sorted()
    val faded = positions.map { t -> t to colorAt(t).let { it.copy(alpha = it.alpha * alphaAt(t)) } }
    drawRect(Brush.verticalGradient(*faded.toTypedArray(), startY = 0f, endY = size.height))
}

internal fun DrawScope.glow(center: Offset, radius: Float, color: Color, alpha: Float = 0.6f) {
    drawCircle(Brush.radialGradient(listOf(color.a(alpha), color.a(alpha * 0.35f), color.a(0f)), center, radius), radius, center)
}

internal fun DrawScope.starPath(center: Offset, r: Float, points: Int, waist: Float, color: Color) {
    val p = Path()
    for (i in 0 until points * 2) {
        val ang = i * PI.toFloat() / points - PI.toFloat() / 2f
        val rr = if (i % 2 == 0) r else r * waist
        val x = center.x + cos(ang) * rr
        val y = center.y + sin(ang) * rr
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color)
}

internal fun DrawScope.fourStar(center: Offset, r: Float, color: Color, waist: Float = 0.26f) = starPath(center, r, 4, waist, color)
internal fun DrawScope.fiveStar(center: Offset, r: Float, color: Color) = starPath(center, r, 5, 0.42f, color)

/** Scatter of small stars in the band [minY, maxY] (pixels). Some get a faint cross. */
internal fun DrawScope.stars(count: Int, maxY: Float, color: Color, seed: Int = 1, minY: Float = 0f) {
    val d = px
    for (i in 0 until count) {
        val x = hash01(i, seed) * size.width
        val y = minY + hash01(i, seed + 7) * (maxY - minY)
        val r = (0.6f + hash01(i, seed + 3) * 1.5f) * d
        val al = 0.3f + 0.6f * hash01(i, seed + 5)
        drawCircle(color.a(al), r, Offset(x, y))
        if (hash01(i, seed + 9) > 0.92f) {
            val l = r * 4.5f
            drawLine(color.a(al * 0.5f), Offset(x - l, y), Offset(x + l, y), strokeWidth = d * 0.8f)
            drawLine(color.a(al * 0.5f), Offset(x, y - l), Offset(x, y + l), strokeWidth = d * 0.8f)
        }
    }
}

/** Soft curtains of northern lights: [colors] are the bands from the top down. */
internal fun DrawScope.aurora(colors: List<Color>, baseY: Float, amp: Float, seed: Int = 0, strength: Float = 0.38f) {
    val step = (size.width / 150f).coerceAtLeast(3f)
    colors.forEachIndexed { b, col ->
        var x = 0f
        while (x < size.width) {
            val wave = sin(x / (size.width * 0.13f) + b * 1.7f + seed) + 0.5f * sin(x / (size.width * 0.047f) + b * 0.9f)
            val top = size.height * baseY + b * size.height * 0.055f + wave * size.height * amp
            val len = size.height * (0.17f + 0.07f * sin(x / (size.width * 0.06f) + b + seed * 0.7f))
            val al = strength * (0.55f + 0.45f * sin(x / (size.width * 0.21f) + b * 2f))
            drawRect(
                Brush.verticalGradient(
                    listOf(col.a(0f), col.a(al), col.a(al * 0.45f), col.a(0f)),
                    startY = top, endY = top + len,
                ),
                Offset(x, top), Size(step + 1f, len),
            )
            x += step
        }
    }
}

/** A jagged mountain ridge whose peaks lie around [base] (fraction of height) and rise by up to [amp]. */
internal fun DrawScope.ridge(
    base: Float, amp: Float, seed: Int, color: Color, snow: Color? = null, rim: Color? = null,
    steps: Int = 14, bottom: Color = color.darker(0.35f),
) {
    val w = size.width
    val h = size.height
    val xs = FloatArray(steps + 1) { w * it / steps }
    val ys = FloatArray(steps + 1) { i ->
        val n = hash01(i, seed)
        h * base - amp * h * (if (i % 2 == 0) 0.55f + 0.45f * n else 0.05f + 0.25f * n)
    }
    val fill = Path().apply {
        moveTo(0f, h)
        for (i in 0..steps) lineTo(xs[i], ys[i])
        lineTo(w, h)
        close()
    }
    drawPath(fill, Brush.verticalGradient(listOf(color, bottom), startY = h * (base - amp), endY = h))
    if (rim != null) {
        val line = Path().apply { moveTo(xs[0], ys[0]); for (i in 1..steps) lineTo(xs[i], ys[i]) }
        drawPath(line, rim, style = Stroke(px * 1.6f))
    }
    if (snow != null) {
        for (i in 1 until steps) {
            if (i % 2 != 0) continue
            val xp = xs[i]; val yp = ys[i]
            val dl = ys[i - 1] - yp
            val dr = ys[i + 1] - yp
            if (dl < h * 0.04f || dr < h * 0.04f) continue
            val lx = xp + (xs[i - 1] - xp) * 0.46f; val ly = yp + dl * 0.46f
            val rx = xp + (xs[i + 1] - xp) * 0.46f; val ry = yp + dr * 0.46f
            poly(
                snow,
                Offset(xp, yp), Offset(lx, ly), Offset(lx + (xp - lx) * 0.35f, ly - dl * 0.10f),
                Offset(xp - (xp - lx) * 0.05f, yp + dl * 0.40f), Offset(rx - (rx - xp) * 0.35f, ry - dr * 0.12f),
                Offset(rx, ry),
            )
        }
    }
}

/** Gently rolling snow-covered ground from [y] (pixels) to the bottom. */
internal fun DrawScope.snowGround(y: Float, color: Color, shade: Color, seed: Int = 2, bumps: Float = 0.018f) {
    val w = size.width
    val h = size.height
    val p = Path().apply {
        moveTo(0f, h)
        var x = 0f
        while (x <= w + 8f) {
            lineTo(x, y + sin(x / w * 7f + seed) * h * bumps + sin(x / w * 17f + seed * 2) * h * bumps * 0.4f)
            x += 8f
        }
        lineTo(w, h)
        close()
    }
    drawPath(p, Brush.verticalGradient(listOf(color, shade), startY = y - h * bumps, endY = h))
}

/** A spruce [ph] pixels tall with four tiers and snow on each. */
internal fun DrawScope.pine(cx: Float, baseY: Float, ph: Float, color: Color, snow: Color? = null) {
    drawRect(color.darker(0.5f), Offset(cx - ph * 0.025f, baseY - ph * 0.12f), Size(ph * 0.05f, ph * 0.12f))
    for (k in 3 downTo 0) {
        val ty = baseY - ph + ph * 0.2f * k
        val bot = (ty + ph * 0.36f).coerceAtMost(baseY - ph * 0.08f)
        val half = ph * (0.12f + 0.06f * k)
        poly(color.darker(0.05f * (4 - k)), Offset(cx, ty), Offset(cx - half, bot), Offset(cx + half, bot))
        if (snow != null) {
            val mid = ty + (bot - ty) * 0.46f
            val sh = half * 0.5f
            poly(snow, Offset(cx, ty), Offset(cx - sh, mid), Offset(cx - sh * 0.4f, mid - ph * 0.015f), Offset(cx, mid + ph * 0.012f), Offset(cx + sh * 0.5f, mid - ph * 0.01f), Offset(cx + sh, mid))
        }
    }
}

internal fun DrawScope.pines(from: Float, to: Float, count: Int, baseY: Float, ph: Float, color: Color, snow: Color?, seed: Int = 1) {
    for (i in 0 until count) {
        val x = size.width * (from + (to - from) * (i + hash01(i, seed) * 0.6f) / count)
        pine(x, baseY + hash01(i, seed + 2) * ph * 0.1f, ph * (0.7f + 0.5f * hash01(i, seed + 4)), color, snow)
    }
}

/** A crescent from the difference of two circles, with a soft halo. */
internal fun DrawScope.moon(center: Offset, r: Float, color: Color, crescent: Boolean = true) {
    glow(center, r * 3.4f, color, 0.22f)
    if (!crescent) { drawCircle(color, r, center); return }
    val a = Path().apply { addOval(Rect(center, r)) }
    val b = Path().apply { addOval(Rect(Offset(center.x + r * 0.52f, center.y - r * 0.12f), r * 0.88f)) }
    drawPath(Path.combine(PathOperation.Difference, a, b), color)
}

/** One gabled house: wall, snow-capped roof, chimney. Windows are the caller's. */
internal fun DrawScope.gable(x: Float, base: Float, bw: Float, top: Float, wall: Color, roof: Color, snow: Color?, rise: Float = size.height * 0.09f) {
    poly(wall, Offset(x, base), Offset(x, top), Offset(x + bw / 2f, top - rise), Offset(x + bw, top), Offset(x + bw, base))
    poly(roof, Offset(x - 4f * px, top + 2f * px), Offset(x + bw / 2f, top - rise - 3f * px), Offset(x + bw + 4f * px, top + 2f * px), Offset(x + bw / 2f, top - rise + 7f * px))
    if (snow != null) {
        poly(snow, Offset(x - 5f * px, top + 3f * px), Offset(x + bw / 2f, top - rise - 5f * px), Offset(x + bw + 5f * px, top + 3f * px), Offset(x + bw / 2f, top - rise + 3f * px))
    }
    drawRect(wall.darker(0.25f), Offset(x + bw * 0.72f, top - rise * 0.8f), Size(bw * 0.09f, rise * 0.55f))
    if (snow != null) drawRect(snow, Offset(x + bw * 0.71f, top - rise * 0.84f), Size(bw * 0.11f, rise * 0.1f))
}

/** A window with a glow: [lit] 0..1 sets the warmth. Frame and mullion included. */
internal fun DrawScope.windowPane(x: Float, y: Float, ww: Float, hh: Float, warm: Color, lit: Float, frame: Color, snowSill: Color? = null) {
    glow(Offset(x + ww / 2, y + hh / 2), ww * 1.6f, warm, 0.28f * lit)
    drawRect(frame, Offset(x - 2f * px, y - 2f * px), Size(ww + 4f * px, hh + 4f * px))
    drawRect(Brush.verticalGradient(listOf(warm.lighter(0.25f).a(0.55f + 0.4f * lit), warm.a(0.5f + 0.4f * lit)), startY = y, endY = y + hh), Offset(x, y), Size(ww, hh))
    drawRect(frame, Offset(x + ww / 2 - px, y), Size(2f * px, hh))
    drawRect(frame, Offset(x, y + hh * 0.5f - px), Size(ww, 2f * px))
    if (snowSill != null) drawRoundRect(snowSill, Offset(x - 3f * px, y + hh), Size(ww + 6f * px, 3.5f * px), CornerRadius(2f * px))
}

/** Row of shop houses shared by the street scene and its flickering windows. */
internal class ShopHouse(val x: Float, val w: Float, val h: Float)
internal val ShopHouses = listOf(
    ShopHouse(0f, .26f, .42f), ShopHouse(.17f, .20f, .34f), ShopHouse(.33f, .24f, .46f),
    ShopHouse(.55f, .19f, .36f), ShopHouse(.71f, .18f, .44f), ShopHouse(.86f, .20f, .38f),
)
internal val ShopLamps = floatArrayOf(.14f, .5f, .82f)

/** Calls [action] for each upper-storey window of the shop street: position, size, house index, window index. */
internal inline fun DrawScope.forEachShopWindow(action: (x: Float, y: Float, ww: Float, hh: Float, i: Int, n: Int) -> Unit) {
    val w = size.width
    val h = size.height
    for (i in ShopHouses.indices) {
        val s = ShopHouses[i]
        val x = s.x * w
        val bw = s.w * w
        val top = h * (1f - s.h) - h * 0.08f
        for (r in 0 until 2) for (c in 0 until 2) {
            action(x + bw * (0.22f + c * 0.4f), top + h * (0.06f + r * 0.12f), bw * 0.16f, h * 0.07f, i, r * 2 + c)
        }
    }
}

/** Vertical wooden planks with grain and nail heads. */
internal fun DrawScope.planks(x: Float, y: Float, w: Float, h: Float, color: Color, line: Color, count: Int = 14, seed: Int = 1, nails: Boolean = true) {
    val pw = w / count
    for (i in 0 until count) {
        val shade = color.mix(Color.Black, 0.10f * hash01(i, seed)).mix(Color.White, 0.04f * hash01(i, seed + 3))
        drawRect(shade, Offset(x + i * pw, y), Size(pw + 0.5f, h))
        for (g in 0 until 3) {
            val gx = x + i * pw + pw * (0.2f + 0.3f * g + 0.1f * hash01(i * 3 + g, seed + 5))
            drawLine(line.a(0.35f), Offset(gx, y + h * hash01(g + i, seed + 8) * 0.3f), Offset(gx, y + h * (0.55f + 0.4f * hash01(i + g, seed + 9))), strokeWidth = px * 0.9f)
        }
        drawLine(line, Offset(x + i * pw, y), Offset(x + i * pw, y + h), strokeWidth = px * 1.6f)
        if (nails) {
            drawCircle(line.lighter(0.25f), px * 1.4f, Offset(x + i * pw + pw / 2, y + h * 0.1f))
            drawCircle(line.lighter(0.25f), px * 1.4f, Offset(x + i * pw + pw / 2, y + h * 0.9f))
        }
    }
}

/** Horizontal floor boards receding downward from [y]. */
internal fun DrawScope.floorBoards(y: Float, color: Color, line: Color, seed: Int = 1) {
    val h = size.height
    val w = size.width
    drawRect(Brush.verticalGradient(listOf(color.lighter(0.06f), color.darker(0.35f)), startY = y, endY = h), Offset(0f, y), Size(w, h - y))
    var yy = y
    var step = (h - y) * 0.09f
    var row = 0
    while (yy < h) {
        drawLine(line.a(0.55f), Offset(0f, yy), Offset(w, yy), strokeWidth = px * 1.5f)
        var xx = hash01(row, seed) * w * 0.2f
        while (xx < w + w * 0.2f) {
            drawLine(line.a(0.35f), Offset(xx, yy), Offset(xx, yy + step), strokeWidth = px)
            xx += w * (0.16f + 0.1f * hash01(row + 3, seed))
        }
        yy += step; step *= 1.18f; row++
    }
}

/** Ship hull side: deck rail, painted plates, riveted seams. */
internal fun DrawScope.hull(top: Float, waterline: Float, plate: Color, trim: Color, rivet: Color) {
    val w = size.width
    drawRect(Brush.verticalGradient(listOf(plate.lighter(0.08f), plate, plate.darker(0.3f)), startY = top, endY = waterline), Offset(0f, top), Size(w, waterline - top))
    drawRect(trim, Offset(0f, top), Size(w, px * 7f))
    drawRect(trim.darker(0.3f), Offset(0f, top + px * 7f), Size(w, px * 2f))
    drawRect(trim, Offset(0f, top + (waterline - top) * 0.46f), Size(w, px * 5f))
    val plateH = (waterline - top) / 4f
    for (r in 1..3) drawLine(rivet.a(0.5f), Offset(0f, top + plateH * r), Offset(w, top + plateH * r), strokeWidth = px * 1.6f)
    for (r in 0 until 4) {
        val y = top + plateH * r
        var x = if (r % 2 == 0) 0f else w * 0.06f
        while (x < w) {
            drawLine(rivet.a(0.4f), Offset(x, y), Offset(x, y + plateH), strokeWidth = px * 1.2f)
            for (q in 0 until 5) drawCircle(rivet.a(0.7f), px * 1.2f, Offset(x + px * 4f, y + plateH * (0.15f + 0.17f * q)))
            x += w * 0.12f
        }
    }
}

/** A dark hillside cut by lit arches. [arches] are (x, base y) as fractions. */
internal fun DrawScope.cave(hillTop: Float, hill: Color, grass: Color, archColor: Color, glowColor: Color, arches: List<Pair<Float, Float>>) {
    val w = size.width
    val h = size.height
    val p = Path().apply {
        moveTo(0f, h)
        var x = 0f
        while (x <= w + 10f) {
            lineTo(x, hillTop + (1f - sin(x / w * 3.1f + 0.4f).coerceIn(0f, 1f)) * h * 0.24f + sin(x / w * 13f) * h * 0.008f)
            x += 10f
        }
        lineTo(w, h); close()
    }
    drawPath(p, Brush.verticalGradient(listOf(grass, hill, hill.darker(0.4f)), startY = hillTop, endY = h))
    for ((fx, fy) in arches) {
        val cx = w * fx; val base = h * fy; val aw = w * 0.034f; val ah = h * 0.11f
        glow(Offset(cx, base - ah * 0.5f), ah * 1.8f, glowColor, 0.35f)
        val arch = Path().apply {
            moveTo(cx - aw, base); lineTo(cx - aw, base - ah * 0.55f)
            cubicTo(cx - aw, base - ah * 1.25f, cx + aw, base - ah * 1.25f, cx + aw, base - ah * 0.55f)
            lineTo(cx + aw, base); close()
        }
        drawPath(arch, archColor)
        drawPath(arch, Brush.verticalGradient(listOf(Color.Transparent, glowColor.a(0.5f)), startY = base - ah, endY = base))
        drawPath(arch, hill.darker(0.5f), style = Stroke(px * 3.5f))
    }
}

/** Dressed stone: courses of blocks with mortar. */
internal fun DrawScope.wall(x: Float, y: Float, w: Float, h: Float, stone: Color, mortar: Color, seed: Int = 1, rows: Int = 9) {
    val rh = h / rows
    drawRect(stone, Offset(x, y), Size(w, h))
    for (r in 0 until rows) {
        val bw = w / 9f
        var bx = x - (if (r % 2 == 0) 0f else bw / 2f)
        var c = 0
        while (bx < x + w) {
            val sh = hash01(r * 31 + c, seed)
            val x0 = bx.coerceAtLeast(x); val x1 = (bx + bw).coerceAtMost(x + w)
            if (x1 > x0) drawRect(stone.mix(if (sh > 0.5f) Color.White else Color.Black, 0.05f + 0.08f * sh), Offset(x0 + px, y + r * rh + px), Size(x1 - x0 - 2f * px, rh - 2f * px))
            bx += bw; c++
        }
        drawLine(mortar, Offset(x, y + r * rh), Offset(x + w, y + r * rh), strokeWidth = px * 1.8f)
    }
}

/** An ice dome: half circle with block ribs and a lit doorway. */
internal fun DrawScope.dome(cx: Float, baseY: Float, r: Float, ice: Color, rib: Color, light: Color) {
    val body = Path().apply { addArc(Rect(Offset(cx, baseY), r), 180f, 180f); close() }
    drawPath(body, Brush.verticalGradient(listOf(ice.lighter(0.35f), ice, ice.darker(0.35f)), startY = baseY - r, endY = baseY))
    for (k in 1..4) {
        val rr = r * k / 5f
        drawArc(rib.a(0.5f), 180f, 180f, false, Offset(cx - rr, baseY - rr), Size(rr * 2, rr * 2), style = Stroke(px * 1.2f))
    }
    for (k in 0..6) {
        val ang = (180f + 180f * k / 6f) * (PI.toFloat() / 180f)
        drawLine(rib.a(0.4f), Offset(cx, baseY), Offset(cx + cos(ang) * r, baseY + sin(ang) * r), strokeWidth = px)
    }
    val tunnel = Path().apply {
        moveTo(cx - r * 0.16f, baseY); lineTo(cx - r * 0.16f, baseY - r * 0.16f)
        quadraticTo(cx, baseY - r * 0.4f, cx + r * 0.16f, baseY - r * 0.16f); lineTo(cx + r * 0.16f, baseY); close()
    }
    glow(Offset(cx, baseY - r * 0.1f), r * 0.6f, light, 0.5f)
    drawPath(tunnel, light.a(0.8f))
}

/** Heap of tyres and corrugated sheet. */
internal fun DrawScope.scrap(x: Float, y: Float, w: Float, h: Float, tyre: Color, metal: Color, rust: Color, seed: Int = 1) {
    for (i in 0 until 6) {
        val sx = x + w * (0.02f + i * 0.16f)
        val sw = w * 0.15f
        val top = y + h * (0.1f + 0.3f * hash01(i, seed))
        drawRect(metal.mix(rust, 0.4f * hash01(i, seed + 1)), Offset(sx, top), Size(sw, y + h - top))
        var k = 0f
        while (k < sw) { drawLine(Color.Black.a(0.22f), Offset(sx + k, top), Offset(sx + k, y + h), strokeWidth = px * 1.8f); k += sw / 7f }
    }
    for (i in 0 until 9) {
        val r = h * (0.13f + 0.07f * hash01(i, seed + 6))
        val cx = x + w * (0.05f + 0.115f * i)
        val cy = y + h - r * (0.9f + 0.9f * hash01(i, seed + 8))
        drawCircle(tyre, r, Offset(cx, cy))
        drawCircle(tyre.lighter(0.12f), r * 0.62f, Offset(cx, cy), style = Stroke(r * 0.12f))
        drawCircle(tyre.darker(0.5f), r * 0.4f, Offset(cx, cy))
    }
}

/** A gingerbread house with piped icing. */
internal fun DrawScope.gingerbread(x: Float, base: Float, bw: Float, bh: Float, dough: Color, icing: Color, candy: Color) {
    drawRect(dough, Offset(x, base - bh), Size(bw, bh))
    poly(dough.darker(0.12f), Offset(x - bw * 0.06f, base - bh), Offset(x + bw / 2, base - bh * 1.5f), Offset(x + bw * 1.06f, base - bh))
    drawLine(icing, Offset(x - bw * 0.06f, base - bh), Offset(x + bw / 2, base - bh * 1.5f), strokeWidth = px * 4f, cap = StrokeCap.Round)
    drawLine(icing, Offset(x + bw * 1.06f, base - bh), Offset(x + bw / 2, base - bh * 1.5f), strokeWidth = px * 4f, cap = StrokeCap.Round)
    for (i in 0 until 6) drawCircle(candy.mix(icing, if (i % 2 == 0) 0f else 0.6f), px * 3.2f, Offset(x + bw * (0.1f + 0.16f * i), base - bh * 1.04f))
    drawRoundRect(icing, Offset(x + bw * 0.38f, base - bh * 0.5f), Size(bw * 0.24f, bh * 0.5f), CornerRadius(bw * 0.12f), style = Stroke(px * 3f))
    drawRoundRect(icing, Offset(x + bw * 0.1f, base - bh * 0.8f), Size(bw * 0.2f, bh * 0.3f), CornerRadius(px * 2f), style = Stroke(px * 3f))
    drawRoundRect(icing, Offset(x + bw * 0.7f, base - bh * 0.8f), Size(bw * 0.2f, bh * 0.3f), CornerRadius(px * 2f), style = Stroke(px * 3f))
}

/** Petrol-station forecourt: tarmac, dashed line and canopy with its lamps. */
internal fun DrawScope.forecourt(y: Float, tarmac: Color, canopy: Color, lamp: Color, stripe: Color) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(tarmac, tarmac.darker(0.4f)), startY = y, endY = h), Offset(0f, y), Size(w, h - y))
    var x = w * 0.02f
    while (x < w) { drawRect(stripe.a(0.8f), Offset(x, y + (h - y) * 0.55f), Size(w * 0.06f, px * 5f)); x += w * 0.11f }
    drawRect(canopy.darker(0.2f), Offset(0f, h * 0.15f), Size(w, h * 0.055f))
    drawRect(canopy.lighter(0.15f), Offset(0f, h * 0.2f), Size(w, px * 4f))
    var lx = w * 0.07f
    while (lx < w) {
        glow(Offset(lx, h * 0.215f), w * 0.07f, lamp, 0.5f)
        drawRoundRect(lamp.lighter(0.5f), Offset(lx - w * 0.025f, h * 0.208f), Size(w * 0.05f, px * 5f), CornerRadius(px * 2f))
        lx += w * 0.16f
    }
    for (i in 0..3) drawLine(stripe.a(0.12f), Offset(w * (0.1f + i * 0.3f), y), Offset(w * (0.12f + i * 0.3f), h), strokeWidth = px * 3f)
}

/** Perspective corridor: ceiling beams, floor planks and side walls meeting at [vp]. */
internal fun DrawScope.corridor(vp: Offset, wall: Color, floor: Color, beam: Color, line: Color) {
    val w = size.width
    val h = size.height
    drawRect(wall.darker(0.1f), Offset.Zero, size)
    poly(floor, Offset(0f, h), Offset(w, h), Offset(vp.x + w * 0.1f, vp.y + h * 0.06f), Offset(vp.x - w * 0.1f, vp.y + h * 0.06f))
    poly(beam.darker(0.4f), Offset(0f, 0f), Offset(w, 0f), Offset(vp.x + w * 0.1f, vp.y - h * 0.06f), Offset(vp.x - w * 0.1f, vp.y - h * 0.06f))
    poly(wall.lighter(0.04f), Offset(0f, 0f), Offset(vp.x - w * 0.1f, vp.y - h * 0.06f), Offset(vp.x - w * 0.1f, vp.y + h * 0.06f), Offset(0f, h))
    poly(wall.darker(0.06f), Offset(w, 0f), Offset(vp.x + w * 0.1f, vp.y - h * 0.06f), Offset(vp.x + w * 0.1f, vp.y + h * 0.06f), Offset(w, h))
    for (i in -6..6) drawLine(line.a(0.45f), Offset(vp.x + i * w * 0.015f, vp.y + h * 0.06f), Offset(vp.x + i * w * 0.2f, h), strokeWidth = px * 1.4f)
    var t = 0.82f
    while (t > 0.06f) {
        val yy = (vp.y - h * 0.06f) * (1f - t)
        drawRect(beam, Offset(0f, yy), Size(w, (h * 0.05f * t).coerceAtLeast(px * 2f)))
        t *= 0.7f
    }
}

/** Panelled parlour wall: wallpaper above a wainscot, with a dado rail. */
internal fun DrawScope.parlour(wainY: Float, paper: Color, stripe: Color, wood: Color, trim: Color) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(paper.darker(0.25f), paper), startY = 0f, endY = wainY), Offset.Zero, Size(w, wainY))
    var x = 0f
    while (x < w) { drawRect(stripe.a(0.18f), Offset(x, 0f), Size(w * 0.012f, wainY)); x += w * 0.045f }
    var yy = h * 0.04f
    while (yy < wainY) {
        var xx = w * 0.0225f
        while (xx < w) { drawCircle(trim.a(0.18f), px * 2.2f, Offset(xx, yy)); xx += w * 0.045f }
        yy += h * 0.07f
    }
    drawRect(Brush.verticalGradient(listOf(wood.lighter(0.05f), wood.darker(0.3f)), startY = wainY, endY = h), Offset(0f, wainY), Size(w, h - wainY))
    drawRect(trim, Offset(0f, wainY - px * 3f), Size(w, px * 6f))
    val pw = w / 7f
    for (i in 0 until 7) drawRoundRect(wood.darker(0.45f), Offset(i * pw + pw * 0.1f, wainY + (h - wainY) * 0.14f), Size(pw * 0.8f, (h - wainY) * 0.7f), CornerRadius(px * 3f), style = Stroke(px * 2.2f))
}

/** A heap of wrapped presents with ribbons. */
internal fun DrawScope.presents(x: Float, base: Float, w: Float, colors: List<Color>, ribbon: Color, seed: Int = 1) {
    var cx = x
    var i = 0
    while (cx < x + w) {
        val bw = w * (0.08f + 0.06f * hash01(i, seed))
        val bh = bw * (0.7f + 0.5f * hash01(i, seed + 2))
        val col = colors[i % colors.size]
        drawRect(col, Offset(cx, base - bh), Size(bw, bh))
        drawRect(col.darker(0.2f), Offset(cx, base - bh), Size(bw, bh * 0.14f))
        drawRect(ribbon, Offset(cx + bw / 2 - bw * 0.07f, base - bh), Size(bw * 0.14f, bh))
        drawRect(ribbon, Offset(cx, base - bh * 0.55f - bw * 0.04f), Size(bw, bw * 0.08f))
        val bx = cx + bw / 2; val by = base - bh
        drawOval(ribbon, Offset(bx - bw * 0.22f, by - bw * 0.14f), Size(bw * 0.22f, bw * 0.15f))
        drawOval(ribbon, Offset(bx, by - bw * 0.14f), Size(bw * 0.22f, bw * 0.15f))
        drawCircle(ribbon.darker(0.2f), bw * 0.045f, Offset(bx, by - bw * 0.06f))
        cx += bw * 1.05f; i++
    }
}

internal fun DrawScope.lampPost(x: Float, topY: Float, baseY: Float, iron: Color, light: Color) {
    drawRect(iron, Offset(x - 2f * px, topY), Size(4f * px, baseY - topY))
    drawRect(iron, Offset(x - 6f * px, baseY - 8f * px), Size(12f * px, 8f * px))
    glow(Offset(x, topY), size.height * 0.17f, light, 0.8f)
    drawRoundRect(iron, Offset(x - 7f * px, topY - 10f * px), Size(14f * px, 4f * px), CornerRadius(2f * px))
    drawRoundRect(light.lighter(0.4f), Offset(x - 5f * px, topY - 6f * px), Size(10f * px, 14f * px), CornerRadius(3f * px))
}
