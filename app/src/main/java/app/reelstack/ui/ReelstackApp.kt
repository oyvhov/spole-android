package app.reelstack.ui
import app.reelstack.ui.components.focusOutline
import app.reelstack.ui.components.softTopEdge
import app.reelstack.ui.components.vector
import androidx.compose.foundation.clickable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.onKeyEvent
import app.reelstack.data.model.touchMenu
import app.reelstack.data.model.visibleMenu
import app.reelstack.data.model.ServiceKind
import androidx.compose.ui.res.stringResource

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import app.reelstack.ui.components.profileFlightTarget
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import app.reelstack.ui.screens.WelcomeScreen
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.reelstack.R
import app.reelstack.ui.screens.DiscoverScreen
import app.reelstack.ui.screens.HomeScreen
import app.reelstack.ui.screens.SettingsScreen
import app.reelstack.ui.state.toGlobalSearchUiState
import app.reelstack.ui.state.preferredHomeAccount
import app.reelstack.data.model.shelfId
import app.reelstack.ui.theme.Ink
import app.reelstack.ui.theme.Primary
import app.reelstack.ui.theme.PrimarySoft
import app.reelstack.ui.theme.ReelLayout
import app.reelstack.ui.theme.SurfaceRaised
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import app.reelstack.ui.theme.SpoleMotion
import app.reelstack.ui.theme.motionTween
import app.reelstack.ui.theme.motionSpec

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ReelstackApp(viewModel: ReelstackViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val julekalenderDate = viewModel.julekalenderDate()
    // Remembered, so Home still skips when only something else on the root changed.
    val homeWithCalendarDate = remember(homeState, julekalenderDate) { homeState.copy(julekalenderDate = julekalenderDate) }
    val discoverState by viewModel.discoverUiState.collectAsStateWithLifecycle()
    // A retained projection can be a frame behind the root after an account change.
    if (homeState.sessionScope != state.sessionScope || discoverState.sessionScope != state.sessionScope) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { }
        return
    }
    val applicationContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    if (state.signingOut) {
        BackHandler { }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally) {
                androidx.compose.material3.CircularProgressIndicator()
                Text(androidx.compose.ui.res.stringResource(R.string.sign_out_all_working),
                    modifier = Modifier.padding(top = 20.dp))
            }
        }
        return
    }
    val connectionDraft by viewModel.connectionDraft.collectAsStateWithLifecycle()
    // The shelf builder opens from the library, from Home's layout and from the library's own
    // editor, so it lives here rather than on any one of those pages.
    val shelfActions = app.reelstack.ui.components.LocalSmartShelfActions.current
    if (shelfActions != null) state.smartShelfEditor?.let { app.reelstack.ui.screens.SmartShelfEditorDialog(it, shelfActions) }
    // Home asks for its shelf rows whenever it is shown, so a row never waits for the next refresh.
    val homeShelfRowCount = state.homeShelfRows.size
    LaunchedEffect(state.selectedTab, homeShelfRowCount, state.activeProfileId) {
        if (state.selectedTab == AppTab.HOME && homeShelfRowCount > 0) viewModel.showHomeShelves()
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val tabStates = rememberSaveableStateHolder()
    val startupRevealed = LocalStartupRevealed.current
    // A fresh presentation on return to Home or after a session change. Loading and recomposition
    // within the same page keep the epoch, so scrolling never replays an entrance.
    // During a profile switch the rows are held until the picked picture has landed in the corner.
    val switchMotion = viewModel.profileSwitchMotion
    val homePresentSince = remember(startupRevealed, state.sessionScope, state.selectedTab, switchMotion.holding, switchMotion.landedAt) {
        if (switchMotion.holding) null
        else android.os.SystemClock.uptimeMillis().takeIf { startupRevealed && state.selectedTab == AppTab.HOME }
    }
    var appReadyForBackgroundWork by remember { mutableStateOf(false) }
    // Built once and handed to every rail that shows library cards, so a title offers the same
    // three choices wherever it appears.
    val calendarsNow by androidx.compose.runtime.rememberUpdatedState(state.julekalendrar)
    val cardActions = remember(viewModel) {
        app.reelstack.ui.screens.MediaCardActions(
            onRemoveFromResume = { viewModel.hideFromResume(it.id) },
            onFavourite = { media, favourite -> viewModel.setMediaFavourite(media.id, favourite) },
            onPlayed = { media, played -> viewModel.setMediaPlayed(media.id, played) },
            isCalendarEpisode = { app.reelstack.data.julekalender.isJulekalenderEpisode(it, calendarsNow) },
            onRemoveAllCalendars = viewModel::removeAllJulekalendrarFromContinue,
        )
    }
    val focusManager = LocalFocusManager.current
    val focusScope = androidx.compose.runtime.rememberCoroutineScope()
    val tvRail = (LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK) == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
    val topMenu = tvRail && !state.isKidMode && !state.showOnboarding &&
        app.reelstack.ui.theme.LocalPersonalization.current.tvMenuStyle == app.reelstack.data.model.TvMenuStyle.TOP_BAR
    val topFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    var topHasFocus by remember { mutableStateOf(false) }
    var topBarHeight by remember { mutableStateOf(52.dp) }
    val menuLift = remember { TopMenuLift() }
    var tvRailFocused by remember { mutableStateOf(false) }
    var railHasFocus by remember { mutableStateOf(false) }
    var railEntryRequested by remember { mutableStateOf(false) }
    var moveIntoContent by remember { mutableStateOf(tvRail) }
    val contentFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val searchPageFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val railFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    var contentHasFocus by remember { mutableStateOf(false) }
    // True while one page fades in over another: the page that is leaving still stands there, and still takes focus.
    var pageChanging by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val selectTab: (AppTab) -> Unit = { tab ->
        // On a television the remote stays on the menu item it chose until the new page takes it. Clearing focus
        // here sent the ring to the first menu item for a moment, so «Heim» lit up on the way to «Bibliotek».
        if (!tvRail) focusManager.clearFocus()
        keyboard?.hide()
        viewModel.selectTab(tab)
        if (tvRail) { tvRailFocused = false; moveIntoContent = true }
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        var wasStopped = false
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) wasStopped = true
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START && wasStopped) {
                wasStopped = false
                viewModel.returnedToApp()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Keyed on the profile only. Tab and sheet are read inside the loop: keying on them restarted
    // the loop, reopened the Jellyfin socket and refreshed playback every time a title page opened.
    // The ready flag is a key because the loop never started on a cold start without it.
    LaunchedEffect(lifecycleOwner, state.activeProfileId, appReadyForBackgroundWork) {
        if (!appReadyForBackgroundWork) return@LaunchedEffect
        fun watching(current: ReelstackUiState) =
            current.selectedTab == AppTab.HOME || current.activeSheet is AppSheet.SessionDetails
        lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            // Each server owns its clock: Jellyfin's doorbell cannot slow down Emby. Opening or
            // switching a playback sheet wakes the loop immediately, including from Home.
            var lastChannelAttempt = Long.MIN_VALUE / 2
            val schedule = PlaybackRefreshSchedule()
            var previousSessionKey: String? = null
            try {
                while (true) {
                    if (!watching(viewModel.uiState.value)) {
                        viewModel.closeSessionChannel()
                        lastChannelAttempt = Long.MIN_VALUE / 2
                        viewModel.uiState.first(::watching)
                    }
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (!viewModel.sessionChannelLive.value && now - lastChannelAttempt >= 60_000L) {
                        lastChannelAttempt = now
                        viewModel.openSessionChannel()
                    }
                    if (viewModel.uiState.value.selectedTab == AppTab.HOME) viewModel.retryIncompleteHomeFeed()
                    val current = viewModel.uiState.value
                    val sessionKey = (current.activeSheet as? AppSheet.SessionDetails)?.sessionKey
                    val sources = current.connections.filter {
                        it.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY) && it.token.isNotBlank()
                    }.mapTo(linkedSetOf()) { it.kind }
                    val due = if (sessionKey != null && sessionKey != previousSessionKey) sources
                        else schedule.due(sources, viewModel.sessionChannelLive.value, sessionKey != null, now)
                    previousSessionKey = sessionKey
                    if (due.isNotEmpty()) {
                        viewModel.refreshPlayback(due)
                        schedule.refreshed(due, android.os.SystemClock.elapsedRealtime())
                    }
                    val push = viewModel.sessionChannelLive.value
                    val interval = schedule.waitMillis(sources, push, sessionKey != null,
                        android.os.SystemClock.elapsedRealtime())
                    // Network work stays in the foreground and a socket loss restores polling.
                    kotlinx.coroutines.withTimeoutOrNull(interval) {
                        kotlinx.coroutines.flow.combine(viewModel.uiState, viewModel.sessionChannelLive) { next, live ->
                            !watching(next) || live != push ||
                                (next.activeSheet as? AppSheet.SessionDetails)?.sessionKey != sessionKey ||
                                next.connections != current.connections
                        }.first { it }
                    }
                }
            } finally {
                viewModel.closeSessionChannel()
            }
        }
    }
    // Following a request costs a Seerr profile call, a request listing and up to twenty detail
    // lookups. Polling that every 30 seconds from every tab kept a self-hosted server busy for a
    // list nobody had on screen, so the fast cadence now belongs to the tab that shows it. The tab
    // is read inside the loop so switching tabs adapts the delay without restarting the poll.
    LaunchedEffect(lifecycleOwner, appReadyForBackgroundWork) {
        if (!appReadyForBackgroundWork) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                viewModel.refreshTrackedRequests(background = true)
                kotlinx.coroutines.delay(
                    if (viewModel.uiState.value.selectedTab == AppTab.DISCOVER) 30_000L else 300_000L,
                )
            }
        }
    }
    LaunchedEffect(Unit) {
        if (appReadyForBackgroundWork) return@LaunchedEffect
        kotlinx.coroutines.delay(16)
        kotlinx.coroutines.delay(16)
        appReadyForBackgroundWork = true
    }
    val startTab = if (app.reelstack.ui.theme.LocalPersonalization.current.startInLibrary) AppTab.LIBRARY else AppTab.HOME
    BackHandler(enabled = state.globalSearchOpen) { viewModel.closeGlobalSearch() }
    val backAction = shellBack(state, startTab)
    BackHandler(enabled = backAction != null) {
        when (backAction) {
            ShellBack.CLOSE_GRID -> viewModel.closeDiscoverGrid()
            ShellBack.CLOSE_MY_REQUESTS -> viewModel.closeMyRequests()
            ShellBack.START_TAB -> selectTab(startTab)
            ShellBack.CLOSE_JULEKALENDER -> viewModel.closeJulekalender()
            null -> Unit
        }
    }

    LaunchedEffect(state.snackbar) {
        val message = state.snackbar ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearSnackbar()
    }

    // A wide window moves navigation to a side rail so the bottom bar does not stretch four
    // icons across a tablet, and so the content column keeps its own width. Measured from the
    // window, not the device configuration, so split-screen is handled correctly.
    // The side menu holds search and the profile, on a television and on a tablet with room for the whole menu, so
    // no page repeats them in its own corner. A short touch window has a small rail without room for them.
    val shellLayout = app.reelstack.ui.components.windowLayoutPolicy()
    val fullRail = tvRail && !topMenu || !tvRail && shellLayout.useNavigationRail && !shellLayout.useCompactTouchRail
    val railCarriesAccount = fullRail && !state.isKidMode && !state.showOnboarding
    androidx.compose.runtime.CompositionLocalProvider(LocalMenuCarriesAccount provides (topMenu || railCarriesAccount),
        LocalProfileMenuAtSide provides if (!railCarriesAccount) null else if (tvRail ||
            app.reelstack.ui.theme.LocalPersonalization.current.sidebarExpanded ?: shellLayout.expandSidebarByDefault) 200.dp else 80.dp,
        LocalTopMenuLift provides menuLift.takeIf { topMenu }) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Ink).onPreviewKeyEvent { event ->
        if (tvRail && !topMenu && event.key == androidx.compose.ui.input.key.Key.DirectionLeft) {
            if (event.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) railEntryRequested = true
            else if (!railHasFocus) railEntryRequested = false
        }
        false
    }) {
    val windowLayout = app.reelstack.ui.layout.WindowLayoutPolicy(maxWidth.value, maxHeight.value)
    val wideWindow = windowLayout.useNavigationRail
    val showRail = !state.showOnboarding && wideWindow && !topMenu
    val personalization = app.reelstack.ui.theme.LocalPersonalization.current
    val activityContext = androidx.compose.ui.platform.LocalContext.current
    val appContext = activityContext.applicationContext
    val preferences = remember(appContext) { app.reelstack.data.repository.AppPreferencesRepository(appContext) }
    // Downloads are an adult, touch-only library. They are a menu item only when the owner asks for
    // it; otherwise they open from Settings. A television can neither create nor consume a file.
    val visibleNavigation = personalization.touchMenu(television = tvRail, kidMode = state.isKidMode)
    val downloadsReachable = !tvRail && !state.isKidMode
    val downloadsAsSettingsPage = state.selectedTab == AppTab.DOWNLOADS && AppTab.DOWNLOADS.name !in visibleNavigation
    // The menu marks where a page lives. Downloads outside the menu belong to Settings.
    val highlightedTab = if (downloadsAsSettingsPage) AppTab.SETTINGS else state.selectedTab
    LaunchedEffect(visibleNavigation, state.isKidMode) {
        if (state.selectedTab.name !in visibleNavigation && !(state.selectedTab == AppTab.DOWNLOADS && downloadsReachable))
            selectTab(AppTab.HOME)
    }
    BackHandler(enabled = downloadsAsSettingsPage && !state.globalSearchOpen && state.activeSheet == null) {
        selectTab(state.downloadsReturnTab.takeIf { it != AppTab.DOWNLOADS } ?: AppTab.SETTINGS)
    }
    LaunchedEffect(state.isRefreshing) {
        // Home replaces its header with the feature when the first library response arrives.
        // Recover only an empty focus path, never move focus away from the remote's current target.
        if (tvRail && !state.isRefreshing && !contentHasFocus && !tvRailFocused && !topHasFocus && state.activeSheet == null)
            moveIntoContent = true
    }
    // While the search lies over the page the remote is in the search; the page takes it back when the search closes.
    LaunchedEffect(moveIntoContent, state.selectedTab, state.showOnboarding, state.libraryLoading, state.isRefreshing, state.globalSearchOpen) {
        if (tvRail && moveIntoContent && !state.showOnboarding && state.activeSheet == null && !state.globalSearchOpen) {
            kotlinx.coroutines.delay(240)
            // The page's remembered target can be a button on the page that is leaving. Focus given to it went
            // with it, and then fell on whatever stood nearest the corner: the menu, since search became its
            // first row. So the new page is asked once it stands alone.
            kotlinx.coroutines.withTimeoutOrNull(600) { androidx.compose.runtime.snapshotFlow { pageChanging }.first { !it } }
            if (contentHasFocus || runCatching { contentFocus.requestFocus() }.getOrDefault(false)) moveIntoContent = false
            // Focus that landed on the menu by itself goes back to the page, even when the page's
            // remembered target is gone.
            androidx.compose.runtime.withFrameNanos { }
            if (!contentHasFocus && railHasFocus && !railEntryRequested)
                focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Right)
        }
    }
    // One safe edge for every television screen, rather than each one choosing its own bottom
    // padding — which is how Activity ended up cutting its second row in half.
    val screenInsets = if (tvRail) PaddingValues(bottom = ReelLayout.TvSafeEdge) else PaddingValues(0.dp)
    val compactTouchRail = !tvRail && windowLayout.useCompactTouchRail
    val expandedRail = showRail && !compactTouchRail && if (tvRail) tvRailFocused else
        (personalization.sidebarExpanded ?: windowLayout.expandSidebarByDefault)
    Box(modifier = Modifier.fillMaxSize()) {
        app.reelstack.ui.components.SeasonalBackdrop(Modifier.matchParentSize())
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            // A passing message is said in the app's own dark; the library's default was the one white slab in it.
            snackbarHost = { SnackbarHost(snackbarHostState) { message ->
                androidx.compose.material3.Snackbar(message, shape = RoundedCornerShape(16.dp),
                    containerColor = app.reelstack.ui.theme.SurfaceRaised, contentColor = app.reelstack.ui.theme.Text,
                    actionColor = Primary, dismissActionContentColor = app.reelstack.ui.theme.Muted)
            } },
            bottomBar = {
                if (!state.showOnboarding && !wideWindow) ReelstackBottomBar(
                    selectedTab = highlightedTab,
                    onSelect = selectTab,
                    isKidMode = state.isKidMode,
                )
            },
        ) { paddingValues ->
            // A tablet's pages run on behind the system's bars: the picture on Home reaches the top of the glass, and a
            // list fades into the edge instead of being cut above the gesture line. Each page keeps its own controls clear.
            val pageBleeds = showRail && !tvRail
            val pageTop = if (pageBleeds) paddingValues.calculateTopPadding() else 0.dp
            val pageBottom = if (pageBleeds) paddingValues.calculateBottomPadding() else 0.dp
            val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
            Row(Modifier.fillMaxSize().then(if (pageBleeds) Modifier.padding(start = paddingValues.calculateStartPadding(layoutDirection),
                end = paddingValues.calculateEndPadding(layoutDirection)).consumeWindowInsets(paddingValues)
                else Modifier.appScaffoldPadding(paddingValues))) {
            if (showRail) Box(Modifier.padding(top = pageTop, bottom = pageBottom).zIndex(1f)) {
                SidebarSlot(if (tvRail) false else expandedRail, hidden = tvRail && personalization.hideTvSidebar) {
                ReelstackNavigationRail(
                    selectedTab = highlightedTab,
                    onSelect = selectTab,
                    expanded = expandedRail,
                    compactTouch = compactTouchRail,
                    isKidMode = state.isKidMode,
                    modifier = Modifier.focusRequester(railFocus).graphicsLayer {
                        translationX = if (tvRail && personalization.hideTvSidebar && !expandedRail) -200.dp.toPx() else 0f
                        alpha = if (tvRail && personalization.hideTvSidebar && !expandedRail) 0f else 1f
                    }.onPreviewKeyEvent { event ->
                        if (tvRail && event.key == androidx.compose.ui.input.key.Key.DirectionRight &&
                            event.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) {
                            contentFocus.requestFocus()
                            // The restorer can point at a button that has since gone (a hero that
                            // turned); then nothing visible holds focus. Fall back to the nearest
                            // thing to the right of the menu.
                            focusScope.launch {
                                androidx.compose.runtime.withFrameNanos { }
                                if (!contentHasFocus) focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Right)
                            }
                            true
                        } else false
                    },
                    onFocusWithin = { hasFocus ->
                        railHasFocus = hasFocus
                        tvRailFocused = hasFocus && railEntryRequested
                        if (!hasFocus) railEntryRequested = false
                        else if (!railEntryRequested) moveIntoContent = true
                    },
                    shortcuts = state.libraryShortcuts,
                    libraryIcons = state.libraryIcons,
                    smartShelves = remember(state.smartShelves, state.libraryConnection) {
                        app.reelstack.data.model.menuShelves(state.smartShelves, java.time.LocalDate.now())
                            .filter { shelf -> state.libraryConnection?.let(shelf::appliesTo) == true }
                    },
                    selectedLibraryId = state.libraryPath.firstOrNull()?.first.takeIf { state.selectedTab == AppTab.LIBRARY },
                    onLibrarySelect = { id ->
                        focusManager.clearFocus()
                        viewModel.openLibraryShortcut(id)
                        if (tvRail) { tvRailFocused = false; moveIntoContent = true }
                    },
                    onExpandedChange = { preferences.personalization = personalization.copy(sidebarExpanded = it) },
                    onSearch = if (railCarriesAccount) {
                        { if (tvRail) { tvRailFocused = false; moveIntoContent = true }; viewModel.openGlobalSearch() }
                    } else null,
                    profile = if (railCarriesAccount) {
                        val account = homeState.preferredHomeAccount()
                        val connection = state.connections.firstOrNull { it.kind == account?.source }
                        val watching = state.profiles.firstOrNull { it.id == state.activeProfileId && state.activeProfileId.isNotBlank() }?.name
                        RailProfile(
                            name = watching ?: account?.displayName ?: stringResource(R.string.profile_switch_title),
                            picture = {
                                app.reelstack.ui.components.AccountAvatar(account, connection, Modifier.requiredSize(28.dp).profileFlightTarget(inMenu = true))
                            },
                            onClick = viewModel::openProfileSwitcher,
                        )
                    } else null,
                )
                }
            }
            val menuInset = if (topMenu) topBarHeight else pageTop
            val pageInsets = if (pageBleeds) PaddingValues(bottom = pageBottom) else screenInsets
            Box(Modifier.weight(1f).fillMaxSize()
                .focusRequester(contentFocus).focusRestorer()
                .focusProperties { onEnter = { if (state.globalSearchOpen) cancelFocusChange() } }
                .then(if (state.globalSearchOpen) Modifier.clearAndSetSemantics {} else Modifier)
                .onKeyEvent { event ->
                    if (tvRail && (showRail || topMenu) && state.activeSheet == null &&
                        event.key == (if (topMenu) androidx.compose.ui.input.key.Key.DirectionUp else androidx.compose.ui.input.key.Key.DirectionLeft) &&
                        event.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) {
                        // Compose's default directional traversal happens after onKeyEvent.
                        // Give the row its left-hand neighbour before falling back to the rail.
                        if (!focusManager.moveFocus(if (topMenu) androidx.compose.ui.focus.FocusDirection.Up else androidx.compose.ui.focus.FocusDirection.Left)) {
                            if (topMenu) topFocus.requestFocus()
                            else { railEntryRequested = true; railFocus.requestFocus() }
                        }
                        true
                    } else false
                }
                .onFocusChanged { contentHasFocus = it.hasFocus }.focusGroup()) {
            if (state.showOnboarding) {
                WelcomeScreen(
                    state = state,
                    modifier = Modifier,
                    onConnect = { viewModel.openSheet(AppSheet.ConnectionEditor(it)) },
                    onContinue = viewModel::completeOnboarding,
                    onCombined = viewModel::openCombinedSetup,
                    onPickServer = viewModel::pickDiscoveredServer,
                    onRescanServers = viewModel::discoverServers,
                )
            } else {
            SharedTransitionLayout {
            val motion = app.reelstack.ui.theme.LocalMotionEnabled.current
            val navigation = updateTransition(state.selectedTab, label = "navigation-state")
            val changing = navigation.currentState != navigation.targetState
            androidx.compose.runtime.SideEffect { pageChanging = changing }
            navigation.AnimatedContent(
                // A true crossfade: the new page fades in over the old one, and the old one stays fully
                // opaque until the new is, then goes. The earlier pair (a quick fade-out beside a slower
                // fade-in) left ~0.1 s of bare background between the two pages.
                transitionSpec = {
                    val ms = if (motion) SpoleMotion.ChangeMs else SpoleMotion.ReducedMs
                    fadeIn(motionSpec(motion, SpoleMotion.ChangeMs)) togetherWith
                        fadeOut(androidx.compose.animation.core.tween(durationMillis = 1, delayMillis = ms))
                },
                modifier = Modifier.fillMaxSize(),
            ) { tab ->
                val searchTransition = Modifier.sharedBounds(
                    rememberSharedContentState(key = "home-discover-search"),
                    animatedVisibilityScope = this,
                    boundsTransform = { _, _ -> motionSpec(motion, SpoleMotion.SheetEnterMs) },
                    enter = fadeIn(motionTween(SpoleMotion.ChangeMs, delayMs = 80)),
                    exit = fadeOut(motionTween(SpoleMotion.FocusMs)),
                )
                tabStates.SaveableStateProvider(tab) {
                when (tab) {
                    AppTab.HOME -> HomeScreen(
                        state = homeWithCalendarDate,
                        presentSince = homePresentSince,
                        backToTop = !state.globalSearchOpen && state.activeSheet == null,
                        topInset = menuInset,
                        contentPadding = pageInsets,
                        onSessionClick = { viewModel.openSheet(AppSheet.SessionDetails(it)) },
                        onPlaybackToggle = viewModel::togglePlayback,
                        onMediaClick = viewModel::openIncomingDetails,
                        onLibraryClick = viewModel::openLibraryDetails,
                        onUpcomingClick = viewModel::openUpcomingDetails,
                        onCalendarClick = { viewModel.openSheet(AppSheet.UpcomingCalendar) },
                        onJulekalenderClick = viewModel::openJulekalender,
                        onJulekalenderVisible = { viewModel.loadJulekalendrar() },
                        onJulekalenderRemoveFromContinue = viewModel::removeJulekalenderFromContinue,
                        onJulekalenderHide = viewModel::hideJulekalender,
                        onRefresh = { viewModel.refreshLiveData(userInitiated = true) },
                        onAccountClick = viewModel::openProfileSwitcher,
                        onDiscoverClick = viewModel::openRecommendationDetails,
                        onSearchClick = viewModel::openGlobalSearch,
                        searchTransitionModifier = searchTransition,
                        // Search opens from the icon beside the profile on every touch layout. The
                        // line under the header is the owner's choice, and off unless chosen.
                        showSearch = !topMenu && windowLayout.showHomeSearch && personalization.showHomeSearchBar,
                        showSearchIcon = !tvRail && !state.isKidMode && !railCarriesAccount,
                        showBrand = !showRail && !topMenu,
                        cardActions = cardActions,
                    )
                    AppTab.DISCOVER -> BelowMenu(menuInset) { if (state.myRequestsOpen) app.reelstack.ui.screens.MyRequestsScreen(state, pageInsets,
                        onOpen = viewModel::openActivityDetails, onBack = viewModel::closeMyRequests,
                        onLoadOlder = { viewModel.loadRequestHistory(true) }, onEvent = viewModel::openActivityDetails,
                        onFocusRequest = viewModel::focusRequestTitle)
                    else DiscoverScreen(
                        state = discoverState,
                        contentPadding = pageInsets,
                        onSearch = viewModel::setSearchQuery,
                        onDetails = viewModel::openDiscoverDetails,
                        hubActions = app.reelstack.ui.screens.DiscoverHubActions(
                            onTitle = viewModel::openDiscoverDetails, onPerson = viewModel::openPerson,
                            onMyRequests = viewModel::openMyRequests, onRequestLine = viewModel::openActivityDetails,
                            onGrid = viewModel::openDiscoverGrid, onRetry = { viewModel.refreshDiscoverHub(force = true) },
                            onSearch = viewModel::openGlobalSearch,
                            onFocusRequest = viewModel::focusRequestTitle, onLeave = viewModel::leaveDiscoverHub,
                            onReturned = viewModel::discoverHubReturned),
                        onAccountClick = viewModel::openSeerrAccount,
                        onLibraryDetails = viewModel::openLibraryDetails,
                        onLoadMore = viewModel::loadMoreSearchResults,
                        onGridMore = viewModel::loadMoreDiscoverGrid,
                        onGridBack = viewModel::closeDiscoverGrid,
                        searchTransitionModifier = searchTransition,
                    ) }
                    AppTab.LIBRARY -> app.reelstack.ui.screens.LibraryScreen(state, viewModel::browseLibrary,
                        // The tile the remote stood on is gone once the page it opens is up: the remote follows into it,
                        // not to the menu line that was nearest.
                        { id -> viewModel.openLibraryEntry(id); if (tvRail) moveIntoContent = true }, viewModel::libraryBack, viewModel::filterLibrary,
                        onShelfOpen = viewModel::openLibraryDetails, cardActions = cardActions,
                        onSource = viewModel::selectLibrarySource, onCustomize = viewModel::openLibraryChoices,
                        topInset = menuInset, bottomInset = pageBottom)
                    AppTab.DOWNLOADS -> BelowMenu(menuInset) { app.reelstack.ui.screens.OfflineDownloadsScreen(
                        snapshot = state.offlineDownloads,
                        wifiOnly = state.wifiOnly,
                        contentPadding = pageInsets,
                        onWifiOnlyChange = viewModel::setWifiOnly,
                        onPauseAll = viewModel::pauseOfflineDownloads,
                        onResumeAll = viewModel::resumeOfflineDownloads,
                        onPause = viewModel::pauseOfflineDownload,
                        onResume = viewModel::resumeOfflineDownload,
                        onRetry = viewModel::retryOfflineDownload,
                        onRemove = viewModel::removeOfflineDownload,
                        // The activity, not the application: the player then opens in Spole's own
                        // task and Back returns to this list.
                        onPlay = { app.reelstack.player.OfflinePlayerActivity.open(activityContext, it) },
                        onBack = if (downloadsAsSettingsPage) {
                            { selectTab(state.downloadsReturnTab.takeIf { it != AppTab.DOWNLOADS } ?: AppTab.SETTINGS) }
                        } else null,
                    ) }
                    AppTab.SETTINGS -> BelowMenu(menuInset) { SettingsScreen(
                        state = state,
                        contentPadding = pageInsets,
                        onConnectionClick = { viewModel.openSheet(AppSheet.ConnectionEditor(it)) },
                        onNotificationsChange = viewModel::setNotifications,
                        onWifiOnlyChange = viewModel::setWifiOnly,
                        // Home rows are edited through the layout editor; the older callbacks remain
                        // on the screen's signature for tests that drive it directly.
                        onHomeSectionChange = { _, _ -> },
                        homeEditor = app.reelstack.ui.screens.HomeEditorActions(
                            onLayoutChange = viewModel::setHomeLayout,
                            onLibrariesChange = viewModel::setHomeLibraries,
                            onLoadLibraries = viewModel::loadHomeLibraryViews,
                        ),
                        onSignOutAll = viewModel::signOutAll,
                        onAddProfile = viewModel::openAddProfile,
                        onOwnProfile = viewModel::createOwnProfile,
                        onClearLibraryCache = viewModel::clearLibraryCache,
                        onRequestPinSetup = viewModel::requestPinSetup,
                        onDisablePin = viewModel::disablePinProtection,
                        onManageLibraries = viewModel::openLibraryChoices,
                        onAccountClick = { kind ->
                            if (kind == app.reelstack.data.model.ServiceKind.SEERR) viewModel.openSeerrAccount()
                            else viewModel.openSheet(AppSheet.ConnectionEditor(kind))
                        },
                        onOpenDownloads = { selectTab(AppTab.DOWNLOADS) },
                    ) }
                }
                }
            }
            }
            }
            // The clock and the signal marks stay readable over a picture, and over whatever scrolls up behind them.
            if (pageBleeds && state.selectedTab in setOf(AppTab.HOME, AppTab.LIBRARY)) Box(Modifier.fillMaxWidth().height(pageTop + 12.dp)
                .testTag("status-bar-shade").background(androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to Ink.copy(alpha = .82f), .6f to Ink.copy(alpha = .6f), 1f to Color.Transparent)))
            // Dims the page behind the expanded television menu; it only paints, so focus and clicks pass through.
            RailScrim(tvRail && showRail && expandedRail, Modifier.matchParentSize())
            }
            }
        }
    }
    }

    if (state.globalSearchOpen && !state.isKidMode) {
        // It is a destination above the current tab: closing it returns to the same scroll and
        // selection state instead of treating search as another place in the main navigation.
        // It is its own screen with its own query, not Discover in disguise.
        val search = remember(state.globalSearch, state.searchHistory, state.requestingMediaIds, state.accounts, state.connections) {
            state.toGlobalSearchUiState()
        }
        // The surface covers the whole screen, so the page underneath never shows through above the line; only what
        // is drawn on it starts below the line.
        Surface(Modifier.fillMaxSize().focusRequester(searchPageFocus).focusRestorer().focusGroup(), color = Ink) {
            Box(Modifier.fillMaxSize().padding(top = if (topMenu) topBarHeight else 0.dp)
                .then(if (topMenu) Modifier.softTopEdge() else Modifier)) {
                app.reelstack.ui.screens.GlobalSearchScreen(
                    state = search,
                    onQuery = viewModel::setGlobalSearchQuery,
                    onClose = viewModel::closeGlobalSearch,
                    onLibraryDetails = viewModel::openLibraryDetails,
                    onDiscoverDetails = viewModel::openDiscoverDetails,
                    onLoadMore = viewModel::loadMoreGlobalSearch,
                    onPerson = viewModel::openPerson,
                    onNavigateUp = if (topMenu) { { topFocus.requestFocus(); Unit } } else null,
                    onCommitSearch = viewModel::commitGlobalSearchToHistory,
                    onClearHistory = viewModel::clearSearchHistory,
                )
            }
        }
    }

    if (topMenu) {
        val season = app.reelstack.ui.components.touchSeason()
        val seasonId = season.takeIf { it != app.reelstack.data.model.Season.NONE }?.shelfId()
        val seasonName = if (season == app.reelstack.data.model.Season.CHRISTMAS) stringResource(R.string.theme_season_christmas)
            else stringResource(R.string.theme_season_halloween)
        val shelves = app.reelstack.data.model.menuShelves(state.smartShelves, java.time.LocalDate.now())
            .filter { shelf -> state.libraryConnection?.let(shelf::appliesTo) == true && shelf.pathId != seasonId }
        val menuOptions = app.reelstack.ui.theme.LocalPersonalization.current
        androidx.compose.runtime.LaunchedEffect(state.libraryConnection, state.libraryShortcuts.isEmpty(), state.menuLibraries == null) {
            if (state.libraryShortcuts.isEmpty()) viewModel.loadMenuLibraries()
        }
        // Pinned libraries keep the order they were pinned in. With none pinned the menu lists the reader's libraries
        // in the library page's own order, without the ones hidden there.
        val libraries = if (state.libraryShortcuts.isNotEmpty()) state.libraryShortcuts
            else state.menuLibraryShortcuts.filter { it.first !in menuOptions.libraryHidden }
                .sortedBy { menuOptions.libraryOrder.indexOf(it.first).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE }
        val shortcuts = listOfNotNull(seasonId?.let { it to seasonName }) +
            shelves.map { it.pathId to app.reelstack.ui.components.smartShelfName(it) } + libraries
        val account = homeState.preferredHomeAccount()
        val density = androidx.compose.ui.platform.LocalDensity.current
        TvTopBar(state.selectedTab, selectTab, shortcuts,
            state.libraryPath.firstOrNull()?.first, { id ->
                focusManager.clearFocus()
                viewModel.closeGlobalSearch()
                viewModel.openLibraryShortcut(id)
                moveIntoContent = true
            }, AppTab.DISCOVER.name in app.reelstack.ui.theme.LocalPersonalization.current.visibleMenu(),
            state.globalSearchOpen, { if (!state.globalSearchOpen) viewModel.openGlobalSearch() }, account,
            state.connections.firstOrNull { it.kind == account?.source }, viewModel::openProfileSwitcher,
            visible = topBarStaysFor(state.activeSheet),
            onDown = {
                if (state.globalSearchOpen) runCatching { searchPageFocus.requestFocus() }
                else if (!focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down))
                    runCatching { contentFocus.requestFocus() }
            }, modifier = Modifier.focusRequester(topFocus), onFocusWithin = { topHasFocus = it },
            onHeightChanged = { topBarHeight = with(density) { it.toDp() } },
            menu = menuOptions.visibleMenu(),
            // The search page stands still under the line, whatever the page behind it had scrolled.
            lift = { if (state.globalSearchOpen) 0 else menuLift.pixels() })
    }

    AppOverlayHost(viewModel, state, connectionDraft, startTab)
    }
}

internal data class TabItem(
    val tab: AppTab,
    val label: Int,
    val icon: ImageVector,
)

internal val tabs = listOf(
    TabItem(AppTab.HOME, app.reelstack.R.string.nav_home, app.reelstack.ui.components.SpoleIcons.Home),
    TabItem(AppTab.LIBRARY, R.string.nav_library, app.reelstack.ui.components.SpoleIcons.Library),
    TabItem(AppTab.DOWNLOADS, R.string.nav_downloads, app.reelstack.ui.components.SpoleIcons.Download),
    TabItem(AppTab.DISCOVER, app.reelstack.R.string.nav_discover, app.reelstack.ui.components.SpoleIcons.Discover),
    TabItem(AppTab.SETTINGS, app.reelstack.R.string.nav_settings, app.reelstack.ui.components.SpoleIcons.Settings),
)

@Composable
internal fun ReelstackBottomBar(
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit,
    isKidMode: Boolean = false,
) {
    val visibleNames = app.reelstack.ui.theme.LocalPersonalization.current.touchMenu(television = false, kidMode = isKidMode)
    val visibleTabs = visibleNames
        .filterNot { isKidMode && it == AppTab.SETTINGS.name }
        .mapNotNull { name -> tabs.find { it.tab.name == name } }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val labelWidth = (maxWidth / visibleTabs.size.coerceAtLeast(1) - 8.dp).coerceAtLeast(1.dp)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall
    val availablePx = with(density) { labelWidth.toPx() }
    val fullLabels = visibleTabs.map { item -> androidx.compose.ui.res.stringResource(item.label) }
    val labels = visibleTabs.mapIndexed { index, item ->
        val full = fullLabels[index]
        val short = androidx.compose.ui.res.stringResource(when (item.tab) {
            AppTab.HOME -> R.string.nav_home_short
            AppTab.LIBRARY -> R.string.nav_library_short
            AppTab.DOWNLOADS -> R.string.nav_downloads_short
            AppTab.DISCOVER -> R.string.nav_discover_short
            AppTab.SETTINGS -> R.string.nav_settings_short
        })
        if (measurer.measure(full, labelStyle, softWrap = false).size.width <= availablePx) full else short
    }
    val needsMenu = labels.any { measurer.measure(it, labelStyle, softWrap = false).size.width > availablePx }
    // Five full labels cannot fit at large text sizes. Keep the current page readable and
    // expose the same destinations in a labelled menu, without shrinking the user's text.
    if (density.fontScale >= 1.6f || needsMenu) {
        var expanded by remember { mutableStateOf(false) }
        val current = tabs.first { it.tab == selectedTab }
        val currentLabel = androidx.compose.ui.res.stringResource(current.label)
        val menuLabel = androidx.compose.ui.res.stringResource(R.string.settings_tv_navigation)
        Box(Modifier.fillMaxWidth().background(Ink).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("bottom-navigation")) {
            androidx.compose.material3.OutlinedButton(onClick = { expanded = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .semantics { contentDescription = "$menuLabel · $currentLabel" }) {
                Icon(current.icon, null, Modifier.size(24.dp))
                Text(currentLabel, Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.labelLarge)
                Icon(app.reelstack.ui.components.SpoleIcons.Menu, null, Modifier.size(24.dp))
            }
            androidx.compose.material3.DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                visibleTabs.forEachIndexed { index, item ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(fullLabels[index]) },
                        leadingIcon = { Icon(item.icon, null) },
                        trailingIcon = { if (item.tab == selectedTab) Icon(app.reelstack.ui.components.SpoleIcons.Done, null) },
                        modifier = Modifier.semantics { selected = item.tab == selectedTab },
                        onClick = { expanded = false; onSelect(item.tab) })
                }
            }
        }
        return@BoxWithConstraints
    }
    NavigationBar(
        containerColor = Ink,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.navigationBarsPadding().heightIn(min = 76.dp).testTag("bottom-navigation"),
    ) {
            visibleTabs.forEachIndexed { index, item ->
                val fullLabel = fullLabels[index]
                NavigationBarItem(
                    modifier = Modifier.semantics { contentDescription = fullLabel },
                    selected = item.tab == selectedTab,
                    onClick = { onSelect(item.tab) },
                    icon = { Icon(item.icon, contentDescription = null, modifier = Modifier.size(23.dp)) },
                    label = {
                        Text(
                            labels[index],
                            modifier = Modifier.width(labelWidth),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            textAlign = TextAlign.Center,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onSurface,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        indicatorColor = SurfaceRaised,
                        unselectedIconColor = app.reelstack.ui.theme.Muted,
                        unselectedTextColor = app.reelstack.ui.theme.Muted,
                    ),
                )
            }
    }
    }
}

@Composable
internal fun SidebarSlot(expanded: Boolean, hidden: Boolean = false, content: @Composable () -> Unit) =
    AppSidebarSlot(expanded, hidden, content)

@Composable
internal fun ReelstackNavigationRail(
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit,
    expanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit = {},
    onFocusWithin: (Boolean) -> Unit = {},
    shortcuts: List<Pair<String, String>> = emptyList(),
    libraryIcons: Map<String, app.reelstack.data.model.LibraryIcon> = emptyMap(),
    selectedLibraryId: String? = null,
    onLibrarySelect: (String) -> Unit = {},
    isKidMode: Boolean = false,
    modifier: Modifier = Modifier,
    compactTouch: Boolean = false,
    smartShelves: List<app.reelstack.data.model.SmartShelf> = emptyList(),
    onSearch: (() -> Unit)? = null,
    profile: RailProfile? = null,
) = AppNavigationRail(
    selectedTab = selectedTab,
    onSelect = onSelect,
    expanded = expanded,
    onExpandedChange = onExpandedChange,
    onFocusWithin = onFocusWithin,
    shortcuts = shortcuts,
    libraryIcons = libraryIcons,
    selectedLibraryId = selectedLibraryId,
    onLibrarySelect = onLibrarySelect,
    isKidMode = isKidMode,
    modifier = modifier,
    compactTouch = compactTouch,
    smartShelves = smartShelves,
    onSearch = onSearch,
    profile = profile,
)

/** Children only add the safe area that the scaffold has not already applied. */
internal fun Modifier.appScaffoldPadding(padding: PaddingValues): Modifier =
    padding(padding).consumeWindowInsets(padding)

/** Keep the same focusable nodes and icon positions in both sizes. Only labels fade and clip. */
@Composable
internal fun CompactTouchNavigation(selectedTab: AppTab, onSelect: (AppTab) -> Unit,
    isKidMode: Boolean = false, modifier: Modifier = Modifier) =
    AppCompactTouchNavigation(selectedTab, onSelect, isKidMode, modifier)

/** A page without a picture under the television's menu line starts below it, so nothing that scrolls passes behind the words. */
@androidx.compose.runtime.Composable
private fun BelowMenu(inset: androidx.compose.ui.unit.Dp, content: @androidx.compose.runtime.Composable () -> Unit) {
    val television = app.reelstack.ui.components.isTelevision()
    Box(Modifier.fillMaxSize().padding(top = inset).then(if (inset > 0.dp && television) Modifier.softTopEdge() else Modifier)) { content() }
}
