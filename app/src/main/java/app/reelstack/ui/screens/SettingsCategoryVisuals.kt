package app.reelstack.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.reelstack.ui.components.*

/** The page's name and what it holds. The menu beside it already carries the symbol, so it is not drawn twice. */
@Composable
internal fun SettingsCategoryIntro(category: SettingsCategory, showTitle: Boolean = true) {
    Column(Modifier.fillMaxWidth().padding(horizontal = SettingsTextInset).padding(top = if (showTitle) 0.dp else 4.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (showTitle) Text(stringResource(category.title), style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() })
        Text(stringResource(category.hint), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun SettingsCategoryCard(category: SettingsCategory, modifier: Modifier = Modifier, onClick: () -> Unit) {
    SettingsOverviewRow(stringResource(category.title), stringResource(category.hint), category.icon,
        modifier = modifier, onClick = onClick)
}

/** Every entry in the mobile index shares one icon, text and chevron grid. */
@Composable
internal fun SettingsOverviewRow(title: String, summary: String, icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(modifier.fillMaxWidth().heightIn(min = 88.dp).settingsSurface(interaction)
        .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current,
            role = Role.Button, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.testTag("settings-overview-icon")) { SettingsIconBadge(icon, tint, 48.dp) }
        Column(Modifier.weight(1f).testTag("settings-overview-text"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(summary, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(SpoleIcons.ChevronRight, null, Modifier.size(18.dp).testTag("settings-overview-chevron"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun SettingsCategoryDestination(category: SettingsCategory, selected: Boolean,
    onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Row(modifier.fillMaxWidth().heightIn(min = 52.dp).settingsSurface(interaction, selected = selected)
        .selectable(selected, role = Role.Tab, interactionSource = interaction,
            indication = androidx.compose.foundation.LocalIndication.current, onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsIconBadge(category.icon, if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, 32.dp)
        Text(stringResource(category.title), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
