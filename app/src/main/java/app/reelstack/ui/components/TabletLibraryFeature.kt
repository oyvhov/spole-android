package app.reelstack.ui.components

import androidx.compose.foundation.relocation.bringIntoViewRequester

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.constrainHeight
import app.reelstack.R
import app.reelstack.data.model.HomeSection
import app.reelstack.data.model.LibraryMedia
import app.reelstack.data.model.ServiceKind
import app.reelstack.ui.theme.ArtworkTextQuiet
import app.reelstack.ui.theme.ArtworkTextSecondary
import app.reelstack.ui.theme.Ink
import app.reelstack.ui.theme.LocalPersonalization
import app.reelstack.ui.theme.Muted

/** Only a title already permitted by the visible library rows; never an additional server query. */
internal fun tabletFeaturedTitle(series: List<LibraryMedia>, sections: Set<HomeSection>): LibraryMedia? =
    tabletFeaturedTitles(series, sections).firstOrNull()

/** Episode titles are mapped to SeriesName by the server parser. Deduplicate across servers too. */
internal const val HERO_FEATURE_COUNT = 5

internal fun tabletFeaturedTitles(candidates: List<LibraryMedia>, sections: Set<HomeSection>, allowLocalArtwork: Boolean = false): List<LibraryMedia> =
    tabletFeaturedTitles(candidates, app.reelstack.data.model.HomeLayout.fromLegacy(
        app.reelstack.data.model.HomeRow.entries, sections, showNextUp = true), allowLocalArtwork)

/** The feature follows the new-films and new-episodes rows: a server whose row is off is not featured. */
internal fun tabletFeaturedTitles(candidates: List<LibraryMedia>, layout: app.reelstack.data.model.HomeLayout,
    allowLocalArtwork: Boolean = false): List<LibraryMedia> {
    fun shown(kind: app.reelstack.data.model.HomeRowKind, source: ServiceKind) =
        layout.isVisible(app.reelstack.data.model.HomeRowKey(kind, source))
    val sections = buildSet {
        if (shown(app.reelstack.data.model.HomeRowKind.NEW_MOVIES, ServiceKind.JELLYFIN)) add(HomeSection.JELLYFIN_MOVIES)
        if (shown(app.reelstack.data.model.HomeRowKind.NEW_SERIES, ServiceKind.JELLYFIN)) add(HomeSection.JELLYFIN_SERIES)
        if (shown(app.reelstack.data.model.HomeRowKind.NEW_MOVIES, ServiceKind.EMBY)) add(HomeSection.EMBY_MOVIES)
        if (shown(app.reelstack.data.model.HomeRowKind.NEW_SERIES, ServiceKind.EMBY)) add(HomeSection.EMBY_SERIES)
    }
    return featuredBySections(candidates, sections, allowLocalArtwork)
}

private fun featuredBySections(candidates: List<LibraryMedia>, sections: Set<HomeSection>, allowLocalArtwork: Boolean): List<LibraryMedia> =
    candidates.filter { media ->
        val hasArt = app.reelstack.data.network.libraryHeroArtworkUrl(media) != null || (allowLocalArtwork && media.artworkRes != 0)
        if (!hasArt) return@filter false
        val isSeries = media.mediaType.equals("Series", ignoreCase = true) ||
            media.mediaType.equals("Episode", ignoreCase = true) ||
            media.season != null || media.episode != null ||
            media.subtitle.matches(Regex("(?i)S\\d+\\s*E\\d+.*"))
        val isMovie = media.mediaType.equals("Movie", ignoreCase = true)
        when (media.source) {
            ServiceKind.JELLYFIN -> if (isMovie) HomeSection.JELLYFIN_MOVIES in sections
                else if (isSeries) HomeSection.JELLYFIN_SERIES in sections
                else (HomeSection.JELLYFIN_SERIES in sections || HomeSection.JELLYFIN_MOVIES in sections)
            ServiceKind.EMBY -> if (isMovie) HomeSection.EMBY_MOVIES in sections
                else if (isSeries) HomeSection.EMBY_SERIES in sections
                else (HomeSection.EMBY_SERIES in sections || HomeSection.EMBY_MOVIES in sections)
            else -> false
        }
    }.distinctBy { it.title.trim().replace(Regex("\\s+"), " ").lowercase(java.util.Locale.ROOT) }
        .sortedByDescending { it.heroUrl != null }.take(HERO_FEATURE_COUNT)

/** Two title lines are reserved by the outer caption, outside the natural text stack. */
private val TITLE_SIZE = 32.sp
private val TITLE_LINE_HEIGHT = 36.sp
private val TV_TITLE_SIZE = 26.sp
private val TV_TITLE_LINE_HEIGHT = 28.sp

/** As large as the clear logo in Stova's hero. */
private val TV_LOGO_WIDTH = 380.dp
private val TV_LOGO_HEIGHT = 88.dp
/** The smallest a television logo gets when the first shelf needs the room. */
private val TV_LOGO_MIN_HEIGHT = 48.dp

/**
 * The hero's two buttons on a television: quiet glass pills that belong to the picture rather than
 * stand on it. A solid accent play button beside a lighter one read as an advert across the
 * artwork (the owner, 2026-11-30). Both now rest at the same faint white, the accent marks only the
 * play symbol, and the focused one fills white with dark words, so the remote's place stays plain.
 */
private val TV_HERO_ACTION_HEIGHT = 36.dp

private fun heroActionHeight(television: Boolean) =
    if (television) TV_HERO_ACTION_HEIGHT else app.reelstack.ui.theme.ReelLayout.ControlMinHeight

private fun heroActionPadding(television: Boolean) =
    if (television) androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 6.dp)
    else ButtonDefaults.ContentPadding

@Composable
private fun heroActionColors(television: Boolean, focused: Boolean, filled: Boolean): ButtonColors {
    if (!television) return if (filled) ButtonDefaults.buttonColors()
        else ButtonDefaults.filledTonalButtonColors(containerColor = Color.White.copy(alpha = .10f), contentColor = Color.White)
    val container by androidx.compose.animation.animateColorAsState(
        if (focused) Color.White else Color.White.copy(alpha = .12f), label = "hero-action-container")
    val content by androidx.compose.animation.animateColorAsState(
        if (focused) Ink else Color.White.copy(alpha = .92f), label = "hero-action-content")
    return ButtonDefaults.buttonColors(containerColor = container, contentColor = content)
}

/** Native text includes font metrics that sp-to-dp line-height arithmetic does not capture. */
@Composable
internal fun measuredHeroTextHeight(style: TextStyle, lines: Int = 1): Dp {
    val measurer = rememberTextMeasurer(cacheSize = 1)
    val mergedStyle = LocalTextStyle.current.merge(style)
    val height = remember(measurer, mergedStyle, lines) {
        measurer.measure(text = List(lines) { "Ag" }.joinToString("\n"), style = mergedStyle,
            softWrap = false, maxLines = lines).size.height
    }
    return with(LocalDensity.current) { height.toDp() }
}

/** Keep late logos from moving actions; spare title space follows the complete caption. */
@Composable
internal fun HeroCaptionGroup(
    reservedTitleHeight: Dp,
    spacing: Dp,
    modifier: Modifier = Modifier,
    reservedBodyHeight: Dp = 0.dp,
    title: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Layout(modifier = modifier, content = {
        Box { title() }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing)) { content() }
    }) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val heading = measurables[0].measure(loose)
        val body = measurables[1].measure(loose)
        val gap = if (body.height > 0 || reservedBodyHeight > 0.dp) spacing.roundToPx() else 0
        val height = maxOf(heading.height, reservedTitleHeight.roundToPx()) + gap +
            maxOf(body.height, reservedBodyHeight.roundToPx())
        layout(constraints.constrainWidth(maxOf(heading.width, body.width)), constraints.constrainHeight(height)) {
            heading.placeRelative(0, 0)
            body.placeRelative(0, heading.height + gap)
        }
    }
}

/** How a hero picture fades: in over [durationMillis] when it comes, out at once when its successor has come. */
internal fun heroArtworkOpacitySpec(motion: Boolean, incoming: Boolean, durationMillis: Int): androidx.compose.animation.core.AnimationSpec<Float> =
    when {
        !motion -> androidx.compose.animation.core.snap()
        incoming -> tween(durationMillis)
        // A zero-length tween reaches its target at once whatever its delay, so the outgoing picture vanished in
        // the first frame and the hero stood empty and dark until the next one had faded in (the Shield,
        // 2026-11-07). A snap honours its delay: the picture stays whole under the incoming one, then goes.
        else -> androidx.compose.animation.core.snap(delayMillis = durationMillis)
    }

/** Extend artwork into the list gutters without changing the width of the rows below it. */
internal fun Modifier.cinematicBleed(inset: Dp): Modifier = layout { measurable, constraints ->
    val margin = inset.roundToPx()
    val child = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + margin * 2,
        maxWidth = constraints.maxWidth + margin * 2))
    layout(constraints.maxWidth, child.height) { child.placeRelative(-margin, 0) }
}

/** Stable action and profile targets; only the artwork and metadata crossfade. */
@Composable
internal fun TabletLibraryFeature(media: LibraryMedia, onOpen: (String) -> Unit, modifier: Modifier = Modifier,
    account: (@Composable () -> Unit)? = null,
    candidates: List<LibraryMedia> = listOf(media), rotationEnabled: Boolean = true,
    /** On a television, the height that leaves the first shelf whole at the bottom of the screen. */
    televisionHeight: Dp? = null,
    /** How far the television's menu line or a tablet's status bar reaches down: the picture runs behind it, the words stay below. */
    topInset: Dp = 0.dp,
    /** Lets the page send the remote back into the hero, as Back from the shelves does. */
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    onFocusWithin: (Boolean) -> Unit = {}) {
    val titles = candidates.ifEmpty { listOf(media) }.take(HERO_FEATURE_COUNT)
    val identities = titles.map { it.id }
    // The hero follows a title, not a slot. A refresh reorders the candidates, and the old index
    // then pointed at another film while the first was still on screen. Only a title that has
    // left the list gives way, to whatever now stands in its place.
    var shownId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var position by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    val index = shownId?.let(identities::indexOf)?.takeIf { it >= 0 } ?: position.coerceIn(titles.indices)
    val selected = titles[index]
    androidx.compose.runtime.SideEffect { shownId = selected.id; position = index }
    var focused by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val motion = app.reelstack.ui.theme.LocalMotionEnabled.current
    val television = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and
        android.content.res.Configuration.UI_MODE_TYPE_MASK) ==
        android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
    val options = LocalPersonalization.current
    val allowRotation = if (television) !options.lightweightTv else motion
    var interaction by remember { mutableIntStateOf(0) }
    // The play button exists only for a title that can be played. When the hero turns to one that
    // cannot, the button goes; if the remote was on it, a television then hands focus to the first
    // thing on screen, which is the sidebar. Focus moves to «Sjå meir» before the turn instead.
    val playFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val openFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val playInteraction = remember { MutableInteractionSource() }
    val playFocused by playInteraction.collectIsFocusedAsState()
    val playFocusedNow by androidx.compose.runtime.rememberUpdatedState(playFocused)
    // A TV remote leaves focus on a button even when idle. Pause on actual key input instead
    // of freezing the carousel for as long as that focus remains (beta11). System animation scale
    // and calm transitions control the crossfade; only lightweight TV mode stops rotation.
    LaunchedEffect(identities, focused && !television, interaction, rotationEnabled, allowRotation, lifecycleOwner) {
        if (titles.size > 1 && (!focused || television) && rotationEnabled && allowRotation) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(8_000)
                    val current = shownId?.let(identities::indexOf)?.takeIf { it >= 0 } ?: position
                    val next = (current + 1) % identities.size
                    if (playFocusedNow && !titles[next].playableNow()) runCatching { openFocus.requestFocus() }
                    shownId = identities[next]
                }
            }
        }
    }
    // The window, not the screen. Configuration.screenHeightDp reports the display, so in split
    // screen the feature kept its tall layout inside half a window. The threshold lives in
    // WindowLayoutPolicy with every other one.
    val windowInfo = androidx.compose.ui.platform.LocalWindowInfo.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val shortWindow = app.reelstack.ui.layout.WindowLayoutPolicy(
        widthDp = with(density) { windowInfo.containerSize.width.toDp().value },
        heightDp = with(density) { windowInfo.containerSize.height.toDp().value },
    ).useCompactFeature
    val featureIntoView = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    // The focused button already participates in scrolling. A second request for the entire
    // hero fought that request whenever focus returned from the sidebar.
    val compactTelevision = television || shortWindow
    val featureInteraction = remember { MutableInteractionSource() }
    val actionInteraction = remember { MutableInteractionSource() }
    val actionFocused by actionInteraction.collectIsFocusedAsState()
    // The feature was the one artwork surface with a fixed height, so choosing Compact shrank every
    // rail under it and left the hero at full size.
    val heroScale = LocalPersonalization.current.artworkSize.scale
    val titleSize = if (compactTelevision) TV_TITLE_SIZE else TITLE_SIZE
    val titleLineHeight = if (compactTelevision) TV_TITLE_LINE_HEIGHT else TITLE_LINE_HEIGHT
    // A television hero has the room of Stova's, and a clear logo there grows to match its height.
    val titleTwoLines = measuredHeroTextHeight(TextStyle(fontSize = titleSize, lineHeight = titleLineHeight,
        fontWeight = FontWeight.SemiBold), 2)
    val fullTitleSlot = if (television) maxOf(titleTwoLines, TV_LOGO_HEIGHT) else titleTwoLines
    val overviewStyle = TextStyle(fontSize = if (compactTelevision) 13.sp else 14.sp,
        lineHeight = if (compactTelevision) 17.sp else 20.sp)
    val featureSpacing = if (television) 8.dp else if (compactTelevision) 4.dp else 10.dp
    val metadataReserve = heroMetadataReservedHeight()
    val numberLine = measuredHeroTextHeight(MaterialTheme.typography.labelLarge)
    val episodeReserve = measuredHeroTextHeight(MaterialTheme.typography.bodyMedium, if (compactTelevision) 1 else 2)
    val storyTwoLines = measuredHeroTextHeight(overviewStyle, 2)
    val storyOneLine = measuredHeroTextHeight(overviewStyle, 1)
    // Under the television's menu line the words sit close below it, so the hero gives the line's height back.
    val wordsTop = if (television) (if (topInset > 0.dp) topInset + 4.dp else 24.dp)
        else (if (compactTelevision) 10.dp else if (shortWindow) 20.dp else 28.dp) + topInset
    val wordsBottom = if (television) (if (topInset > 0.dp) 12.dp else 24.dp)
        else if (compactTelevision) 10.dp else if (shortWindow) 20.dp else 32.dp
    // On Home the first shelf stands whole under the hero, above the faded edge, whichever menu the television
    // has: the words get the room above it, and the logo gives way first, down to TV_LOGO_MIN_HEIGHT. Only
    // past that does the hero grow and push the shelf.
    // Two lines of story tell what a film or an episode is about; when even the smallest logo would not fit,
    // one line does.
    fun logoRoom(story: Dp): Dp? = televisionHeight?.takeIf { television }?.let { height ->
        height - wordsTop - wordsBottom - heroActionHeight(television) - featureSpacing * 2 -
            (metadataReserve + featureSpacing + story + episodeReserve + featureSpacing)
    }
    val overviewLines = if ((logoRoom(storyTwoLines) ?: fullTitleSlot) < minOf(TV_LOGO_MIN_HEIGHT, fullTitleSlot)) 1 else 2
    val overviewReserve = if (overviewLines == 1) storyOneLine else storyTwoLines
    val titleSlot = logoRoom(overviewReserve)?.coerceIn(minOf(TV_LOGO_MIN_HEIGHT, fullTitleSlot), fullTitleSlot) ?: fullTitleSlot
    // Window and text scale reserve the scene before its artwork has loaded.
    val reservedText = titleSlot +
        measuredHeroTextHeight(MaterialTheme.typography.bodyMedium, if (compactTelevision) 2 else 4) +
        measuredHeroTextHeight(overviewStyle, 2)
    // Reserve room for the first shelf's heading, artwork and captions at normal text size.
    // Large text can grow the scene instead of clipping its controls.
    // At least the old 44 % of the window, so a shelf too tall for the screen never shrinks the hero.
    // The picture runs behind the menu line. Until the shelf is measured the line's height is added to the
    // scene; the measured room already counts it.
    val screenHeight = with(density) { windowInfo.containerSize.height.toDp() }
    val tvSceneHeight = televisionHeight?.let { maxOf(it, screenHeight * .44f) } ?: (screenHeight * .44f + topInset)
    // A measured room is the scene: the logo above has already made the words fit it.
    val sceneHeight = if (television && televisionHeight != null) tvSceneHeight
        else maxOf(if (television) tvSceneHeight else (if (compactTelevision) 220.dp else 330.dp) * heroScale + topInset,
            reservedText + topInset + if (compactTelevision) 80.dp else 130.dp)
    // The caption slot measures every carousel candidate. Its real height can exceed the text
    // estimate at large font sizes; a fixed touch height then squeezed the actions down to 16 dp.
    val featureSize = Modifier.heightIn(min = sceneHeight)
    Box(modifier.fillMaxWidth().then(featureSize)
        .bringIntoViewRequester(featureIntoView)
        .onFocusChanged {
            if (television && it.hasFocus && !focused) interaction++
            focused = it.hasFocus
            onFocusWithin(it.hasFocus)
        }
        .onPreviewKeyEvent {
            if (television && it.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) interaction++
            false
        }
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        .focusGroup()
        // On television the whole hero used to take focus, and the only way to show that was a
        // ring round the entire picture — which is exactly what made it look like a selected cell
        // rather than a piece of artwork. The "Sjå meir" button inside is the focus target
        // instead: its neutral treatment keeps the artwork prominent. A finger
        // still opens the hero anywhere on it, which is why the surface stays clickable elsewhere.
        .then(
            if (television) Modifier
            else Modifier
                // The picture has no frame to light up, so a keyboard goes to the buttons, as a remote does.
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = featureInteraction,
                    indication = null,
                    onClick = { onOpen(selected.id) },
                )
        )
        .testTag("tablet-library-feature")) {
        // The picture runs on under the first row and fades into the page, instead of
        // ending in a line across the screen where the hero stops. It fades by its own transparency,
        // so a seasonal page shows through rather than a dark band in the hero's colour.
        // On Home, which sizes the hero to its first shelf, the picture runs on behind that shelf to
        // the bottom of the screen, as Stova's backdrop does.
        // A tablet's hero was a framed card; it is the same open picture now, a little shorter past the fold.
        val tvOverflow = if (!television) .4f else if (televisionHeight == null) .6f
            else maxOf(.6f, with(density) { windowInfo.containerSize.height.toDp() } / sceneHeight - 1f)
        Box(Modifier.matchParentSize().heroOverflow(tvOverflow).testTag("feature-artwork")) {
          Box(Modifier.matchParentSize()) {
            // Predecode the bounded carousel. Keep the outgoing image opaque beneath the incoming
            // layer until its fade finishes, avoiding a dark dip halfway through the transition.
            (if (motion) titles else listOf(selected)).forEach { title ->
              key(title.id) {
                val incoming = title.id == selected.id
                val duration = if (television) 1100 else 500
                val opacity by animateFloatAsState(if (incoming) 1f else 0f,
                    heroArtworkOpacitySpec(motion, incoming, duration), label = "feature-artwork-${title.id}")
                Box(Modifier.matchParentSize().zIndex(if (incoming) 1f else 0f).graphicsLayer { alpha = opacity }) {
                    MediaArtwork(app.reelstack.data.network.heroArtworkUrl(if (television) app.reelstack.data.network.televisionHeroArtworkUrl(title) else app.reelstack.data.network.libraryHeroArtworkUrl(title), LocalPersonalization.current.lightweightTv), null, Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                        // A tablet's scene is taller for its width. Filling it edge to edge put the faces behind the words.
                        .fillMaxWidth(if (television) 1f else .74f), fallbackRes = title.artworkRes, contentScale = ContentScale.Crop, source = title.source, protectAspectRatio = false, alignment = Alignment.TopCenter, crossfadeDurationMillis = 0)
                }
              }
            }
          }
            // The words stand on the left of the picture. A backdrop with its title printed into it showed that title
            // a second time behind the clear logo and the buttons; a shade under the words keeps it in the back.
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                0f to Ink.copy(alpha = .74f), .34f to Ink.copy(alpha = .52f), .62f to Color.Transparent)))
            // Above the artwork and its scrims, under every word and control. Draws nothing at all
            // unless a season is running and the ornament is switched on.
            SeasonalOrnament(Modifier.matchParentSize())
        }
        Column(Modifier.align(if (television) Alignment.CenterStart else Alignment.TopStart)
            .fillMaxWidth(if (television && density.fontScale >= 1.5f) .82f else .54f).padding(
            top = wordsTop,
            bottom = wordsBottom,
            // On a television the words stand on the page's own left line, over the shelf headings below them.
            // They stood 40 dp in while Home's shelves stood 24 and the library's 32: three left edges on two pages.
            start = app.reelstack.ui.theme.ReelLayout.Gutter,
            end = if (television) 40.dp else 28.dp,
        ), verticalArrangement = Arrangement.spacedBy(featureSpacing)) {
          // Compose the bounded caption stack ahead of time: logos are ready and the actions
          // keep their position when a film replaces an episode with a taller caption.
          Box(Modifier.fillMaxWidth().testTag("feature-caption")) {
           titles.forEach { title -> key(title.id) {
            val incoming = title.id == selected.id
            val captionAlpha by animateFloatAsState(if (incoming) 1f else 0f,
                tween(if (!motion) 0 else if (incoming) 420 else 160,
                    delayMillis = if (motion && incoming) 160 else 0), label = "feature-caption-${title.id}")
           // Series and entries whose type is not yet known may receive episode fields later.
           val reserveEpisodeCaption = title.season != null || title.episode != null || !title.mediaType.equals("Movie", true)
           // The old per-field line reserves live after the complete, naturally stacked body.
           // Reserve even before late metadata arrives, including the single-candidate case.
           val bodyReserve = metadataReserve + featureSpacing + overviewReserve +
               (if (!compactTelevision) numberLine + featureSpacing else 0.dp) +
               (if (reserveEpisodeCaption) episodeReserve + featureSpacing else 0.dp)
           HeroCaptionGroup(titleSlot, featureSpacing, Modifier.fillMaxWidth().graphicsLayer { alpha = captionAlpha }
               .focusProperties { canFocus = incoming }
               .then(if (incoming) Modifier.testTag("feature-current-caption") else Modifier.clearAndSetSemantics {}),
               reservedBodyHeight = bodyReserve, title = {
            val logo = title.logoUrl
            var logoFailed by remember(title.id, logo) { mutableStateOf(false) }
            var logoRatio by remember(title.id, logo) { mutableStateOf<Float?>(null) }
            val logoWidth = if (television) TV_LOGO_WIDTH else 240.dp
                if (!logo.isNullOrBlank() && !logoFailed) {
                    MediaArtwork(
                        url = logo,
                        contentDescription = title.title,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomStart,
                        trimTransparent = true,
                        source = title.source,
                        onError = { logoFailed = true },
                        onAspectRatio = { logoRatio = it },
                        crossfadeDurationMillis = 0,
                        modifier = Modifier.height(logoRatio?.let { minOf(titleSlot, logoWidth / it) } ?: titleSlot)
                            .width(logoWidth).testTag("hero-clearlogo"),
                    )
                } else {
                    Text(title.title, color = Color.White, fontSize = titleSize, lineHeight = titleLineHeight,
                        fontWeight = FontWeight.SemiBold, maxLines = if (titleSlot >= titleTwoLines) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("hero-title"))
                }
           }) {
            // "S06 E13 · Gjennom Ild Og Vann" reads as a filename. With the numbers carried as
            // numbers the hero writes them the way a person says them — and says it in exactly the
            // words the shelves below use, because the same episode appears in both and two
            // spellings of one fact on one screen is the kind of thing you cannot stop seeing.
            val numbers = episodeLine(title.season, title.episode, "")
            if (!compactTelevision && numbers.isNotBlank()) Text(
                numbers,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = ArtworkTextSecondary,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.testTag("hero-episode-number"),
            )
            // Films use the metadata row below for facts. Episodes keep their readable title here,
            // so season and episode numbers are shown once and in the same language everywhere.
            val name = readableMediaText(episodeTitle(title.subtitle, title.episode)).orEmpty()
                // A film's subtitle can be its year alone, which the facts below already carry.
                .takeUnless { it in title.facts }.orEmpty()
            val episodeCaption = if (compactTelevision) listOf(numbers, name).filter(String::isNotBlank).joinToString(" · ") else name
            if (episodeCaption.isNotBlank()) Text(episodeCaption,
                color = ArtworkTextSecondary, style = MaterialTheme.typography.bodyMedium,
                maxLines = if (compactTelevision) 1 else 2,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("hero-episode-info"))
            HeroMetadataRow(title, interactive = incoming)
            readableMediaText(title.overview)?.let { overview -> Text(overview, color = ArtworkTextSecondary,
                fontSize = if (compactTelevision) 13.sp else 14.sp,
                lineHeight = if (compactTelevision) 17.sp else 20.sp,
                maxLines = overviewLines, overflow = TextOverflow.Ellipsis)
            }
           }
           } }
          }
            // The hero is usually showing something you are already part-way through. Starting or
            // resuming it is therefore the leading, accent-coloured action; details remain one
            // D-pad press to the right and keep their stable identity while the hero rotates.
            // On a television the buttons have no touch margin, so each ring lies on its own pill.
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalMinimumInteractiveComponentSize provides
                if (television) 0.dp else androidx.compose.material3.LocalMinimumInteractiveComponentSize.current) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (selected.playableNow()) {
                    val resuming = (selected.progress ?: 0f) > 0f
                    Button(
                        onClick = {
                            app.reelstack.player.JellyfinPlayerActivity.open(
                                context, selected.remoteId.orEmpty(), source = selected.source,
                            )
                        },
                        interactionSource = playInteraction,
                        colors = heroActionColors(television, playFocused, filled = true),
                        contentPadding = heroActionPadding(television),
                        modifier = Modifier.heightIn(min = heroActionHeight(television))
                            .focusRing(ButtonDefaults.shape)
                            .focusRequester(playFocus)
                            .testTag("tablet-feature-play"),
                    ) {
                        // On a television the accent is the play mark alone; the pill stays as quiet as its neighbour.
                        Icon(app.reelstack.ui.components.SpoleIcons.PlaySimple, null,
                            Modifier.size(18.dp).testTag("tablet-feature-play-icon"),
                            tint = if (television && !playFocused) MaterialTheme.colorScheme.primary else LocalContentColor.current)
                        Text(stringResource(if (resuming) R.string.tv_resume else R.string.player_play),
                            Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelLarge)
                    }
                }
                FilledTonalButton(onClick = { onOpen(selected.id) }, interactionSource = actionInteraction,
                    modifier = Modifier.heightIn(min = heroActionHeight(television))
                    .focusRing(ButtonDefaults.filledTonalShape)
                    .focusRequester(openFocus)
                    .testTag("tablet-feature-open"), colors = heroActionColors(television, actionFocused, filled = false),
                    contentPadding = heroActionPadding(television)) {
                    Text(stringResource(R.string.feature_more), style = MaterialTheme.typography.labelLarge)
                    Icon(app.reelstack.ui.components.SpoleIcons.ArrowForward, null,
                        Modifier.padding(start = 8.dp).size(16.dp).testTag("tablet-feature-open-icon"))
                }
            }
            }
        }
        if (account != null) {
            val playable = selected.playableNow()
            Box(Modifier.align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                // Under the television's menu line, not under its profile circle.
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 16.dp + topInset)
                // Down from the account goes to the hero's own buttons. The sidebar is nearer by
                // distance, so without this the remote left the page from the top-right corner.
                .focusProperties { down = if (playable) playFocus else openFocus }
                .testTag("feature-account-overlay")) {
                account()
            }
        }
    }
}

/** Includes both plain facts and a late rating mark without changing the caption's outer frame. */
@Composable
internal fun heroMetadataReservedHeight(): Dp = maxOf(
    measuredHeroTextHeight(MaterialTheme.typography.labelMedium), measuredHeroTextHeight(MaterialTheme.typography.bodyMedium),
    measuredHeroTextHeight(MaterialTheme.typography.labelSmall) + 4.dp, 22.dp)

/** One restrained line keeps the hero informative without turning it into a details sheet. */
@Composable
internal fun HeroMetadataRow(title: LibraryMedia, interactive: Boolean = true) {
    // What a viewer needs to decide: how it is rated, when it is from, how long it is — or, part-way
    // through, how much is left — and who may watch it. Whether it is a film or an episode the logo
    // and the episode line already say, so the kind of title is no longer written out.
    val type = title.facts.firstOrNull()?.takeUnless { it.startsWith("S") }
    val year = title.facts.firstOrNull { it.matches(Regex("\\d{4}")) }
    val runtime = title.runtimeMinutes?.takeIf { it > 0 } ?: title.facts.firstNotNullOfOrNull {
        Regex("^(\\d+) min$").matchEntire(it)?.groupValues?.get(1)?.toIntOrNull()
    }
    val certification = title.facts.firstOrNull { fact ->
        fact != type && fact != year && !fact.matches(Regex("^\\d+ min$")) &&
            !fact.startsWith("★") && !fact.matches(Regex("(?i)^S\\d+\\s+E\\d+.*"))
    }
    val left = heroMinutesLeft(runtime, title.progress)
    // The server's own community score, when TMDB's is not there to say the same thing. A score
    // out of ten only: some servers carry a percentage there, and «★ 95,0» says nothing.
    val community = title.facts.firstOrNull { it.startsWith("★") }?.takeIf { fact ->
        title.tmdbRating == null && fact.drop(1).trim().replace(',', '.').toFloatOrNull()?.let { it in 0f..10f } == true
    }
    val facts = listOfNotNull(
        year,
        left?.let { stringResource(R.string.hero_time_left, formatHeroRuntime(it)) } ?: runtime?.let(::formatHeroRuntime),
        certification,
    )
    val hasRatings = (title.criticRating != null || title.tmdbRating != null || title.mdblistRating != null || community != null)
    if (facts.isEmpty() && !hasRatings) return

    Row(
        // A finger can slide a long line of facts; the remote never stops on it. A scrolling row is
        // focusable by itself, with no ring to show it, and the incoming caption's row was where
        // a television landed on arrival and on the way back from the menu. When the hero then
        // turned, that row stopped being focusable and Android handed focus to the sidebar.
        Modifier.fillMaxWidth()
            .then(if (isTelevision()) Modifier else Modifier.horizontalScroll(rememberScrollState(), enabled = interactive))
            .testTag("hero-metadata"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Ratings lead, as they do on Stova's hero: they are what most people look for first.
        if (hasRatings) {
            title.tmdbRating?.let { TmdbRating(it, Modifier.testTag("hero-tmdb-rating")) }
            title.criticRating?.let { RottenTomatoesRating(it, Modifier.testTag("hero-critic-rating")) }
            community?.let { Text(it, color = ArtworkTextSecondary, style = MaterialTheme.typography.bodyMedium,
                maxLines = 1, modifier = Modifier.testTag("hero-community-rating")) }
            title.mdblistRating?.let {
                Text("MDBList ${"%.1f".format(java.util.Locale.ROOT, it / 10f)}", color = Muted,
                    style = MaterialTheme.typography.labelMedium, modifier = Modifier.testTag("hero-mdblist-rating"))
            }
        }
        if (hasRatings && facts.isNotEmpty()) HeroMetadataDot()
        facts.forEachIndexed { index, fact ->
            if (index > 0) HeroMetadataDot()
            Text(fact, color = ArtworkTextQuiet, style = MaterialTheme.typography.labelMedium,
                maxLines = 1)
        }
    }
}

@Composable
private fun HeroMetadataDot() {
    Text("·", color = ArtworkTextQuiet, style = MaterialTheme.typography.labelMedium)
}

/** Minutes left of a title part-way through; nothing before it is started or once it is nearly done. */
internal fun heroMinutesLeft(runtime: Int?, progress: Float?): Int? {
    if (runtime == null || runtime <= 0 || progress == null || progress < .02f || progress > .97f) return null
    return kotlin.math.ceil(runtime * (1f - progress)).toInt().coerceAtLeast(1)
}

private fun formatHeroRuntime(minutes: Int): String {
    val hours = minutes / 60
    val remainder = minutes % 60
    return when {
        hours == 0 -> "${minutes}m"
        remainder == 0 -> "${hours}t"
        else -> "${hours}t ${remainder}m"
    }
}

/**
 * The hero's picture on a television: [extra] of the hero's height taller, overflowing below it, and
 * faded by its own transparency. Clear of the words on the left, whole in the upper right, and gone
 * by the time it reaches the first row's posters.
 */
internal fun Modifier.heroOverflow(extra: Float): Modifier = this
    .layout { measurable, constraints ->
        val height = (constraints.maxHeight * (1f + extra)).toInt()
        val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(constraints.maxWidth, height))
        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
    }
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        // The picture stops two lines short of its layer. Drawn through another page fade, as in the library, the layer's
        // last line escaped the mask below and stood as a thin bright stroke across the first shelf.
        clipRect(bottom = size.height - 2f) { this@drawWithContent.drawContent() }
        // The picture shows as much as Stova's backdrop does: faint behind the words, whole from
        // two thirds across. It used to wait until three quarters, and the hero read as mostly dark.
        drawRect(Brush.horizontalGradient(0f to Color.Black.copy(alpha = .04f), .35f to Color.Black.copy(alpha = .1f),
            .47f to Color.Black.copy(alpha = .16f), .62f to Color.Black.copy(alpha = .8f), .8f to Color.Black, 1f to Color.Black),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
        drawRect(Brush.verticalGradient(0f to Color.Black, .42f to Color.Black, .7f to Color.Black.copy(alpha = .45f), 1f to Color.Transparent),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    }
