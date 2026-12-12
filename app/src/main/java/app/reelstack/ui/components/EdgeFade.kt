package app.reelstack.ui.components

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.dp

/** A strip of the content to fade out: [mask] is opaque where the content stays and clear where it goes. */
internal class FadeBand(val rect: Rect, val mask: Brush)

/**
 * Draws the content inside [plain] as it is and each [FadeBand] faded through its mask, and nothing else.
 *
 * Only a band goes through a layer of its own, as big as the band, as on Stova's Home. A fade done by
 * drawing the whole list into an offscreen layer and masking that redrew the full screen offscreen on every
 * frame of a scroll: 53 of 55 frames on the Shield did, and the GPU fell behind (2026-11-07). Content outside
 * [plain] and the bands is not drawn, which is how an edge hides what has passed it.
 */
internal fun ContentDrawScope.drawFaded(plain: Rect, bands: List<FadeBand>) {
    if (plain.width > 0f && plain.height > 0f) clipRect(plain.left, plain.top, plain.right, plain.bottom) {
        this@drawFaded.drawContent()
    }
    for (band in bands) {
        val r = band.rect
        if (r.width <= 0f || r.height <= 0f) continue
        drawIntoCanvas { canvas ->
            canvas.saveLayer(r, Paint())
            clipRect(r.left, r.top, r.right, r.bottom) { this@drawFaded.drawContent() }
            drawRect(band.mask, topLeft = r.topLeft, size = r.size, blendMode = BlendMode.DstIn)
            canvas.restore()
        }
    }
}

/** How far in a list fades at an edge it can still be scrolled past; see [softScrollEdges]. */
internal val SoftScrollEdge = 20.dp

/**
 * A list that runs on past its own frame fades out there instead of being cut through a line of text. An edge
 * with nothing more behind it is drawn as it is, so a list that fits has no fade at all.
 */
internal fun Modifier.softScrollEdges(state: ScrollableState, bottom: Boolean = true): Modifier = drawWithContent {
    val above = state.canScrollBackward
    val below = bottom && state.canScrollForward
    if (!above && !below) { drawContent(); return@drawWithContent }
    val band = SoftScrollEdge.toPx().coerceAtMost(size.height / 2)
    // Sideways nothing is cut: a focus ring is drawn just outside its row.
    val left = -size.width
    val right = size.width * 2
    // An edge with nothing behind it keeps what is drawn just outside it, the ring of its first or last row too.
    val top = if (above) band else -band
    val end = if (below) size.height - band else size.height + band
    drawFaded(Rect(left, top, right, end), listOfNotNull(
        if (above) FadeBand(Rect(left, 0f, right, band),
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = band)) else null,
        if (below) FadeBand(Rect(left, size.height - band, right, size.height),
            Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = size.height - band, endY = size.height)) else null))
}
