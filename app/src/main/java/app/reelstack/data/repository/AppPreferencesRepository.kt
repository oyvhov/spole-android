package app.reelstack.data.repository

import android.content.Context
import androidx.core.content.edit
import app.reelstack.data.model.HomeSection
import app.reelstack.data.model.requiredMenu
import app.reelstack.data.model.decodeHomeSections
import app.reelstack.data.model.withoutCalendarSeason
import kotlinx.serialization.json.*

class AppPreferencesRepository(context: Context) {
    private val preferences = context.getSharedPreferences("reelstack_preferences", Context.MODE_PRIVATE)

    init {
        // The old default was on. Turn it off once on upgrade as well as on a fresh install;
        // subsequent explicit choices still survive repository recreation and app updates.
        if (!preferences.getBoolean("quiet_osd_default_applied", false)) {
            preferences.edit {
                putBoolean("show_playback_mode_in_osd", false)
                putBoolean("quiet_osd_default_applied", true)
            }
        }
    }

    var preferredLibrarySource: app.reelstack.data.model.ServiceKind
        get() = app.reelstack.data.model.ServiceKind.entries.firstOrNull {
            it.name == preferences.getString("preferred_library_source", null) &&
                it in setOf(app.reelstack.data.model.ServiceKind.JELLYFIN, app.reelstack.data.model.ServiceKind.EMBY)
        } ?: app.reelstack.data.model.ServiceKind.JELLYFIN
        set(value) {
            require(value in setOf(app.reelstack.data.model.ServiceKind.JELLYFIN, app.reelstack.data.model.ServiceKind.EMBY))
            preferences.edit { putString("preferred_library_source", value.name) }
        }

    /** Read once: the device does not become a television while the app is running. */
    private val television: Boolean =
        (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK) ==
            android.content.res.Configuration.UI_MODE_TYPE_TELEVISION

    init {
        // Cards took Stova's look as their standard: round corners, and focus that lifts the card.
        // Settings are saved whole, so the old standard is on disk even where nobody chose it — and
        // a television could hold WHITE as well as BOLD, from before BOLD became its standard. A
        // device still on soft corners and a white ring moves once; any other choice is kept.
        if (!preferences.getBoolean("card_style_stova_applied", false)) {
            val corners = preferences.getString("artwork_corners", null)
            val focus = preferences.getString("focus_style", null)
            preferences.edit {
                if (corners in setOf(null, "SOFT") && focus in setOf(null, "WHITE", "BOLD")) {
                    putString("artwork_corners", app.reelstack.data.model.ArtworkCorners.ROUND.name)
                    putString("focus_style", app.reelstack.data.model.FocusStyle.LIFT.name)
                }
                putBoolean("card_style_stova_applied", true)
            }
        }
    }

    /**
     * View, card size and image type per library, the way Jellyfin keeps them. Stored by library id
     * so a film library and a recordings library can differ, and read back with defaults when the
     * library is new.
     */
    fun libraryDisplay(libraryId: String): app.reelstack.data.model.LibraryDisplay =
        app.reelstack.data.model.LibraryDisplay.decode(
            preferences.getString(displayKey(libraryId), null),
        )

    fun setLibraryDisplay(libraryId: String, display: app.reelstack.data.model.LibraryDisplay) {
        if (libraryId.isBlank()) return
        preferences.edit { putString(displayKey(libraryId), display.encode()) }
    }

    private fun displayKey(libraryId: String) = "library_display." + libraryId

    var personalization: app.reelstack.data.model.Personalization
        get() = app.reelstack.data.model.Personalization(
            appLabel = preferences.getString("app_label", null)?.trim()?.take(24).orEmpty().ifBlank { "Spole" },
            accent = app.reelstack.data.model.AccentPalette.decode(preferences.getString("accent_palette", null)),
            artworkSize = app.reelstack.data.model.ArtworkSize.decode(preferences.getString("artwork_size", null)),
            autoResume = preferences.getBoolean("auto_resume", true),
            showNextEpisode = preferences.getBoolean("show_next_episode", true),
            nextEpisodeLeadSeconds = preferences.getInt("next_episode_lead", 15).coerceIn(0, 300),
            autoPlayNextEpisode = preferences.getBoolean("auto_play_next_episode", true),
            nextEpisodeDelaySeconds = preferences.getInt("next_episode_delay", 12).coerceIn(5, 60),
            showPlaybackModeInOsd = preferences.getBoolean("show_playback_mode_in_osd", false),
            lightweightTv = preferences.getBoolean("lightweight_tv", false),
            tvMenuStyle = app.reelstack.data.model.TvMenuStyle.decode(preferences.getString("tv_menu_style", null),
                preferences.getBoolean("hide_tv_sidebar", false)),
            tvHomeStyle = app.reelstack.data.model.TvHomeStyle.decode(preferences.getString("tv_home_style", null)),
            sidebarExpanded = if (preferences.contains("sidebar_expanded")) preferences.getBoolean("sidebar_expanded", true) else null,
            menuOrder = preferences.getString("menu_order", null)?.split(',') ?: app.reelstack.data.model.DEFAULT_MENU,
            hiddenMenuItems = preferences.getStringSet("menu_hidden", emptySet()).orEmpty().toSet(),
            showDownloadsInMenu = preferences.getBoolean("menu_downloads", false),
            showHomeSearchBar = preferences.getBoolean("home_search_bar", false),
            showNextUp = preferences.getBoolean("show_next_up", true),
            combineContinueWatching = preferences.getBoolean("combine_continue", false),
            showHero = preferences.getBoolean("show_hero", true),
            startInLibrary = preferences.getBoolean("start_in_library", false),
            showLibraryTitle = preferences.getBoolean("library_title", false),
            libraryCardsWide = preferences.getBoolean("library_cards_wide", true),
            libraryHubOrder = preferences.getString("library_hub_order", null)?.split(',') ?: app.reelstack.data.model.DEFAULT_LIBRARY_HUB,
            libraryHubHidden = preferences.getStringSet("library_hub_hidden", emptySet()).orEmpty().toSet(),
            libraryOrder = preferences.getString("library_order", "")!!.split(',').filter(String::isNotBlank),
            libraryHidden = preferences.getStringSet("library_hidden", emptySet()).orEmpty().toSet(),
            reduceMotion = preferences.getBoolean("reduce_motion", false),
            homeRowFormats = preferences.getString("home_row_formats", "").orEmpty().split(',').mapNotNull {
                val pair = it.split('='); if (pair.size == 2) pair[0] to pair[1] else null
            }.toMap(),
            detailBackdrop = preferences.getBoolean("detail_backdrop", true),
            showMediaInfo = preferences.getBoolean("show_media_info", false),
            slowStartup = preferences.getBoolean("slow_startup", false),
            visualTheme = app.reelstack.data.model.VisualTheme.decode(preferences.getString("visual_theme", null)),
            artworkCorners = app.reelstack.data.model.ArtworkCorners.decode(preferences.getString("artwork_corners", null)),
            focusStyle = app.reelstack.data.model.FocusStyle.decode(preferences.getString("focus_style", null), television),
            highContrast = preferences.getBoolean("high_contrast", false),
            seasonalDecor = app.reelstack.data.model.SeasonalDecor.decode(preferences.getString("seasonal_decor", null),
                preferences.getBoolean("seasonal_ornament", true)),
            seasonCalendar = preferences.getBoolean("season_calendar", false),
            showLibraryCardNames = preferences.getBoolean("library_card_names", true),
            watchNextEnabled = preferences.getBoolean("watch_next_enabled", false),
            subtitleStyle = app.reelstack.data.model.SubtitleStyle.entries.firstOrNull { it.name == preferences.getString("subtitle_style", null) } ?: app.reelstack.data.model.SubtitleStyle.CLEAN,
            preferredSubtitleLanguage = app.reelstack.data.model.SubtitleLanguage.decode(preferences.getString("subtitle_language", null), app.reelstack.data.model.SubtitleLanguage.NORWEGIAN),
            fallbackSubtitleLanguage = app.reelstack.data.model.SubtitleLanguage.decode(preferences.getString("subtitle_fallback", null), app.reelstack.data.model.SubtitleLanguage.ENGLISH),
        )
        set(shown) = preferences.edit {
            // Screens save what they were shown; the calendar's season must not be stored with it.
            val value = shown.withoutCalendarSeason()
            putString("app_label", value.appLabel.trim().take(24).ifBlank { "Spole" })
            putString("accent_palette", value.accent.name)
            putString("artwork_size", value.artworkSize.name)
            putBoolean("auto_resume", value.autoResume)
            putBoolean("show_next_episode", value.showNextEpisode)
            putInt("next_episode_lead", value.nextEpisodeLeadSeconds.coerceIn(0, 300))
            putBoolean("auto_play_next_episode", value.autoPlayNextEpisode)
            putInt("next_episode_delay", value.nextEpisodeDelaySeconds.coerceIn(5, 60))
            putBoolean("show_playback_mode_in_osd", value.showPlaybackModeInOsd)
            putBoolean("lightweight_tv", value.lightweightTv)
            putBoolean("hide_tv_sidebar", value.hideTvSidebar)
            putString("tv_menu_style", value.tvMenuStyle.name)
            putString("tv_home_style", value.tvHomeStyle.name)
            value.sidebarExpanded?.let { putBoolean("sidebar_expanded", it) } ?: remove("sidebar_expanded")
            putString("menu_order", value.menuOrder.joinToString(","))
            putStringSet("menu_hidden", value.hiddenMenuItems.intersect(app.reelstack.data.model.DEFAULT_MENU.toSet()) - value.requiredMenu())
            putBoolean("menu_downloads", value.showDownloadsInMenu)
            putBoolean("home_search_bar", value.showHomeSearchBar)
            putBoolean("show_next_up", value.showNextUp)
            putBoolean("combine_continue", value.combineContinueWatching)
            putBoolean("show_hero", value.showHero)
            putBoolean("start_in_library", value.startInLibrary)
            putBoolean("library_title", value.showLibraryTitle)
            putBoolean("library_cards_wide", value.libraryCardsWide)
            putString("library_hub_order", value.libraryHubOrder.joinToString(","))
            putStringSet("library_hub_hidden", value.libraryHubHidden)
            putString("library_order", value.libraryOrder.joinToString(","))
            putStringSet("library_hidden", value.libraryHidden)
            putBoolean("reduce_motion", value.reduceMotion)
            putString("home_row_formats", value.homeRowFormats.entries.joinToString(",") { "${it.key}=${it.value}" })
            putBoolean("detail_backdrop", value.detailBackdrop)
            putBoolean("show_media_info", value.showMediaInfo)
            putBoolean("slow_startup", value.slowStartup)
            putString("visual_theme", value.visualTheme.name)
            putString("artwork_corners", value.artworkCorners.name)
            putString("focus_style", value.focusStyle.name)
            putBoolean("high_contrast", value.highContrast)
            putString("seasonal_decor", value.seasonalDecor.name)
            putBoolean("season_calendar", value.seasonCalendar)
            putBoolean("library_card_names", value.showLibraryCardNames)
            putBoolean("watch_next_enabled", value.watchNextEnabled)
            putString("subtitle_style", value.subtitleStyle.name)
            putString("subtitle_language", value.preferredSubtitleLanguage.name)
            putString("subtitle_fallback", value.fallbackSubtitleLanguage.name)
            // Switches that no longer exist. Their behaviour is now fixed, so a stale "off" must
            // not survive in the file where a later version could read it again.
            listOf("hero_rotate", "hero_logo", "hero_compact", "library_hub", "show_upcoming_episodes",
                "show_ratings", "show_quality", "seasonal_ornament").forEach(::remove)
        }

    fun observePersonalization(onChange: (app.reelstack.data.model.Personalization) -> Unit): () -> Unit {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key in setOf("app_label", "watch_next_enabled", "subtitle_style", "library_card_names", "accent_palette", "artwork_size", "auto_resume", "sidebar_expanded", "hide_tv_sidebar", "tv_menu_style", "tv_home_style", "menu_order", "menu_hidden",
                    "menu_downloads", "home_search_bar",
                    "show_next_up", "combine_continue", "show_hero", "slow_startup",
                    "visual_theme", "artwork_corners", "focus_style", "high_contrast",
                    "seasonal_decor", "season_calendar", "show_next_episode", "next_episode_lead", "auto_play_next_episode",
                    "next_episode_delay", "show_playback_mode_in_osd", "lightweight_tv", "detail_backdrop", "show_media_info",
                    "start_in_library", "reduce_motion", "home_row_formats", "library_title", "library_cards_wide", "library_hub_order", "library_hub_hidden", "library_order", "library_hidden", "subtitle_language", "subtitle_fallback")) onChange(personalization)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onChange(personalization)
        return { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    /** Null preserves the existing default; an empty saved set explicitly selects nothing. */
    fun selectedLibraryIds(connection: app.reelstack.data.model.ServiceConnection): Set<String>? =
        preferences.getStringSet(libraryKey(connection), null)?.toSet()

    fun setSelectedLibraryIds(connection: app.reelstack.data.model.ServiceConnection, ids: Set<String>) {
        preferences.edit { putStringSet(libraryKey(connection), ids.toSet()) }
    }

    fun libraryShortcuts(connection: app.reelstack.data.model.ServiceConnection): List<Pair<String, String>> = runCatching {
        Json.parseToJsonElement(preferences.getString("pins_" + libraryKey(connection), "{}")!!).jsonObject
            .map { it.key to it.value.jsonPrimitive.content }
            .filter { selectedLibraryIds(connection)?.contains(it.first) != false }
    }.getOrDefault(emptyList())

    fun setLibraryShortcuts(connection: app.reelstack.data.model.ServiceConnection, shortcuts: List<Pair<String, String>>) {
        preferences.edit { putString("pins_" + libraryKey(connection), buildJsonObject {
            shortcuts.distinctBy { it.first }.forEach { (id, name) -> put(id, name) }
        }.toString()) }
    }

    fun libraryIcons(connection: app.reelstack.data.model.ServiceConnection): Map<String, app.reelstack.data.model.LibraryIcon> = runCatching {
        Json.parseToJsonElement(preferences.getString("icons_" + libraryKey(connection), "{}")!!).jsonObject.mapNotNull { (key, value) ->
            app.reelstack.data.model.LibraryIcon.entries.find { it.name == value.jsonPrimitive.content }?.let { key to it }
        }.toMap()
    }.getOrDefault(emptyMap())

    fun setLibraryIcons(connection: app.reelstack.data.model.ServiceConnection, icons: Map<String, app.reelstack.data.model.LibraryIcon>) {
        preferences.edit { putString("icons_" + libraryKey(connection), buildJsonObject { icons.forEach { (id, icon) -> put(id, icon.name) } }.toString()) }
    }

    fun includesLibrary(connection: app.reelstack.data.model.ServiceConnection,
        view: app.reelstack.data.network.RemoteLibraryView): Boolean =
        selectedLibraryIds(connection)?.contains(view.id) ?: true

    fun librarySelectionFingerprint(connections: List<app.reelstack.data.model.ServiceConnection>): String =
        connections.filter { it.kind == app.reelstack.data.model.ServiceKind.JELLYFIN }.sortedBy { it.identity }
            .joinToString("|") { connection -> libraryKey(connection) + ":" +
                (selectedLibraryIds(connection)?.sorted()?.joinToString(",") ?: "default") }

    private fun libraryKey(connection: app.reelstack.data.model.ServiceConnection): String {
        val identity = "${connection.kind}|${connection.identity.trimEnd('/')}|${connection.userId}"
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(identity.toByteArray(Charsets.UTF_8))
        return "library_selection_" + digest.joinToString("") { "%02x".format(it) }
    }

    var onboardingCompleted: Boolean
        get() = preferences.getBoolean("onboarding_completed", false)
        set(value) = preferences.edit { putBoolean("onboarding_completed", value) }

    var notificationsEnabled: Boolean
        get() = preferences.getBoolean(KEY_NOTIFICATIONS, true)
        set(value) = preferences.edit { putBoolean(KEY_NOTIFICATIONS, value) }

    var wifiOnly: Boolean
        get() = preferences.getBoolean(KEY_WIFI_ONLY, false)
        set(value) = preferences.edit { putBoolean(KEY_WIFI_ONLY, value) }

    /** Local-only, profile-scoped search recall. Queries never leave the device as telemetry. */
    fun searchHistory(profileId: String): List<String> = runCatching {
        Json.parseToJsonElement(preferences.getString(searchHistoryKey(profileId), "[]")!!).jsonArray
            .mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }
            .filter { it.length in 2..120 && it.none(Char::isISOControl) }
            .distinct()
            .take(12)
    }.getOrDefault(emptyList())

    fun rememberSearch(profileId: String, query: String) {
        val cleaned = query.trim().take(120)
        if (cleaned.length < 2 || cleaned.any(Char::isISOControl)) return
        preferences.edit {
            putString(searchHistoryKey(profileId), buildJsonArray {
                add(JsonPrimitive(cleaned))
                searchHistory(profileId).filterNot { it.equals(cleaned, ignoreCase = true) }.take(11)
                    .forEach { add(JsonPrimitive(it)) }
            }.toString())
        }
    }

    fun clearSearchHistory(profileId: String) { preferences.edit { remove(searchHistoryKey(profileId)) } }

    private fun searchHistoryKey(profileId: String): String {
        val stable = profileId.ifBlank { "adult" }
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(stable.toByteArray(Charsets.UTF_8))
        return "search_history_" + digest.joinToString("") { "%02x".format(it) }
    }

    /** A profile's own smart shelves and changed presets. Presets nobody has touched are not stored. */
    fun smartShelves(profileId: String): List<app.reelstack.data.model.SmartShelf> =
        app.reelstack.data.model.SmartShelf.decodeAll(preferences.getString(smartShelvesKey(profileId), null))

    fun setSmartShelves(profileId: String, shelves: List<app.reelstack.data.model.SmartShelf>) {
        preferences.edit { putString(smartShelvesKey(profileId), app.reelstack.data.model.SmartShelf.encodeAll(shelves)) }
    }

    /** Calendars a profile has hidden from Home's "Dagens luker", as calendar key ids. Other profiles are unaffected. */
    fun hiddenJulekalendrar(profileId: String): Set<String> =
        preferences.getStringSet(hiddenJulekalendrarKey(profileId), emptySet()).orEmpty().toSet()

    fun setHiddenJulekalendrar(profileId: String, keys: Set<String>) {
        preferences.edit { putStringSet(hiddenJulekalendrarKey(profileId), keys.toSet()) }
    }

    private fun hiddenJulekalendrarKey(profileId: String): String =
        "julekalender_hidden_" + searchHistoryKey(profileId).removePrefix("search_history_")

    /** Developer override of "today" for the advent calendar. Only ever read in debug builds and calendar test builds. */
    val debugJuleDate: java.time.LocalDate?
        get() = preferences.getString(KEY_DEBUG_JULE_DATE, null)?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }

    fun setDebugJuleDate(date: java.time.LocalDate?) {
        preferences.edit { if (date == null) remove(KEY_DEBUG_JULE_DATE) else putString(KEY_DEBUG_JULE_DATE, date.toString()) }
    }

    private fun smartShelvesKey(profileId: String): String =
        "smart_shelves_" + searchHistoryKey(profileId).removePrefix("search_history_")

    /**
     * Every Home row, per server, in order and with its switch. The first read carries the older
     * row order, section switches and next-up switch over; after that this key is the one truth.
     */
    var homeLayout: app.reelstack.data.model.HomeLayout
        get() = app.reelstack.data.model.HomeLayout.decode(preferences.getString(KEY_HOME_LAYOUT, null))
            ?: app.reelstack.data.model.HomeLayout.fromLegacy(homeRowOrder, visibleHomeSections, personalization.showNextUp)
                .also { migrated -> preferences.edit { putString(KEY_HOME_LAYOUT, migrated.encode()) } }
        set(value) = preferences.edit { putString(KEY_HOME_LAYOUT, value.encode()) }

    /**
     * Which of [connection]'s libraries feed each of its Home rows. Kept per account, because
     * library ids belong to one server. The first read copies the Library-tab selection, which is
     * what decided Home before the two were separated; after that each has its own choice.
     */
    fun homeLibraries(connection: app.reelstack.data.model.ServiceConnection): app.reelstack.data.model.HomeLibraryChoice {
        val key = "home_" + libraryKey(connection)
        app.reelstack.data.model.HomeLibraryChoice.decode(preferences.getString(key, null))?.let { return it }
        return app.reelstack.data.model.HomeLibraryChoice.fromLibrarySelection(selectedLibraryIds(connection))
            .also { migrated -> preferences.edit { putString(key, migrated.encode()) } }
    }

    fun setHomeLibraries(connection: app.reelstack.data.model.ServiceConnection, choice: app.reelstack.data.model.HomeLibraryChoice) {
        preferences.edit { putString("home_" + libraryKey(connection), choice.encode()) }
    }

    /** Media servers' Home library choices, as the media-cache fingerprint needs them. */
    fun homeLibrariesFingerprint(connections: List<app.reelstack.data.model.ServiceConnection>): String =
        connections.filter { it.kind in app.reelstack.data.model.HOME_MEDIA_SOURCES && it.baseUrl.isNotBlank() }
            .sortedBy { it.kind.ordinal }
            .joinToString("|") { connection -> "${connection.kind}:" + homeLibraries(connection).fingerprint }

    /** Superseded by [homeLayout]; setting it hands the choice back to these older keys. */
    var homeRowOrder: List<app.reelstack.data.model.HomeRow>
        get() = app.reelstack.data.model.decodeHomeRowOrder(preferences.getString("home_row_order", null))
        set(value) = preferences.edit {
            putString("home_row_order", app.reelstack.data.model.decodeHomeRowOrder(value.joinToString(",") { it.name }).joinToString(",") { it.name })
            remove(KEY_HOME_LAYOUT)
        }

    var visibleHomeSections: Set<HomeSection>
        get() {
            val saved = preferences.getStringSet(KEY_HOME_SECTIONS, null)
            val decoded = decodeHomeSections(saved)
            // Add the new shared rails once for existing installations. After the first read, the
            // normal setter owns the choice so a user can turn them off again.
            if (saved != null && saved.isNotEmpty() &&
                preferences.getInt(KEY_HOME_SECTIONS_VERSION, 0) < HOME_SECTIONS_VERSION
            ) {
                val migrated = decoded + HomeSection.RECOMMENDATIONS + HomeSection.RECENT_RELEASES +
                    HomeSection.CONTINUE_WATCHING + HomeSection.FAVOURITES
                preferences.edit {
                    putStringSet(KEY_HOME_SECTIONS, migrated.mapTo(mutableSetOf()) { it.name })
                    putInt(KEY_HOME_SECTIONS_VERSION, HOME_SECTIONS_VERSION)
                }
                return migrated
            }
            return decoded
        }
        set(value) = preferences.edit {
            putStringSet(KEY_HOME_SECTIONS, value.mapTo(mutableSetOf()) { it.name })
            putInt(KEY_HOME_SECTIONS_VERSION, HOME_SECTIONS_VERSION)
            remove(KEY_HOME_LAYOUT)
        }

    private companion object {
        const val KEY_HOME_LAYOUT = "home_layout"
        const val KEY_DEBUG_JULE_DATE = "debug_jule_date"
        const val KEY_NOTIFICATIONS = "notifications_enabled"
        const val KEY_WIFI_ONLY = "wifi_only"
        const val KEY_HOME_SECTIONS = "home_sections"
        const val KEY_HOME_SECTIONS_VERSION = "home_sections_version"
        // 4: Favourites. A section added after someone saved their choices is absent from that
        // saved set, and absent reads as "off" — so a new row would never appear for anyone who
        // had ever opened the settings. The version says which additions this install has seen.
        const val HOME_SECTIONS_VERSION = 4
    }
}
