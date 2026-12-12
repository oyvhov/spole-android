package app.reelstack.ui.julekalender

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import app.reelstack.data.julekalender.JulePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The small motifs. Each is a generic object, plant or building drawn in a 100-unit box around the
 * centre: no characters, faces or likenesses. Ids come from the themes in JulekalenderThemes.
 */

/** Draws the ornament [id] in a box of [size] pixels centred on [center]; unknown ids draw a small star. */
fun DrawScope.drawOrnament(id: String, center: Offset, size: Float, palette: JulePalette) {
    val g = Grid(center, size / 100f)
    val c = OrnColors(palette)
    if (ornamentsNorthern(id, g, c) || ornamentsWater(id, g, c) || ornamentsCastle(id, g, c) ||
        ornamentsFarm(id, g, c) || ornamentsHome(id, g, c) || ornamentsRoad(id, g, c)
    ) return
    fiveStar(center, size * 0.38f, c.wm)
}

internal class OrnColors(p: JulePalette) {
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val wood = pal(0xFF8A5A33); val brass = pal(0xFFD9A441); val green = pal(0xFF3F7A53); val red = pal(0xFFC62828)
    val blue = pal(0xFF3B7BE0); val paper = pal(0xFFF1E4C3)
}

private fun DrawScope.line(g: Grid, c: Color, x0: Number, y0: Number, x1: Number, y1: Number, w: Number = 3) =
    drawLine(c, g(x0, y0), g(x1, y1), strokeWidth = g.s(w), cap = StrokeCap.Round)

private fun DrawScope.box(g: Grid, c: Color, x: Number, y: Number, w: Number, h: Number, r: Number = 0) {
    if (r.toFloat() == 0f) drawRect(c, g(x, y), Size(g.s(w), g.s(h)))
    else drawRoundRect(c, g(x, y), Size(g.s(w), g.s(h)), CornerRadius(g.s(r), g.s(r)))
}

private fun DrawScope.disc(g: Grid, c: Color, x: Number, y: Number, r: Number) = drawCircle(c, g.s(r), g(x, y))
private fun DrawScope.ring(g: Grid, c: Color, x: Number, y: Number, r: Number, w: Number = 3) = drawCircle(c, g.s(r), g(x, y), style = Stroke(g.s(w)))
private fun DrawScope.oval(g: Grid, c: Color, x: Number, y: Number, w: Number, h: Number) = drawOval(c, g(x, y), Size(g.s(w), g.s(h)))

private fun DrawScope.tri(g: Grid, c: Color, x0: Number, y0: Number, x1: Number, y1: Number, x2: Number, y2: Number) =
    poly(c, g(x0, y0), g(x1, y1), g(x2, y2))

private fun DrawScope.heart(g: Grid, c: Color, cx: Number, cy: Number, r: Number) {
    val x = cx.toFloat(); val y = cy.toFloat(); val k = r.toFloat()
    val p = Path().apply {
        moveTo(g(x, y + k * 0.9f).x, g(x, y + k * 0.9f).y)
        cubicTo(g(x - k * 1.4f, y - k * 0.1f).x, g(x - k * 1.4f, y - k * 0.1f).y, g(x - k * 0.6f, y - k * 1.2f).x, g(x - k * 0.6f, y - k * 1.2f).y, g(x, y - k * 0.4f).x, g(x, y - k * 0.4f).y)
        cubicTo(g(x + k * 0.6f, y - k * 1.2f).x, g(x + k * 0.6f, y - k * 1.2f).y, g(x + k * 1.4f, y - k * 0.1f).x, g(x + k * 1.4f, y - k * 0.1f).y, g(x, y + k * 0.9f).x, g(x, y + k * 0.9f).y)
        close()
    }
    drawPath(p, c)
}

private fun DrawScope.spiral(g: Grid, c: Color, cx: Number, cy: Number, r0: Number, r1: Number, turns: Float, dir: Float, w: Number) {
    val p = Path()
    val steps = 40
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val ang = dir * t * turns * 2f * PI.toFloat()
        val r = r0.toFloat() + (r1.toFloat() - r0.toFloat()) * t
        val o = g(cx.toFloat() + cos(ang) * r, cy.toFloat() + sin(ang) * r)
        if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y)
    }
    drawPath(p, c, style = Stroke(g.s(w), cap = StrokeCap.Round))
}

private fun DrawScope.curve(g: Grid, c: Color, w: Number, x0: Number, y0: Number, x1: Number, y1: Number, x2: Number, y2: Number, x3: Number, y3: Number) {
    val p = Path().apply {
        moveTo(g(x0, y0).x, g(x0, y0).y)
        cubicTo(g(x1, y1).x, g(x1, y1).y, g(x2, y2).x, g(x2, y2).y, g(x3, y3).x, g(x3, y3).y)
    }
    drawPath(p, c, style = Stroke(g.s(w), cap = StrokeCap.Round))
}

private fun DrawScope.flame(g: Grid, x: Number, y: Number, s: Number, c: Color) {
    val xf = x.toFloat(); val yf = y.toFloat(); val k = s.toFloat()
    glow(g(xf, yf - k * 0.4f), g.s(k * 2.4f), c, 0.55f)
    val p = Path().apply {
        moveTo(g(xf, yf - k * 1.4f).x, g(xf, yf - k * 1.4f).y)
        cubicTo(g(xf + k, yf - k * 0.4f).x, g(xf + k, yf - k * 0.4f).y, g(xf + k * 0.7f, yf + k * 0.5f).x, g(xf + k * 0.7f, yf + k * 0.5f).y, g(xf, yf + k * 0.5f).x, g(xf, yf + k * 0.5f).y)
        cubicTo(g(xf - k * 0.7f, yf + k * 0.5f).x, g(xf - k * 0.7f, yf + k * 0.5f).y, g(xf - k, yf - k * 0.4f).x, g(xf - k, yf - k * 0.4f).y, g(xf, yf - k * 1.4f).x, g(xf, yf - k * 1.4f).y)
        close()
    }
    drawPath(p, c.lighter(0.25f))
    drawOval(Color.White.a(0.8f), g(xf - k * 0.28f, yf - k * 0.5f), Size(g.s(k * 0.56f), g.s(k * 0.9f)))
}

private fun DrawScope.cap(g: Grid, c: OrnColors, color: Color) {
    // knitted cap: a tall cone with a folded brim and a pom-pom
    tri(g, color, -22, 16, 22, 16, 6, -38)
    curve(g, color, 9, 6, -38, 14, -44, 24, -38, 28, -26)
    box(g, color.lighter(0.18f), -26, 10, 52, 16, 6)
    for (i in 0 until 6) line(g, color.darker(0.25f), -22 + i * 8.5f, 12, -22 + i * 8.5f, 24, 1.6f)
    disc(g, c.tx, 28, -26, 7)
}

private fun DrawScope.sack(g: Grid, color: Color, tie: Color) {
    val p = Path().apply {
        moveTo(g(-10, -26).x, g(-10, -26).y)
        cubicTo(g(-44, -4).x, g(-44, -4).y, g(-40, 36).x, g(-40, 36).y, g(0, 38).x, g(0, 38).y)
        cubicTo(g(40, 36).x, g(40, 36).y, g(44, -4).x, g(44, -4).y, g(10, -26).x, g(10, -26).y)
        close()
    }
    drawPath(p, color)
    drawPath(p, color.darker(0.3f), style = Stroke(g.s(1.8f)))
    box(g, tie, -13, -28, 26, 6, 3)
    tri(g, color, -10, -28, -22, -42, -2, -28)
    tri(g, color, 10, -28, 22, -42, 2, -28)
}

// ---------------------------------------------------------------------------------------------

private fun DrawScope.ornamentsNorthern(id: String, g: Grid, c: OrnColors): Boolean {
    when (id) {
        "blue-cap" -> cap(g, c, c.blue)
        "red-cap" -> cap(g, c, c.red)
        "brass-horn" -> {
            curve(g, c.brass.darker(0.1f), 6, -42, 24, -30, -2, -6, -10, 12, -6)
            poly(c.brass, g(10, -18), g(44, -38), g(44, 12), g(10, 8))
            poly(c.brass.lighter(0.35f), g(14, -12), g(40, -28), g(40, -20), g(14, -4))
            ring(g, c.brass.darker(0.35f), 44, -13, 25, 2.4f)
            disc(g, c.brass.darker(0.2f), -42, 24, 5)
        }
        "lussekatt-swirl" -> {
            oval(g, c.wm.mix(c.ac, 0.1f), -40, -22, 80, 50)
            spiral(g, c.wm.darker(0.35f), -14, 0, 3, 17, 1.2f, 1f, 5)
            spiral(g, c.wm.darker(0.35f), 14, 0, 3, 17, 1.2f, -1f, 5)
            disc(g, c.red.darker(0.3f), -14, 0, 3.5f); disc(g, c.red.darker(0.3f), 14, 0, 3.5f)
        }
        "icicle" -> {
            box(g, c.tx.mix(c.ac, 0.5f), -44, -34, 88, 10, 4)
            for (i in 0 until 6) {
                val x = -38 + i * 15f; val len = 30 + 26 * hash01(i, 3)
                tri(g, c.tx.mix(c.ac, 0.3f), x - 6, -26, x + 6, -26, x, -26 + len)
                tri(g, Color.White.a(0.5f), x - 2, -26, x + 2, -26, x, -26 + len * 0.7f)
            }
        }
        "timber-gable" -> {
            box(g, c.wood.darker(0.3f), -30, -6, 60, 42)
            for (i in 0 until 5) line(g, c.wood.darker(0.55f), -30, 2 + i * 8, 30, 2 + i * 8, 1.4f)
            tri(g, c.n.darker(0.3f), -36, -6, 0, -36, 36, -6)
            tri(g, c.tx.a(0.92f), -37, -6, 0, -38, 37, -6)
            tri(g, c.wood.darker(0.3f), -30, -6, 0, -31, 30, -6)
            box(g, c.wm, -10, 8, 20, 14)
            line(g, c.n.darker(0.5f), 0, 8, 0, 22, 1.8f)
        }
        "shoe-last" -> {
            box(g, c.wood, -36, -40, 22, 34, 4)
            poly(c.wood, g(-38, -8), g(-6, -12), g(22, 0), g(42, 14), g(40, 28), g(-38, 28))
            poly(c.wood.lighter(0.2f), g(-6, -12), g(22, 0), g(42, 14), g(10, 6))
            disc(g, c.brass, -25, -30, 3.5f)
            line(g, c.wood.darker(0.4f), -36, 28, 40, 28, 2.4f)
        }
        "small-shoes" -> {
            for ((i, col) in listOf(c.ac, c.wm).withIndex()) {
                val dx = i * 8f; val dy = i * 24f - 14f
                poly(col, g(-40 + dx, dy - 10), g(-22 + dx, dy - 10), g(-14 + dx, dy + 2), g(14 + dx, dy + 4), g(18 + dx, dy + 14), g(-40 + dx, dy + 14))
                box(g, c.n.darker(0.3f), -40 + dx, dy + 14, 58, 4)
                line(g, c.tx, -34 + dx, dy - 3, -22 + dx, dy - 3, 1.6f)
            }
        }
        "cuckoo-clock" -> {
            box(g, c.wood.darker(0.15f), -26, -10, 52, 44, 3)
            tri(g, c.wood.darker(0.4f), -34, -10, 0, -42, 34, -10)
            disc(g, c.paper, 0, 8, 14); ring(g, c.brass, 0, 8, 14, 2.4f)
            line(g, c.n, 0, 8, 0, -1, 2); line(g, c.n, 0, 8, 7, 11, 2)
            line(g, c.brass, -14, 34, -14, 48, 1.6f); disc(g, c.brass, -14, 50, 4)
            line(g, c.brass, 14, 34, 14, 44, 1.6f); disc(g, c.brass, 14, 46, 4)
            box(g, c.n.darker(0.5f), -4, -26, 8, 8, 2)
        }
        "paper-star" -> {
            starPath(g(0, 0), g.s(46), 8, 0.5f, c.wm)
            starPath(g(0, 0), g.s(30), 8, 0.5f, c.wm.lighter(0.4f))
            disc(g, c.wm.darker(0.2f), 0, 0, 5)
        }
        "shop-bell" -> {
            val p = Path().apply {
                moveTo(g(-30, 24).x, g(-30, 24).y)
                cubicTo(g(-30, -10).x, g(-30, -10).y, g(-20, -30).x, g(-20, -30).y, g(0, -30).x, g(0, -30).y)
                cubicTo(g(20, -30).x, g(20, -30).y, g(30, -10).x, g(30, -10).y, g(30, 24).x, g(30, 24).y)
                close()
            }
            drawPath(p, c.brass); drawPath(p, c.brass.darker(0.4f), style = Stroke(g.s(2f)))
            box(g, c.brass.darker(0.2f), -34, 22, 68, 7, 3)
            disc(g, c.brass.darker(0.3f), 0, 36, 6)
            box(g, c.wood, -4, -44, 8, 14, 2)
            line(g, Color.White.a(0.55f), -18, -12, -18, 8, 3)
        }
        "grandfather-clock" -> {
            box(g, c.wood.darker(0.2f), -20, -30, 40, 74, 4)
            drawArc(c.wood.darker(0.2f), 180f, 180f, true, g(-20, -52), Size(g.s(40), g.s(44)))
            disc(g, c.paper, 0, -24, 13); ring(g, c.brass, 0, -24, 13, 2.2f)
            line(g, c.n, 0, -24, 0, -34, 2); line(g, c.n, 0, -24, 7, -21, 2)
            box(g, c.n.darker(0.5f), -12, -4, 24, 40, 3)
            line(g, c.brass, 0, -2, 0, 26, 1.6f); disc(g, c.brass, 0, 28, 6)
            box(g, c.wood.darker(0.4f), -24, 42, 48, 6, 2)
        }
        "patchwork-quilt" -> {
            val cols = listOf(c.red, c.green, c.brass, c.paper, c.blue)
            for (r in 0 until 3) for (q in 0 until 3) {
                box(g, cols[(r * 3 + q) % cols.size], -36 + q * 24f, -34 + r * 24f, 24, 24)
                line(g, c.n.darker(0.4f).a(0.6f), -36 + q * 24f + 3, -34 + r * 24f + 3, -36 + q * 24f + 21, -34 + r * 24f + 21, 1)
            }
            drawRect(c.n.darker(0.4f), g(-36, -34), Size(g.s(72), g.s(72)), style = Stroke(g.s(2f)))
        }
        "pine-sprig" -> {
            line(g, c.wood.darker(0.2f), -36, 34, 34, -34, 3)
            for (i in 0 until 7) {
                val t = i / 6f; val x = -30 + 62 * t; val y = 30 - 62 * t
                line(g, c.green, x, y, x - 14, y - 10, 3); line(g, c.green, x, y, x + 10, y + 14, 3)
            }
            disc(g, c.red, -8, 6, 4.5f); disc(g, c.red, 12, -14, 4.5f)
        }
        "candle-stub", "candle" -> {
            box(g, c.brass.darker(0.2f), -26, 30, 52, 8, 4)
            box(g, c.tx.mix(c.wm, 0.3f), -10, -14, 20, 46, 3)
            line(g, c.n, 0, -14, 0, -22, 1.6f)
            flame(g, 0, -26, 8, c.wm)
        }
        "glitter-heart" -> {
            heart(g, c.red.mix(Color(0xFFFF4F9A), 0.4f), 0, 0, 36)
            heart(g, Color.White.a(0.22f), -8, -8, 14)
            for (i in 0 until 7) fourStar(g(-30 + 60 * hash01(i, 1), -30 + 56 * hash01(i, 2)), g.s(4 + 3 * hash01(i, 3)), c.ac)
        }
        "gingerbread" -> {
            val dough = Color(0xFFB0773F)
            for (i in 0 until 12) {
                val a = i * PI.toFloat() / 6f
                drawCircle(dough, g.s(11), g(cos(a) * 32f, sin(a) * 32f))
            }
            disc(g, dough, 0, 0, 36)
            for (i in 0 until 8) {
                val a = i * PI.toFloat() / 4f
                disc(g, c.tx, cos(a) * 22f, sin(a) * 22f, 3)
            }
            heart(g, c.red, 0, 0, 10)
        }
        "lucia-crown" -> {
            ring(g, c.green, 0, 14, 34, 9)
            for (i in 0 until 5) {
                val x = -28 + i * 14f
                val y = 14f - 12f * sin(PI.toFloat() * (x + 34f) / 68f) * 0f - 20f * (1f - ((x / 34f) * (x / 34f))) + 0f
                box(g, c.tx, x - 3, y - 12, 6, 16, 1)
                flame(g, x, y - 16, 4.5f, c.wm)
            }
            for (i in 0 until 5) disc(g, c.red, -28 + i * 14f, 40, 3.2f)
        }
        "stocking" -> {
            val p = Path().apply {
                moveTo(g(-18, -34).x, g(-18, -34).y); lineTo(g(14, -34).x, g(14, -34).y); lineTo(g(14, 8).x, g(14, 8).y)
                lineTo(g(38, 18).x, g(38, 18).y); cubicTo(g(44, 38).x, g(44, 38).y, g(14, 42).x, g(14, 42).y, g(0, 34).x, g(0, 34).y)
                lineTo(g(-18, 14).x, g(-18, 14).y); close()
            }
            drawPath(p, c.red)
            box(g, c.tx, -22, -40, 40, 14, 5)
            tri(g, c.green, 20, 22, 40, 22, 34, 36)
            disc(g, c.wm, 0, 6, 3.5f)
        }
        "snow-fort" -> {
            box(g, c.tx.mix(c.ac, 0.2f), -42, 4, 84, 34, 4)
            for (i in 0 until 5) box(g, c.tx.mix(c.ac, 0.2f), -42 + i * 18f, -8, 12, 14, 2)
            line(g, c.tx.mix(c.n, 0.3f), -42, 20, 42, 20, 1.4f)
            line(g, c.wood, 0, 4, 0, -38, 2.4f)
            tri(g, c.red, 0, -38, 24, -30, 0, -22)
        }
        "sledge" -> {
            box(g, c.wood, -34, -2, 68, 10, 3)
            curve(g, c.n.darker(0.2f), 4, -44, 24, -44, 14, -30, 14, -24, 14)
            curve(g, c.n.darker(0.2f), 4, -44, 24, 36, 24, 40, 24, 44, 14)
            line(g, c.n.darker(0.3f), -24, 8, -24, 22, 3); line(g, c.n.darker(0.3f), 22, 8, 22, 22, 3)
            curve(g, c.red, 2, -44, 14, -50, 0, -40, -14, -30, -12)
        }
        "treasure-map" -> {
            box(g, c.paper, -38, -28, 76, 56, 4)
            box(g, c.paper.darker(0.25f), -42, -32, 8, 64, 4); box(g, c.paper.darker(0.25f), 34, -32, 8, 64, 4)
            for (i in 0 until 7) disc(g, c.wood.darker(0.2f), -22 + i * 8f, 12 - 18 * sin(i * 0.5f), 1.6f)
            line(g, c.red, 10, -14, 26, 2, 3.4f); line(g, c.red, 26, -14, 10, 2, 3.4f)
        }
        "mittens-on-line" -> {
            curve(g, c.n.darker(0.3f), 2, -46, -20, -20, -8, 20, -8, 46, -20)
            for ((i, col) in listOf(c.red, c.blue).withIndex()) {
                val x = -22 + i * 34f
                box(g, col, x - 9, -4, 18, 30, 8)
                oval(g, col, x + 4, 8, 12, 16)
                box(g, c.tx, x - 9, 18, 18, 7, 3)
                box(g, c.wood, x - 2, -12, 4, 10, 1)
            }
        }
        "fence-lantern" -> {
            box(g, c.wood.darker(0.2f), -4, -4, 8, 46, 1)
            box(g, c.tx, -8, -8, 16, 5, 2)
            glow(g(0, -24), g.s(40), c.wm, 0.5f)
            box(g, c.n.darker(0.5f), -12, -38, 24, 30, 4)
            box(g, c.wm.lighter(0.3f), -8, -34, 16, 22, 3)
        }
        else -> return false
    }
    return true
}

private fun DrawScope.ornamentsWater(id: String, g: Grid, c: OrnColors): Boolean {
    when (id) {
        "blueberry-sprig" -> {
            line(g, c.green.darker(0.2f), -30, 30, 28, -28, 3)
            tri(g, c.green, -10, 12, -34, 4, -18, 24); tri(g, c.green, 6, -6, 30, 2, 14, -18)
            for ((x, y) in listOf(-16f to 30f, 6f to 26f, 24f to 12f, 28f to -12f)) { disc(g, c.blue.darker(0.3f), x, y, 8); disc(g, Color.White.a(0.35f), x - 2, y - 2, 2.4f) }
        }
        "glass-bauble" -> {
            disc(g, c.tx.mix(c.ac, 0.3f).a(0.9f), 0, 6, 32)
            disc(g, c.red.a(0.4f), 4, 12, 24)
            oval(g, Color.White.a(0.55f), -20, -14, 14, 22)
            box(g, c.brass, -8, -32, 16, 10, 2)
            ring(g, c.brass, 0, -40, 6, 2.4f)
        }
        "hourglass" -> {
            box(g, c.wood, -30, -44, 60, 7, 2); box(g, c.wood, -30, 37, 60, 7, 2)
            tri(g, c.tx.a(0.28f), -24, -37, 24, -37, 0, 0); tri(g, c.tx.a(0.28f), -24, 37, 24, 37, 0, 0)
            tri(g, c.wm, -14, -37, 14, -37, 0, -14); tri(g, c.wm, -18, 37, 18, 37, 0, 16)
            line(g, c.wm, 0, -4, 0, 14, 1.4f)
            line(g, c.wood, -26, -40, -26, 40, 3); line(g, c.wood, 26, -40, 26, 40, 3)
        }
        "echo-rings" -> {
            disc(g, c.wm, -30, 30, 5)
            for (i in 1..4) drawArc(c.ac.a(1f - i * 0.17f), -80f, 80f, false, g(-30 - 16 * i, 30 - 16 * i), Size(g.s(32 * i), g.s(32 * i)), style = Stroke(g.s(3f), cap = StrokeCap.Round))
        }
        "crescent-moon" -> moon(g(0, 0), g.s(34), c.tx.mix(c.wm, 0.2f))
        "gold-star" -> { glow(g(0, 0), g.s(56), c.wm, 0.45f); fiveStar(g(0, 0), g.s(40), c.wm); fiveStar(g(0, 0), g.s(20), c.wm.lighter(0.5f)) }
        "life-buoy" -> {
            for (i in 0 until 4) drawArc(if (i % 2 == 0) c.red else c.tx, i * 90f + 10f, 70f, false, g(-30, -30), Size(g.s(60), g.s(60)), style = Stroke(g.s(18f)))
            for (i in 0 until 4) drawArc(c.tx.mix(c.red, 0.5f), i * 90f + 80f, 20f, false, g(-30, -30), Size(g.s(60), g.s(60)), style = Stroke(g.s(18f)))
            ring(g, c.n.darker(0.4f), 0, 0, 39, 1.6f); ring(g, c.n.darker(0.4f), 0, 0, 21, 1.6f)
        }
        "bubbles" -> {
            for ((x, y, r) in listOf(Triple(-18f, 22f, 15f), Triple(14f, 0f, 11f), Triple(-6f, -24f, 8f), Triple(26f, -30f, 5f), Triple(-32f, -6f, 5f))) {
                ring(g, c.tx.a(0.85f), x, y, r, 2.2f); disc(g, c.tx.a(0.14f), x, y, r)
                disc(g, Color.White.a(0.8f), x - r * 0.4f, y - r * 0.4f, r * 0.18f)
            }
        }
        "ferry-silhouette" -> {
            poly(c.n.darker(0.4f), g(-44, 14), g(44, 14), g(36, 30), g(-34, 30))
            box(g, c.n.darker(0.4f), -24, -2, 44, 16, 2)
            box(g, c.n.darker(0.4f), -10, -16, 22, 14, 2)
            box(g, c.red, 4, -30, 10, 16, 1)
            for (i in 0 until 5) box(g, c.wm, -20 + i * 8.5f, 4, 5, 5)
            curve(g, c.tx.a(0.7f), 2.6f, -46, 34, -26, 28, -8, 40, 14, 33)
            curve(g, c.tx.a(0.7f), 2.6f, 14, 33, 28, 28, 36, 40, 46, 33)
        }
        "wind-up-key" -> {
            oval(g, c.brass, -42, -26, 30, 24); oval(g, c.brass, -42, 2, 30, 24)
            ring(g, c.brass.darker(0.4f), -27, -14, 12, 1.4f); ring(g, c.brass.darker(0.4f), -27, 14, 12, 1.4f)
            box(g, c.brass, -14, -4, 52, 8, 3)
            box(g, c.brass, 24, 4, 7, 12, 2); box(g, c.brass, 34, 4, 7, 9, 2)
        }
        "clasped-book" -> {
            box(g, c.red.darker(0.35f), -32, -38, 64, 78, 5)
            box(g, c.paper, -28, -34, 58, 70, 2)
            box(g, c.red.darker(0.35f), -32, -38, 60, 76, 5)
            ring(g, c.brass, 0, -4, 18, 2.4f); ring(g, c.brass, 0, -4, 10, 2)
            box(g, c.brass, 24, -10, 14, 12, 2)
            for (y in listOf(-30f, 32f)) { box(g, c.brass, -32, y, 12, 6, 2); box(g, c.brass, 20, y, 12, 6, 2) }
        }
        "drop-stone" -> {
            tri(g, c.n.mix(c.tx, 0.4f), -44, -40, -10, -40, -28, 10); tri(g, c.n.mix(c.tx, 0.4f), -6, -40, 22, -40, 8, -2)
            tri(g, c.n.mix(c.tx, 0.4f), 26, -40, 44, -40, 36, -14)
            tri(g, c.n.mix(c.tx, 0.55f), -30, 40, 0, 40, -14, -2); tri(g, c.n.mix(c.tx, 0.55f), 8, 40, 40, 40, 24, 8)
            disc(g, c.ac.a(0.8f), -28, 20, 2.6f)
        }
        "music-note" -> {
            oval(g, c.wm, -34, 16, 24, 18); oval(g, c.wm, 8, 8, 24, 18)
            line(g, c.wm, -12, 22, -12, -26, 3.4f); line(g, c.wm, 30, 14, 30, -34, 3.4f)
            poly(c.wm, g(-12, -28), g(30, -38), g(30, -26), g(-12, -16))
        }
        "potato-rows" -> {
            for (i in 0 until 4) line(g, c.wood.darker(0.2f), -44, -22 + i * 18f, 44, -30 + i * 18f, 5)
            for ((x, y) in listOf(-28f to -20f, 4f to -26f, -20f to -2f, 20f to -8f, -34f to 18f, 0f to 12f, 30f to 8f))
                oval(g, c.wm.mix(c.wood, 0.4f), x, y, 16, 11)
        }
        else -> return false
    }
    return true
}

private fun DrawScope.ornamentsCastle(id: String, g: Grid, c: OrnColors): Boolean {
    when (id) {
        "snow-glove" -> {
            box(g, c.tx.mix(c.ac, 0.4f), -20, -2, 40, 38, 8)
            for (i in 0 until 4) box(g, c.tx.mix(c.ac, 0.4f), -20 + i * 10.5f, -34 + (if (i == 1 || i == 2) -6f else 0f), 9, 38, 4)
            box(g, c.tx.mix(c.ac, 0.4f), 16, 8, 22, 10, 5)
            box(g, c.ac, -22, 30, 44, 8, 3)
            fourStar(g(0, 14), g.s(7), Color.White)
        }
        "crown" -> {
            poly(c.brass, g(-38, 28), g(-38, -16), g(-18, 6), g(0, -30), g(18, 6), g(38, -16), g(38, 28))
            box(g, c.brass.darker(0.25f), -38, 20, 76, 10, 2)
            for ((x, col) in listOf(-26f to c.red, 0f to c.blue, 26f to c.green)) disc(g, col, x, 14, 4)
            disc(g, c.brass.lighter(0.4f), -38, -18, 4.5f); disc(g, c.brass.lighter(0.4f), 0, -32, 4.5f); disc(g, c.brass.lighter(0.4f), 38, -18, 4.5f)
        }
        "heraldic-shield" -> {
            val p = Path().apply {
                moveTo(g(-30, -34).x, g(-30, -34).y); lineTo(g(30, -34).x, g(30, -34).y); lineTo(g(30, 4).x, g(30, 4).y)
                cubicTo(g(30, 26).x, g(30, 26).y, g(10, 38).x, g(10, 38).y, g(0, 44).x, g(0, 44).y)
                cubicTo(g(-10, 38).x, g(-10, 38).y, g(-30, 26).x, g(-30, 26).y, g(-30, 4).x, g(-30, 4).y); close()
            }
            drawPath(p, c.blue.darker(0.2f))
            box(g, c.red, 0, -34, 30, 38); box(g, c.red, -30, 2, 30, 24)
            drawPath(p, c.brass, style = Stroke(g.s(3.4f)))
            fiveStar(g(0, -6), g.s(11), c.brass)
        }
        "torch" -> {
            box(g, c.wood.darker(0.2f), -4, -6, 8, 52, 2)
            box(g, c.n.darker(0.6f), -9, -14, 18, 12, 3)
            flame(g, 0, -22, 10, c.wm)
        }
        "pennant" -> {
            line(g, c.wood, -22, -44, -22, 44, 3.4f)
            poly(c.red, g(-20, -38), g(40, -26), g(24, -14), g(40, -2), g(-20, -2))
            fourStar(g(-2, -20), g.s(7), c.brass)
            disc(g, c.brass, -22, -46, 3.4f)
        }
        "tower" -> {
            box(g, c.n.mix(c.tx, 0.28f), -20, -8, 40, 50)
            for (i in 0 until 4) box(g, c.n.mix(c.tx, 0.28f), -24 + i * 16f, -18, 10, 12)
            tri(g, c.red.darker(0.1f), -26, -18, 0, -50, 26, -18)
            drawArc(c.wm, 180f, 180f, true, g(-6, 2), Size(g.s(12), g.s(24)))
            box(g, c.wm, -6, 14, 12, 8)
            line(g, c.n.darker(0.5f), -20, 30, 20, 30, 1.4f)
        }
        "griffin-silhouette" -> {
            val sil = c.n.darker(0.5f).mix(c.brass, 0.25f)
            oval(g, sil, -22, -2, 54, 32)
            poly(sil, g(0, -2), g(-6, -44), g(14, -26), g(26, -40), g(34, -6))
            poly(sil, g(26, 4), g(44, -10), g(48, -2), g(36, 10))
            tri(g, sil, 40, -10, 56, -4, 42, 0)
            curve(g, sil, 6, -22, 14, -38, 30, -44, 16, -46, 2)
            box(g, sil, -14, 24, 8, 18, 3); box(g, sil, 10, 24, 8, 18, 3)
        }
        "egg" -> {
            val p = Path().apply {
                moveTo(g(0, -40).x, g(0, -40).y)
                cubicTo(g(30, -40).x, g(30, -40).y, g(34, 6).x, g(34, 6).y, g(0, 40).x, g(0, 40).y)
                cubicTo(g(-34, 6).x, g(-34, 6).y, g(-30, -40).x, g(-30, -40).y, g(0, -40).x, g(0, -40).y)
            }
            drawPath(p, c.paper.mix(c.ac, 0.2f))
            for (i in 0 until 6) tri(g, c.green, -26 + i * 10f, 0, -21 + i * 10f, -10, -16 + i * 10f, 0)
            oval(g, Color.White.a(0.5f), -14, -26, 8, 16)
            fourStar(g(18, 18), g.s(6), c.wm)
        }
        "skeleton-key" -> {
            ring(g, c.brass, -28, 0, 14, 6)
            box(g, c.brass, -14, -3, 56, 6, 2)
            box(g, c.brass, 28, 3, 6, 14, 1); box(g, c.brass, 37, 3, 6, 10, 1)
            disc(g, c.brass.lighter(0.3f), -28, 0, 3)
        }
        "rocket" -> {
            tri(g, c.red, -16, -14, 16, -14, 0, -46)
            box(g, c.tx, -16, -14, 32, 46, 5)
            tri(g, c.red, -16, 14, -34, 38, -16, 32); tri(g, c.red, 16, 14, 34, 38, 16, 32)
            disc(g, c.blue, 0, 2, 8); ring(g, c.n.darker(0.3f), 0, 2, 8, 2)
            tri(g, c.wm, -10, 32, 10, 32, 0, 50); tri(g, c.red.lighter(0.3f), -5, 32, 5, 32, 0, 44)
        }
        else -> return false
    }
    return true
}

private fun DrawScope.ornamentsFarm(id: String, g: Grid, c: OrnColors): Boolean {
    when (id) {
        "hay-bale" -> {
            box(g, c.wm.mix(c.wood, 0.3f), -38, -18, 76, 48, 4)
            for (i in 0 until 8) line(g, c.wood.darker(0.1f), -32 + i * 9f, -16, -32 + i * 9f, 28, 1.2f)
            box(g, c.n.darker(0.4f), -22, -18, 4, 48); box(g, c.n.darker(0.4f), 18, -18, 4, 48)
            for (i in 0 until 5) line(g, c.wm.lighter(0.2f), -38 + i * 18f, -18, -42 + i * 18f, -28, 2)
        }
        "porridge-bowl" -> {
            val bowl = Path().apply { moveTo(g(-40, -4).x, g(-40, -4).y); cubicTo(g(-38, 34).x, g(-38, 34).y, g(38, 34).x, g(38, 34).y, g(40, -4).x, g(40, -4).y); close() }
            drawPath(bowl, c.blue.mix(c.tx, 0.3f)); drawPath(bowl, c.blue.darker(0.3f), style = Stroke(g.s(2.4f)))
            oval(g, c.paper, -36, -14, 72, 20)
            oval(g, c.wm, -10, -12, 22, 10)
            line(g, c.red, -30, 14, 30, 14, 2.4f)
        }
        "pitchfork" -> {
            line(g, c.wood, 0, -6, 0, 46, 4.4f)
            curve(g, c.n.mix(c.tx, 0.5f), 4.4f, -24, -38, -24, -6, 24, -6, 24, -38)
            line(g, c.n.mix(c.tx, 0.5f), 0, -6, 0, -42, 4.4f)
        }
        "fairy-lights" -> {
            curve(g, c.n.darker(0.5f), 2, -46, -16, -20, 14, 20, 14, 46, -16)
            for (i in 0 until 6) {
                val t = i / 5f; val x = -42f + 84f * t; val y = -12f + 34f * 4f * t * (1f - t) * 0.9f
                glow(g(x, y + 8), g.s(14), fairyColor(i, JulePalette(0, 0, 0xFFFFFF00L, 0xFFFFC46BL, 0)), 0.5f)
                disc(g, fairyColor(i, JulePalette(0, 0, 0xFFFFFF00L, 0xFFFFC46BL, 0)), x, y + 8, 5)
            }
        }
        "grey-banner", "white-banner" -> {
            val col = if (id == "grey-banner") Color(0xFF8C8C8C) else Color(0xFFF2F0EA)
            line(g, c.wood, -34, -40, 34, -40, 4)
            poly(col, g(-28, -38), g(28, -38), g(28, 22), g(0, 40), g(-28, 22))
            line(g, col.darker(0.3f), 0, -36, 0, 30, 1.6f)
            for (i in 0 until 3) line(g, col.darker(0.25f), -20, -14 + i * 12f, 20, -14 + i * 12f, 1.4f)
        }
        "ballot-box" -> {
            box(g, c.wood.darker(0.1f), -32, -8, 64, 44, 3)
            box(g, c.n.darker(0.7f), -16, -6, 32, 5, 2)
            box(g, c.paper, -12, -32, 24, 28, 1); line(g, c.n.darker(0.3f), -8, -24, 8, -24, 1.4f)
            box(g, c.brass, -4, 14, 8, 10, 2)
        }
        "milk-churn" -> {
            box(g, c.n.mix(c.tx, 0.6f), -20, -10, 40, 56, 6)
            tri(g, c.n.mix(c.tx, 0.6f), -20, -10, 20, -10, 12, -26); tri(g, c.n.mix(c.tx, 0.6f), -20, -10, 20, -10, -12, -26)
            box(g, c.n.mix(c.tx, 0.4f), -16, -32, 32, 8, 3)
            box(g, c.n.mix(c.tx, 0.4f), -22, 6, 44, 5, 2)
            ring(g, c.n.mix(c.tx, 0.35f), -22, -6, 6, 2.2f); ring(g, c.n.mix(c.tx, 0.35f), 22, -6, 6, 2.2f)
            line(g, Color.White.a(0.5f), -12, -4, -12, 38, 3)
        }
        "rope-pulley" -> {
            line(g, c.wood, -40, -42, 40, -42, 5)
            line(g, c.wood, 0, -42, 0, -30, 4)
            disc(g, c.n.mix(c.tx, 0.4f), 0, -16, 16); ring(g, c.n.darker(0.4f), 0, -16, 16, 3); disc(g, c.n.darker(0.5f), 0, -16, 4)
            line(g, c.wm.mix(c.wood, 0.4f), -16, -16, -16, 36, 3); line(g, c.wm.mix(c.wood, 0.4f), 16, -16, 16, 6, 3)
            ring(g, c.n.mix(c.tx, 0.4f), 16, 14, 8, 3)
        }
        else -> return false
    }
    return true
}

private fun DrawScope.ornamentsHome(id: String, g: Grid, c: OrnColors): Boolean {
    when (id) {
        "snow-crystal", "snowflake", "hubcap-snowflake" -> {
            if (id == "hubcap-snowflake") { disc(g, c.n.mix(c.tx, 0.5f), 0, 0, 42); ring(g, c.n.mix(c.tx, 0.3f), 0, 0, 42, 3) }
            val col = if (id == "hubcap-snowflake") c.tx else c.tx.mix(c.ac, 0.35f)
            for (i in 0 until 6) {
                val a = i * PI.toFloat() / 3f
                val dx = cos(a); val dy = sin(a)
                line(g, col, 0, 0, dx * 34f, dy * 34f, 3.4f)
                for (t in listOf(14f, 24f)) {
                    val bx = dx * t; val by = dy * t
                    line(g, col, bx, by, bx + cos(a + 0.9f) * 10f, by + sin(a + 0.9f) * 10f, 2.4f)
                    line(g, col, bx, by, bx + cos(a - 0.9f) * 10f, by + sin(a - 0.9f) * 10f, 2.4f)
                }
            }
        }
        "portal-ring" -> {
            glow(g(0, 0), g.s(60), c.ac, 0.55f)
            ring(g, c.ac.a(0.35f), 0, 0, 34, 14)
            ring(g, c.ac.lighter(0.4f), 0, 0, 34, 4); ring(g, Color.White.a(0.85f), 0, 0, 34, 1.6f)
            for (i in 0 until 8) fourStar(g(cos(i * 0.785f) * 20f, sin(i * 0.785f) * 20f), g.s(3.4f), c.ac.lighter(0.5f))
        }
        "pole-lantern" -> {
            line(g, c.wood.darker(0.2f), 0, -10, 0, 46, 4)
            curve(g, c.wood.darker(0.2f), 3, 0, -10, 0, -20, 14, -24, 14, -18)
            glow(g(14, -8), g.s(34), c.wm, 0.55f)
            box(g, c.n.darker(0.5f), 6, -20, 16, 22, 4); box(g, c.wm.lighter(0.3f), 9, -16, 10, 14, 2)
        }
        "wax-seal" -> {
            box(g, c.paper, -36, -22, 72, 44, 4)
            for (i in 0 until 3) line(g, c.wood.darker(0.4f).a(0.6f), -28, -12 + i * 8f, 26, -12 + i * 8f, 1.6f)
            for (i in 0 until 12) { val a = i * PI.toFloat() / 6f; disc(g, c.red, cos(a) * 12f + 14f, sin(a) * 12f + 12f, 5) }
            disc(g, c.red, 14, 12, 12); ring(g, c.red.darker(0.35f), 14, 12, 8, 1.6f)
            tri(g, c.red.darker(0.2f), 10, 22, 16, 22, 8, 38); tri(g, c.red.darker(0.2f), 16, 22, 22, 22, 24, 38)
        }
        "frosted-pine" -> pine(g.c.x, g.c.y + g.s(46), g.s(92), c.green.darker(0.1f), c.tx)
        "spruce" -> pine(g.c.x, g.c.y + g.s(46), g.s(92), c.green.darker(0.15f), c.tx.a(0.8f))
        "cairn" -> {
            oval(g, c.n.mix(c.tx, 0.45f), -34, 18, 68, 24); oval(g, c.n.mix(c.tx, 0.55f), -24, -2, 48, 22)
            oval(g, c.n.mix(c.tx, 0.4f), -16, -20, 32, 20); oval(g, c.n.mix(c.tx, 0.6f), -8, -36, 18, 14)
            oval(g, c.tx.a(0.7f), -22, 16, 22, 5)
        }
        "red-t-marker" -> {
            line(g, c.wood, 0, -30, 0, 44, 6)
            box(g, c.red, -24, -38, 48, 12, 2)
            box(g, c.tx.a(0.9f), -10, 38, 20, 8, 4)
        }
        "sledge-track" -> {
            curve(g, c.tx.mix(c.ac, 0.3f), 4, -40, 40, -14, 10, 10, -10, 40, -38)
            curve(g, c.tx.mix(c.ac, 0.3f), 4, -28, 42, -2, 14, 22, -6, 46, -30)
            for (i in 0 until 5) line(g, c.tx.a(0.5f), -34 + i * 16f, 36 - i * 15f, -24 + i * 16f, 35 - i * 15f, 2)
        }
        "four-point-star" -> { glow(g(0, 0), g.s(54), c.wm, 0.4f); fourStar(g(0, 0), g.s(44), c.wm, 0.2f); fourStar(g(0, 0), g.s(20), Color.White.a(0.9f), 0.3f) }
        "star-jar" -> {
            box(g, c.tx.a(0.25f), -26, -26, 52, 68, 10)
            box(g, c.brass, -20, -38, 40, 12, 3)
            for (i in 0 until 7) fourStar(g(-14 + 28 * hash01(i, 1), 0 + 34 * hash01(i, 2)), g.s(6 + 3 * hash01(i, 3)), c.wm)
            box(g, Color.White.a(0.3f), -22, -20, 5, 54, 2)
        }
        "telescope" -> {
            for (i in listOf(-1f, 0f, 1f)) line(g, c.wood.darker(0.2f), 0, 8, i * 26f, 46, 4)
            poly(c.brass, g(-40, 14), g(-34, 2), g(26, -28), g(34, -16))
            poly(c.n.mix(c.tx, 0.4f), g(14, -22), g(26, -28), g(34, -16), g(24, -12))
            disc(g, c.tx.a(0.8f), 28, -22, 4)
        }
        "constellation" -> {
            val pts = listOf(-36f to 22f, -14f to -4f, 4f to 18f, 22f to -22f, 40f to -6f)
            for (i in 0 until pts.size - 1) line(g, c.ac.a(if (i == 2) 0.2f else 0.6f), pts[i].first, pts[i].second, pts[i + 1].first, pts[i + 1].second, 1.8f)
            for ((i, p) in pts.withIndex()) { if (i == 2) { fourStar(g(p.first, p.second), g.s(5), c.wm.a(0.45f)) } else fourStar(g(p.first, p.second), g.s(9), c.wm) }
        }
        "ice-carving" -> {
            poly(c.ac.mix(c.tx, 0.3f).a(0.85f), g(-32, 38), g(-36, -6), g(-20, -34), g(24, -34), g(38, -4), g(34, 38))
            poly(Color.White.a(0.3f), g(-20, -34), g(24, -34), g(10, -10), g(-26, -6))
            fourStar(g(0, 8), g.s(16), c.tx, 0.3f)
            for (i in 0 until 6) { val a = i * PI.toFloat() / 3f; line(g, c.ac.a(0.8f), cos(a) * 18f, 8 + sin(a) * 18f, cos(a) * 26f, 8 + sin(a) * 26f, 1.6f) }
        }
        "honey-jar" -> {
            box(g, c.wm.mix(c.brass, 0.4f), -28, -8, 56, 50, 12)
            box(g, c.wm.lighter(0.25f).a(0.8f), -22, 8, 44, 26, 8)
            box(g, c.paper, -18, 14, 36, 16, 3)
            box(g, c.brass.darker(0.2f), -26, -22, 52, 14, 4)
            curve(g, c.wm, 5, -12, -22, -14, -34, 8, -30, 6, -40)
            disc(g, c.wm, 6, -38, 4)
        }
        "gingerbread-house" -> gingerbread(g.c.x - g.s(34), g.c.y + g.s(30), g.s(68), g.s(42), Color(0xFFB0773F), c.tx, c.red)
        "paper-heart-basket" -> {
            for (i in 0 until 3) {
                val xo = -22 + i * 22f
                heart(g, if (i % 2 == 0) c.red else c.tx, xo, 0, 16)
            }
            line(g, c.red, -22, -10, -22, -36, 2); line(g, c.tx, 0, -10, 0, -36, 2); line(g, c.red, 22, -10, 22, -36, 2)
            curve(g, c.wood, 3, -34, -30, -20, -48, 20, -48, 34, -30)
        }
        "straw-star" -> {
            for (i in 0 until 8) { val a = i * PI.toFloat() / 4f; line(g, c.wm, 0, 0, cos(a) * 40f, sin(a) * 40f, 5.4f) }
            for (i in 0 until 8) { val a = i * PI.toFloat() / 4f; line(g, c.wm.lighter(0.4f), 0, 0, cos(a) * 36f, sin(a) * 36f, 1.6f) }
            ring(g, c.red, 0, 0, 7, 2.4f)
        }
        else -> return false
    }
    return true
}

private fun DrawScope.ornamentsRoad(id: String, g: Grid, c: OrnColors): Boolean {
    when (id) {
        "tinsel-tyre" -> {
            disc(g, c.n.darker(0.7f), 0, 0, 40); disc(g, c.n.mix(c.tx, 0.25f), 0, 0, 22); disc(g, c.n.darker(0.5f), 0, 0, 10)
            for (i in 0 until 26) {
                val a = i * PI.toFloat() / 13f
                line(g, if (i % 2 == 0) c.wm else c.red, cos(a) * 34f, sin(a) * 34f, cos(a) * 42f, sin(a) * 42f, 2.4f)
            }
        }
        "wrench" -> {
            line(g, c.n.mix(c.tx, 0.55f), -32, 34, 20, -18, 9)
            ring(g, c.n.mix(c.tx, 0.55f), 28, -26, 13, 9)
            box(g, c.n.darker(0.3f), 24, -48, 14, 18, 2)
            disc(g, c.n.darker(0.2f), -34, 36, 7)
        }
        "bolt-star" -> {
            for (i in 0 until 5) {
                val a = i * 2f * PI.toFloat() / 5f - PI.toFloat() / 2f
                val x = cos(a) * 28f; val y = sin(a) * 28f
                starPath(g(x, y), g.s(11), 6, 0.9f, c.n.mix(c.tx, 0.5f)); disc(g, c.n.darker(0.5f), x, y, 4.5f)
            }
            starPath(g(0, 0), g.s(14), 6, 0.9f, c.wm); disc(g, c.n.darker(0.4f), 0, 0, 5)
        }
        "hazard-stripe" -> {
            box(g, c.wm, -44, -14, 88, 28)
            for (i in 0 until 8) poly(c.n.darker(0.7f), g(-44 + i * 12f, 14), g(-34 + i * 12f, 14), g(-24 + i * 12f, -14), g(-34 + i * 12f, -14))
        }
        "inn-sign" -> {
            box(g, c.wood.darker(0.3f), -44, -44, 6, 90, 1); box(g, c.wood.darker(0.3f), -44, -44, 72, 6, 1)
            line(g, c.n.darker(0.5f), 6, -38, 6, -26, 1.6f); line(g, c.n.darker(0.5f), 22, -38, 22, -26, 1.6f)
            box(g, c.wood, -4, -26, 46, 40, 4); ring(g, c.brass, 19, -6, 13, 1.8f)
            curve(g, c.brass, 4, 10, -2, 18, 14, 30, 4, 34, -10)
            curve(g, c.brass, 3, 34, -10, 40, -22, 28, -22, 28, -12)
        }
        "key-ring" -> {
            ring(g, c.n.mix(c.tx, 0.5f), 0, -22, 14, 3)
            for ((i, a) in listOf(-0.5f, 0f, 0.5f).withIndex()) {
                val x = 0f + a * 44f
                line(g, c.brass, x * 0.6f, -10, x, 28, 4); disc(g, c.brass, x * 0.6f, -6, 5)
                box(g, c.brass, x - 3, 22 + i * 3f, 10, 5, 1)
            }
        }
        "copper-kettle" -> {
            val body = Path().apply { moveTo(g(-26, 0).x, g(-26, 0).y); cubicTo(g(-34, 36).x, g(-34, 36).y, g(34, 36).x, g(34, 36).y, g(26, 0).x, g(26, 0).y); close() }
            drawPath(body, Color(0xFFC0693A)); drawPath(body, Color(0xFF8A4424), style = Stroke(g.s(2f)))
            box(g, Color(0xFFC0693A), -20, -10, 40, 12, 5)
            box(g, Color(0xFFC0693A).darker(0.2f), -6, -20, 12, 10, 3)
            curve(g, Color(0xFF8A4424), 4, 26, 8, 40, 0, 46, -16, 36, -22)
            curve(g, c.n.darker(0.4f), 3, -22, -10, -16, -36, 16, -36, 22, -10)
            oval(g, Color.White.a(0.4f), -18, 4, 8, 16)
        }
        "line-art-hands" -> {
            for (s in listOf(-1f, 1f)) {
                val x0 = s * 16f
                curve(g, c.tx, 2.4f, x0 - 14, 36, x0 - 14, 8, x0 - 14, -4, x0 - 12, -16)
                for (i in 0 until 4) {
                    val fx = x0 - 12 + i * 8f
                    curve(g, c.tx, 2.4f, fx, 0, fx + s * 2f, -14, fx + s * 4f, -26 - (if (i == 1 || i == 2) 8f else 0f), fx + s * 3f, -34 - (if (i == 1 || i == 2) 8f else 0f))
                }
                curve(g, c.tx, 2.4f, x0 + 18, 36, x0 + 18, 8, x0 + 20, 0, x0 + 20, -4)
            }
        }
        "wreath" -> {
            ring(g, c.green, 0, 0, 32, 14); ring(g, c.green.lighter(0.15f), 0, 0, 32, 5)
            for (i in 0 until 6) { val a = i * PI.toFloat() / 3f + 0.4f; disc(g, c.red, cos(a) * 32f, sin(a) * 32f, 3.6f) }
            tri(g, c.red, 0, 30, -14, 50, -4, 44); tri(g, c.red, 0, 30, 14, 50, 4, 44); disc(g, c.red.darker(0.2f), 0, 32, 5)
        }
        "clove-orange" -> {
            disc(g, Color(0xFFE08A24), 0, 0, 36); oval(g, Color.White.a(0.3f), -22, -24, 18, 26)
            for (i in 0 until 40) {
                val a = i * 2.4f; val r = 6f + 26f * ((i * 0.618f) % 1f)
                disc(g, c.wood.darker(0.5f), cos(a) * r, sin(a) * r, 1.8f)
            }
            line(g, c.red, -36, 0, 36, 0, 2.4f); line(g, c.red, 0, -36, 0, 36, 2.4f)
        }
        "wine-glass-ribbon" -> {
            val bowl = Path().apply { moveTo(g(-22, -40).x, g(-22, -40).y); lineTo(g(22, -40).x, g(22, -40).y); cubicTo(g(24, -6).x, g(24, -6).y, g(8, 0).x, g(8, 0).y, g(0, 2).x, g(0, 2).y); cubicTo(g(-8, 0).x, g(-8, 0).y, g(-24, -6).x, g(-24, -6).y, g(-22, -40).x, g(-22, -40).y) }
            drawPath(bowl, c.tx.a(0.28f)); drawPath(bowl, c.tx.a(0.85f), style = Stroke(g.s(2f)))
            drawPath(Path().apply { moveTo(g(-22, -20).x, g(-22, -20).y); lineTo(g(22, -20).x, g(22, -20).y); lineTo(g(20, -6).x, g(20, -6).y); lineTo(g(-20, -6).x, g(-20, -6).y); close() }, c.red.darker(0.2f).a(0.85f))
            line(g, c.tx.a(0.85f), 0, 2, 0, 34, 3); box(g, c.tx.a(0.85f), -16, 34, 32, 5, 2)
            tri(g, c.red, 0, 14, -16, 6, -16, 22); tri(g, c.red, 0, 14, 16, 6, 16, 22); disc(g, c.red.darker(0.3f), 0, 14, 4)
        }
        "knitted-border" -> {
            box(g, c.red.darker(0.15f), -44, -16, 88, 32)
            for (i in 0 until 6) {
                val x = -38 + i * 14f
                poly(c.tx, g(x, -6), g(x + 7, 0), g(x, 6), g(x - 7, 0)); poly(c.wm, g(x + 7, -6), g(x + 14, 0), g(x + 7, 6), g(x, 0))
            }
            for (i in 0 until 12) line(g, c.red.darker(0.4f).a(0.7f), -44 + i * 8f, -16, -44 + i * 8f, -10, 1.6f)
            for (i in 0 until 12) line(g, c.red.darker(0.4f).a(0.7f), -44 + i * 8f, 10, -44 + i * 8f, 16, 1.6f)
        }
        "advent-candle" -> {
            box(g, c.brass.darker(0.2f), -30, 36, 60, 7, 3)
            for ((i, x) in listOf(-22f, -8f, 8f, 22f).withIndex()) {
                val h = 30f + i * 7f
                box(g, if (i % 2 == 0) c.red else c.tx, x - 4.5f, 36 - h, 9, h, 2)
                if (i < 3) flame(g, x, 36 - h - 5, 4.2f, c.wm)
            }
        }
        "feed-sack" -> { sack(g, c.paper.darker(0.1f), c.red); box(g, c.n.darker(0.3f), -14, 6, 28, 8, 1); line(g, c.n.darker(0.3f), -8, 22, 8, 22, 2.4f) }
        "money-sack" -> { sack(g, c.wood.mix(c.wm, 0.3f), c.red); ring(g, c.brass.darker(0.2f), 0, 12, 10, 3); line(g, c.brass.darker(0.2f), 0, 6, 0, 18, 2.4f) }
        "bare-bulb" -> {
            line(g, c.n.darker(0.7f), 0, -46, 0, -26, 2.4f)
            box(g, c.n.mix(c.tx, 0.4f), -6, -28, 12, 12, 2)
            glow(g(0, 4), g.s(50), c.wm, 0.6f)
            disc(g, c.wm.lighter(0.5f), 0, 4, 17)
            line(g, c.wm.darker(0.3f), -5, 4, 0, 8, 1.4f); line(g, c.wm.darker(0.3f), 0, 8, 5, 4, 1.4f)
        }
        "floor-hatch" -> {
            poly(c.wood.darker(0.2f), g(-30, -22), g(30, -22), g(44, 26), g(-44, 26))
            for (i in 0 until 5) line(g, c.n.darker(0.5f), -26 + i * 13f, -22, -38 + i * 19f, 26, 1.8f)
            ring(g, c.n.mix(c.tx, 0.5f), 0, 2, 8, 3); box(g, c.n.mix(c.tx, 0.5f), -5, 20, 10, 4, 1)
        }
        "fuel-pump" -> {
            box(g, c.tx.mix(c.red, 0.15f), -22, -38, 44, 80, 5)
            box(g, c.n.darker(0.5f), -16, -30, 32, 22, 3)
            box(g, c.wm.a(0.8f), -13, -27, 26, 8, 1)
            box(g, c.red, -22, 4, 44, 8)
            box(g, c.n.darker(0.4f), -28, 42, 56, 6, 2)
            curve(g, c.n.darker(0.6f), 4, 22, -20, 40, -20, 40, 10, 34, 18)
        }
        "star-road-sign" -> {
            line(g, c.n.mix(c.tx, 0.5f), 0, -6, 0, 46, 4.4f)
            poly(c.tx, g(0, -44), g(30, -22), g(0, 0), g(-30, -22))
            poly(c.blue.darker(0.1f), g(0, -39), g(25, -22), g(0, -5), g(-25, -22))
            fiveStar(g(0, -22), g.s(11), c.wm)
        }
        "stamped-parcel" -> {
            box(g, c.wood.mix(c.wm, 0.3f), -34, -22, 68, 48, 3)
            box(g, c.paper.darker(0.1f), -34, -2, 68, 8); box(g, c.paper.darker(0.1f), -4, -22, 8, 48)
            box(g, c.tx, 12, -18, 18, 14, 1); ring(g, c.red, 21, -11, 4, 1.4f)
            line(g, c.red.a(0.8f), -30, 14, -8, 14, 2.4f)
            ring(g, c.red.a(0.7f), -18, -10, 10, 2.2f)
        }
        "jerry-can" -> {
            box(g, c.red.mix(c.n, 0.1f), -26, -22, 52, 62, 5)
            box(g, c.red.darker(0.25f), -26, -22, 52, 10, 3)
            box(g, c.red.darker(0.25f), 6, -34, 14, 14, 3); box(g, c.n.darker(0.4f), -16, -32, 18, 10, 3)
            line(g, c.red.darker(0.3f), -20, -4, 20, 24, 2.4f); line(g, c.red.darker(0.3f), 20, -4, -20, 24, 2.4f)
            tri(g, c.wm, -8, -44, 8, -44, 0, -30)
        }
        "medallion" -> {
            curve(g, c.n.mix(c.tx, 0.4f), 2.4f, -26, -46, -18, -14, 18, -14, 26, -46)
            glow(g(0, 14), g.s(50), c.wm, 0.45f)
            disc(g, c.brass, 0, 14, 28); ring(g, c.brass.darker(0.3f), 0, 14, 28, 3); ring(g, c.brass.darker(0.3f), 0, 14, 20, 1.6f)
            fiveStar(g(0, 14), g.s(14), c.brass.lighter(0.4f))
        }
        "bunting" -> {
            curve(g, c.n.mix(c.tx, 0.5f), 2, -46, -22, -20, 0, 20, 0, 46, -22)
            for (i in 0 until 6) {
                val t = (i + 0.5f) / 6f; val x = -44f + 88f * t; val y = -22f + 22f * 4f * t * (1f - t) * 0.98f
                tri(g, listOf(c.red, c.blue, c.wm, c.green)[i % 4], x - 8, y, x + 8, y, x, y + 22)
            }
        }
        "peephole" -> {
            box(g, c.wood.darker(0.15f), -26, -40, 52, 82, 4)
            disc(g, c.brass, 0, -8, 12); disc(g, c.n.darker(0.7f), 0, -8, 7); disc(g, Color.White.a(0.55f), -2, -10, 2)
            ring(g, c.brass.darker(0.3f), 0, -8, 12, 1.6f)
            disc(g, c.brass, 14, 20, 3.4f)
        }
        "tiny-chair" -> {
            box(g, c.wood, -22, -40, 6, 44, 2); box(g, c.wood, 16, -40, 6, 44, 2)
            for (i in 0 until 3) box(g, c.wood, -16, -38 + i * 10f, 32, 4, 1)
            box(g, c.wood.lighter(0.1f), -26, 4, 52, 8, 2)
            box(g, c.wood, -24, 12, 6, 32, 2); box(g, c.wood, 18, 12, 6, 32, 2)
        }
        "gift-blue", "gift-green" -> {
            val col = if (id == "gift-blue") c.blue else c.green
            box(g, col, -32, -12, 64, 50, 3); box(g, col.darker(0.2f), -36, -22, 72, 14, 3)
            box(g, c.wm, -5, -22, 10, 60); box(g, c.wm, -36, -18, 72, 6)
            oval(g, c.wm, -26, -42, 26, 20); oval(g, c.wm, 0, -42, 26, 20); disc(g, c.wm.darker(0.2f), 0, -30, 5)
        }
        "star" -> { glow(g(0, 0), g.s(54), c.wm, 0.4f); fiveStar(g(0, 0), g.s(40), c.wm) }
        "lantern" -> {
            curve(g, c.n.darker(0.5f), 3, -12, -24, -12, -46, 12, -46, 12, -24)
            glow(g(0, 8), g.s(54), c.wm, 0.55f)
            box(g, c.n.darker(0.5f), -18, -26, 36, 8, 3); box(g, c.n.darker(0.5f), -18, 32, 36, 8, 3)
            box(g, c.wm.lighter(0.2f), -14, -18, 28, 50, 3)
            line(g, c.n.darker(0.5f), 0, -18, 0, 32, 2)
        }
        else -> return false
    }
    return true
}
