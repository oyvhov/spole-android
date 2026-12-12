package app.reelstack.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

val LocalMediaEdgeToEdge = staticCompositionLocalOf { false }

val LocalTabletCanvas = staticCompositionLocalOf { false }

/** Shared rhythm and artwork dimensions, including loading placeholders. */
object ReelLayout {
    val ControlMinHeight = 40.dp
    val SettingsMinHeight = 48.dp
    val ControlCorner = 10.dp
    val ControlInset = 16.dp
    val IconSize = 24.dp
    const val TransitionMillis = 180
    val Gutter = 24.dp
    val PageTop = 32.dp

    /**
     * What a television keeps between the last row and the edge of the panel.
     *
     * Sets and projectors still overscan, and even the ones that do not put the bottom row right
     * against the bezel where a row reads as cut off rather than as continuing. Google asks for
     * about 5% of the height; at 1080p that is this. Phones and tablets do not need it and do not
     * get it.
     */
    val TvSafeEdge = 48.dp

    /**
     * One rhythm for every section heading on a page. Home used to mix 24/25/28 above and
     * 4/12/13 below for headings at the same level; the differences were nobody's decision.
     */
    val SectionTop = 22.dp
    val SectionBottom = 10.dp
    val MobileHeroSectionTop = 8.dp
    val ArtworkCorner: androidx.compose.ui.unit.Dp @Composable get() = LocalPersonalization.current.artworkCorners.radius.dp
    val PosterWidth = 132.dp
    val PosterHeight = 198.dp
    val EpisodeWidth = 248.dp
    val EpisodeHeight = 139.5.dp

    /**
     * A shelf card on a tablet or television canvas, before the reader's artwork size. It was 292 and
     * 158 dp, which under the hero left room for barely four cards and made every picture loud (the
     * owner, 2026-11-30); the wide card is now as wide as a phone's episode card.
     */
    val CanvasWideWidth = 248.dp
    val CanvasPosterWidth = 134.dp

    /**
     * One readable column on every screen size. Without this a wide window stretches each
     * `weight(1f)` header until its trailing label loses contact with the title it belongs to.
     */
    val ContentMaxWidth = 840.dp

    /** At or above this window width navigation moves from the bottom bar to a side rail. */
    val RailBreakpoint = 640.dp
}

/**
 * Five steps, and every corner in the app is one of them.
 *
 * The app had sixteen radii in a hundred-odd hardcoded calls, three of which (13, 15, 18 dp) did
 * nothing their neighbour did not already do — they only made elements that should match, not
 * match. These feed `MaterialTheme.shapes` as well, so a Material component no longer falls back
 * to Material's own corner values.
 */
object ReelShapes {
    val ExtraSmall = 4.dp
    val Small = 8.dp
    val Medium = 12.dp
    val Large = 16.dp
    val ExtraLarge = 24.dp
}

/**
 * Media pages fill the available window. Reading pages retain their centered readable column.
 * Horizontal media rails may bleed to the end edge while headers keep their own inset.
 */
@Composable
fun ReelPage(modifier: Modifier = Modifier, media: Boolean = false, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val policy = app.reelstack.ui.layout.WindowLayoutPolicy(maxWidth.value, maxHeight.value)
        val maximum = if (media) policy.mediaMaxWidthDp.dp else ReelLayout.ContentMaxWidth
        val television = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and
            android.content.res.Configuration.UI_MODE_TYPE_MASK) == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
        val tablet = policy.useTabletCanvas || (television && policy.useNavigationRail)
        Box(Modifier.widthIn(max = maximum).fillMaxSize()) {
            CompositionLocalProvider(LocalTabletCanvas provides tablet,
                LocalMediaEdgeToEdge provides media) { content() }
        }
    }
}
