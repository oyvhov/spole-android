package app.reelstack.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import app.reelstack.R
import app.reelstack.data.model.*
import app.reelstack.ui.theme.Muted
import app.reelstack.ui.theme.Primary
import app.reelstack.ui.theme.SurfaceRaised

@Composable
internal fun TvMenuSettings(value: Personalization, onChange: (Personalization) -> Unit) {
    val order = (value.menuOrder + DEFAULT_MENU).distinct().filter { it in DEFAULT_MENU }
    val names = mapOf("HOME" to stringResource(R.string.nav_home), "LIBRARY" to stringResource(R.string.nav_library),
        "DISCOVER" to stringResource(R.string.nav_discover), "SETTINGS" to stringResource(R.string.nav_settings))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsGroup(stringResource(R.string.settings_menu_heading), stringResource(R.string.settings_tv_menu_hint))
        ThemeChoice(stringResource(R.string.design_start_page), value.startInLibrary, listOf(false, true), "start-page",
            { stringResource(if (it) R.string.nav_library else R.string.nav_home) }) { onChange(value.copy(startInLibrary = it)) }
        TvMenuOrderEditor(order, names, value.hiddenMenuItems, value.requiredMenu(),
            { onChange(value.copy(menuOrder = it)) },
            { id, visible -> onChange(value.withMenuVisible(id, visible)) })
        // A television has no downloads at all, so it has nothing to put in its menu either.
        if (!isTelevision()) SettingsToggleRow(stringResource(R.string.menu_downloads), stringResource(R.string.menu_downloads_hint),
            value.showDownloadsInMenu, "menu-show-downloads") { onChange(value.copy(showDownloadsInMenu = it)) }
        SpoleSecondaryButton(onClick = {
            onChange(value.copy(menuOrder = DEFAULT_MENU, hiddenMenuItems = emptySet(), showDownloadsInMenu = false))
        }) {
            Text(stringResource(R.string.tv_reset_menu))
        }
    }
}

@Composable
private fun TvMenuOrderEditor(order: List<String>, names: Map<String, String>, hidden: Set<String>, required: Set<String>,
    onOrder: (List<String>) -> Unit, onVisible: (String, Boolean) -> Unit) {
    val focus = remember(order.toSet()) { order.associateWith { listOf(FocusRequester(), FocusRequester()) } }
    order.forEachIndexed { index, id -> key(id) {
        val visible = id !in hidden || id in required
        val name: @Composable (Modifier) -> Unit = { modifier ->
            Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(menuIcon(id), null, Modifier.size(22.dp), tint = Muted)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(names.getValue(id), style = MaterialTheme.typography.titleMedium,
                        color = if (visible) MaterialTheme.colorScheme.onSurface else Muted)
                    Text(when {
                        id in required -> stringResource(R.string.menu_status_always_visible)
                        visible -> stringResource(R.string.menu_status_visible)
                        else -> stringResource(R.string.menu_status_hidden)
                    }, style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
        }
        val switch: @Composable () -> Unit = {
            // The switch's own focus box is 48 dp around a 32 dp track; this pill sits evenly around the track.
            val switchInteraction = remember { MutableInteractionSource() }
            Box(Modifier.focusBleed(8.dp).focusOutline(switchInteraction, CircleShape).clip(CircleShape)
                .toggleable(visible, interactionSource = switchInteraction, indication = mediaCardIndication(),
                    enabled = id !in required, role = Role.Switch) { onVisible(id, it) }
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .testTag("menu-visible-$id").semantics { contentDescription = names.getValue(id) }) {
                SpoleSwitch(visible, enabled = id !in required)
            }
        }
        val arrows: @Composable () -> Unit = {
            listOf(-1, 1).forEachIndexed { button, direction ->
                val target = index + direction
                IconButton(onClick = {
                    val destination = target.coerceIn(order.indices)
                    val next = order.toMutableList().apply { removeAt(index); add(destination, id) }
                    focus.getValue(id)[if (destination == 0) 1 else if (destination == order.lastIndex) 0 else button].requestFocus()
                    onOrder(next)
                }, enabled = target in order.indices,
                    modifier = Modifier.size(48.dp).focusRing(CircleShape).focusRequester(focus.getValue(id)[button])
                        .testTag("menu-${if (direction < 0) "up" else "down"}-$id")) {
                    Icon(if (direction < 0) SpoleIcons.ChevronUp else SpoleIcons.ChevronDown,
                        stringResource(if (direction < 0) R.string.home_order_up else R.string.home_order_down, names.getValue(id)))
                }
            }
        }
        // One line wherever the name keeps its room, as in the page editors; two on a phone and at large text.
        BoxWithConstraints(Modifier.fillMaxWidth().testTag("menu-order-card-$id")) {
            val oneLine = maxWidth / androidx.compose.ui.platform.LocalDensity.current.fontScale >= 340.dp
            if (oneLine) Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = SettingsTextInset, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                name(Modifier.weight(1f)); switch(); Spacer(Modifier.width(8.dp)); arrows()
            } else Column(Modifier.fillMaxWidth().padding(start = SettingsTextInset, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                name(Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    switch(); Spacer(Modifier.weight(1f)); arrows()
                }
            }
        }
    } }
}

private fun menuIcon(id: String): ImageVector = when (id) {
    "HOME" -> SpoleIcons.Home
    "LIBRARY" -> SpoleIcons.Library
    "DISCOVER" -> SpoleIcons.Discover
    else -> SpoleIcons.Settings
}
