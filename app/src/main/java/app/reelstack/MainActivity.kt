package app.reelstack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.input.key.onPreviewKeyEvent
import app.reelstack.ui.JuleDatePreview
import app.reelstack.ui.ReelstackApp
import app.reelstack.ui.ReelstackViewModel
import app.reelstack.ui.theme.ReelstackTheme
import app.reelstack.launcher.routeInMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : app.reelstack.localization.LocalizedActivity() {
    private var pendingSetupLink by mutableStateOf<String?>(null)
    private var pendingLauncherOpen by mutableStateOf<app.reelstack.launcher.PendingLauncherOpen?>(null)
    private var pendingLauncherMessage by mutableStateOf<Int?>(null)
    /** A calendar link from the launcher is on its way: nothing but a calm field shows until the calendar is there. */
    private var calendarEntry by mutableStateOf(false)
    private var pendingRequests by mutableStateOf(false)
    private var pendingDownloads by mutableStateOf(false)
    private var activeViewModel: ReelstackViewModel? = null

    override fun onStart() {
        super.onStart()
        activeViewModel?.synchronizeSession()
        // Resume downloads a killed process left unfinished. Only a visible activity may start the
        // service, which is why this is here and not in Application.onCreate.
        val offline = (application as ReelstackApplication).container.offlineDownloads
        lifecycleScope.launch(Dispatchers.IO) { offline.resumeUnfinished() }
    }

    /** Reports touches to [app.reelstack.ui.components.SpoleEggs]; keys are reported in [setContent]. */
    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean {
        if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) app.reelstack.ui.components.SpoleEggs.touch()
        return super.dispatchTouchEvent(event)
    }

    override fun onStop() {
        super.onStop()
        activeViewModel?.leftForLauncher()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        JuleDatePreview.accept(intent.getStringExtra(JuleDatePreview.EXTRA))
        pendingRequests = intent.getBooleanExtra("open_requests", false)
        pendingDownloads = intent.getBooleanExtra("open_downloads", false)
        if (intent.action == android.content.Intent.ACTION_VIEW && intent.data?.scheme == "spole" && intent.data?.host == "setup") {
            pendingSetupLink = intent.dataString
        }
        receiveLauncherIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) JuleDatePreview.accept(intent.getStringExtra(JuleDatePreview.EXTRA))
        pendingRequests = savedInstanceState == null && intent.getBooleanExtra("open_requests", false)
        pendingDownloads = savedInstanceState == null && intent.getBooleanExtra("open_downloads", false)
        if (savedInstanceState == null && intent.action == android.content.Intent.ACTION_VIEW && intent.data?.scheme == "spole" && intent.data?.host == "setup") {
            pendingSetupLink = intent.dataString
        }
        if (savedInstanceState == null) receiveLauncherIntent(intent)
        enableEdgeToEdge()
        val container = (application as ReelstackApplication).container
        setContent {
            ReelstackTheme {
                val reelstackViewModel: ReelstackViewModel = viewModel(
                    factory = ReelstackViewModel.Factory(container),
                )
                activeViewModel = reelstackViewModel
                val launcherReturn by reelstackViewModel.launcherReturn.collectAsStateWithLifecycle()
                androidx.compose.runtime.LaunchedEffect(launcherReturn) {
                    if (reelstackViewModel.consumeLauncherReturn()) moveTaskToBack(true)
                }
                // Every key on its way to the focused control passes here first. It is only
                // reported, never handled, so the remote works exactly as it did. See SpoleEggs.
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()
                    .onPreviewKeyEvent { app.reelstack.ui.components.SpoleEggs.key(it.nativeKeyEvent); false }) {
                val shelfActions = androidx.compose.runtime.remember(reelstackViewModel) {
                    object : app.reelstack.ui.components.SmartShelfActions {
                        override fun open(id: String) = reelstackViewModel.openSmartShelf(id)
                        override fun edit(id: String?, template: String?) = reelstackViewModel.openSmartShelfEditor(id, template)
                        override fun update(draft: app.reelstack.data.model.SmartShelf) = reelstackViewModel.updateSmartShelfDraft(draft)
                        override fun applyTemplate(template: String) = reelstackViewModel.applySmartShelfTemplate(template)
                        override fun save() = reelstackViewModel.saveSmartShelf()
                        override fun delete(id: String) = reelstackViewModel.deleteSmartShelf(id)
                        override fun close() = reelstackViewModel.closeSmartShelfEditor()
                        override fun retryFacets() = reelstackViewModel.retryCatalogueFacets()
                        override fun sort(id: String, sort: app.reelstack.data.model.SmartShelfSort) =
                            reelstackViewModel.setSmartShelfSort(id, sort)
                    }
                }
                androidx.compose.runtime.CompositionLocalProvider(
                    app.reelstack.ui.components.LocalOpenSeasonShelf provides reelstackViewModel::openSeasonShelf,
                    app.reelstack.ui.components.LocalSmartShelfActions provides shelfActions,
                ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    app.reelstack.ui.LocalProfileSwitchMotion provides reelstackViewModel.profileSwitchMotion,
                ) {
                app.reelstack.ui.StartupReveal(reelstackViewModel) {
                    // Kids mode is a separate shell beside the adult app, not a condition inside
                    // it: no rail, no tabs, no adult detail sheet. Branching here keeps that
                    // promise structural instead of a growing list of `if (isKidMode)` checks.
                    val authority by reelstackViewModel.sessionScope.collectAsStateWithLifecycle()
                    val rendered by reelstackViewModel.renderingSession.collectAsStateWithLifecycle()
                    if (rendered != authority) {
                        androidx.compose.material3.Surface(androidx.compose.ui.Modifier.fillMaxSize(),
                            color = androidx.compose.material3.MaterialTheme.colorScheme.background) { }
                    } else {
                        androidx.compose.runtime.key(authority) {
                            if (authority.kidsMode) app.reelstack.ui.kids.KidsApp(viewModel = reelstackViewModel)
                            else ReelstackApp(viewModel = reelstackViewModel)
                        }
                    }
                }
                }
                }
                // The picked picture on its way to the corner, above whichever shell is current.
                app.reelstack.ui.ProfileFlightLayer(reelstackViewModel.profileSwitchMotion)
                // Over everything and touching nothing; see SpoleEggs.
                app.reelstack.ui.components.SpoleRewindOverlay()
                val calendarShown = reelstackViewModel.uiState.collectAsStateWithLifecycle().value.activeSheet is app.reelstack.ui.AppSheet.Julekalender
                app.reelstack.ui.julekalender.CalendarEntryCover(calendarEntry, calendarShown) { calendarEntry = false }
                }
                androidx.compose.runtime.LaunchedEffect(pendingSetupLink) {
                    pendingSetupLink?.let(reelstackViewModel::importSetupLink)
                    pendingSetupLink = null
                }
                androidx.compose.runtime.LaunchedEffect(pendingLauncherOpen) {
                    val pending = pendingLauncherOpen
                    pendingLauncherOpen = null
                    val target = pending?.consume(container.connectionRepository, reelstackViewModel::selectProfile) { link, _ ->
                        reelstackViewModel.synchronizeSession()
                        link.routeInMain(
                            details = { reelstackViewModel.openRemoteDetails(it.kind, it.itemId) },
                            play = { app.reelstack.player.JellyfinPlayerActivity.open(
                                this@MainActivity, it.itemId, source = it.kind, kidsMode = container.connectionRepository.isKidMode,
                                fromStart = it.fromStart) },
                            library = { reelstackViewModel.openRemoteLibrary(it.kind, it.userId, it.itemId) },
                            profile = { reelstackViewModel.openLauncherHome() },
                            discover = { reelstackViewModel.openLauncherDiscover(it) },
                            julekalender = { reelstackViewModel.openRemoteJulekalender(it.kind, it.userId, it.itemId, it.season ?: 0) },
                        )
                    }
                    pending?.messageFor(target, container.connectionRepository)?.let { pendingLauncherMessage = it }
                }
                androidx.compose.runtime.LaunchedEffect(pendingLauncherMessage) {
                    pendingLauncherMessage?.let { resource ->
                        reelstackViewModel.openLauncherHome()
                        showLauncherMessage(resource)
                    }
                    pendingLauncherMessage = null
                }
                androidx.compose.runtime.LaunchedEffect(pendingRequests) {
                    if (pendingRequests) reelstackViewModel.openMyRequests()
                    pendingRequests = false
                }
                androidx.compose.runtime.LaunchedEffect(pendingDownloads) {
                    if (pendingDownloads) reelstackViewModel.selectTab(app.reelstack.ui.AppTab.DOWNLOADS)
                    pendingDownloads = false
                }
            }
        }
    }

    private fun receiveLauncherIntent(intent: android.content.Intent) {
        val repository = (application as ReelstackApplication).container.connectionRepository
        pendingLauncherOpen = app.reelstack.launcher.PendingLauncherOpen.from(intent, repository)
        calendarEntry = pendingLauncherOpen != null && intent.getStringExtra("launcher_action") == app.reelstack.launcher.LauncherAction.JULEKALENDER.name
        // The child shell has no snackbar host; this short message is visible in either shell.
        val message = intent.getStringExtra("launcher_message")
        pendingLauncherMessage = listOf(R.string.launcher_not_signed_in, R.string.launcher_kid_mode,
            R.string.launcher_discover_grown_ups).firstOrNull {
            message == getString(it)
        }
    }

    private fun showLauncherMessage(@androidx.annotation.StringRes resource: Int) {
        android.widget.Toast.makeText(this, resource, android.widget.Toast.LENGTH_LONG).show()
    }
}
