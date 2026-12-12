package app.reelstack.ui.julekalender

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import app.reelstack.data.julekalender.AmbientKind
import app.reelstack.data.julekalender.JulekalenderTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The one calm motion of each theme. This runs every frame, so it never allocates: only solid-colour
 * circles, lines and rectangles, positions from deterministic noise and sine, no Path, Brush or
 * Stroke objects. Glows are stacked low-alpha circles instead of gradients.
 */

/** The television's limit for falling flakes. */
const val MaxFlakes = 60

private const val TwoPi = (2.0 * PI).toFloat()

/** Falling snow: [count] flakes (at most [MaxFlakes]) as a pure function of time [t] in milliseconds. */
fun DrawScope.drawSnow(count: Int, t: Long, color: Color) {
    val w = size.width; val h = size.height; val d = px
    val sec = t / 1000f
    val n = count.coerceIn(0, MaxFlakes)
    for (i in 0 until n) {
        val speed = (16f + 38f * hash01(i, 2)) * d
        val y = (hash01(i, 3) * h + sec * speed) % h
        val x = hash01(i, 1) * w + sin(sec * 0.9f + hash01(i, 4) * TwoPi) * 14f * d
        val r = (0.9f + 2.2f * hash01(i, 5)) * d
        drawCircle(color.a(0.3f + 0.5f * hash01(i, 6)), r, Offset(x, y))
    }
}

/** A soft glow from stacked translucent circles, [flick] 0..1 scales the strength. */
private fun DrawScope.halo(c: Offset, radius: Float, color: Color, strength: Float) {
    drawCircle(color.a(0.035f * strength), radius, c)
    drawCircle(color.a(0.05f * strength), radius * 0.72f, c)
    drawCircle(color.a(0.08f * strength), radius * 0.46f, c)
    drawCircle(color.a(0.16f * strength), radius * 0.24f, c)
}

private fun DrawScope.twinkle(count: Int, maxY: Float, color: Color, sec: Float, seed: Int) {
    val d = px
    for (i in 0 until count) {
        val x = hash01(i, seed) * size.width
        val y = hash01(i, seed + 1) * maxY
        val a = 0.5f + 0.5f * sin(sec * (1.2f + 1.5f * hash01(i, seed + 2)) + hash01(i, seed + 3) * TwoPi)
        val r = (1.2f + 1.6f * hash01(i, seed + 4)) * d
        drawCircle(color.a(0.55f * a), r, Offset(x, y))
        if (a > 0.9f) {
            drawLine(color.a(0.4f), Offset(x - r * 4f, y), Offset(x + r * 4f, y), strokeWidth = d * 0.8f)
            drawLine(color.a(0.4f), Offset(x, y - r * 4f), Offset(x, y + r * 4f), strokeWidth = d * 0.8f)
        }
    }
}

/** The ambient motion of [theme] at [timeMillis]; the same time always gives the same picture. */
fun DrawScope.drawAmbient(theme: JulekalenderTheme, timeMillis: Long) {
    val p = theme.palette
    val n = pal(p.night); val m = pal(p.mid); val ac = pal(p.accent); val wm = pal(p.warm); val tx = pal(p.text)
    val w = size.width; val h = size.height; val d = px
    val sec = timeMillis / 1000f
    when (theme.ambient) {
        AmbientKind.SKY_DEEPEN -> {
            val k = 0.5f + 0.5f * sin(sec * TwoPi / 40f)
            drawRect(n.a(0.08f + 0.24f * k), Offset.Zero, Size(w, h * 0.5f))
            twinkle(14, h * 0.4f, tx, sec, 21)
            drawSnow(32, timeMillis, tx)
        }
        AmbientKind.WINDOWS_FLICKER -> {
            forEachShopWindow { x, y, ww, hh, i, k ->
                val id = i * 4 + k
                // windows light up in turn, then breathe
                val on = ((sec * 0.35f - id * 0.18f) % 6f).coerceIn(0f, 1f)
                val fl = (0.55f + 0.45f * sin(sec * (2f + (id % 5) * 0.7f) + id * 1.3f)) * (0.35f + 0.65f * on)
                drawCircle(wm.a(0.09f * fl), ww * 1.7f, Offset(x + ww / 2, y + hh / 2))
                drawRect(wm.a(0.38f * fl), Offset(x, y), Size(ww, hh))
            }
            for (f in ShopLamps) {
                val fl = 0.8f + 0.2f * sin(sec * 3f + f * 20f)
                halo(Offset(w * f, h * 0.6f), h * 0.17f, wm, fl * 2f)
            }
            val star = 0.5f + 0.5f * sin(sec * 2.4f)
            val sc = Offset(w * 0.4f, h * 0.2f)
            drawCircle(wm.a(0.12f * star), 18f * d, sc)
            drawCircle(tx.a(0.4f + 0.5f * star), 2.6f * d, sc)
            drawLine(tx.a(0.7f * star), Offset(sc.x - 12f * d, sc.y), Offset(sc.x + 12f * d, sc.y), strokeWidth = d)
            drawLine(tx.a(0.7f * star), Offset(sc.x, sc.y - 12f * d), Offset(sc.x, sc.y + 12f * d), strokeWidth = d)
            drawSnow(22, timeMillis, tx)
        }
        AmbientKind.CANDLE_SWAY -> {
            val cx = w * (0.5f + 0.38f * sin(sec * 0.35f))
            val fl = 0.85f + 0.15f * sin(sec * 9f) + 0.07f * sin(sec * 23f)
            halo(Offset(cx, h * 0.42f), h * 0.55f, wm, fl * 1.6f)
            drawCircle(wm.a(0.35f * fl), 3f * d, Offset(cx, h * 0.42f))
            drawRect(n.a(0.1f * (1f - fl * 0.5f)), Offset.Zero, size)
        }
        AmbientKind.GLITTER -> {
            val colors = 3
            for (i in 0 until 30) {
                val speed = (8f + 24f * hash01(i, 2)) * d
                val y = (hash01(i, 3) * h - sec * speed).let { if (it < 0f) it % h + h else it } % h
                val x = hash01(i, 1) * w + sin(sec * 0.5f + hash01(i, 4) * TwoPi) * 20f * d
                val a = 0.5f + 0.5f * sin(sec * 3f + hash01(i, 5) * TwoPi)
                val r = (2f + 4f * hash01(i, 6)) * d * a
                val col = when (i % colors) { 0 -> ac; 1 -> wm; else -> tx }
                drawCircle(col.a(0.8f * a), r * 0.45f, Offset(x, y))
                drawLine(col.a(0.7f * a), Offset(x - r, y), Offset(x + r, y), strokeWidth = d * 1.2f, cap = StrokeCap.Round)
                drawLine(col.a(0.7f * a), Offset(x, y - r), Offset(x, y + r), strokeWidth = d * 1.2f, cap = StrokeCap.Round)
            }
        }
        AmbientKind.SNOW -> {
            val fl = 0.8f + 0.2f * sin(sec * 2.3f)
            halo(Offset(w * 0.72f, h * 0.6f), h * 0.14f, wm, fl * 1.5f)
            drawSnow(46, timeMillis, tx)
        }
        AmbientKind.BLUE_HOUR -> {
            val k = 0.5f + 0.5f * sin(sec * TwoPi / 30f)
            // warm at the horizon melts into cold: one fill, its colour crossing from warm to cold
            drawRect(wm.mix(m, k).a(0.07f + 0.1f * k), Offset.Zero, size)
            twinkle(18, h * 0.5f, tx, sec, 31)
        }
        AmbientKind.BUBBLES_SWELL -> {
            val water = h * 0.7f
            var x = 0f
            val step = w / 48f
            while (x < w) {
                val y0 = water + sin(x / w * 21f + sec * 1.2f) * 4f * d + sin(x / w * 9f - sec * 0.7f) * 3f * d
                val x1 = x + step
                val y1 = water + sin(x1 / w * 21f + sec * 1.2f) * 4f * d + sin(x1 / w * 9f - sec * 0.7f) * 3f * d
                drawLine(tx.a(0.55f), Offset(x, y0), Offset(x1, y1), strokeWidth = 2.4f * d)
                x = x1
            }
            val span = h * 0.3f
            for (i in 0 until 20) {
                val ph = (sec * (14f + 22f * hash01(i, 2)) * d + hash01(i, 3) * span) % span
                val bx = hash01(i, 1) * w + sin(sec + hash01(i, 4) * TwoPi) * 8f * d
                val by = h - ph
                val r = (2f + 4.5f * hash01(i, 5)) * d
                drawCircle(tx.a(0.22f * (1f - ph / span) + 0.06f), r, Offset(bx, by))
                drawCircle(Color.White.a(0.5f), r * 0.28f, Offset(bx - r * 0.3f, by - r * 0.3f))
            }
        }
        AmbientKind.NOTES_RISE -> {
            for (i in 0 until 7) {
                val ph = (sec * 0.09f + i / 7f) % 1f
                val x = w * (0.14f + 0.7f * hash01(i, 1)) + sin(ph * 9f + i) * 14f * d
                val y = h * (0.72f - ph * 0.55f)
                val a = sin(ph * PI.toFloat())
                val s = (7f + 4f * hash01(i, 2)) * d
                drawOval(wm.a(0.85f * a), Offset(x - s, y - s * 0.6f), Size(s * 2f, s * 1.3f))
                drawLine(wm.a(0.85f * a), Offset(x + s * 0.9f, y), Offset(x + s * 0.9f, y - s * 3.2f), strokeWidth = 1.8f * d)
                drawLine(wm.a(0.85f * a), Offset(x + s * 0.9f, y - s * 3.2f), Offset(x + s * 2.1f, y - s * 2.1f), strokeWidth = 1.8f * d, cap = StrokeCap.Round)
            }
        }
        AmbientKind.SNOW_BEGINS -> {
            drawSnow(2 + (sec / 3f).toInt(), timeMillis, tx)
            for (j in 0..1) {
                val fx = 0.2f + 0.6f * j
                val fl = 0.8f + 0.2f * sin(sec * 8f + fx * 9f) + 0.08f * sin(sec * 21f)
                halo(Offset(w * fx, h * 0.6f), h * 0.12f, wm, fl * 1.5f)
            }
        }
        AmbientKind.GHOST_SHIMMER -> {
            for (i in 0 until 4) {
                val x = (((sec * 0.025f + i * 0.27f) % 1.3f) - 0.15f) * w
                val a = 0.5f + 0.5f * sin(sec * 0.8f + i * 1.7f)
                drawOval(tx.a(0.02f + 0.02f * a), Offset(x - w * 0.07f, h * (0.28f + 0.1f * i)), Size(w * 0.14f, h * 0.3f))
                drawOval(tx.a(0.02f * a), Offset(x - w * 0.04f, h * (0.3f + 0.1f * i)), Size(w * 0.08f, h * 0.22f))
            }
            for (i in 0 until 6) {
                val a = 0.5f + 0.5f * sin(sec * 1.1f + i * 2.3f)
                drawCircle(pal(p.accent).a(0.035f * a), h * 0.04f, Offset(w * (0.2f + 0.54f * (i / 5f)), h * (0.42f + 0.1f * (i % 2))))
            }
            twinkle(16, h * 0.45f, tx, sec, 41)
        }
        AmbientKind.FAIRY_LIGHTS -> {
            for (s in 0 until 2) {
                val y0 = h * (0.08f + 0.1f * s)
                for (i in 0 until FairyBulbs) {
                    val x = w * i / (FairyBulbs - 1f)
                    val y = y0 + (1f - cos(x / w * TwoPi * 2f)) * h * 0.035f + 8f * d
                    val a = 0.5f + 0.5f * sin(sec * 2.2f + i * 1.1f + s * 2f)
                    val col = fairyColor(i + s, p)
                    drawCircle(col.lighter(0.3f).a(0.18f + 0.6f * a), (6f + 5f * a) * d, Offset(x, y))
                }
            }
            val pulse = 0.5f + 0.5f * sin(sec * 1.6f)
            drawRect(pal(0xFFFF4F9A).a(0.025f + 0.045f * pulse), Offset(0f, h * 0.5f), Size(w, h * 0.5f))
        }
        AmbientKind.LANTERN_DUST -> {
            val a = sin(sec * 1.1f) * 0.25f
            val lx = w * 0.2f + sin(a) * h * 0.02f
            val fl = 0.9f + 0.1f * sin(sec * 7f)
            halo(Offset(lx, h * 0.16f), h * 0.22f, wm, fl * 1.5f)
            for (i in 0 until 28) {
                val t = hash01(i, 3)
                val y = h * (0.2f + 0.7f * t)
                val spread = w * (0.02f + 0.2f * t)
                val x = w * 0.2f + (hash01(i, 1) - 0.5f) * 2f * spread + sin(sec * 0.4f + hash01(i, 4) * TwoPi) * 14f * d
                val tw = 0.5f + 0.5f * sin(sec * 1.3f + hash01(i, 5) * TwoPi)
                drawCircle(wm.a(0.25f + 0.5f * tw), (1f + 1.4f * hash01(i, 6)) * d, Offset(x, y - (sec * 6f * d + hash01(i, 7) * h) % (h * 0.1f)))
            }
        }
        AmbientKind.AURORA -> {
            val cols = 30
            val step = w / cols
            for (i in 0 until cols) {
                val x = i * step
                val a = 0.5f + 0.5f * sin(x / w * 9f + sec * 0.8f + sin(sec * 0.3f))
                val top = h * (0.08f + 0.04f * sin(x / w * 7f + sec * 0.4f))
                val col = if (i % 3 == 0) ac else if (i % 3 == 1) pal(0xFF8AF0C0) else m
                for (k in 0 until 2) drawRect(col.a(0.05f * a + 0.01f), Offset(x, top + k * h * 0.04f), Size(step + 1f, h * (0.24f - 0.09f * k)))
            }
            drawSnow(20, timeMillis, tx)
        }
        AmbientKind.STAR_TWINKLE -> {
            twinkle(48, h * 0.6f, tx, sec, 51)
            val k = 0.5f + 0.5f * sin(sec * 0.9f)
            val c = Offset(w * 0.62f, h * 0.16f)
            halo(c, h * 0.2f, wm, 0.6f + 1.2f * k)
            drawLine(wm.lighter(0.4f).a(0.4f + 0.5f * k), Offset(c.x - h * 0.09f, c.y), Offset(c.x + h * 0.09f, c.y), strokeWidth = 1.6f * d)
            drawLine(wm.lighter(0.4f).a(0.4f + 0.5f * k), Offset(c.x, c.y - h * 0.09f), Offset(c.x, c.y + h * 0.09f), strokeWidth = 1.6f * d)
        }
        AmbientKind.WELD_SPARKS -> {
            val o = Offset(w * 0.3f, h * 0.62f)
            val fl = 0.6f + 0.4f * sin(sec * 4f)
            drawCircle(wm.a(0.06f * fl), 30f * d, o)
            drawCircle(wm.a(0.16f * fl), 10f * d, o)
            val cyc = sec % 6f
            if (cyc < 1.2f) {
                val u = cyc / 1.2f
                drawCircle(Color.White.a(0.5f * (1f - u)), 26f * d * (1f - u), o)
                for (i in 0 until 16) {
                    val ang = -PI.toFloat() * (0.1f + 0.8f * hash01(i, 1))
                    val sp = (70f + 170f * hash01(i, 2)) * d
                    val x = o.x + cos(ang) * sp * u
                    val y = o.y + sin(ang) * sp * u + 240f * d * u * u
                    val tx0 = o.x + cos(ang) * sp * (u - 0.05f)
                    val ty0 = o.y + sin(ang) * sp * (u - 0.05f) + 240f * d * (u - 0.05f) * (u - 0.05f)
                    drawLine(wm.a(0.9f * (1f - u)), Offset(tx0, ty0), Offset(x, y), strokeWidth = 1.8f * d, cap = StrokeCap.Round)
                    drawCircle(Color.White.a(0.8f * (1f - u)), 1.2f * d, Offset(x, y))
                }
            }
        }
        AmbientKind.LANTERN_FLICKER -> {
            val vp = Offset(w * 0.5f, h * 0.47f)
            for (i in 0..1) {
                val f = 0.34f + 0.28f * i
                val y = (vp.y - h * 0.06f) * (1f - f) * 0.9f + h * 0.02f + 12f * d
                val fl = 0.8f + 0.2f * sin(sec * (6f + i * 2f) + i) + 0.08f * sin(sec * 19f)
                halo(Offset(vp.x + sin(sec * 0.8f + i) * 3f * d, y), h * 0.2f * (1f - 0.4f * f), wm, fl * 1.6f)
            }
            val door = 0.8f + 0.2f * sin(sec * 1.7f)
            halo(vp, w * 0.18f, wm, door)
        }
        AmbientKind.STEAM -> {
            for (i in 0 until 4) {
                val ch = h * (0.1f + 0.012f * i)
                val fx = w * (0.72f + 0.05f * i) + w * 0.008f
                val fy = h * 0.78f - ch - 8f * d
                val fl = 0.8f + 0.2f * sin(sec * (7f + i) + i * 2f) + 0.07f * sin(sec * 21f)
                halo(Offset(fx, fy), h * 0.1f, wm, fl * 1.6f)
            }
            for (i in 0 until 7) {
                val ph = (sec * 0.16f + i / 7f) % 1f
                val x = w * 0.62f + sin(ph * 7f + i) * 12f * d * (0.4f + ph)
                val y = h * 0.76f - ph * h * 0.26f
                drawCircle(tx.a(0.13f * (1f - ph)), (7f + 18f * ph) * d, Offset(x, y))
            }
        }
        AmbientKind.BULB_SWAY -> {
            val a = sin(sec * 1.3f) * 0.12f
            val len = h * 0.235f
            val c = Offset(w * 0.45f + sin(a) * len, cos(a) * len)
            val fl = 0.9f + 0.1f * sin(sec * 11f) * sin(sec * 1.7f)
            halo(c, h * 0.3f, wm, fl * 1.6f)
            drawCircle(wm.lighter(0.5f).a(0.8f), 7f * d, c)
            for (i in 0 until 24) {
                val t = hash01(i, 3)
                val x = w * (0.4f + 0.2f * hash01(i, 1)) + sin(sec * 0.5f + hash01(i, 4) * TwoPi) * 16f * d
                val y = h * (0.3f + 0.5f * t) - (sec * 5f * d + hash01(i, 7) * h) % (h * 0.08f)
                val tw = 0.5f + 0.5f * sin(sec * 1.4f + hash01(i, 5) * TwoPi)
                drawCircle(tx.a(0.15f + 0.4f * tw), (0.9f + 1.3f * hash01(i, 6)) * d, Offset(x, y))
            }
        }
        AmbientKind.NEON_FLICKER -> {
            val step = (sec * 8f).toInt()
            val stutter = if (hash01(step, 5) > 0.93f) 0.35f else 1f
            val off = if (sec % 7f < 0.18f) 0.2f else 1f
            val fl = stutter * off
            val c = Offset(w * 0.12f, h * 0.32f - h * 0.025f)
            halo(c, h * 0.28f, ac, fl * 1.8f)
            drawRect(ac.a(0.14f * fl), Offset(c.x - w * 0.055f, c.y - h * 0.045f), Size(w * 0.11f, h * 0.09f))
            for (i in 0 until 4) drawLine(ac.lighter(0.5f).a(0.8f * fl), Offset(c.x - w * 0.036f + i * w * 0.024f, c.y - h * 0.025f), Offset(c.x - w * 0.036f + i * w * 0.024f, c.y + h * 0.015f), strokeWidth = 3f * d, cap = StrokeCap.Round)
            for (i in 0 until 4) halo(Offset(w * (0.1f + 0.1f * i + 0.07f), h * 0.215f), h * 0.07f, wm, 0.7f + 0.2f * sin(sec * 2f + i))
        }
        AmbientKind.BOW_TWITCH -> {
            val cyc = sec % 3.4f
            val ang = if (cyc < 0.5f) sin(cyc * 40f) * 12f * (1f - cyc / 0.5f) else 0f
            val c = Offset(w * 0.5f, h * 0.93f)
            val s = h * 0.03f
            rotate(ang, c) {
                drawOval(wm, Offset(c.x - s * 2.2f, c.y - s * 1.3f), Size(s * 2.2f, s * 1.5f))
                drawOval(wm, Offset(c.x, c.y - s * 1.3f), Size(s * 2.2f, s * 1.5f))
                drawCircle(wm.darker(0.25f), s * 0.5f, Offset(c.x, c.y - s * 0.55f))
            }
            for (i in 0 until 26) {
                val t = hash01(i, 1)
                val tw = 0.5f + 0.5f * sin(sec * (1.5f + hash01(i, 4)) + hash01(i, 5) * TwoPi)
                val x = w * 0.17f + (hash01(i, 2) - 0.5f) * 2f * (0.07f + 0.15f * t) * h * 0.9f
                val y = h * (0.28f + 0.55f * t)
                drawCircle((if (i % 2 == 0) wm else tx).a(0.12f + 0.28f * tw), 9f * d, Offset(x, y))
            }
        }
    }
}
