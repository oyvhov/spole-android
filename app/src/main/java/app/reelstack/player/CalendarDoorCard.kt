package app.reelstack.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.reelstack.R
import app.reelstack.data.julekalender.JulekalenderThemes
import app.reelstack.ui.julekalender.drawOrnament
import app.reelstack.ui.julekalender.hash01

/** Paper of a closed door, the same cream the calendar's doors are painted in. */
private val DoorPaper = Color(0xFFF1E4C3)

/**
 * The end of a calendar episode when the next door is still locked, or when the last door has been watched.
 * It wears the calendar's own colours: a closed door with its number, a little snow, and the way back.
 */
@Composable
internal fun CalendarDoorCard(stop: CalendarStop, onClose: () -> Unit, focus: FocusRequester, modifier: Modifier = Modifier) {
    val theme = JulekalenderThemes.byKey(stop.themeKey)
    val palette = theme.palette
    val night = Color(palette.night); val mid = Color(palette.mid); val accent = Color(palette.accent)
    val warm = Color(palette.warm); val text = Color(palette.text)
    val shape = RoundedCornerShape(16.dp)
    val pill = RoundedCornerShape(50)
    val interaction = remember { MutableInteractionSource() }
    val door = stop.nextDoor
    val title = when {
        door == null -> stringResource(R.string.player_calendar_last_door)
        stop.inDays <= 1 -> stringResource(R.string.player_calendar_door_tomorrow, door)
        else -> pluralStringResource(R.plurals.player_calendar_door_in_days, stop.inDays, door, stop.inDays)
    }
    val hint = stringResource(if (door == null) R.string.player_calendar_merry_christmas else R.string.player_calendar_come_back)
    val ornament = theme.ornaments.firstOrNull() ?: "star"
    val measurer = rememberTextMeasurer()
    Box(modifier.widthIn(max = 380.dp).fillMaxWidth().focusGroup()
        .testTag(if (door == null) "player-calendar-end" else "player-calendar-next-door")
        .clip(shape)
        .background(Brush.verticalGradient(listOf(mid.copy(alpha = .95f), night.copy(alpha = .96f))))
        .border(1.dp, warm.copy(alpha = .45f), shape)) {
        // A light fall of snow, and one of the calendar's own motifs in the top corner.
        Canvas(Modifier.matchParentSize().clearAndSetSemantics { }) {
            repeat(22) { i ->
                val x = hash01(i, 3) * size.width
                val y = hash01(i, 7) * size.height
                drawCircle(text.copy(alpha = .1f + .2f * hash01(i, 11)), (1f + 1.6f * hash01(i, 5)) * density, Offset(x, y))
            }
            val motif = 44.dp.toPx()
            drawOrnament(ornament, Offset(size.width - motif * .62f, motif * .62f), motif, palette)
        }
        Row(Modifier.padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Canvas(Modifier.padding(top = 2.dp).size(width = 52.dp, height = 68.dp).clearAndSetSemantics { }) {
                val r = CornerRadius(7.dp.toPx())
                if (door == null) {
                    drawCircle(warm.copy(alpha = .22f), size.minDimension * .62f, center)
                    drawOrnament("star", center, size.minDimension * 1.25f, palette)
                    return@Canvas
                }
                // A closed door: warm glow round the frame, cream paper, a ribbon down the middle and a bow on top.
                drawRoundRect(warm.copy(alpha = .28f), Offset(-3.dp.toPx(), -3.dp.toPx()),
                    Size(size.width + 6.dp.toPx(), size.height + 6.dp.toPx()), CornerRadius(10.dp.toPx()))
                drawRoundRect(DoorPaper, cornerRadius = r)
                drawRoundRect(accent, cornerRadius = r, style = Stroke(2.dp.toPx()))
                val band = 5.dp.toPx()
                drawRect(accent.copy(alpha = .85f), Offset(size.width / 2 - band / 2, 0f), Size(band, size.height))
                val bow = 7.dp.toPx()
                drawCircle(accent, bow * .62f, Offset(size.width / 2 - bow * .7f, bow * .6f))
                drawCircle(accent, bow * .62f, Offset(size.width / 2 + bow * .7f, bow * .6f))
                drawCircle(warm, bow * .38f, Offset(size.width / 2, bow * .6f))
                val number = measurer.measure("$door", TextStyle(color = night, fontSize = 24.sp, fontWeight = FontWeight.Bold))
                val plate = Size(number.size.width + 12.dp.toPx(), number.size.height.toFloat())
                val at = Offset((size.width - plate.width) / 2, (size.height - plate.height) / 2 + 4.dp.toPx())
                drawRoundRect(DoorPaper, at, plate, CornerRadius(5.dp.toPx()))
                drawText(number, topLeft = Offset((size.width - number.size.width) / 2, at.y))
            }
            Column(Modifier.weight(1f).padding(end = 30.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(hint, style = MaterialTheme.typography.bodySmall, color = text.copy(alpha = .8f),
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = onClose, interactionSource = interaction, shape = pill,
                    colors = ButtonDefaults.textButtonColors(contentColor = text),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.padding(top = 6.dp).offset(x = (-4).dp).heightIn(min = 40.dp).focusRequester(focus)
                        .border(1.dp, warm.copy(alpha = .55f), pill)
                        .neutralPlayerFocus(interaction, pill).testTag("player-calendar-close")) {
                    Text(stringResource(R.string.player_return_to_calendar), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
    }
}
