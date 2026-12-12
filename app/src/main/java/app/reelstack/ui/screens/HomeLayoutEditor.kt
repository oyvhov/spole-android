package app.reelstack.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.reelstack.R
import app.reelstack.data.model.HOME_MEDIA_SOURCES
import app.reelstack.data.model.HomeLayout
import app.reelstack.data.model.HomeLibraryChoice
import app.reelstack.data.model.HomeRowKey
import app.reelstack.data.model.HomeRowKind
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.model.homeRowFormat
import app.reelstack.data.network.RemoteLibraryView
import app.reelstack.data.repository.AppPreferencesRepository
import app.reelstack.ui.ReelstackUiState
import app.reelstack.ui.components.*
import app.reelstack.ui.theme.LocalPersonalization

/** What the Home editor can change. Defaults do nothing, so a screen test can leave it out. */
class HomeEditorActions(
    val onLayoutChange: (HomeLayout) -> Unit = {},
    val onLibrariesChange: (ServiceKind, HomeLibraryChoice) -> Unit = { _, _ -> },
    val onLoadLibraries: () -> Unit = {},
)

/** The rows the editor lists: shared rows always, a server's rows once it has an address. */
internal fun editableHomeRows(state: ReelstackUiState): List<HomeRowKey> {
    val sources = state.homeMediaSources.ifEmpty { if (state.configuredCount == 0) HOME_MEDIA_SOURCES else emptyList() }
    // A shelf's row is listed while the shelf has one today; the order remembers the others.
    val shelfRows = state.homeShelfRows.toSet()
    return state.effectiveHomeLayout.order.filter { (it.source == null || it.source in sources) && (it.shelf == null || it in shelfRows) }
}

/** The single entry in settings for everything about which rows Home shows. */
@Composable
internal fun HomeLayoutSetting(state: ReelstackUiState, actions: HomeEditorActions) {
    var open by rememberSaveable { mutableStateOf(false) }
    val layout = state.effectiveHomeLayout
    val rows = editableHomeRows(state)
    SettingsActionRow(stringResource(R.string.home_layout_title),
        stringResource(R.string.home_layout_summary, rows.count(layout::isVisible), rows.size), "home-layout-open", SpoleIcons.Home) {
        open = true
        actions.onLoadLibraries()
    }
    if (open) HomeLayoutEditor(state, actions) { open = false }
}

private const val FILTER_ALL = "ALL"
private const val FILTER_OTHER = "OTHER"

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomeLayoutEditor(state: ReelstackUiState, actions: HomeEditorActions, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferencesRepository(context.applicationContext) }
    val options = LocalPersonalization.current
    val layout = state.effectiveHomeLayout
    val all = editableHomeRows(state)
    val sources = all.mapNotNull { it.source }.distinct()
    var filter by rememberSaveable { mutableStateOf(FILTER_ALL) }
    val shown = all.filter { row ->
        when (filter) {
            FILTER_ALL -> true
            FILTER_OTHER -> row.source == null
            else -> row.source?.name == filter
        }
    }
    val selectedSource = sources.firstOrNull { it.name == filter }
    var detailRow by remember { mutableStateOf<HomeRowKey?>(null) }
    val shelfActions = app.reelstack.ui.components.LocalSmartShelfActions.current
    // Home has a feature only on a television or a tablet-sized window, and the search line only on
    // a phone, so each switch is offered only where it changes something.
    val largeCanvas = isTelevision() || windowLayoutPolicy().useTabletCanvas
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = 720.dp).fillMaxWidth(.94f).fillMaxHeight(.92f).testTag("home-layout-editor"),
            shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.home_layout_title), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.home_layout_intro), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("home-layout-filters")) {
                    val chips = buildList {
                        add(FILTER_ALL to stringResource(R.string.home_layout_filter_all))
                        sources.forEach { add(it.name to it.displayName) }
                        if (all.any { it.source == null }) add(FILTER_OTHER to stringResource(R.string.home_layout_filter_other))
                    }
                    chips.forEach { (value, label) ->
                        FilterChip(selected = filter == value, onClick = { filter = value }, label = { Text(label) },
                            leadingIcon = sources.firstOrNull { it.name == value }?.let { kind ->
                                { ServiceLogo(kind, null, Modifier.size(16.dp)) }
                            },
                            modifier = Modifier.heightIn(min = 48.dp).focusRing(FilterChipDefaults.shape)
                                .testTag("home-layout-filter-$value"))
                    }
                }
                if (selectedSource != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpoleSecondaryButton(onClick = { actions.onLayoutChange(layout.withSourceVisible(selectedSource, true)) },
                        modifier = Modifier.testTag("home-layout-show-source")) {
                        Text(stringResource(R.string.home_layout_show_all_from, selectedSource.displayName))
                    }
                    SpoleSecondaryButton(onClick = { actions.onLayoutChange(layout.withSourceVisible(selectedSource, false)) },
                        modifier = Modifier.testTag("home-layout-hide-source")) {
                        Text(stringResource(R.string.home_layout_hide_all_from, selectedSource.displayName))
                    }
                }
                val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                FocusClearOfSoftEdges {
                LazyColumn(Modifier.weight(1f).fillMaxWidth().softScrollEdges(listState).testTag("home-layout-list"), state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // The feature sits above every row, so it leads the list; it has no place to move to.
                    if (largeCanvas && filter == FILTER_ALL) item(key = "home-layout-feature") {
                        SettingsToggleRow(stringResource(R.string.refine_group_hero), stringResource(R.string.settings_tv_hero_hint),
                            options.showHero, "home-layout-feature") { preferences.personalization = options.copy(showHero = it) }
                    }
                    itemsIndexed(shown, key = { _, row -> row.id }) { index, row ->
                        // Two arrows per row. Moving a row to an end disables the arrow that moved
                        // it; focus goes to the other arrow first, or Compose's own recovery would
                        // throw it somewhere else on a TV. Items are keyed, so these move with it.
                        val focus = remember(row.id) { listOf(FocusRequester(), FocusRequester()) }
                        val insideContinue = row.kind == HomeRowKind.NEXT_UP && options.combineContinueWatching &&
                            layout.isVisible(HomeRowKey(HomeRowKind.CONTINUE_WATCHING, row.source))
                        val shelfName = row.shelf?.let { id -> app.reelstack.data.model.mergedSmartShelves(state.smartShelves)
                            .firstOrNull { it.id == id } }?.let { app.reelstack.ui.components.smartShelfName(it) }
                        HomeLayoutRow(
                            row = row,
                            title = shelfName ?: homeRowKindTitle(row.kind),
                            visible = layout.isVisible(row),
                            note = if (insideContinue) stringResource(R.string.home_layout_in_continue,
                                "«${stringResource(R.string.home_continue)}»") else null,
                            libraries = when {
                                row.kind.usesLibraries && row.source != null ->
                                    librarySummary(row, state.homeLibraries[row.source], state.homeLibraryViews[row.source])
                                // A shelf's row has no libraries to choose; its card format is the one thing to set.
                                row.shelf != null -> stringResource(R.string.library_art) + ": " + stringResource(when (
                                    homeRowFormat(options.homeRowFormats, row.id)) {
                                    "POSTER" -> R.string.library_art_poster
                                    "THUMB" -> R.string.library_art_thumb
                                    else -> R.string.library_art_auto
                                })
                                else -> null
                            },
                            canMoveUp = index > 0,
                            canMoveDown = index < shown.lastIndex,
                            upFocus = focus[0],
                            downFocus = focus[1],
                            onVisibleChange = { actions.onLayoutChange(layout.withVisible(row, it)) },
                            onMove = { direction ->
                                val destination = index + direction
                                focus[arrowAfterMove(destination, shown.lastIndex, direction)].requestFocus()
                                actions.onLayoutChange(layout.moved(row, direction, shown))
                            },
                            onOpen = { detailRow = row },
                        )
                    }
                    // Shelves put themselves on Home from their own builder; this is the way to it from here.
                    if (shelfActions != null && filter == FILTER_ALL && state.homeMediaSources.isNotEmpty()) item(key = "home-layout-shelves") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            SettingsGroup(stringResource(R.string.smart_shelves_title))
                            Text(stringResource(R.string.smart_shelves_home_hint), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            SpoleSecondaryButton(onClick = { onDismiss(); shelfActions.edit() },
                                modifier = Modifier.testTag("home-layout-new-shelf")) {
                                Icon(SpoleIcons.Add, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.smart_shelf_new))
                            }
                        }
                    }
                    item(key = "home-layout-options") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            SettingsGroup(stringResource(R.string.home_layout_options))
                            if (!largeCanvas) SettingsToggleRow(stringResource(R.string.home_search_bar),
                                stringResource(R.string.home_search_bar_hint), options.showHomeSearchBar, "home-search-bar") {
                                preferences.personalization = options.copy(showHomeSearchBar = it)
                            }
                            SettingsToggleRow(stringResource(R.string.tv_combine_continue), stringResource(R.string.watching_order_hint),
                                options.combineContinueWatching, "home-layout-combine") {
                                preferences.personalization = options.copy(combineContinueWatching = it)
                            }
                        }
                    }
                }
                }
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // A Material button shows no focus of its own on a television; these two are the
                    // last stop of the list, so a remote has to be able to see when it is on them.
                    val resetInteraction = remember { MutableInteractionSource() }
                    val doneInteraction = remember { MutableInteractionSource() }
                    TextButton(onClick = { actions.onLayoutChange(HomeLayout.DEFAULT) }, interactionSource = resetInteraction,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                        modifier = Modifier.heightIn(min = 48.dp).focusOutline(resetInteraction, CircleShape).testTag("home-layout-reset")) {
                        Text(stringResource(R.string.home_layout_reset))
                    }
                    Button(onClick = onDismiss, interactionSource = doneInteraction,
                        modifier = Modifier.heightIn(min = 48.dp).focusOutline(doneInteraction, CircleShape).testTag("home-layout-done")) {
                        Text(stringResource(R.string.home_order_done))
                    }
                }
            }
        }
    }
    detailRow?.let { row ->
        HomeRowDetailDialog(row, state, actions, onFormat = { format ->
            preferences.personalization = options.copy(homeRowFormats = options.homeRowFormats + (row.id to format))
        }) { detailRow = null }
    }
}

/** One row of the editor: what it is and where it comes from, its switch, its libraries and its place. */
@Composable
private fun HomeLayoutRow(
    row: HomeRowKey,
    title: String,
    visible: Boolean,
    note: String?,
    libraries: String?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    upFocus: FocusRequester,
    downFocus: FocusRequester,
    onVisibleChange: (Boolean) -> Unit,
    onMove: (Int) -> Unit,
    onOpen: () -> Unit,
) {
    val subtitle = listOfNotNull(
        row.source?.displayName ?: stringResource(R.string.home_layout_shared),
        stringResource(R.string.home_layout_hidden).takeIf { !visible },
        note,
    ).joinToString(" · ")
    val source = row.source
    val logo: (@Composable () -> Unit)? = if (source == null) null else { { ServiceLogo(source, null, Modifier.size(20.dp)) } }
    val librariesButton: (@Composable RowScope.() -> Unit)? = if (libraries == null) null else { {
        val openInteraction = remember { MutableInteractionSource() }
        TextButton(onClick = onOpen, interactionSource = openInteraction,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.weight(1f, fill = false).heightIn(min = 48.dp).focusOutline(openInteraction, CircleShape)
                .testTag("home-layout-libraries-${row.id}")) {
            Icon(SpoleIcons.Tune, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(libraries, style = MaterialTheme.typography.labelLarge)
        }
    } }
    LayoutEditorRow(
        prefix = "home-layout", id = row.id, title = title, subtitle = subtitle, visible = visible,
        canMoveUp = canMoveUp, canMoveDown = canMoveDown, upFocus = upFocus, downFocus = downFocus,
        onVisibleChange = onVisibleChange, onMove = onMove,
        moveLabel = listOfNotNull(title, row.source?.displayName).joinToString(" · "),
        leading = logo,
        options = librariesButton,
    )
}

/** The libraries one server offers for [kind]: those whose collection type can fill it. */
internal fun libraryOptions(kind: HomeRowKind, views: List<RemoteLibraryView>): List<RemoteLibraryView> =
    views.filter { kind.accepts(it.collectionType) }

@Composable
private fun librarySummary(row: HomeRowKey, choice: HomeLibraryChoice?, views: List<RemoteLibraryView>?): String {
    val included = choice?.included?.get(row.kind) ?: return stringResource(R.string.home_layout_libraries_all)
    if (views == null) return pluralStringResource(R.plurals.home_layout_libraries_chosen, included.size, included.size)
    val offered = libraryOptions(row.kind, views)
    val chosen = offered.count { it.id in included }
    return if (chosen == 0) stringResource(R.string.home_layout_libraries_none)
    else stringResource(R.string.home_layout_libraries_some, chosen, offered.size)
}

/** The libraries that feed one row, and the card format it uses. */
@Composable
private fun HomeRowDetailDialog(
    row: HomeRowKey,
    state: ReelstackUiState,
    actions: HomeEditorActions,
    onFormat: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val source = row.source ?: return
    val shelfName = row.shelf?.let { id -> app.reelstack.data.model.mergedSmartShelves(state.smartShelves)
        .firstOrNull { it.id == id } }?.let { app.reelstack.ui.components.smartShelfName(it) }
    val title = "${shelfName ?: homeRowKindTitle(row.kind)} · ${source.displayName}"
    val options = LocalPersonalization.current
    val choice = state.homeLibraries[source] ?: HomeLibraryChoice()
    val included = choice.included[row.kind]
    val views = state.homeLibraryViews[source]
    SpoleChoiceDialog(stringResource(R.string.home_layout_row_settings, title), onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).testTag("home-layout-detail"),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (row.kind.usesLibraries) Text(stringResource(R.string.home_layout_libraries_hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp))
            val offered = views?.let { libraryOptions(row.kind, it) }
            if (row.kind.usesLibraries) when {
                views == null && state.homeLibraryViewsLoading -> Column(Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(R.string.home_layout_libraries_loading), style = MaterialTheme.typography.bodyMedium)
                }
                views == null -> Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.home_layout_libraries_failed, source.displayName))
                    SpoleSecondaryButton(onClick = actions.onLoadLibraries, modifier = Modifier.testTag("home-layout-libraries-retry")) {
                        Text(stringResource(R.string.home_layout_retry))
                    }
                }
                offered.isNullOrEmpty() -> Text(stringResource(R.string.home_layout_libraries_empty, source.displayName),
                    modifier = Modifier.padding(12.dp))
                else -> {
                    val ids = offered.mapTo(linkedSetOf()) { it.id }
                    SettingsToggleRow(stringResource(R.string.home_layout_libraries_all), "", included == null,
                        "home-layout-library-all") { everything ->
                        actions.onLibrariesChange(source, choice.with(row.kind, if (everything) null else ids))
                    }
                    offered.forEach { view ->
                        SettingsToggleRow(view.name, "", included?.contains(view.id) ?: true, "home-layout-library-${view.id}") { on ->
                            val base = (included ?: ids).intersect(ids)
                            val next = if (on) base + view.id else base - view.id
                            // Every library ticked is the same as "all", which also takes in a
                            // library the server gets later.
                            actions.onLibrariesChange(source, choice.with(row.kind, next.takeUnless { it == ids }))
                        }
                    }
                }
            }
            if (row.kind in setOf(HomeRowKind.CONTINUE_WATCHING, HomeRowKind.NEXT_UP, HomeRowKind.FAVOURITES,
                    HomeRowKind.NEW_MOVIES, HomeRowKind.NEW_SERIES, HomeRowKind.SMART_SHELF)) {
                ThemeChoice(stringResource(R.string.library_art), homeRowFormat(options.homeRowFormats, row.id) ?: "AUTO",
                    listOf("AUTO", "POSTER", "THUMB"), "row-format-${row.id}", {
                        stringResource(when (it) {
                            "POSTER" -> R.string.library_art_poster
                            "THUMB" -> R.string.library_art_thumb
                            else -> R.string.library_art_auto
                        })
                    }, onChange = onFormat)
            }
        }
    }
}

@Composable
internal fun homeRowKindTitle(kind: HomeRowKind): String = stringResource(when (kind) {
    HomeRowKind.CONTINUE_WATCHING -> R.string.home_continue
    HomeRowKind.NOW_PLAYING -> R.string.home_now_playing
    HomeRowKind.NEXT_UP -> R.string.tv_next_up
    HomeRowKind.FAVOURITES -> R.string.home_favourites
    HomeRowKind.NEW_MOVIES -> R.string.home_new_movies
    HomeRowKind.NEW_SERIES -> R.string.home_new_episodes
    HomeRowKind.RECOMMENDATIONS -> R.string.home_recommendations
    HomeRowKind.RECENT_RELEASES -> R.string.home_recent_releases
    HomeRowKind.UPCOMING -> R.string.home_upcoming
    HomeRowKind.SMART_SHELF -> R.string.smart_shelves_title
    HomeRowKind.JULEKALENDER -> R.string.julekalender_todays_doors
})
