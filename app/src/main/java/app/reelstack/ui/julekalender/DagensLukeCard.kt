package app.reelstack.ui.julekalender

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import app.reelstack.data.model.librarySizedArtwork
import app.reelstack.ui.components.MediaArtwork
import app.reelstack.R
import app.reelstack.data.julekalender.Advent
import app.reelstack.data.julekalender.Julekalender
import app.reelstack.data.julekalender.JulekalenderThemes
import app.reelstack.data.julekalender.LukeState
import app.reelstack.ui.components.animateFocusScale
import app.reelstack.ui.kids.kidsFocusLift
import app.reelstack.ui.kids.rememberKidsFocusScale
import app.reelstack.ui.components.cardSemantics
import app.reelstack.ui.components.focusLift
import app.reelstack.ui.components.focusOutline
import app.reelstack.ui.components.isTelevision
import app.reelstack.ui.components.mediaCardIndication
import app.reelstack.ui.components.tvCardPress
import app.reelstack.ui.theme.LocalMotionEnabled
import java.time.LocalDate

/**
 * The calendars «Dagens luker» shows: those with at least one opened door, in the order they came. With none
 * opened, up to four, the ones with a theme of their own first.
 */
fun dagensLukeSelection(calendars: List<Julekalender>, hidden: Set<String> = emptySet()): List<Julekalender> {
    val shownCalendars = calendars.filter { it.key.id !in hidden }
    val inProgress = shownCalendars.filter { it.openedCount > 0 }
    if (inProgress.isNotEmpty()) return inProgress
    return shownCalendars.sortedBy { if (JulekalenderThemes.byKey(it.themeKey) === JulekalenderThemes.SNOW) 1 else 0 }.take(4)
}

/**
 * Every shown calendar, the ones «Dagens luker» picks first and then the rest, those with a theme of their own
 * before the snowy default. What the row shows once «Alle julekalendrane» has been chosen.
 */
fun dagensLukeAll(calendars: List<Julekalender>, hidden: Set<String> = emptySet()): List<Julekalender> {
    val first = dagensLukeSelection(calendars, hidden)
    val rest = calendars.filter { it.key.id !in hidden && it !in first }
        .sortedBy { if (JulekalenderThemes.byKey(it.themeKey) === JulekalenderThemes.SNOW) 1 else 0 }
    return first + rest
}

/** Size of a card on a television. */
internal val DagensLukeTvWidth = 304.dp
internal val DagensLukeTvHeight = 171.dp

/**
 * One calendar on Home: the series' own thumbnail (or background), today's episode (or the days left to
 * the first door) and a golden door with today's number. Without a picture the theme's still scene stands in;
 * it is a cached bitmap and only moves while the card is focused. The card is one node for an accessibility service.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DagensLukeCard(calendar: Julekalender, date: LocalDate, onOpen: () -> Unit, modifier: Modifier = Modifier, kids: Boolean = false,
    onRemoveFromContinue: (() -> Unit)? = null, onHide: (() -> Unit)? = null) {
    var menuOpen by remember(calendar.key.id) { androidx.compose.runtime.mutableStateOf(false) }
    val hasMenu = onRemoveFromContinue != null && onHide != null
    val theme = remember(calendar.themeKey) { JulekalenderThemes.byKey(calendar.themeKey) }
    val television = isTelevision()
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFocusScale(focused, pressed)
    // A child sees the focus from the sofa: the kids ring (6 dp) and 1.05x lift, as on every other kids card.
    val kidsScale = rememberKidsFocusScale(focused)
    val shape = RoundedCornerShape(16.dp)
    val today = calendar.today(date)
    val day = Advent.day(date)
    val daysLeft = Advent.daysUntilFirst(date)
    val number = today?.number ?: day ?: 1
    val status = when {
        day == null || calendar.openedCount == 0 || calendar.behind > 0 -> null
        calendar.openedCount == 24 -> stringResource(R.string.julekalender_badge_finished)
        calendar.hasNewDoorTomorrow(date) -> stringResource(R.string.julekalender_badge_tomorrow)
        else -> stringResource(R.string.julekalender_badge_caught_up)
    }
    // One line of status: the days left, today's door when it waits to be opened, otherwise how far the calendar has come.
    val line = when {
        daysLeft != null -> pluralStringResource(R.plurals.julekalender_begins_in, daysLeft, daysLeft)
        today != null && (today.state == LukeState.READY || today.state == LukeState.TODAY) ->
            stringResource(R.string.julekalender_card_ready, today.number)
        else -> stringResource(R.string.julekalender_progress, calendar.openedCount)
    }
    val seasonLabel = calendar.cardSeason?.let { stringResource(R.string.media_season_number, it) }
    val label = listOfNotNull(calendar.seriesTitle, seasonLabel, status, line).joinToString(". ")
    var logoShown by remember(calendar.key.id) { androidx.compose.runtime.mutableStateOf(false) }
    val size = if (television) Modifier.width(DagensLukeTvWidth).height(DagensLukeTvHeight) else Modifier.fillMaxWidth().aspectRatio(16f / 9f)
    Box(
        modifier.then(size)
            .then(if (kids) Modifier.kidsFocusLift(focused, kidsScale, pal(theme.palette.accent)) else Modifier.focusLift { scale })
            .clip(shape)
            .then(if (kids) Modifier else Modifier.focusOutline(interaction, shape, artwork = true))
            .tvCardPress(onOpen, if (hasMenu) ({ menuOpen = true }) else null)
            .combinedClickable(interactionSource = interaction, indication = mediaCardIndication(), onClick = onOpen,
                onClickLabel = stringResource(R.string.julekalender_open),
                onLongClick = if (hasMenu) ({ menuOpen = true }) else null)
            .testTag("dagens-luke-${calendar.key.id}")
            .cardSemantics(label),
    ) {
        if (kids && focused) Box(Modifier.size(1.dp).testTag("kids-focus-ring"))
        if (hasMenu) JulekalenderCardMenu(calendar.seriesTitle, menuOpen, onRemoveFromContinue!!, onHide!!) { menuOpen = false }
        // This calendar's wide thumbnail, else its background. The theme's scene is drawn under it
        // while it loads and stays when the server has neither or the load fails.
        val thumb = calendar.thumbUrl
        var useThumb by remember(thumb) { androidx.compose.runtime.mutableStateOf(thumb != null) }
        val picture = if (useThumb) thumb else calendar.backdropUrl
        var pictureShown by remember(picture) { androidx.compose.runtime.mutableStateOf(false) }
        if (!pictureShown) JuleSceneBackground(theme, Modifier.fillMaxSize(), animate = focused && LocalMotionEnabled.current)
        if (picture != null) {
            val density = androidx.compose.ui.platform.LocalDensity.current
            val request = remember(density.density) {
                androidx.compose.ui.unit.IntSize((DagensLukeTvWidth.value * density.density).toInt(), (DagensLukeTvHeight.value * density.density).toInt())
            }
            MediaArtwork(
                url = librarySizedArtwork(picture, request.width), contentDescription = null,
                modifier = Modifier.fillMaxSize().testTag("dagens-luke-picture"), contentScale = ContentScale.Crop,
                source = calendar.key.source, protectAspectRatio = false, requestSize = request,
                onError = { pictureShown = false; useThumb = false }, onAspectRatio = { pictureShown = true },
            )
        }
        // A thumbnail carries the series' title in its own lettering; only a background or the scene needs ours.
        val ownTitle = !(pictureShown && useThumb)
        val night = pal(theme.palette.night)
        // The status sits on a gradient from the bottom, so it reads on any picture.
        // Over a photograph our logo needs a shade at the top too; a thumbnail brings its own lettering.
        val top = when { !ownTitle -> 0f; pictureShown -> 0.5f; else -> 0.1f }
        // A thumbnail's printed title often sits at the bottom, right under the status line: a firm band there, not a soft fade.
        val shade = if (ownTitle) Brush.verticalGradient(0f to night.a(top), 0.45f to night.a(0.1f), 1f to night.a(0.9f))
        else Brush.verticalGradient(0f to night.a(0f), 0.5f to night.a(0f), 0.74f to night.a(0.82f), 1f to night.a(0.95f))
        // The caught-up badge and focus ring stay bright over the lightly tinted artwork.
        Spacer(Modifier.fillMaxSize().drawBehind {
            drawRect(shade)
            if (status != null) drawRect(night.a(0.16f))
        })
        // The name is the clear logo or, without one, text: never both.
        if (ownTitle) JulekalenderTitle(calendar, Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 12.dp, end = 72.dp).fillMaxWidth(),
            maxHeight = 34.dp, showText = false, onLogo = { logoShown = it })
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) {
            if (ownTitle && !logoShown) Text(calendar.seriesTitle, color = pal(theme.palette.text), fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Black, fontSize = 19.sp, lineHeight = 23.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 2.dp).testTag("dagens-luke-title"))
            if (seasonLabel != null) Text(seasonLabel, color = pal(theme.palette.text), fontSize = 15.sp, lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(line, color = pal(theme.palette.text).a(0.92f), fontSize = 14.sp, lineHeight = 18.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
        val badge = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp)
        if (status == null) {
            DoorGlyph(theme, number, badge)
        } else {
            val shape = RoundedCornerShape(8.dp)
            Text(status, badge.background(night, shape).border(1.dp, pal(theme.palette.warm), shape)
                .padding(horizontal = 10.dp, vertical = 5.dp), color = pal(theme.palette.text),
                fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/** A golden door in the theme's own shape with today's number on it, in place of a plain number. */
@Composable
private fun DoorGlyph(theme: app.reelstack.data.julekalender.JulekalenderTheme, number: Int, modifier: Modifier = Modifier) {
    val warm = pal(theme.palette.warm)
    val accent = pal(theme.palette.accent)
    val shape = remember(theme.door) { doorShape(theme.door) }
    Box(
        modifier.height(44.dp).aspectRatio(theme.door.aspect)
            .drawBehind { drawCircle(Brush.radialGradient(listOf(warm.a(0.5f), Color.Transparent), center, size.maxDimension * 0.95f)) }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(warm, warm.mix(accent, 0.55f))))
            .testTag("dagens-luke-glyph"),
        contentAlignment = Alignment.Center,
    ) {
        Text(number.toString(), color = pal(theme.palette.night), fontFamily = FontFamily.Serif, fontWeight = FontWeight.Black,
            fontSize = 22.sp, maxLines = 1)
    }
}

/**
 * The last card of «Dagens luker»: a little calendar of four doors and «Alle julekalendrane (N)». OK shows every
 * calendar in the row; once they show, the same card offers fewer again.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlleJulekalendrarCard(count: Int, expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, kids: Boolean = false) {
    val theme = JulekalenderThemes.SNOW
    val television = isTelevision()
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFocusScale(focused, pressed)
    val kidsScale = rememberKidsFocusScale(focused)
    val shape = RoundedCornerShape(16.dp)
    val night = pal(theme.palette.night)
    val warm = pal(theme.palette.warm)
    val text = pal(theme.palette.text)
    val title = stringResource(if (expanded) R.string.julekalender_show_fewer else R.string.julekalender_all)
    val sub = pluralStringResource(R.plurals.julekalender_all_count, count, count)
    val size = if (television) Modifier.width(DagensLukeTvWidth).height(DagensLukeTvHeight) else Modifier.fillMaxWidth().aspectRatio(16f / 9f)
    Box(
        modifier.then(size)
            .then(if (kids) Modifier.kidsFocusLift(focused, kidsScale, pal(theme.palette.accent)) else Modifier.focusLift { scale })
            .clip(shape)
            .then(if (kids) Modifier else Modifier.focusOutline(interaction, shape, artwork = true))
            .tvCardPress(onClick, null)
            .combinedClickable(interactionSource = interaction, indication = mediaCardIndication(), onClick = onClick)
            .testTag("dagens-luke-all")
            .cardSemantics("$title. $sub"),
    ) {
        JuleSceneBackground(theme, Modifier.fillMaxSize(), animate = focused && LocalMotionEnabled.current)
        Spacer(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to night.a(0.25f), 1f to night.a(0.9f))))
        // Four small doors, two by two, the way a calendar hangs on the wall.
        Column(Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (row in 0 until 2) androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (col in 0 until 2) {
                    val n = listOf(3, 12, 17, 24)[row * 2 + col]
                    Box(Modifier.size(30.dp).clip(RoundedCornerShape(6.dp))
                        .background(Brush.verticalGradient(listOf(warm, warm.mix(pal(theme.palette.accent), 0.55f)))),
                        contentAlignment = Alignment.Center) {
                        Text(n.toString(), color = night, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Black, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) {
            Text(title, color = text, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Black, fontSize = 19.sp, lineHeight = 23.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = text.a(0.92f), fontSize = 14.sp, lineHeight = 18.sp, maxLines = 1)
        }
    }
}
