package app.reelstack.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.reelstack.R
import app.reelstack.data.model.LibraryIcon
import app.reelstack.data.model.shelfId
import app.reelstack.data.model.touchMenu
import app.reelstack.ui.components.focusOutline
import app.reelstack.ui.components.shelfIcon
import app.reelstack.ui.components.vector
import app.reelstack.ui.theme.SpoleMotion
import app.reelstack.ui.theme.motionTween

@Composable
internal fun AppSidebarSlot(
    expanded: Boolean,
    hidden: Boolean = false,
    content: @Composable () -> Unit,
) {
    // Commit the page width once. The rail reveals/clips above it instead of resizing every
    // poster, gradient and lazy grid on every animation frame.
    Box(Modifier.width(if (hidden) 0.dp else if (expanded) 200.dp else 80.dp).fillMaxHeight().zIndex(1f).testTag("sidebar-slot")) {
        Box(Modifier.wrapContentWidth(Alignment.Start, unbounded = true)) { content() }
    }
}

/** Dims the page behind the expanded television menu. */
@Composable
internal fun RailScrim(visible: Boolean, modifier: Modifier = Modifier) {
    // The expanded television menu is drawn over the page, so what it covers read as cut mid-word beside it.
    // Dimming the page, as a navigation drawer does, makes the menu the one thing to read. The scrim is
    // neither focusable nor clickable: it only paints, and goes once it has faded out.
    val dim by animateFloatAsState(if (visible) .5f else 0f, motionTween(SpoleMotion.ChangeMs), label = "rail-scrim")
    if (dim > 0f) Box(modifier.testTag("rail-scrim").drawBehind {
        drawRect(androidx.compose.ui.graphics.Color.Black.copy(alpha = dim))
    })
}

@Composable
internal fun AppNavigationRail(
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit,
    expanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit = {},
    onFocusWithin: (Boolean) -> Unit = {},
    shortcuts: List<Pair<String, String>> = emptyList(),
    libraryIcons: Map<String, LibraryIcon> = emptyMap(),
    selectedLibraryId: String? = null,
    onLibrarySelect: (String) -> Unit = {},
    isKidMode: Boolean = false,
    modifier: Modifier = Modifier,
    compactTouch: Boolean = false,
    smartShelves: List<app.reelstack.data.model.SmartShelf> = emptyList(),
    /** The menu carries search, as its first row. Null where the page has its own. */
    onSearch: (() -> Unit)? = null,
    /** Who is watching, at the foot of the menu. Null where the page shows the circle itself. */
    profile: RailProfile? = null,
) {
    if (compactTouch) {
        AppCompactTouchNavigation(selectedTab, onSelect, isKidMode, modifier)
        return
    }
    val selectedFocus = remember { FocusRequester() }
    val width by animateDpAsState(
        if (expanded) 200.dp else 80.dp, motionTween(SpoleMotion.ChangeMs), label = "sidebar-width")
    val labelAlpha by animateFloatAsState(
        if (expanded) 1f else 0f, motionTween(SpoleMotion.FocusMs), label = "sidebar-labels")
    val tv = (LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK) ==
        android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
    val toggleLabel = stringResource(if (expanded) R.string.sidebar_collapse else R.string.sidebar_expand)
    val brandInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    // A television's collapsed menu stands straight on the page: a column in another grey cut every page in
    // two. The panel comes with the labels, when the menu opens over the page.
    val panel = app.reelstack.ui.theme.Surface
    // A television menu that also carries search and the profile has two rows more than it had. With a season's
    // shelf and two pinned libraries that was one row too many for 540 dp, and the row that fell under the edge
    // was Settings. So Settings stands fixed above the profile, never scrolled away, and the rows stand a little
    // closer: nine of them fit, and with more libraries it is the libraries that scroll.
    val carriesAccount = profile != null
    val rowGap = if (tv && carriesAccount) 2.dp else if (tv || carriesAccount) 4.dp else 8.dp
    Box(modifier.width(width).fillMaxHeight().clip(RoundedCornerShape(0.dp))
        .testTag("side-navigation").then(if (tv) Modifier.drawBehind { drawRect(panel, alpha = labelAlpha) }
            // A tablet's menu pushes the page instead of lying over it, so it can stand on the page's own ground
            // open as well as closed: no second grey, no line down the screen.
            else Modifier)) {
        // Where the controls end, measured from the rail's own top, so the season's scene starts below them.
        var railTop by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        var controlsEnd by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        app.reelstack.ui.components.SeasonalBackdrop(Modifier.matchParentSize()
            .then(if (tv) Modifier.graphicsLayer { alpha = labelAlpha } else Modifier)
            .onGloballyPositioned { railTop = it.positionInWindow().y }, menu = true, menuClearAbove = { controlsEnd - railTop })
        Column(Modifier.wrapContentWidth(Alignment.Start, unbounded = true).requiredWidth(200.dp).fillMaxHeight()
            .onFocusChanged { if (tv) onFocusWithin(it.hasFocus) }
            .focusProperties { onEnter = { if (tv) selectedFocus.requestFocus() } }.focusGroup()
            .padding(horizontal = 12.dp, vertical = if (tv && carriesAccount) 20.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(rowGap)) {
            Row(Modifier.fillMaxWidth().heightIn(min = if (tv && carriesAccount) 40.dp else if (tv) 48.dp else 58.dp).then(if (!tv) Modifier
                .testTag("sidebar-toggle").semantics { contentDescription = toggleLabel }
                .clip(RoundedCornerShape(16.dp))
                .focusOutline(brandInteraction, RoundedCornerShape(16.dp))
                .clickable(interactionSource = brandInteraction, indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button, onClick = { onExpandedChange(!expanded) }) else Modifier)
                .padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                app.reelstack.ui.components.SpoleBrandMark(Modifier.size(28.dp).testTag("sidebar-brand"))
                androidx.compose.material3.Text(app.reelstack.ui.theme.LocalPersonalization.current.appLabel,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp)
                        .graphicsLayer { alpha = labelAlpha }.clearAndSetSemantics {})
            }
            // Downloads have no television or kid-mode presentation, and join the menu only on request.
            val menu = app.reelstack.ui.theme.LocalPersonalization.current.touchMenu(television = tv, kidMode = isKidMode)
            // During a season its shelf joins the library shortcuts, first among them. On a
            // television this is the way in: Home there opens on artwork, not on the greeting.
            val season = app.reelstack.ui.components.touchSeason()
            val seasonId = season.takeIf { it != app.reelstack.data.model.Season.NONE }?.shelfId()
            // Smart shelves the owner put in the menu, while their period runs; never the season's twice.
            val shelfRows = smartShelves.filter { it.pathId != seasonId }
            val pinned = shortcuts.map { it.first } + listOfNotNull(seasonId) + shelfRows.map { it.pathId }
            // Home and the brand are fixed anchors. Only the remaining destinations scroll, so
            // focusing a low library shortcut cannot leave a clipped logo or Home sliver behind.
            // Search is a place of its own, one step from every page, not an icon in a corner of some of them. It is
            // the one row that is not a page, so it stands first, with a line under it (GS-6 in GLOBALT_SOK_PLAN.md).
            if (onSearch != null) {
                NavigationControl(stringResource(R.string.tv_menu_search),
                    app.reelstack.ui.components.SpoleIcons.Search, false, onSearch, labelAlpha, Role.Button,
                    Modifier.width(width - 24.dp).testTag("wide-search"), compact = tv)
                val line = app.reelstack.ui.theme.Divider
                Box(Modifier.width(width - 24.dp).padding(horizontal = 16.dp, vertical = 2.dp).height(1.dp)
                    .drawBehind { drawRect(line) })
            }
            val home = tabs.first { it.tab == AppTab.HOME }
            NavigationControl(stringResource(home.label), home.icon, selectedTab == AppTab.HOME,
                { onSelect(AppTab.HOME) }, labelAlpha, Role.Tab, Modifier.width(width - 24.dp)
                    .then(if (selectedTab == AppTab.HOME) Modifier.focusRequester(selectedFocus) else Modifier)
                    .testTag("wide-tab-HOME"), compact = tv)
            var destinationViewport by remember { mutableStateOf(Rect.Zero) }
            Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(0.dp))
                .onGloballyPositioned {
                    val origin = it.positionInWindow()
                    destinationViewport = Rect(origin.x, origin.y, origin.x + it.size.width, origin.y + it.size.height)
                }
                .verticalScroll(rememberScrollState()).testTag("sidebar-destinations"),
                verticalArrangement = Arrangement.spacedBy(rowGap)) {
            menu
                .filterNot { it == AppTab.HOME.name || isKidMode && it == AppTab.SETTINGS.name }
                .mapNotNull { name -> tabs.find { it.tab.name == name } }.forEach { item ->
                    if (item.tab == AppTab.SETTINGS && seasonId != null) NavigationControl(
                        stringResource(if (season == app.reelstack.data.model.Season.CHRISTMAS) R.string.theme_season_christmas
                            else R.string.theme_season_halloween),
                        season.shelfIcon(), selectedLibraryId == seasonId,
                        { onLibrarySelect(seasonId) }, labelAlpha, Role.Tab, Modifier.width(width - 24.dp)
                            .drawWholeSidebarRow(tv) { destinationViewport }
                            .then(if (selectedLibraryId == seasonId) Modifier.focusRequester(selectedFocus) else Modifier)
                            .testTag("wide-season-$season"), compact = tv)
                    if (item.tab == AppTab.SETTINGS) shelfRows.forEach { shelf ->
                        NavigationControl(app.reelstack.ui.components.smartShelfName(shelf), shelf.icon.vector(),
                            selectedLibraryId == shelf.pathId, { onLibrarySelect(shelf.pathId) }, labelAlpha, Role.Tab,
                            Modifier.width(width - 24.dp).drawWholeSidebarRow(tv) { destinationViewport }
                                .then(if (selectedLibraryId == shelf.pathId) Modifier.focusRequester(selectedFocus) else Modifier)
                                .testTag("wide-shelf-${shelf.id}"), compact = tv)
                    }
                    if (item.tab == AppTab.SETTINGS) shortcuts.forEach { (id, name) ->
                        NavigationControl(name, (libraryIcons[id] ?: LibraryIcon.LIBRARY).vector(), selectedLibraryId == id,
                            { onLibrarySelect(id) }, labelAlpha, Role.Tab, Modifier.width(width - 24.dp)
                                .drawWholeSidebarRow(tv) { destinationViewport }
                                .then(if (selectedLibraryId == id) Modifier.focusRequester(selectedFocus) else Modifier).testTag("wide-library-$id"), compact = tv)
                    }
                    if (!(carriesAccount && item.tab == AppTab.SETTINGS)) NavigationControl(stringResource(item.label), item.icon, selectedTab == item.tab &&
                        (item.tab != AppTab.LIBRARY || selectedLibraryId !in pinned),
                        { onSelect(item.tab) }, labelAlpha, Role.Tab, Modifier.width(width - 24.dp)
                            .drawWholeSidebarRow(tv) { destinationViewport }
                            .then(if (selectedTab == item.tab && (item.tab != AppTab.LIBRARY || selectedLibraryId !in pinned))
                                Modifier.focusRequester(selectedFocus) else Modifier).testTag("wide-tab-${item.tab.name}"), compact = tv)
                }
            if (!carriesAccount) Spacer(Modifier.height(0.dp).onGloballyPositioned { controlsEnd = it.positionInWindow().y })
            }
            if (carriesAccount && !isKidMode && AppTab.SETTINGS.name in menu) tabs.find { it.tab == AppTab.SETTINGS }?.let { item ->
                NavigationControl(stringResource(item.label), item.icon, selectedTab == AppTab.SETTINGS,
                    { onSelect(AppTab.SETTINGS) }, labelAlpha, Role.Tab, Modifier.width(width - 24.dp)
                        .then(if (selectedTab == AppTab.SETTINGS) Modifier.focusRequester(selectedFocus) else Modifier)
                        .testTag("wide-tab-SETTINGS"), compact = tv)
            }
            if (profile != null) NavigationControl(profile.name, app.reelstack.ui.components.SpoleIcons.Person, false,
                profile.onClick, labelAlpha, Role.Button, Modifier.width(width - 24.dp).testTag("wide-profile")
                    // The season's scene starts under the last control, and here that is this row, not the end of the list.
                    .then(if (carriesAccount) Modifier.onGloballyPositioned { controlsEnd = it.positionInWindow().y + it.size.height } else Modifier),
                compact = tv, leading = profile.picture)
        }
    }
}

/**
 * How wide the side menu stands where the profile menu is opened from its last row, so the profile menu unfolds
 * beside that row. Null where it is opened from the circle in the top-right corner.
 */
internal val LocalProfileMenuAtSide = androidx.compose.runtime.compositionLocalOf<androidx.compose.ui.unit.Dp?> { null }

/** Who is watching, as the menu's last row: [picture] in the icon's place, [name] beside it when the menu is open. */
internal class RailProfile(
    val name: String,
    val picture: @Composable () -> Unit,
    val onClick: () -> Unit,
)

/**
 * A remote scroll may leave the preceding destination partly behind the viewport edge.
 * Do not paint a detached icon fragment there. Keep the real focus/scroll node intact:
 * focusing that row still brings its whole bounds into view before it is painted again.
 */
@Composable
private fun Modifier.drawWholeSidebarRow(enabled: Boolean, viewport: () -> Rect): Modifier {
    if (!enabled) return this
    var row by remember { mutableStateOf(Rect.Zero) }
    return onGloballyPositioned {
        val origin = it.positionInWindow()
        row = Rect(origin.x, origin.y, origin.x + it.size.width, origin.y + it.size.height)
    }.drawWithContent {
        val port = viewport()
        // A row taller than the entire viewport cannot be revealed in full. Preserve the normal
        // clipped presentation in that exceptional window rather than hiding every destination.
        if (port.isEmpty || row.isEmpty || row.height > port.height ||
            row.top >= port.top - .5f && row.bottom <= port.bottom + .5f) drawContent()
    }
}

/** Keep the same focusable nodes and icon positions in both sizes. Only labels fade and clip. */
@Composable
internal fun AppCompactTouchNavigation(
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit,
    isKidMode: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val menu = app.reelstack.ui.theme.LocalPersonalization.current.touchMenu(television = false, kidMode = isKidMode)
    Column(modifier.width(80.dp).fillMaxHeight().background(app.reelstack.ui.theme.Surface)
        .padding(horizontal = 8.dp, vertical = 4.dp).testTag("compact-touch-navigation")) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            menu.filter { it != "SETTINGS" }.forEach { name ->
                val item = tabs.first { it.tab.name == name }
                NavigationControl(stringResource(item.label), item.icon, selectedTab == item.tab,
                    { onSelect(item.tab) }, 0f, Role.Tab, Modifier.testTag("compact-tab-$name"))
            }
        }
        if (!isKidMode) {
            val settings = tabs.first { it.tab == AppTab.SETTINGS }
            NavigationControl(stringResource(settings.label), settings.icon, selectedTab == AppTab.SETTINGS,
                { onSelect(AppTab.SETTINGS) }, 0f, Role.Tab, Modifier.testTag("compact-tab-SETTINGS"))
        }
    }
}
