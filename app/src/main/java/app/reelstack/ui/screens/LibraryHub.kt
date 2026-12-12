package app.reelstack.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import app.reelstack.R
import app.reelstack.data.model.*
import app.reelstack.ui.ReelstackUiState
import app.reelstack.ui.components.*
import app.reelstack.ui.theme.*

/** A personal front door. Browsing tools stay one press away, each source keeps its own shelves. */
@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
internal fun LibraryHub(state: ReelstackUiState, onLibrary: (String) -> Unit,
    onTitle: (String) -> Unit, actions: MediaCardActions?, onRetry: () -> Unit,
    onCustomize: () -> Unit = {}, sourcePicker: @Composable () -> Unit = {}, list: LazyListState = rememberLazyListState(),
    returnTo: String? = null, onReturned: () -> Unit = {}, onLeave: (String) -> Unit = {},
    /** How far the television's menu line reaches down. */
    topInset: Dp = 0.dp, bottomInset: Dp = 0.dp) {
    val options = LocalPersonalization.current
    val shelfActions = app.reelstack.ui.components.LocalSmartShelfActions.current
    val today = remember { java.time.LocalDate.now() }
    val smartShelves = remember(state.smartShelves, today, state.libraryConnection) {
        app.reelstack.data.model.libraryShelves(state.smartShelves, today)
            .filter { shelf -> state.libraryConnection?.let(shelf::appliesTo) == true }
    }
    val libraries = state.libraryEntries.filter { it.id !in options.libraryHidden }.sortedBy { options.libraryOrder.indexOf(it.id).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE }
    val libraryIds = libraries.map { it.id }.toSet()
    val resume = state.resume.filter { state.configuredCount == 0 || it.source == state.librarySource }
    val next = state.nextUp.filter { state.configuredCount == 0 || it.source == state.librarySource }
    val featured = remember(state.recentMovies, state.recentSeries, state.libraryPeeks, libraryIds, state.configuredCount, state.librarySource) {
        val movies = state.recentMovies.filter { it.source == state.librarySource }
        val series = state.recentSeries.filter { it.source == state.librarySource }
        (movies.zip(series).flatMap { listOf(it.first, it.second) } + movies + series +
            state.libraryPeeks.filterKeys { it in libraryIds }.values.flatten()).distinctBy { it.id }.filter { app.reelstack.data.network.libraryHeroArtworkUrl(it) != null || state.configuredCount == 0 }.sortedByDescending { it.heroUrl != null }
    }
    val scope = rememberCoroutineScope()
    val tv = isTelevision()
    // Where the remote left from: «tile:<id>» at the top or «all:<id>» under a library's shelf.
    val returnFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val returnLibrary = returnTo?.substringAfter(':')
    LaunchedEffect(returnTo, libraries.any { it.id == returnLibrary }) {
        if (returnTo == null || libraries.none { it.id == returnLibrary }) return@LaunchedEffect
        androidx.compose.runtime.withFrameNanos { }
        if (tv) runCatching { returnFocus.requestFocus() }
        onReturned()
    }
    val large = LocalTabletCanvas.current || tv
    val inlineHeader = large && androidx.compose.ui.platform.LocalDensity.current.fontScale < 1.5f
    // Every page keeps the same left line, on a television too: Home, Discover, this landing page and the library
    // grid. The two library pages stood 32 dp in, so the page nudged sideways whenever the menu changed tab.
    val gutter = ReelLayout.Gutter
    val sections = libraryHubOrder(options.libraryHubOrder).filter { it !in libraryHubHidden(options.libraryHubHidden) }
    val nextItems = libraryNextItems(resume, next)
    // The feature is one of this page's own rows. Home's switch for its feature does not reach here.
    val leadingHero = large && featured.isNotEmpty() && sections.firstOrNull() == "FEATURE"
    val hero: @Composable () -> Unit = {
        TabletLibraryFeature(featured.first(), onTitle,
            modifier = Modifier.cinematicBleed(gutter), candidates = featured.take(5),
            topInset = if (leadingHero) topInset else 0.dp,
            account = if (leadingHero) sourcePicker else null,
            rotationEnabled = list.layoutInfo.visibleItemsInfo.any { it.key == "feature" } && state.activeSheet == null,
            onFocusWithin = { focused -> if (tv && focused) scope.launch {
                androidx.compose.runtime.withFrameNanos { }
                val index = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "feature" }?.index ?: 0
                list.scrollToItem(index)
            } })
    }
    // On a television the shelves run on to the screen's edge and fade out there, as on Home and in Settings;
    // a shelf cut straight across 24 dp above the edge looked like a fault in the picture.
    // The television's menu lies on the top of this page and leaves with it.
    if (topInset > 0.dp) app.reelstack.ui.LendTopMenuLift(list)
    LazyColumn(state = list, modifier = Modifier.fillMaxSize()
        .then(if (large) Modifier.safeBottomFade() else Modifier)
        .testTag("library-hub"),
        contentPadding = PaddingValues(start = gutter, end = gutter, top = if (leadingHero) 0.dp else 20.dp + topInset,
            bottom = if (tv) ReelLayout.TvSafeEdge + 16.dp else 32.dp + bottomInset),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (leadingHero) item("feature") { hero() }
        if (options.showLibraryTitle || !leadingHero) item("header") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (options.showLibraryTitle && inlineHeader) Text(stringResource(R.string.nav_library),
                    style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(.32f).testTag("library-heading"))
                Column(Modifier.weight(1f)) {
                    if (options.showLibraryTitle && !inlineHeader) Text(stringResource(R.string.nav_library),
                        style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 12.dp).testTag("library-heading"))
                }
                if (!leadingHero) sourcePicker()
            }
        }
        item("libraries") {
            LazyRow(Modifier.bleedToEnd(gutter).then(if (tv) Modifier.bleedStart(4.dp) else Modifier), horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(start = if (tv) 4.dp else 0.dp, end = gutter, top = 4.dp, bottom = 4.dp)) {
                items(libraries, key = { it.id }) { library ->
                    LibraryImageTile(library.id, library.title, library.artworkUrl, options.libraryCardsWide, state.librarySource,
                        if (returnTo == "tile:${library.id}") Modifier.focusRequester(returnFocus) else Modifier) {
                        onLeave("tile:${library.id}"); onLibrary(library.id)
                    }
                }
            }
        }
        sections.forEach { section ->
        // The owner's smart shelves all year and the presets while they run. With none, the row
        // is not there at all; a first shelf is made from «Tilpass biblioteksida».
        if (section == app.reelstack.data.model.SMART_SHELVES_SECTION && shelfActions != null &&
            state.libraryConnection != null && smartShelves.isNotEmpty()) item("smart-shelves") {
            HubShelf(stringResource(R.string.smart_shelves_title)) {
                app.reelstack.ui.components.SmartShelfRow(smartShelves, state.smartShelfPeeks, state.librarySource,
                    onOpen = { shelfActions.open(it) }, onNew = { shelfActions.edit() })
            }
        }
        if (!leadingHero && section == "FEATURE" && large && featured.isNotEmpty()) item("feature") { hero() }
        if (section == "LIBRARY_NEXT" && nextItems.isNotEmpty()) item("next") {
            HubShelf(stringResource(R.string.library_next)) {
                RunsToEdge(gutter) { ResumeRail(nextItems, onTitle, actions, resumeIds = resume.map { it.id }.toSet()) }
            }
        }
        if (section == "FAVOURITES" && state.favourites.any { it.source == state.librarySource }) item("favourites") {
            HubShelf(stringResource(R.string.home_favourites)) {
                RunsToEdge(gutter) { LibraryRail(state.favourites.filter { it.source == state.librarySource }, onTitle, wide = false, rowKey = "FAVOURITES", actions = actions) }
            }
        }
        if (section == "LIBRARIES") items(libraries, key = { "shelf-${it.id}" }) { library ->
            val titles = state.libraryPeeks[library.id].orEmpty()
            val (display, saveDisplay) = rememberLibraryDisplay(if (state.librarySource == ServiceKind.JELLYFIN) library.id else "emby:${library.id}")
            var displayOpen by remember { mutableStateOf(false) }
            if (displayOpen) SpoleChoiceDialog(stringResource(R.string.library_display), { displayOpen = false }, SpoleIcons.ListLines) {
                LibraryDisplayPanel(display, saveDisplay, Modifier.verticalScroll(rememberScrollState()).padding(8.dp), includeLayout = false)
            }
            HubShelf(library.title) {
                if (titles.isNotEmpty()) RunsToEdge(gutter) { LibraryRail(titles, onTitle, wide = library.collectionType == "tvshows",
                    rowKey = when(library.collectionType) { "movies" -> "${state.librarySource.name}_MOVIES"; "tvshows" -> "${state.librarySource.name}_SERIES"; else -> null }, actions = actions,
                    libraryDisplay = display) }
                else if (state.libraryPeeksLoading) app.reelstack.ui.components.LibraryRailSkeleton(description = stringResource(R.string.library_peek_loading), wide = false)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppNavigationChip(stringResource(R.string.design_browse_all), "hub-all-${library.id}",
                        if (returnTo == "all:${library.id}") Modifier.focusRequester(returnFocus) else Modifier) {
                        onLeave("all:${library.id}"); onLibrary(library.id)
                    }
                    OpenMenuAction(onClick = { displayOpen = true }, modifier = Modifier.testTag("hub-view-${library.id}")) {
                        Icon(SpoleIcons.ListLines, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.menu_view_short))
                    }
                }
            }
        }
        }
        if (state.libraryLoading && libraries.isEmpty()) item("loading") { LibraryRailSkeleton(description = stringResource(R.string.library_peek_loading)) }
        if (state.libraryError != null) item("error") {
            Text(state.libraryError, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SpoleSecondaryButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        }
        if (!state.libraryLoading && libraries.isEmpty() && state.libraryError == null) item("empty") {
            Text(stringResource(R.string.tv_library_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item("customize") {
            Row(Modifier.fillMaxWidth().testTag("hub-footer"), horizontalArrangement = Arrangement.End) {
                val label = stringResource(R.string.refine_library_edit)
                val customize = @Composable {
                    IconButton(onClick = onCustomize, modifier = Modifier.size(48.dp).focusRing(CircleShape).testTag("hub-customize")) {
                        Icon(SpoleIcons.Tune, label)
                    }
                }
                // Material shows the tooltip on focus too; on a television it floats over the page.
                if (app.reelstack.ui.components.isTelevision()) customize()
                else TooltipBox(positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text(label) } }, state = rememberTooltipState()) { customize() }
            }
        }
    }
}

@Composable
private fun HubShelf(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
        // The same quiet shelf heading as Home's on a television; the large one outshouted its cards there.
        Text(title, style = if (app.reelstack.ui.components.isTelevision()) MaterialTheme.typography.titleMedium
            else MaterialTheme.typography.titleLarge)
        content()
    }
}
@Composable
private fun LibraryImageTile(id: String, title: String, image: String?, wide: Boolean, source: ServiceKind,
    focus: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(ReelLayout.ArtworkCorner)
    Column(Modifier.width(if (wide) 174.dp else 112.dp)) {
    Box(Modifier.fillMaxWidth().aspectRatio(if (wide) 1.9f else 1f).then(focus)
        .clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)
        .focusOutline(interaction, shape).clickable(interactionSource = interaction,
            indication = mediaCardIndication(), onClick = onClick).semantics { contentDescription = title }.testTag("hub-library-$id")) {
        Icon(SpoleIcons.Library, null, Modifier.align(Alignment.Center).size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        if (image != null) MediaArtwork(image, null, Modifier.matchParentSize(), source = source)
    }
    if (LocalPersonalization.current.showLibraryCardNames) Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 6.dp).testTag("hub-library-name-$id"))
    }
}
