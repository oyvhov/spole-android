package app.reelstack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import app.reelstack.R
import app.reelstack.data.model.*
import app.reelstack.ui.theme.LocalPersonalization

@Composable
internal fun SettingsActionRow(title: String, summary: String, tag: String, onClick: () -> Unit) =
    SettingsActionRow(title, summary, tag, null, onClick)

@Composable
internal fun SettingsActionRow(title: String, summary: String, tag: String, icon: ImageVector?, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).settingsSurface(interaction)
        .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current,
            role = Role.Button, onClick = onClick).testTag(tag).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        icon?.let { SettingsIconBadge(it) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (summary.isNotBlank()) Text(summary, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 3.dp))
        }
        Icon(app.reelstack.ui.components.SpoleIcons.ChevronRight, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * A setting whose summary *is* its value.
 *
 * [SettingsActionRow] stacks its summary under the title, which is right for a row whose second
 * line is a sentence explaining what pressing it does. For a choice it was wrong twice over: the
 * value is one or two words, so the row was two lines tall for no reason, and the whole right-hand
 * half of a television-width row sat empty while the answer hid under the question.
 *
 * The swatch comes with it. Reading "Korall" tells you which name you picked; the dot beside it
 * tells you what you actually chose, without opening the list again to look.
 */
@Composable
internal fun SettingsChoiceRow(
    title: String,
    value: String,
    tag: String,
    swatch: Color? = null,
    preview: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val dot: @Composable () -> Unit = {
        // A circle, not a rounded square. A dark swatch — and half of these are dark, because half
        // of them are backgrounds — sat in a settings row looking exactly like an unticked checkbox.
        if (swatch != null) Box(Modifier.size(16.dp)
            .background(swatch, androidx.compose.foundation.shape.CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, androidx.compose.foundation.shape.CircleShape))
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // One line needs room for both halves. A phone is 360 dp wide and "Storleik på omslag og
        // bilete" alone fills it, so below this the value goes back under the title rather than
        // squeezing the question down to an ellipsis.
        val inline = (maxWidth - if (preview != null) 76.dp else 0.dp) / androidx.compose.ui.platform.LocalDensity.current.fontScale >= 420.dp
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).settingsSurface(interaction)
            .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button, onClick = onClick).testTag(tag).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            preview?.invoke()
            if (inline) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                dot()
                Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            } else {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 3.dp)) {
                        dot()
                        Text(value, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
            Icon(app.reelstack.ui.components.SpoleIcons.ChevronRight, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun SettingsToggleRow(title: String, summary: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).settingsSurface(interaction)
        .toggleable(checked, role = Role.Switch, interactionSource = interaction,
            indication = androidx.compose.foundation.LocalIndication.current, onValueChange = onChange)
        .testTag(tag).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (summary.isNotBlank()) Text(summary, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 3.dp))
        }
        SpoleSwitch(checked)
    }
}

@Composable
internal fun <T> ThemeChoice(title: String, selected: T, options: List<T>, prefix: String,
    label: @Composable (T) -> String, swatch: ((T) -> Color)? = null, onChange: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val visual = hasSettingsPreview(selected)
    SettingsChoiceRow(title, label(selected), "theme-choice-$prefix",
        swatch = if (visual) null else swatch?.invoke(selected),
        preview = if (visual) { { SettingsOptionPreview(selected) } } else null) { open = true }
    if (open) SpoleChoiceDialog(onDismiss = { open = false }, title = title,
        content = {
            val selectedFocus = remember { FocusRequester() }
            val tv = androidx.compose.ui.platform.LocalConfiguration.current.uiMode and
                android.content.res.Configuration.UI_MODE_TYPE_MASK == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
            LaunchedEffect(Unit) { if(tv) { withFrameNanos { }; selectedFocus.requestFocus() } }
            Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { option ->
                    val interaction = remember { MutableInteractionSource() }
                    val shape = RoundedCornerShape(12.dp)
                    Row(Modifier.fillMaxWidth().heightIn(min = app.reelstack.ui.theme.ReelLayout.SettingsMinHeight)
                        .then(if (option == selected) Modifier.focusRequester(selectedFocus) else Modifier)
                        .settingsSurface(interaction, shape, option == selected)
                        .selectable(option == selected, role = Role.RadioButton, interactionSource = interaction,
                            indication = androidx.compose.foundation.LocalIndication.current,
                            onClick = { onChange(option); open = false }).testTag("$prefix-$option")
                        .padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (hasSettingsPreview(option)) SettingsOptionPreview(option)
                        else if (swatch != null) Box(Modifier.size(26.dp).background(swatch(option), RoundedCornerShape(7.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(7.dp)))
                        Text(label(option), Modifier.weight(1f))
                        if (option == selected) Icon(app.reelstack.ui.components.SpoleIcons.Done, null, tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        })
}

@Composable
internal fun VisualThemeSettings(value: Personalization, onChange: (Personalization) -> Unit,
    artwork: List<LibraryMedia> = emptyList()) {
    val television = isTelevision()
    // [value] is what the screen shows, so during a calendar season it carries the season's colours.
    // The mood and accent rows edit what is stored underneath, and say so by showing it.
    val stored = value.withoutCalendarSeason()
    val choice = SeasonChoice.of(value)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (Season.of(value) != Season.NONE) SeasonalThemeBanner(options = value, preview = true)
        ThemePreview(value, artwork)
        // A season is a pairing, not a background: red on a red ground is not Christmas, it is a
        // warning. This row sets the mood and the accent together, and the two rows under it still
        // let anyone pull them apart again.
        SettingsGroup(stringResource(R.string.refine_group_colours))
        ThemeChoice(stringResource(R.string.settings_season_title), choice, SeasonChoice.entries, "season",
            { stringResource(when (it) {
                SeasonChoice.NONE -> R.string.theme_season_none
                SeasonChoice.CALENDAR -> R.string.theme_season_calendar
                SeasonChoice.CHRISTMAS -> R.string.theme_season_christmas
                SeasonChoice.HALLOWEEN -> R.string.theme_season_halloween
            }) }) { onChange(it.applyTo(value)) }
        if (choice == SeasonChoice.CALENDAR) SeasonCalendarNote(value)
        if (choice != SeasonChoice.NONE) ThemeChoice(stringResource(R.string.theme_decor), value.seasonalDecor,
            SeasonalDecor.entries, "decor", { stringResource(when (it) {
                SeasonalDecor.OFF -> R.string.theme_decor_off
                SeasonalDecor.CALM -> R.string.theme_decor_calm
                SeasonalDecor.FULL -> R.string.theme_decor_full
            }) }) { onChange(value.copy(seasonalDecor = it)) }
        if (choice != SeasonChoice.NONE) Text(stringResource(when (value.seasonalDecor) {
            SeasonalDecor.OFF -> R.string.theme_decor_off_hint
            SeasonalDecor.CALM -> R.string.theme_decor_calm_hint
            SeasonalDecor.FULL -> R.string.theme_decor_full_hint
        }), Modifier.padding(horizontal = 16.dp).testTag("theme-decor-hint"),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ThemeChoice(stringResource(R.string.theme_background), stored.visualTheme, VisualTheme.entries, "mood",
            { stringResource(when(it) {
                VisualTheme.FOREST -> R.string.theme_forest; VisualTheme.MIDNIGHT -> R.string.theme_midnight
                VisualTheme.CINEMA -> R.string.theme_cinema; VisualTheme.PLUM -> R.string.theme_plum
                VisualTheme.NOEL -> R.string.theme_noel; VisualTheme.HALLOWEEN -> R.string.theme_halloween
            }) }, { Color(it.surface) }) { onChange(value.copy(visualTheme = it)) }
        ThemeChoice(stringResource(R.string.personal_accent), stored.accent, AccentPalette.entries, "accent",
            { stringResource(when(it) {
                AccentPalette.LIME -> R.string.personal_lime; AccentPalette.OCEAN -> R.string.personal_ocean
                AccentPalette.IRIS -> R.string.personal_iris; AccentPalette.CORAL -> R.string.personal_coral
                AccentPalette.GOLD -> R.string.theme_gold; AccentPalette.MINT -> R.string.theme_mint
                AccentPalette.ROSE -> R.string.theme_rose; AccentPalette.PEARL -> R.string.theme_pearl
                AccentPalette.HOLLY -> R.string.theme_holly; AccentPalette.PUMPKIN -> R.string.theme_pumpkin
            }) }, { Color(it.argb) }) { onChange(value.copy(accent = it)) }
        SettingsGroup(stringResource(R.string.refine_group_art))
        SettingsToggleRow(stringResource(R.string.detail_backdrop), stringResource(R.string.detail_backdrop_hint),
            value.detailBackdrop, "detail-backdrop") { onChange(value.copy(detailBackdrop = it)) }
        SettingsToggleRow(stringResource(R.string.show_media_info), stringResource(R.string.show_media_info_hint),
            value.showMediaInfo, "show-media-info") { onChange(value.copy(showMediaInfo = it)) }
        ThemeChoice(stringResource(R.string.personal_artwork), value.artworkSize, ArtworkSize.entries, "artwork",
            { stringResource(when(it) { ArtworkSize.COMPACT -> R.string.personal_compact
                ArtworkSize.STANDARD -> R.string.personal_standard; ArtworkSize.LARGE -> R.string.personal_large }) }) {
            onChange(value.copy(artworkSize = it)) }
        ThemeChoice(stringResource(R.string.theme_corners), value.artworkCorners, ArtworkCorners.entries, "corners",
            { stringResource(when(it) { ArtworkCorners.CRISP -> R.string.theme_crisp
                ArtworkCorners.SOFT -> R.string.theme_soft; ArtworkCorners.ROUND -> R.string.theme_round }) }) {
            onChange(value.copy(artworkCorners = it)) }
        SettingsGroup(stringResource(R.string.refine_group_reading))
        SettingsToggleRow(stringResource(R.string.design_reduce_motion), stringResource(R.string.refine_motion_hint), value.reduceMotion, "reduce-motion") { onChange(value.copy(reduceMotion = it)) }
        ThemeChoice(stringResource(R.string.theme_focus), value.focusStyle, FocusStyle.entries, "focus",
            { stringResource(when(it) { FocusStyle.LIFT -> R.string.theme_focus_lift; FocusStyle.WHITE -> R.string.theme_focus_white
                FocusStyle.ACCENT -> R.string.theme_focus_accent; FocusStyle.BOLD -> R.string.theme_focus_bold }) }) {
            onChange(value.copy(focusStyle = it)) }
        SettingsToggleRow(stringResource(R.string.theme_contrast), stringResource(R.string.theme_contrast_hint),
            value.highContrast, "theme-contrast") { onChange(value.copy(highContrast = it)) }
        if (television) ThemeChoice(stringResource(R.string.tv_menu_style), value.tvMenuStyle, TvMenuStyle.choices, "tv-menu-style",
            { stringResource(when (it) {
                TvMenuStyle.SIDEBAR -> R.string.tv_menu_sidebar
                TvMenuStyle.HIDDEN_SIDEBAR -> R.string.tv_menu_hidden_sidebar
                TvMenuStyle.TOP_BAR -> R.string.tv_menu_top_bar
            }) }) { onChange(value.copy(tvMenuStyle = it)) }
        if (television) ThemeChoice(stringResource(R.string.tv_home_style), value.tvHomeStyle,
            app.reelstack.data.model.TvHomeStyle.entries, "tv-home-style",
            { stringResource(when (it) {
                app.reelstack.data.model.TvHomeStyle.HERO -> R.string.tv_home_hero
                app.reelstack.data.model.TvHomeStyle.CANVAS -> R.string.tv_home_canvas
            }) }) { onChange(value.copy(tvHomeStyle = it)) }
        if (isTelevision()) SettingsToggleRow(stringResource(R.string.tv_lightweight), stringResource(R.string.tv_lightweight_hint),
            value.lightweightTv, "tv-lightweight") { onChange(value.copy(lightweightTv = it)) }
        app.reelstack.ui.components.SpoleSecondaryButton(onClick = { onChange(value.copy(accent = AccentPalette.LIME, artworkSize = ArtworkSize.STANDARD,
            visualTheme = VisualTheme.FOREST, artworkCorners = ArtworkCorners.ROUND,
            focusStyle = FocusStyle.LIFT,
            highContrast = false, seasonalDecor = SeasonalDecor.FULL, seasonCalendar = false, seasonOverlay = null,
            reduceMotion = false)) },
            modifier = Modifier.testTag("appearance-reset")) { Text(stringResource(R.string.personal_reset)) }
    }
}

@Composable
internal fun AppIdentitySettings(value: Personalization, onChange: (Personalization) -> Unit) {
    SettingsGroup(stringResource(R.string.settings_identity_group))
    AppLabelSetting(value, onChange)
}

@Composable
internal fun AppLabelSetting(value: Personalization, onChange: (Personalization) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable(value.appLabel) { mutableStateOf(value.appLabel) }
    SettingsActionRow(
        stringResource(R.string.personal_app_name),
        value.appLabel,
        "personal-app-name",
        SpoleIcons.Edit,
    ) { draft = value.appLabel; open = true }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(stringResource(R.string.personal_app_name)) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(24) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.personal_app_name_hint)) },
                    supportingText = { Text(stringResource(R.string.personal_app_name_limit)) },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange(value.copy(appLabel = draft.trim().ifBlank { "Spole" }))
                    open = false
                }, modifier = Modifier.heightIn(min = 48.dp).focusRing(ButtonDefaults.textShape)) {
                    Text(stringResource(R.string.library_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { open = false }, modifier = Modifier.heightIn(min = 48.dp).focusRing(ButtonDefaults.textShape)) {
                    Text(stringResource(R.string.library_cancel))
                }
            },
        )
    }
}

@Composable
internal fun ThemePreview(value: Personalization, artwork: List<LibraryMedia> = emptyList()) {
    val description = stringResource(R.string.personal_preview)
    val accent = Color(value.accent.argb)
    val focus = if (value.focusStyle == FocusStyle.ACCENT) accent else app.reelstack.ui.theme.Text
    val shape = RoundedCornerShape((value.artworkCorners.radius * .28f).dp)
    val muted = Color(if (value.highContrast) value.visualTheme.mutedHigh else value.visualTheme.muted)
    val scale = value.artworkSize.scale
    // Three cards on a shelf, one of them focused. Abstract blocks could not show what any of these
    // choices actually do \u2014 the corner radius, the card size and the focus ring only mean anything
    // on the shape they are applied to, and the accent only means anything where the app uses it.
    Row(Modifier.fillMaxWidth().background(Color(value.visualTheme.background), RoundedCornerShape(16.dp))
        .padding(18.dp).clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            repeat(3) { index ->
                Column(Modifier.width(42.dp * scale), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        Modifier.fillMaxWidth().height(63.dp * scale)
                            // Lifted focus, as on a real shelf: the card grows by LiftScale and
                            // stands in a soft shadow (dark below, light around), drawn before
                            // the clip so the clip does not cut it off.
                            .then(if (index == 0 && value.focusStyle == FocusStyle.LIFT) Modifier
                                .zIndex(1f)
                                .graphicsLayer { scaleX = LiftScale; scaleY = LiftScale }
                                .drawBehind {
                                    val corner = shape.topStart.toPx(Size(size.width, size.height), this)
                                    repeat(6) { step ->
                                        val grow = 6.dp.toPx() * (step + 1) / 6f
                                        drawRoundRect(Color.Black.copy(alpha = .10f), Offset(-grow, -grow + 2.dp.toPx()),
                                            Size(size.width + 2 * grow, size.height + 2 * grow), CornerRadius(corner + grow))
                                        drawRoundRect(focus.copy(alpha = .035f), Offset(-grow * .7f, -grow * .7f),
                                            Size(size.width + 1.4f * grow, size.height + 1.4f * grow), CornerRadius(corner + grow))
                                    }
                                } else Modifier)
                            .background(Color(value.visualTheme.raised), shape)
                            // The progress bar is inside the card, so the card's corners have to
                            // hold it — without this it squared off the bottom-left of the artwork.
                            .clip(shape)
                            .then(if (index == 0 && value.focusStyle != FocusStyle.LIFT) Modifier.border(
                                if (value.focusStyle == FocusStyle.BOLD) 3.dp else 2.dp, focus, shape) else Modifier)
                            // Lifted focus has no ring and dims nobody: the focused card is lit instead.
                            .then(if (index == 0 && value.focusStyle == FocusStyle.LIFT) Modifier.drawWithContent {
                                drawContent(); drawRect(Color.White.copy(alpha = .05f))
                            } else Modifier),
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        artwork.getOrNull(index)?.let { media ->
                            MediaArtwork(media.artworkUrl, null, Modifier.matchParentSize(),
                                fallbackRes = media.artworkRes, source = media.source)
                        }
                        if (index == 0) Box(Modifier.fillMaxWidth(.55f).height(4.dp).background(app.reelstack.ui.theme.Text))
                    }
                    Box(Modifier.fillMaxWidth().height(4.dp)
                        .background(app.reelstack.ui.theme.Text.copy(alpha = .8f), RoundedCornerShape(2.dp)))
                    Box(Modifier.fillMaxWidth(.6f).height(4.dp).background(muted, RoundedCornerShape(2.dp)))
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(value.appLabel.ifBlank { "Spole" }, color = app.reelstack.ui.theme.Text,
                style = MaterialTheme.typography.titleLarge, maxLines = 1)
            // The accent is what can be pressed, so the preview shows it on a button.
            Box(Modifier.width(56.dp).height(26.dp).background(accent, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                Icon(SpoleIcons.PlaySimple, null, Modifier.size(14.dp), tint = Color(value.visualTheme.background))
            }
            Text(stringResource(R.string.theme_saved_live), color = muted,
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Under «Etter kalenderen»: which season is on and until when, or when they come. */
@Composable
private fun SeasonCalendarNote(value: Personalization) {
    val today = remember { java.time.LocalDate.now() }
    val season = Season.of(value).takeIf { value.seasonOverlay != null } ?: Season.NONE
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val pattern = stringResource(R.string.theme_season_date_pattern)
    val text = season.calendarEnd(today)?.let { end ->
        stringResource(R.string.theme_season_calendar_now,
            stringResource(if (season == Season.CHRISTMAS) R.string.theme_season_christmas else R.string.theme_season_halloween),
            end.format(java.time.format.DateTimeFormatter.ofPattern(pattern, locale)))
    } ?: stringResource(R.string.theme_season_calendar_hint)
    Text(text, Modifier.padding(horizontal = 16.dp).testTag("season-calendar-note"),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
