package app.reelstack.ui.screens

import app.reelstack.ui.components.cardSemantics
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.reelstack.R
import app.reelstack.data.model.DiscoverGenre
import app.reelstack.data.model.DiscoverGridTarget
import app.reelstack.data.model.DiscoverMedia
import app.reelstack.data.model.DiscoverPerson
import app.reelstack.data.model.DiscoverRowKind
import app.reelstack.data.model.DiscoverRowState
import app.reelstack.data.model.RequestStage
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.model.TrackedRequest
import app.reelstack.data.model.myRequestsPreview
import app.reelstack.data.model.isSeries
import app.reelstack.ui.components.MediaArtwork
import app.reelstack.ui.components.SpoleIcons
import app.reelstack.ui.components.focusBleed
import app.reelstack.ui.components.focusOutline
import app.reelstack.ui.components.focusLift
import app.reelstack.ui.components.animateFocusScale
import app.reelstack.ui.components.isTelevision
import app.reelstack.ui.components.mediaCardIndication
import app.reelstack.ui.components.steadyRemoteRows
import app.reelstack.ui.state.DiscoverUiState
import app.reelstack.ui.theme.Muted
import app.reelstack.ui.theme.ReelLayout
import app.reelstack.ui.theme.SurfaceRaised
import app.reelstack.ui.theme.Text as TextColor

data class DiscoverHubActions(
    val onTitle: (String) -> Unit,
    val onPerson: (Int) -> Unit,
    val onMyRequests: () -> Unit,
    val onRequestLine: (String) -> Unit,
    val onGrid: (DiscoverGridTarget) -> Unit,
    val onRetry: () -> Unit,
    val onSearch: () -> Unit,
    /** A television asks for the picture, year and rating of the request that has focus. */
    val onFocusRequest: (TrackedRequest) -> Unit = {},
    /** The rows are left for «Alle», a genre or your requests: where to come back to. */
    val onLeave: (app.reelstack.data.model.DiscoverReturn) -> Unit = {},
    /** The way back was taken. */
    val onReturned: () -> Unit = {},
)

/**
 * Scrolls the focused row to just under the header and keeps it there, with only its own heading
 * above it. The default on a television stops the row a third of the way down, which left a strip
 * of the row before it, cut in half, under the header.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private class RowUnderHeader(private val lead: Float) : androidx.compose.foundation.gestures.BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = offset - lead
}

/** Rows scroll sideways the usual way; only the page itself snaps a row under the header. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun WithRowSpec(spec: androidx.compose.foundation.gestures.BringIntoViewSpec, content: @Composable () -> Unit) =
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides spec, content = content)

@Composable
internal fun DiscoverRowKind.title(): String = stringResource(when (this) {
    DiscoverRowKind.TRENDING -> R.string.discover_row_trending
    DiscoverRowKind.UPCOMING_MOVIES -> R.string.discover_row_upcoming_movies
    DiscoverRowKind.UPCOMING_SERIES -> R.string.discover_row_upcoming_series
})

/**
 * The rows of Oppdag.
 *
 * On a television the title in focus owns the top of the page, and that top stays put while the rows
 * scroll under it: were it the first item of the list, it would scroll away the moment the remote
 * reached the third row, and the header exists to describe the poster the remote is on.
 */
@Composable
fun DiscoverHubContent(state: DiscoverUiState, contentPadding: PaddingValues, actions: DiscoverHubActions,
    header: @Composable () -> Unit = {}) {
    val tv = isTelevision()
    var focused by remember { mutableStateOf<DiscoverMedia?>(null) }
    // A request poster has no row data of its own; the header names it until a title has focus.
    var focusedRequest by remember { mutableStateOf<TrackedRequest?>(null) }
    val first = state.hub.rows[DiscoverRowKind.TRENDING]?.items?.firstOrNull()
    val shown = focused ?: first
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val mine = myRequestsPreview(state.trackedRequests, if (tv) 12 else 3)
    val posterWidth = (if (tv) 120.dp else 112.dp) * app.reelstack.ui.theme.LocalPersonalization.current.artworkSize.scale
    val seerr = state.connections.any { it.kind == ServiceKind.SEERR && it.baseUrl.isNotBlank() }
    val visibleRows = DiscoverRowKind.entries.filter { kind ->
        val row = state.hub.rows[kind]
        row != null && !row.failed && (row.loading || row.items.isNotEmpty())
    }
    // The remote starts on the top row's first poster, not on the search icon above it: search is
    // one press up, and a fresh page starts where the titles are. Your own requests are the top row.
    val firstPoster = remember { FocusRequester() }
    val firstPosterId = visibleRows.firstNotNullOfOrNull { state.hub.rows[it]?.items?.firstOrNull() }?.id
    val startOnRequest = tv && mine.isNotEmpty()
    val startKey = if (startOnRequest) "request:${mine.first().key}" else firstPosterId?.let { "media:$it" }
    // Coming back from «Alle», a genre or your requests, the remote goes back to the tile it left
    // from, with the rows where they were; the first poster is for a fresh visit.
    val returnTo = state.hub.returnTo
    var claimed by remember { mutableStateOf(returnTo != null) }
    var returnInterrupted by remember(returnTo) { mutableStateOf(false) }
    var returnHandled by remember(returnTo) { mutableStateOf(false) }
    val returnFocus = remember { FocusRequester() }
    fun leave(key: String) = actions.onLeave(app.reelstack.data.model.DiscoverReturn(key,
        listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset))
    LaunchedEffect(returnTo, returnInterrupted) {
        if (returnTo == null || returnHandled) return@LaunchedEffect
        if (tv && !returnInterrupted) {
            runCatching { listState.scrollToItem(returnTo.index, returnTo.offset) }
            for (attempt in 0 until 40) {
                withFrameNanos { }
                if (runCatching { returnFocus.requestFocus() }.getOrDefault(false)) break
            }
        }
        returnHandled = true
        actions.onReturned()
    }
    LaunchedEffect(tv, startKey) {
        if (!tv || claimed || startKey == null) return@LaunchedEffect
        repeat(40) {
            withFrameNanos { }
            if (runCatching { firstPoster.requestFocus() }.isSuccess) {
                claimed = true
                // Focus may land while a row above is still arriving; the page starts at its top.
                listState.scrollToItem(0)
                return@LaunchedEffect
            }
        }
    }
    val requestMedia = focusedRequest?.let { request ->
        state.hub.allMedia.firstOrNull { it.remoteId == request.mediaId && it.mediaType == request.mediaType }
    }
    val requestDetails = focusedRequest?.let { state.hub.focusDetails["seerr-${it.mediaType}-${it.mediaId}"] }
    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    val rowSpec = androidx.compose.foundation.gestures.LocalBringIntoViewSpec.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    // The focused poster sits one heading below the top of the rows: heading, its gap, a little air.
    val lead = with(density) { (26.dp * density.fontScale + 30.dp).toPx() }
    val columnSpec = remember(lead) { RowUnderHeader(lead) }
    val fade = with(density) { 16.dp.toPx() }
    Box(Modifier.fillMaxSize().onPreviewKeyEvent {
        // Fresh remote input wins over a delayed restoration of a tile still being laid out.
        if (returnTo != null && !returnHandled && it.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) returnInterrupted = true
        false
    }.testTag("discover-hub")) {
        // Only a still goes behind the page. A poster in its place stood as a narrow strip in the middle, dark on
        // either side, since a portrait picture is not cropped into a landscape frame (Loftet, 2026-11-07).
        if (tv) (if (focusedRequest != null) requestDetails?.backdropUrl ?: requestMedia?.backdropUrl
            else shown?.backdropUrl)?.let { FocusBackdrop(it) }
        Column(Modifier.fillMaxSize()) {
            if (tv) Row(Modifier.fillMaxWidth().padding(start = ReelLayout.Gutter, end = ReelLayout.Gutter, top = 20.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Top) {
                Box(Modifier.weight(1f)) {
                    val request = focusedRequest
                    if (request != null) RequestFocusHeader(request, requestDetails)
                    else if (shown != null) FocusHeader(shown, state.hub.focusDetails[shown.id])
                }
                header()
            }
            @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides
                if (tv) columnSpec else rowSpec) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("discover-hub-rows")
                // Rows pass under the header through a short fade rather than a hard edge.
                .then(if (tv) Modifier.graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(Brush.verticalGradient(0f to Color.Transparent, fade / size.height to Color.Black),
                            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                    } else Modifier),
                state = listState, verticalArrangement = Arrangement.spacedBy(if (tv) 22.dp else 24.dp),
                contentPadding = PaddingValues(top = if (!tv && app.reelstack.ui.LocalMenuCarriesAccount.current) 24.dp else 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp)) {
                if (!seerr && state.hub.rows.isEmpty()) item(key = "not-connected") {
                    app.reelstack.ui.components.QuietEmptyState(stringResource(R.string.search_not_connected),
                        icon = SpoleIcons.Search, modifier = Modifier.padding(horizontal = ReelLayout.Gutter))
                }
                if (mine.isNotEmpty()) item(key = "mine") {
                    Section(stringResource(R.string.my_requests_title), Modifier.testTag("discover-my-requests"),
                        trailing = { RowEndLink(stringResource(R.string.discover_all_count, state.trackedRequests.size),
                            "discover-my-requests-all", { leave("my-requests-all"); actions.onMyRequests() },
                            if (returnTo?.key == "my-requests-all") Modifier.focusRequester(returnFocus) else Modifier) }) {
                        if (tv) WithRowSpec(rowSpec) { LazyRow(Modifier.keepsRemoteAtRowEnd(tv), contentPadding = PaddingValues(horizontal = ReelLayout.Gutter),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            items(mine, key = { "mine-${it.key}" }) { request ->
                                RequestPoster(request, posterWidth,
                                    if (startOnRequest && request.key == mine.first().key) Modifier.focusRequester(firstPoster) else Modifier,
                                    onFocused = { focusedRequest = request; actions.onFocusRequest(request) }) { actions.onRequestLine(request.key) }
                            }
                        } } else Column(Modifier.padding(horizontal = ReelLayout.Gutter)) {
                            mine.forEachIndexed { index, request ->
                                if (index > 0) androidx.compose.material3.HorizontalDivider(color = LineDivider)
                                RequestLine(request, { actions.onRequestLine(request.key) })
                            }
                        }
                    }
                }
                visibleRows.forEach { kind ->
                    val row = state.hub.rows.getValue(kind)
                    item(key = "row-$kind") {
                        Section(kind.title(), Modifier.testTag("discover-row-$kind")) { WithRowSpec(rowSpec) {
                            LazyRow(Modifier.keepsRemoteAtRowEnd(tv), contentPadding = PaddingValues(horizontal = ReelLayout.Gutter),
                                horizontalArrangement = Arrangement.spacedBy(if (tv) 18.dp else 10.dp)) {
                                if (row.loading && row.items.isEmpty()) items(6) {
                                    Box(Modifier.width(posterWidth).aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(ReelLayout.ArtworkCorner)).background(SurfaceRaised))
                                }
                                items(row.items, key = { "$kind-${it.id}" }) { media ->
                                    PosterOnlyCard(media, { actions.onTitle(media.id) },
                                        Modifier.width(posterWidth).then(if (!startOnRequest && media.id == firstPosterId &&
                                            kind == visibleRows.first()) Modifier.focusRequester(firstPoster) else Modifier),
                                        onFocused = { focused = media; focusedRequest = null })
                                }
                                if (row.items.isNotEmpty()) item(key = "$kind-all") {
                                    RowEndTile(posterWidth, Modifier.testTag("discover-all-$kind")
                                        .then(if (returnTo?.key == "all:$kind") Modifier.focusRequester(returnFocus) else Modifier)) {
                                        leave("all:$kind"); actions.onGrid(DiscoverGridTarget.Row(kind))
                                    }
                                }
                            }
                        } }
                    }
                }
                if (state.hub.people.isNotEmpty()) item(key = "people") {
                    Section(stringResource(R.string.discover_people), Modifier.testTag("discover-people")) { WithRowSpec(rowSpec) {
                        LazyRow(Modifier.keepsRemoteAtRowEnd(tv), contentPadding = PaddingValues(horizontal = ReelLayout.Gutter), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(state.hub.people, key = { "person-${it.id}" }) { person -> PersonPortrait(person) { actions.onPerson(person.id) } }
                        }
                    } }
                }
                if (state.hub.genres.isNotEmpty()) item(key = "genres") {
                    Section(stringResource(R.string.discover_genres), Modifier.testTag("discover-genres")) { WithRowSpec(rowSpec) {
                        LazyRow(Modifier.keepsRemoteAtRowEnd(tv), contentPadding = PaddingValues(horizontal = ReelLayout.Gutter), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.hub.genres, key = { "genre-${it.mediaType}-${it.id}" }) { genre ->
                                val key = "genre:${genre.mediaType}-${genre.id}"
                                GenreCard(genre, if (returnTo?.key == key) Modifier.focusRequester(returnFocus) else Modifier) {
                                    leave(key); actions.onGrid(DiscoverGridTarget.Genre(genre))
                                }
                            }
                        }
                    } }
                }
                if (state.hub.anyFailed) item(key = "failed") {
                    Row(Modifier.padding(horizontal = ReelLayout.Gutter), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(stringResource(R.string.discover_rows_failed), color = Muted, style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f, fill = false))
                        RowEndLink(stringResource(R.string.action_retry), "discover-rows-retry", actions.onRetry)
                    }
                }
            }
            }
        }
    }
}

/**
 * A row on a television keeps the remote when right is pressed past its last poster. Without it the
 * press went on to whatever lay nearest to the right, which was «Alle 114» in the row above.
 */
private fun Modifier.keepsRemoteAtRowEnd(tv: Boolean): Modifier = if (!tv) this else this
    .focusProperties { onExit = { if (requestedFocusDirection == androidx.compose.ui.focus.FocusDirection.Right) cancelFocusChange() } }
    .focusGroup()

@Composable
private fun Section(title: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    // On a television the focused poster lifts towards its heading, so the two keep a little more air.
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (app.reelstack.ui.components.isTelevision()) 14.dp else 10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = ReelLayout.Gutter), verticalAlignment = Alignment.CenterVertically) {
            // The same quiet shelf heading as Home's and the library's on a television.
            Text(title, style = if (app.reelstack.ui.components.isTelevision()) MaterialTheme.typography.titleMedium
                else MaterialTheme.typography.titleLarge, color = TextColor, modifier = Modifier.weight(1f))
            trailing()
        }
        content()
    }
}

/** A poster and nothing else: title, year and status live in the header or on the title page. */
@Composable
internal fun PosterOnlyCard(media: DiscoverMedia, onClick: () -> Unit, modifier: Modifier = Modifier, onFocused: () -> Unit = {}) {
    val interaction = remember { MutableInteractionSource() }
    val focusedNow by interaction.collectIsFocusedAsState()
    LaunchedEffect(focusedNow) { if (focusedNow) onFocused() }
    val shape = RoundedCornerShape(ReelLayout.ArtworkCorner)
    val scale by animateFocusScale(focusedNow, false)
    // The clickable comes before the lift, so the remote measures from the poster as laid out (see focusLift).
    Box(modifier.aspectRatio(2f / 3f)
        .clickable(interactionSource = interaction, indication = mediaCardIndication(), role = Role.Button, onClick = onClick)
        .testTag("discover-poster-${media.id}")
        .cardSemantics(media.title)
        .focusLift { scale }.focusOutline(interaction, shape, artwork = true).clip(shape)
        .background(SurfaceRaised)) {
        MediaArtwork(media.artworkUrl, null, Modifier.matchParentSize(), fallbackRes = media.artworkRes, contentScale = ContentScale.Crop,
            source = ServiceKind.SEERR)
    }
}

/**
 * A poster with its name and year under it, for a television page with no header to name the poster
 * in focus: search, a row's «Alle», a title page's similar titles. Oppdag itself names it in its header.
 */
@Composable
internal fun NamedPoster(media: DiscoverMedia, onClick: () -> Unit, modifier: Modifier = Modifier,
    posterModifier: Modifier = Modifier, onFocused: () -> Unit = {}) {
    Column(modifier) {
        PosterOnlyCard(media, onClick, posterModifier.fillMaxWidth(), onFocused)
        Text(media.title, color = TextColor, style = MaterialTheme.typography.titleSmall, maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp))
        media.metadata.takeIf(String::isNotBlank)?.let {
            Text(it, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
        }
    }
}

/** On TV your requests are posters too; work in flight carries a thin line along the bottom. */
@Composable
private fun RequestPoster(request: TrackedRequest, width: Dp, modifier: Modifier = Modifier, onFocused: () -> Unit = {}, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focusedNow by interaction.collectIsFocusedAsState()
    LaunchedEffect(focusedNow) { if (focusedNow) onFocused() }
    val shape = RoundedCornerShape(ReelLayout.ArtworkCorner)
    Box(modifier.width(width).aspectRatio(2f / 3f).focusOutline(interaction, shape).clip(shape).background(SurfaceRaised)
        .clickable(interactionSource = interaction, indication = mediaCardIndication(), role = Role.Button, onClick = onClick)
        .semantics(mergeDescendants = true) { contentDescription = request.title }.testTag("my-request-${request.key}")) {
        MediaArtwork(request.artworkUrl, null, Modifier.matchParentSize(), fallbackRes = R.drawable.media_placeholder,
            contentScale = ContentScale.Crop, source = ServiceKind.SEERR)
        val percent = request.percent
        if (request.stage == RequestStage.DOWNLOADING && percent != null) {
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.Black.copy(alpha = .5f))) {
                Box(Modifier.fillMaxWidth(percent.coerceIn(0, 100) / 100f).height(3.dp).background(TextColor))
            }
        }
    }
}

@Composable
private fun RowEndTile(width: Dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(modifier.width(width).aspectRatio(2f / 3f).focusOutline(interaction, RoundedCornerShape(ReelLayout.ArtworkCorner))
        .clickable(interactionSource = interaction, indication = mediaCardIndication(), role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.discover_all), color = Muted)
            Icon(SpoleIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun RowEndLink(text: String, tag: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Row(modifier.heightIn(min = 44.dp).focusBleed(10.dp).focusOutline(interaction, CircleShape)
        .clickable(interactionSource = interaction, indication = mediaCardIndication(), role = Role.Button, onClick = onClick)
        .padding(horizontal = 16.dp).testTag(tag), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = Muted, style = MaterialTheme.typography.labelLarge)
        Icon(SpoleIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(16.dp))
    }
}

/** A face and a name: the only text under a picture on this page. */
@Composable
internal fun PersonPortrait(person: DiscoverPerson, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val size = if (isTelevision()) 96.dp else 72.dp
    Column(Modifier.width(size + 8.dp)
        .clickable(interactionSource = interaction, indication = mediaCardIndication(), role = Role.Button, onClick = onClick)
        .testTag("person-${person.id}"), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size).focusOutline(interaction, CircleShape).clip(CircleShape).background(SurfaceRaised),
            contentAlignment = Alignment.Center) {
            if (person.portraitUrl != null) MediaArtwork(person.portraitUrl, null, Modifier.matchParentSize(),
                fallbackRes = R.drawable.media_placeholder, contentScale = ContentScale.Crop, source = ServiceKind.SEERR)
            else Text(person.name.split(' ').filter(String::isNotBlank).take(2).map { it.first() }.joinToString(""), color = Muted)
        }
        Text(person.name, style = MaterialTheme.typography.labelMedium, color = TextColor, textAlign = TextAlign.Center, maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
    }
}

/** TMDB names what a person is known for in English; the common ones are said in the reader's language. */
@Composable
internal fun departmentLabel(raw: String?): String? = when (raw) {
    null -> null
    "Acting" -> stringResource(R.string.person_dept_acting)
    "Directing" -> stringResource(R.string.person_dept_directing)
    "Writing" -> stringResource(R.string.person_dept_writing)
    "Production" -> stringResource(R.string.person_dept_production)
    "Sound" -> stringResource(R.string.person_dept_sound)
    "Camera" -> stringResource(R.string.person_dept_camera)
    "Editing" -> stringResource(R.string.person_dept_editing)
    else -> raw
}

/** A person in search results: picture, name, what they are known for. */
@Composable
internal fun PersonLine(person: DiscoverPerson, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().focusBleed(12.dp).focusOutline(interaction, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp))
            .clickable(interactionSource = interaction, indication = mediaCardIndication(), role = Role.Button, onClick = onClick)
            .testTag("search-person-${person.id}").padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(SurfaceRaised), contentAlignment = Alignment.Center) {
                if (person.portraitUrl != null) MediaArtwork(person.portraitUrl, null, Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop, source = ServiceKind.SEERR)
                else Text(person.name.split(' ').filter(String::isNotBlank).take(2).map { it.first() }.joinToString(""), color = Muted)
            }
            Column(Modifier.weight(1f)) {
                Text(person.name, style = MaterialTheme.typography.titleSmall, color = TextColor)
                departmentLabel(person.role)?.let { Text(it, color = Muted, style = MaterialTheme.typography.bodySmall) }
            }
            Icon(SpoleIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(18.dp))
        }
        androidx.compose.material3.HorizontalDivider(color = LineDivider)
    }
}

@Composable
private fun GenreCard(genre: DiscoverGenre, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.width(168.dp).aspectRatio(16f / 9f).focusOutline(interaction, shape).clip(shape).background(SurfaceRaised)
        .clickable(interactionSource = interaction, indication = mediaCardIndication(), role = Role.Button, onClick = onClick)
        .testTag("genre-${genre.mediaType}-${genre.id}")) {
        genre.backdropUrl?.let { MediaArtwork(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop, source = ServiceKind.SEERR) }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(.3f to Color.Transparent, 1f to Color.Black.copy(alpha = .7f))))
        Text(genre.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
    }
}

/**
 * The focused title's picture against the top right corner, as on Home: gone where the words begin, whole where
 * there are none. Spread over the full width, the lettering in a picture could be read through the page's own.
 */
@Composable
internal fun FocusBackdrop(url: String) {
    Box(Modifier.fillMaxWidth().fillMaxHeight(.62f)) { Box(Modifier.align(Alignment.TopEnd).fillMaxWidth(.8f).fillMaxHeight()
        .testTag("discover-focus-backdrop")) {
        MediaArtwork(url, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop,
            source = ServiceKind.SEERR)
        val ground = MaterialTheme.colorScheme.background
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to ground, .18f to ground.copy(alpha = .9f),
            .42f to ground.copy(alpha = .62f), .74f to Color.Transparent)))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(.4f to Color.Transparent, 1f to ground)))
    } }
}

/**
 * Two lines for whatever has focus: the name, then year · rating · kind · status. The synopsis and the
 * long facts are on the title page; here they made the header taller and shorter from one poster to
 * the next. Both lines have a fixed line height, so a star or another fallback glyph cannot move
 * the rows below.
 */
@Composable
private fun FocusHeader(media: DiscoverMedia, details: app.reelstack.data.model.FocusDetails?) {
    val year = media.metadata.takeIf { it.matches(YEAR) } ?: media.facts.firstOrNull { it.matches(YEAR) }
    val rating = media.facts.firstOrNull { it.startsWith("★") } ?: details?.facts?.firstOrNull { it.startsWith("★") }
    HeaderLines(media.title, listOfNotNull(year, rating,
        stringResource(app.reelstack.ui.components.mediaKindRes(if (media.isSeries) "Series" else "Movie")),
        app.reelstack.localization.localizedSeerrStatus(media.seerrStatus, media.inLibrary, media.requested)))
}

/** The same two lines for one of your requests: its name, then year · rating · where it is. */
@Composable
private fun RequestFocusHeader(request: TrackedRequest, details: app.reelstack.data.model.FocusDetails?) {
    val facts = details?.facts.orEmpty()
    HeaderLines(request.title, listOfNotNull(facts.firstOrNull { it.matches(YEAR) }, facts.firstOrNull { it.startsWith("★") },
        requestLineStatus(request)))
}

private val YEAR = Regex("\\d{4}")

@Composable
private fun HeaderLines(title: String, facts: List<String>) {
    val steady = androidx.compose.ui.text.style.LineHeightStyle(
        alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
        trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.None)
    Column(Modifier.fillMaxWidth(.62f).testTag("discover-focus-header"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = TextColor, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.headlineMedium.copy(lineHeight = 40.sp, lineHeightStyle = steady))
        Text(facts.filter(String::isNotBlank).distinct().joinToString("  ·  "), color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp, lineHeightStyle = steady))
    }
}

/** Everything in one row or one genre, a page at a time, as posters. */
@Composable
fun DiscoverGridContent(title: String, row: DiscoverRowState, contentPadding: PaddingValues, onTitle: (String) -> Unit,
    onMore: () -> Unit, onBack: () -> Unit) {
    val grid = rememberLazyGridState()
    val tv = isTelevision()
    // On a television the link that opened the grid is gone, so the remote is put on the first poster.
    val first = remember { FocusRequester() }
    val firstId = row.items.firstOrNull()?.id
    var claimed by remember { mutableStateOf(false) }
    LaunchedEffect(tv, firstId) {
        if (!tv || claimed || firstId == null) return@LaunchedEffect
        repeat(40) {
            withFrameNanos { }
            if (runCatching { first.requestFocus() }.isSuccess) { claimed = true; return@LaunchedEffect }
        }
    }
    // The picture of the poster in focus behind the page, as on Oppdag.
    var focused by remember { mutableStateOf<DiscoverMedia?>(null) }
    focused?.backdropUrl?.takeIf { tv }?.let { FocusBackdrop(it) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(posterCell()), state = grid,
        contentPadding = PaddingValues(start = ReelLayout.Gutter, end = ReelLayout.Gutter, top = 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().steadyRemoteRows(grid).testTag("discover-grid-all")) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val backInteraction = remember { MutableInteractionSource() }
                IconButton(onClick = onBack, interactionSource = backInteraction,
                    modifier = Modifier.size(48.dp).focusOutline(backInteraction, CircleShape).testTag("discover-grid-back")) {
                    Icon(SpoleIcons.ArrowBack, stringResource(R.string.action_back))
                }
                Text(title, style = MaterialTheme.typography.headlineSmall, color = TextColor)
            }
        }
        items(row.items.size, key = { row.items[it].id }) { index ->
            val media = row.items[index]
            if (index >= row.items.size - 6) LaunchedEffect(row.items.size) { onMore() }
            if (tv) NamedPoster(media, { onTitle(media.id) },
                posterModifier = if (media.id == firstId) Modifier.focusRequester(first) else Modifier, onFocused = { focused = media })
            else PosterOnlyCard(media, { onTitle(media.id) }, if (media.id == firstId) Modifier.focusRequester(first) else Modifier,
                onFocused = { focused = media })
        }
        if (row.loading) items(6, key = { "grid-loading-$it" }) {
            Box(Modifier.aspectRatio(2f / 3f).clip(RoundedCornerShape(ReelLayout.ArtworkCorner)).background(SurfaceRaised))
        }
        if (row.failed) item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.discover_rows_failed), color = Muted, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f, fill = false))
                RowEndLink(stringResource(R.string.action_retry), "discover-grid-retry", onMore)
            }
        }
    }
}
