package app.reelstack.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.reelstack.R
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.ServiceKind
import app.reelstack.ui.theme.ArtworkTextSecondary
import app.reelstack.ui.theme.Ink
import app.reelstack.ui.theme.LocalMotionEnabled
import app.reelstack.ui.theme.LocalPersonalization
import app.reelstack.ui.theme.ReelLayout
import kotlinx.coroutines.delay

/**
 * What a television's canvas Home shows above its rows: the card the remote stands on.
 *
 * The front page had one featured title that turned by itself, and a row of cards under it that each said
 * a little about themselves. On the canvas there is one place that tells what a card is, and it always tells
 * about the card in focus: the page reads as one thing instead of a hero and some shelves.
 */
internal data class CanvasPreview(
    val key: String,
    val title: String,
    /** The line under the title: an episode's number and name, a release day, who is watching. */
    val line: String = "",
    val overview: String? = null,
    /** Null with no [artworkRes] keeps the picture that is already there: a «see all» card has none of its own. */
    val artworkUrl: String? = null,
    @DrawableRes val artworkRes: Int = 0,
    val source: ServiceKind? = null,
    val logoUrl: String? = null,
    /** A library title brings its own facts: rating, year, length, what is left. */
    val media: LibraryMedia? = null,
    /** What OK does, in the page's own words. Blank shows no key hints. */
    val action: String = "",
    /** Whether holding OK offers more. */
    val options: Boolean = false,
)

/** A library title as the canvas tells it, in the words the featured title used. */
internal fun LibraryMedia.canvasPreview(action: String, options: Boolean): CanvasPreview = CanvasPreview(
    key = id,
    title = title,
    // An episode's numbers and name; a film's year is already among its facts and is not said twice.
    line = titleSubtitle(season, episode, subtitle, facts),
    overview = readableMediaText(overview),
    artworkUrl = app.reelstack.data.network.heroArtworkUrl(app.reelstack.data.network.televisionHeroArtworkUrl(this)),
    artworkRes = artworkRes,
    source = source,
    logoUrl = logoUrl,
    media = this,
    action = action,
    options = options,
)

/** Set by a canvas Home; null everywhere else, where a card tells about itself under its own picture. */
internal val LocalCanvasPreview = compositionLocalOf<((CanvasPreview) -> Unit)?> { null }

/** Tells the canvas what this card is when the remote lands on it. Outside a canvas it does nothing. */
@Composable
internal fun Modifier.canvasPreview(preview: () -> CanvasPreview): Modifier {
    val sink = LocalCanvasPreview.current ?: return this
    val current by rememberUpdatedState(preview)
    return onFocusChanged { if (it.hasFocus) sink(current()) }
}

/** Where the rows start under the canvas's words on a 540 dp television screen. */
internal val CANVAS_ROWS_TOP = 280.dp

/**
 * How large the canvas's cards are beside the same cards elsewhere. The picture is the page there, and the
 * rows are what the remote walks along: four and a half cards across, and a second row in sight under the
 * first, so the page shows where it goes on.
 */
internal const val CANVAS_CARD_SCALE = .8f

/** How much of the screen's width the picture has. It stands against the top right corner, uncut. */
private const val CANVAS_PICTURE_WIDTH = .8f

private data class CanvasArt(val url: String?, val res: Int, val source: ServiceKind?, val seed: String) {
    /** A title the server has no picture for. */
    val bare get() = url == null && isMediaPlaceholder(res)
}

private fun CanvasPreview.art() = CanvasArt(artworkUrl, artworkRes, source, title)

/** Quiet colours for a title without a picture: dark enough for the words, different enough to tell apart. */
private val CanvasTints = listOf(
    Color(0xFF17232F) to Color(0xFF2E465C), // sea
    Color(0xFF18251E) to Color(0xFF31493A), // forest
    Color(0xFF241D2D) to Color(0xFF43354F), // plum
    Color(0xFF2A211A) to Color(0xFF4F3D2E), // umber
    Color(0xFF22241A) to Color(0xFF454A30), // moss
    Color(0xFF2C1D24) to Color(0xFF523642), // wine
)

/**
 * What stands where a picture would, for a title that has none: a tone of its own and one soft disc, the same
 * every time for the same title. An empty grey frame read as something that had failed to load.
 */
@Composable
internal fun CanvasTint(seed: String, modifier: Modifier = Modifier) {
    // Mixed, so that names that begin alike do not all get the same tone.
    val hash = remember(seed) {
        var mixed = seed.hashCode()
        mixed = (mixed xor (mixed ushr 16)) * 0x45d9f3b
        (mixed xor (mixed ushr 16)) and 0x7fffffff
    }
    val (deep, lit) = CanvasTints[hash % CanvasTints.size]
    Box(modifier.drawBehind {
        drawRect(Brush.linearGradient(listOf(deep, lit), Offset.Zero, Offset(size.width, size.height)))
        val radius = size.minDimension * (.3f + (hash / 7 % 3) * .05f)
        val centre = Offset(size.width * (.6f + (hash / 3 % 4) * .08f), size.height * (.3f + (hash / 11 % 3) * .12f))
        drawCircle(Color.White.copy(alpha = .07f), radius, centre)
        drawCircle(Color.White.copy(alpha = .06f), radius * 1.6f, centre, style = Stroke(1.dp.toPx()))
    })
}

/** Words on a picture keep an edge of their own, whatever the picture is. */
private val OnPicture = Shadow(Color.Black.copy(alpha = .5f), Offset(0f, 1f), 10f)

/**
 * The picture against the top right corner and the words on its upper left.
 *
 * The picture is shown whole and at its own brightness, and goes over into the page towards the words and
 * towards the rows; an earlier version stretched it over the whole screen behind a veil, and every picture
 * came out grey. The words change with the remote; the picture waits until the remote has rested a moment,
 * so running along a row does not fetch and fade a backdrop for every card passed.
 */
@Composable
internal fun CanvasHero(preview: CanvasPreview?, modifier: Modifier = Modifier) {
    val motion = LocalMotionEnabled.current && !LocalPersonalization.current.lightweightTv
    var art by remember { mutableStateOf(preview?.art()) }
    LaunchedEffect(preview?.artworkUrl, preview?.artworkRes, preview?.title) {
        val next = preview?.takeIf { it.artworkUrl != null || it.artworkRes != 0 } ?: return@LaunchedEffect
        if (art != null) delay(260)
        art = next.art()
    }
    Box(modifier.fillMaxSize().testTag("canvas-hero")) {
        val ink = Ink
        Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(CANVAS_PICTURE_WIDTH).aspectRatio(16f / 9f).clearAndSetSemantics {}) {
            Crossfade(art, Modifier.fillMaxSize(), tween(if (motion) 520 else 0), label = "canvas-art") { shown ->
                when {
                    shown == null -> Unit
                    shown.bare -> CanvasTint(shown.seed, Modifier.fillMaxSize())
                    else -> MediaArtwork(shown.url, null, Modifier.fillMaxSize(), fallbackRes = shown.res,
                        contentScale = ContentScale.Crop, source = shown.source, crossfadeDurationMillis = 0,
                        // A poster is all some titles have; it fills the frame like any other picture, cut from its top.
                        protectAspectRatio = false, alignment = androidx.compose.ui.BiasAlignment(0f, -.5f))
                }
            }
            // Into the page on the left, where the words are, and at the foot, where the rows are. The upper right
            // is the picture as it is.
            Box(Modifier.fillMaxSize().drawBehind {
                drawRect(Brush.horizontalGradient(0f to ink, .1f to ink.copy(alpha = .92f), .34f to ink.copy(alpha = .6f),
                    .52f to ink.copy(alpha = .26f), .7f to Color.Transparent))
                drawRect(Brush.verticalGradient(.44f to Color.Transparent, .68f to ink.copy(alpha = .7f),
                    .86f to ink.copy(alpha = .96f), 1f to ink))
            })
        }
        Crossfade(preview, Modifier.fillMaxSize(), tween(if (motion) 180 else 0), label = "canvas-words") { shown ->
            if (shown != null) CanvasWords(shown)
        }
    }
}

@Composable
private fun CanvasWords(preview: CanvasPreview) {
    Box(Modifier.fillMaxSize().padding(start = ReelLayout.Gutter)) {
        Column(Modifier.padding(top = 30.dp).testTag("canvas-words")) {
            Box(Modifier.width(540.dp).height(88.dp), contentAlignment = Alignment.BottomStart) {
                val logo = preview.logoUrl
                var logoFailed by remember(preview.key, logo) { mutableStateOf(false) }
                if (!logo.isNullOrBlank() && !logoFailed) MediaArtwork(logo, preview.title,
                    Modifier.width(320.dp).height(80.dp), contentScale = ContentScale.Fit, source = preview.source,
                    alignment = Alignment.BottomStart, trimTransparent = true, crossfadeDurationMillis = 0,
                    onError = { logoFailed = true })
                else {
                    // A long name keeps to two lines by standing a size down, not by being cut.
                    val long = preview.title.length > 26
                    Text(preview.title, color = app.reelstack.ui.theme.Text, fontSize = if (long) 32.sp else 40.sp,
                        lineHeight = if (long) 37.sp else 44.sp, letterSpacing = (-.6).sp, fontWeight = FontWeight.Bold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, style = TextStyle(shadow = OnPicture),
                        modifier = Modifier.testTag("canvas-title"))
                }
            }
            Spacer(Modifier.height(10.dp))
            preview.media?.let { HeroMetadataRow(it, interactive = false) }
            if (preview.line.isNotBlank()) Text(preview.line, color = app.reelstack.ui.theme.Text.copy(alpha = .86f), fontSize = 14.sp,
                lineHeight = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = OnPicture), modifier = Modifier.width(420.dp).padding(top = 4.dp).testTag("canvas-line"))
            preview.overview?.let { Text(it, color = ArtworkTextSecondary, fontSize = 15.sp, lineHeight = 22.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis, style = TextStyle(shadow = OnPicture),
                modifier = Modifier.width(420.dp).padding(top = 8.dp)) }
        }
        // What the two presses do, said once for the whole page instead of as a button row to walk through.
        if (preview.action.isNotBlank()) Row(Modifier.padding(top = CANVAS_ROWS_TOP - 36.dp)
            .height(24.dp).testTag("canvas-keys").clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
            CanvasKey(stringResource(R.string.canvas_key_ok), preview.action)
            if (preview.options) CanvasKey(stringResource(R.string.canvas_key_hold), stringResource(R.string.canvas_options))
        }
    }
}

@Composable
private fun CanvasKey(key: String, does: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // A key cap, not a button: nothing here takes focus, so nothing here is outlined like something that does.
        Text(key, color = app.reelstack.ui.theme.Text, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.drawnBackground(app.reelstack.ui.theme.Text.copy(alpha = .16f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp))
        Text(does, color = ArtworkTextSecondary, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 1,
            style = TextStyle(shadow = OnPicture), modifier = Modifier.padding(start = 8.dp))
    }
}
