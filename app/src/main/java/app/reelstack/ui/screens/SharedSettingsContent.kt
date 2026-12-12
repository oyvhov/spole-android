package app.reelstack.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil3.imageLoader
import app.reelstack.R
import app.reelstack.data.model.*
import app.reelstack.data.repository.AppPreferencesRepository
import app.reelstack.ui.*
import app.reelstack.ui.components.*
import app.reelstack.ui.theme.LocalPersonalization

internal enum class SettingsCategory(val title: Int, val hint: Int, val icon: ImageVector) {
    APPEARANCE(R.string.personal_appearance, R.string.settings_tv_appearance_hint, app.reelstack.ui.components.SpoleIcons.Palette),
    /** Home, Library and the menu. They were two categories on a television, and the library was in both. */
    HOME(R.string.settings_home_navigation, R.string.settings_tv_home_hint, app.reelstack.ui.components.SpoleIcons.Screen),
    PLAYBACK(R.string.personal_playback, R.string.settings_tv_playback_hint, app.reelstack.ui.components.SpoleIcons.Play),
    ACCOUNTS(R.string.settings_services, R.string.settings_tv_accounts_hint, app.reelstack.ui.components.SpoleIcons.Server),
    UPDATES(R.string.settings_updates, R.string.settings_tv_updates_hint, app.reelstack.ui.components.SpoleIcons.Bell),
    ABOUT(R.string.settings_about, R.string.settings_tv_about_hint, app.reelstack.ui.components.SpoleIcons.Info),
}


@Composable
internal fun SharedSettingsContent(category: SettingsCategory, state: ReelstackUiState,
    onConnectionClick: (ServiceKind) -> Unit, onNotificationsChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit, onHomeSectionChange: (HomeSection, Boolean) -> Unit,
    onAccountClick: (ServiceKind) -> Unit, onManageLibraries: () -> Unit,
    onHomeRowOrderChange: (List<HomeRow>) -> Unit, onSignOutAll: () -> Unit, onAddProfile: () -> Unit = {},
    onClearLibraryCache: () -> Unit = {}, onRequestPinSetup: (String) -> Unit = {},
    onDisablePin: () -> Unit = {}, homeEditor: HomeEditorActions = HomeEditorActions(),
    onOwnProfile: (ServiceKind, String, String?) -> Unit = { _, _, _ -> }) {
    val context = LocalContext.current.applicationContext
    val preferences = remember(context) { AppPreferencesRepository(context) }
    val options = LocalPersonalization.current
    val change: (Personalization) -> Unit = { preferences.personalization = it }
    when(category) {
        SettingsCategory.APPEARANCE -> {
            VisualThemeSettings(options, change, (state.recentMovies + state.recentSeries).take(3))
        }
        SettingsCategory.HOME -> {
            // One editor per page, built the same way: every row with its switch, its place and its
            // own choices. Home's rows used to be four settings; the library page's were three places,
            // two of which could hide a library, and a switch that replaced the whole page.
            SettingsGroup(stringResource(R.string.settings_pages_group))
            HomeLayoutSetting(state, homeEditor)
            LibraryCustomizationSetting(onManageLibraries)
            TvMenuSettings(options, change)
        }
        SettingsCategory.PLAYBACK -> {
            SettingsGroup(stringResource(R.string.settings_playback_start_group))
            SettingsToggleRow(stringResource(R.string.personal_resume), stringResource(R.string.personal_resume_note),
                options.autoResume, "auto-resume") { change(options.copy(autoResume = it)) }
            SettingsGroup(stringResource(R.string.settings_playback_media_group))
            SubtitleLanguageSettings(options, change)
            SubtitleAppearanceSetting(options.subtitleStyle) { change(options.copy(subtitleStyle = it)) }
            SettingsGroup(stringResource(R.string.settings_language_group))
            LanguagePreference(compact = true)
            SettingsGroup(stringResource(R.string.settings_playback_next_group))
            NextEpisodeSettings(options, change)
            SettingsGroup(stringResource(R.string.settings_playback_quality_group))
            SettingsToggleRow(stringResource(R.string.tv_slow_startup), stringResource(R.string.settings_tv_startup_hint),
                options.slowStartup, "slow-startup") { change(options.copy(slowStartup = it)) }
        }
        SettingsCategory.ACCOUNTS -> ServicesSettings(state, onConnectionClick, onAccountClick, onSignOutAll, onAddProfile,
            onRequestPinSetup, onDisablePin, onOwnProfile)
        SettingsCategory.UPDATES -> {
            app.reelstack.update.AppUpdateSettings(grouped = !isTelevision())
            val isTelevision = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK) == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
            if (!isTelevision) {
                SettingsToggleRow(stringResource(R.string.settings_notifications), stringResource(R.string.settings_notifications_note),
                    state.notificationsEnabled, "settings-notifications", onNotificationsChange)
                SettingsToggleRow(stringResource(R.string.settings_wifi), stringResource(R.string.settings_wifi_note),
                    state.wifiOnly, "settings-wifi", onWifiOnlyChange)
            }
        }
        SettingsCategory.ABOUT -> {
            AppIdentity()
            AppIdentitySettings(options, change)
            LibraryCacheRow(onClearLibraryCache)
            ImageCacheRow()
            CrashReportRow()
            AttributionCard()
            if (app.reelstack.ui.juleTestDateAllowed) DebugJuleDateRow(preferences)
            if (app.reelstack.ui.juleTestDateAllowed) DebugJuleResetRow()
        }
    }
}

@Composable
private fun ImageCacheRow() {
    val context = LocalContext.current.applicationContext
    var cleared by remember { mutableStateOf(false) }
    SettingsActionRow(
        stringResource(R.string.image_cache_clear),
        stringResource(if (cleared) R.string.image_cache_cleared else R.string.image_cache_clear_hint),
        "clear-image-cache",
    ) {
        context.imageLoader.memoryCache?.clear()
        context.imageLoader.diskCache?.clear()
        cleared = true
    }
}

@Composable
private fun LibraryCacheRow(onClear: () -> Unit) {
    var cleared by remember { mutableStateOf(false) }
    SettingsActionRow(
        stringResource(R.string.library_cache_clear),
        stringResource(if (cleared) R.string.library_cache_cleared else R.string.library_cache_clear_hint),
        "clear-library-cache",
    ) {
        onClear()
        cleared = true
    }
}

/** Debug and calendar test builds only: pretend it is another day so the advent calendar can be tried out of season. */
@Composable
private fun DebugJuleDateRow(preferences: AppPreferencesRepository) {
    val year = java.time.LocalDate.now().year
    val choices = listOf<java.time.LocalDate?>(null, java.time.LocalDate.of(year, 11, 24), java.time.LocalDate.of(year, 12, 7),
        java.time.LocalDate.of(year, 12, 24), java.time.LocalDate.of(year, 12, 27))
    var current by remember { mutableStateOf(preferences.debugJuleDate) }
    val label = current?.let { "${it.dayOfMonth}. ${stringResource(if (it.monthValue == 11) R.string.julekalender_debug_nov else R.string.julekalender_debug_des)}" }
        ?: stringResource(R.string.julekalender_debug_off)
    SettingsActionRow(stringResource(R.string.julekalender_debug_title), label, "debug-jule-date") {
        val next = choices[(choices.indexOf(current).coerceAtLeast(0) + 1) % choices.size]
        preferences.setDebugJuleDate(next)
        current = next
    }
}

/** Calendar test builds only: every profile's calendar episodes become unwatched, from door 1 again. */
@Composable
private fun DebugJuleResetRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var busy by remember { mutableStateOf(false) }
    val summary = if (busy) stringResource(R.string.julekalender_debug_reset_busy)
        else result?.let { (done, failed) -> stringResource(R.string.julekalender_debug_reset_done, done, failed) }
            ?: stringResource(R.string.julekalender_debug_reset_hint)
    SettingsActionRow(stringResource(R.string.julekalender_debug_reset_title), summary, "debug-jule-reset") {
        if (busy) return@SettingsActionRow
        val container = (context.applicationContext as? app.reelstack.ReelstackApplication)?.container ?: return@SettingsActionRow
        busy = true
        scope.launch {
            result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val repository = container.connectionRepository
                val connections = repository.listProfiles().flatMap { repository.list(it.id) }
                    .filter { (it.kind == ServiceKind.JELLYFIN || it.kind == ServiceKind.EMBY) && it.baseUrl.isNotBlank() && it.token.isNotBlank() }
                    .distinctBy { Triple(it.kind, it.baseUrl, it.userId) }
                var failed = 0
                val done = connections.sumOf { connection ->
                    runCatching {
                        val calendars = container.mediaSyncRepository.julekalendrar(connection, java.time.LocalDate.now(), java.time.ZoneId.systemDefault())
                        resetJulekalenderWatched(calendars,
                            unplay = { runCatching { container.mediaSyncRepository.setPlayed(connection, it, false) }.onFailure { failed++ } },
                            clearPlace = { runCatching { container.mediaSyncRepository.clearResume(connection, it) }.onFailure { failed++ } })
                    }.getOrElse { failed++; 0 }
                }
                app.reelstack.data.julekalender.JulekalenderCache.shared.clear()
                done to failed
            }
            busy = false
        }
    }
}
