package app.reelstack.ui.julekalender

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.reelstack.R
import app.reelstack.ui.components.SpoleChoiceDialog
import app.reelstack.ui.components.SpoleIcons

/** What holding a «Dagens luker» card offers; it looks like the menu of the other Home cards. */
@Composable
internal fun JulekalenderCardMenu(title: String, open: Boolean, onRemoveFromContinue: () -> Unit, onHide: () -> Unit, onDismiss: () -> Unit) {
    if (open) SpoleChoiceDialog(title, onDismiss, icon = SpoleIcons.Movie) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.library_remove_resume)) },
                leadingIcon = { Icon(SpoleIcons.Close, null) },
                onClick = { onDismiss(); onRemoveFromContinue() },
                modifier = Modifier.testTag("julekalender-remove-resume"),
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.julekalender_hide_todays)) },
                leadingIcon = { Icon(SpoleIcons.Close, null) },
                onClick = { onDismiss(); onHide() },
                modifier = Modifier.testTag("julekalender-hide"),
            )
        }
    }
}
