package app.reelstack.update

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import app.reelstack.ui.components.focusOutline
import androidx.lifecycle.viewmodel.compose.viewModel
import app.reelstack.BuildConfig
import app.reelstack.R
import app.reelstack.ui.components.SettingsChoiceRow
import app.reelstack.ui.components.SettingsToggleRow

@Composable
internal fun updateModel(): AppUpdateModel = viewModel(factory = ViewModelProvider.AndroidViewModelFactory.getInstance(
    LocalContext.current.applicationContext as Application))

/**
 * @param grouped draw as rows inside the phone page's section card — icon, label, switch — rather
 * than as the television panel's free-standing rows. The television lays its rows out with spacing
 * of its own; the phone page does not, so the free-standing form arrived there as three cards
 * jammed corner to corner.
 */
@Composable
internal fun AppUpdateSettings(grouped: Boolean = false) {
    val model = updateModel()
    val state by model.state.collectAsState()
    // Which version you are on, or which one is waiting, is the row's value.
    val version = state.release?.let { stringResource(R.string.update_available, it.tag) }
        ?: "Spole ${BuildConfig.VERSION_NAME}"
    if (grouped) {
        app.reelstack.ui.components.SettingsPreferenceAction(
            icon = app.reelstack.ui.components.SpoleIcons.Update,
            label = stringResource(R.string.update_title),
            value = version,
            tag = "app-updates",
            onClick = model::open,
        )
        app.reelstack.ui.components.SettingsPreferenceRow(
            icon = app.reelstack.ui.components.SpoleIcons.Refresh,
            label = stringResource(R.string.update_auto),
            description = stringResource(R.string.update_auto_hint),
            checked = state.automatic,
            tag = "update-auto",
            onCheckedChange = model::automatic,
        )
        app.reelstack.ui.components.SettingsPreferenceRow(
            icon = app.reelstack.ui.components.SpoleIcons.CloudReady,
            label = stringResource(R.string.update_previews),
            description = stringResource(R.string.update_previews_hint),
            checked = state.previews,
            tag = "update-previews",
            onCheckedChange = model::previews,
        )
        return
    }
    SettingsChoiceRow(stringResource(R.string.update_title), version, "app-updates", onClick = model::open)
    SettingsToggleRow(stringResource(R.string.update_auto), stringResource(R.string.update_auto_hint), state.automatic, "update-auto", model::automatic)
    SettingsToggleRow(stringResource(R.string.update_previews), stringResource(R.string.update_previews_hint), state.previews, "update-previews", model::previews)
}

@Composable
internal fun AppUpdateHost(showBanner: Boolean) {
    val model = updateModel()
    val state by model.state.collectAsState()
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(lifecycle) {
        lifecycle.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) { model.check(); kotlinx.coroutines.awaitCancellation() }
    }
    if (state.banner && showBanner && !state.open) AppUpdateBanner(state.release?.tag.orEmpty(), model::open, model::later)
    if (state.open) AppUpdateDialog(state, model::close, model::cancel, model::install, model::download, { model.check(true) })
}

/** TV notifications own a window so the remote cannot leave focus on the page behind them. */
@Composable
internal fun AppUpdateBanner(tag: String, onOpen: () -> Unit, onLater: () -> Unit) {
    val tv = app.reelstack.ui.components.isTelevision()
    val stacked = LocalDensity.current.fontScale >= 1.5f
    val body: @Composable () -> Unit = {
        val openFocus = remember { FocusRequester() }
        val laterFocus = remember { FocusRequester() }
        val interaction = remember { MutableInteractionSource() }
        val input = LocalInputModeManager.current
        LaunchedEffect(tv) {
            if (tv) {
                input.requestInputMode(InputMode.Keyboard)
                withFrameNanos { }
                openFocus.requestFocus()
            }
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 4.dp, modifier = Modifier.widthIn(max = 460.dp).testTag("update-banner")) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.update_available, tag), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.update_banner_hint), style = MaterialTheme.typography.bodyMedium)
                val buttons: @Composable () -> Unit = {
                    val width = if (stacked) Modifier.fillMaxWidth() else Modifier
                    Button(onClick = onOpen, interactionSource = interaction,
                        modifier = width.focusRequester(openFocus).focusProperties {
                            if (tv) { right = laterFocus; down = laterFocus }
                        }.heightIn(min = 48.dp).focusOutline(interaction, ButtonDefaults.shape).testTag("update-view")) {
                        Text(stringResource(R.string.update_view))
                    }
                    app.reelstack.ui.components.SpoleSecondaryButton(onClick = onLater,
                        modifier = width.focusRequester(laterFocus).focusProperties {
                            if (tv) { left = openFocus; up = openFocus }
                        }.testTag("update-later")) { Text(stringResource(R.string.update_later)) }
                }
                if (stacked) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { buttons() }
                else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { buttons() }
            }
        }
    }
    if (tv) Dialog(onDismissRequest = onLater, properties = DialogProperties(usePlatformDefaultWidth = false)) { body() }
    else Box(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.TopEnd) { body() }
}

@Composable
internal fun AppUpdateDialog(state: UpdateState, onClose: () -> Unit, onCancel: () -> Unit,
    onInstall: () -> Unit, onDownload: () -> Unit, onCheck: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val focus = remember { FocusRequester() }
        val closeFocus = remember { FocusRequester() }
        val interaction = remember { MutableInteractionSource() }
        val checkInteraction = remember { MutableInteractionSource() }
        val input = LocalInputModeManager.current
        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
        val tv = configuration.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
        // A phone is not a small television. Two labelled buttons side by side, a 28 dp gutter and
        // a close button sharing the title's line all fit at 720 dp and none of them fit at 360.
        val compact = configuration.screenWidthDp < 600
        LaunchedEffect(tv, state.release, state.ready, state.downloading, state.checking) {
            if (tv) {
                input.requestInputMode(InputMode.Keyboard)
                withFrameNanos { }
                if (state.checking) closeFocus.requestFocus() else focus.requestFocus()
            }
        }
        val actionModifier = Modifier.focusRequester(focus).heightIn(min = 48.dp).focusOutline(interaction, CircleShape)
        BoxWithConstraints {
        val layout = app.reelstack.ui.layout.WindowLayoutPolicy(maxWidth.value, maxHeight.value)
        val dialogHeight = layout.compactDialogHeightDp(maxHeight.value,
            androidx.compose.ui.platform.LocalDensity.current.fontScale).dp
        Surface(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(if (compact) .96f else .94f)
                .height(dialogHeight),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                Modifier.padding(if (compact) 20.dp else 28.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = app.reelstack.ui.components.SpoleIcons.Update,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.update_title), style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Spole ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (compact) {
                        IconButton(onClick = onClose, modifier = Modifier.size(44.dp).focusRequester(closeFocus).testTag("update-close")) {
                            Icon(
                                app.reelstack.ui.components.SpoleIcons.Close,
                                contentDescription = stringResource(R.string.update_close),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else {
                        app.reelstack.ui.components.SpoleSecondaryButton(onClick = onClose,
                            modifier = Modifier.focusRequester(closeFocus).testTag("update-close")) {
                            Text(stringResource(R.string.update_close))
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    state.release?.let { release ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = .12f),
                                    ) {
                                        Text(
                                            text = release.tag,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                    val sizeMb = release.size / (1024f * 1024f)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.update_size, sizeMb),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                ReleaseNotes(release.notes.ifBlank { stringResource(R.string.update_no_notes) })
                            }
                        }
                    } ?: Text(
                        stringResource(R.string.update_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.message?.let {
                        Text(
                            stringResource(it),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.testTag("update-message"),
                        )
                    }
                }
                if (state.checking) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp)),
                        color = app.reelstack.ui.components.WatchProgressFill,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
                if (state.downloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = app.reelstack.ui.components.WatchProgressFill,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        )
                        Text(
                            stringResource(R.string.update_progress, (state.progress * 100).toInt()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                // Side by side where there is room; stacked and full width on a phone, where two
                // labelled buttons on one line squeeze both labels to nothing.
                val actions: @Composable () -> Unit = {
                    val buttonWidth = if (compact) Modifier.fillMaxWidth() else Modifier
                    when {
                        state.downloading -> OutlinedButton(
                            onClick = onCancel,
                            interactionSource = interaction,
                            modifier = actionModifier.then(buttonWidth).testTag("update-cancel"),
                        ) {
                            Text(stringResource(R.string.update_cancel))
                        }
                        state.ready -> Button(
                            onClick = onInstall,
                            interactionSource = interaction,
                            modifier = actionModifier.then(buttonWidth).testTag("update-install"),
                        ) {
                            Icon(
                                app.reelstack.ui.components.SpoleIcons.Update,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(20.dp),
                            )
                            Text(stringResource(R.string.update_install))
                        }
                        state.release != null -> Button(
                            onClick = onDownload,
                            interactionSource = interaction,
                            enabled = !state.checking,
                            modifier = actionModifier.then(buttonWidth).testTag("update-download"),
                        ) {
                            Icon(
                                app.reelstack.ui.components.SpoleIcons.Download,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(20.dp),
                            )
                            Text(stringResource(R.string.update_download))
                        }
                    }
                    OutlinedButton(
                        onClick = onCheck,
                        interactionSource = if (state.release == null) interaction else checkInteraction,
                        modifier = (if (state.release == null) actionModifier else
                            Modifier.heightIn(min = 48.dp).focusOutline(checkInteraction, CircleShape)).then(buttonWidth).testTag("update-check"),
                        enabled = !state.checking && !state.downloading,
                    ) {
                        Icon(
                            app.reelstack.ui.components.SpoleIcons.Refresh,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp).size(18.dp),
                        )
                        Text(stringResource(R.string.update_check))
                    }
                }

                if (compact) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) { actions() }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) { actions() }
                }
                Text(
                    stringResource(R.string.update_install_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        }
    }
}
