package app.reelstack.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Headings, hints and rows all start their words here, so a settings page has one left line; a row's plate reaches out past it. */
internal val SettingsTextInset = 16.dp

@Composable
internal fun SettingsGroup(title: String, hint: String = "") {
    Column(Modifier.fillMaxWidth().padding(start = SettingsTextInset, end = SettingsTextInset, top = 20.dp, bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() })
        if (hint.isNotBlank()) Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .8f), modifier = Modifier.padding(top = 2.dp))
    }
}
