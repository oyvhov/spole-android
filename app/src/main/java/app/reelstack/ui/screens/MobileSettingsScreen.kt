package app.reelstack.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.reelstack.R
import app.reelstack.data.model.*
import app.reelstack.data.repository.AppPreferencesRepository
import app.reelstack.ui.*
import app.reelstack.ui.components.*
import app.reelstack.ui.theme.LocalPersonalization

/** The phone opens one group at a time; returning preserves that group's reading position. */
private val mobileSettingsCategories = listOf(
    SettingsCategory.ACCOUNTS,
    SettingsCategory.APPEARANCE,
    SettingsCategory.HOME,
    SettingsCategory.PLAYBACK,
    SettingsCategory.UPDATES,
    SettingsCategory.ABOUT,
)

@Composable
internal fun MobileSettingsScreen(state: ReelstackUiState, contentPadding: PaddingValues,
    onConnectionClick: (ServiceKind) -> Unit, onNotificationsChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit, onHomeSectionChange: (HomeSection, Boolean) -> Unit,
    onAccountClick: (ServiceKind) -> Unit, onManageLibraries: () -> Unit,
    onHomeRowOrderChange: (List<HomeRow>) -> Unit = {}, onSignOutAll: () -> Unit = {}, onAddProfile: () -> Unit = {},
    onClearLibraryCache: () -> Unit = {}, onRequestPinSetup: (String) -> Unit = {}, onDisablePin: () -> Unit = {},
    homeEditor: HomeEditorActions = HomeEditorActions(), onOpenDownloads: () -> Unit = {},
    onOwnProfile: (ServiceKind, String, String?) -> Unit = { _, _, _ -> }) {
    var page by rememberSaveable { mutableStateOf<SettingsCategory?>(null) }
    val panes = rememberSaveableStateHolder()
    LaunchedEffect(state.accountsSettingsRequest) {
        if (state.accountsSettingsRequest > 0) page = SettingsCategory.ACCOUNTS
    }
    val context = LocalContext.current.applicationContext
    val preferences = remember(context) { AppPreferencesRepository(context) }
    val options = LocalPersonalization.current
    val change: (Personalization) -> Unit = { preferences.personalization = it }
    BackHandler(page != null && state.activeSheet == null && !state.libraryChoicesOpen) { page = null }
    CompositionLocalProvider(LocalSettingsButtonStyle provides true) {
        Column(Modifier.fillMaxSize().padding(contentPadding).testTag("mobile-settings")) {
            Row(Modifier.fillMaxWidth()
                // The list's own heading stands on the rows' left line; a page's stands beside its way back.
                .padding(start = if (page == null) 36.dp else 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (page != null) IconButton(onClick = { page = null }, Modifier.testTag("settings-back")) {
                    Icon(SpoleIcons.ArrowBack, stringResource(R.string.action_back))
                }
                Text(stringResource(page?.title ?: R.string.nav_settings),
                    style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            }
            val selected = page
            key(selected) { panes.SaveableStateProvider(selected?.name ?: "INDEX") {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp).testTag("settings-feed"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selected == null) {
                        mobileSettingsCategories.forEach { destination ->
                            SettingsCategoryCard(destination, Modifier.testTag("settings-category-${destination.name}")) {
                                page = destination
                            }
                            if (destination == SettingsCategory.UPDATES && !state.isKidMode)
                                SettingsOverviewRow(stringResource(R.string.nav_downloads), offlineSettingsSummary(state.offlineDownloads),
                                    SpoleIcons.Download, modifier = Modifier.testTag("settings-downloads"), onClick = onOpenDownloads)
                        }
                    } else {
                        SettingsCategoryIntro(selected, showTitle = false)
                        SharedSettingsContent(selected, state, onConnectionClick, onNotificationsChange, onWifiOnlyChange,
                            onHomeSectionChange, onAccountClick, onManageLibraries, onHomeRowOrderChange, onSignOutAll,
                            onAddProfile, onClearLibraryCache, onRequestPinSetup, onDisablePin, homeEditor, onOwnProfile)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            } }
        }
    }
}
