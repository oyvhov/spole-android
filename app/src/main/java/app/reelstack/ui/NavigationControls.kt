package app.reelstack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.reelstack.ui.components.focusOutline
import androidx.compose.foundation.border

/** Shared row for the rail and compact touch navigation. */
@Composable
internal fun NavigationControl(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    labelAlpha: Float,
    role: Role,
    modifier: Modifier,
    /** A television's menu holds more rows than a tablet's in less height: 48 dp rows instead of 58. */
    compact: Boolean = false,
    /** Drawn in the icon's place: the menu's profile row shows who is watching there. */
    leading: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    // A collapsed television rail shows no floating name beside the focused icon: it stuck out over
    // the hero. The focus ring answers the remote; TalkBack reads the name from the row.
    val shape = RoundedCornerShape(if (compact) 14.dp else 16.dp)
    val tv = app.reelstack.ui.components.isTelevision()
    val lit = MaterialTheme.colorScheme.onSurface
    Box {
    // Where you are is a quiet raised plate and a light icon, on a television and a tablet alike; the accent is
    // kept for what can be done. Focus is the same light ring every button has, so the menu and the page answer alike.
    Row(modifier.fillMaxWidth().heightIn(min = if (compact) 48.dp else 58.dp).clip(shape)
        .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
        .then(if (tv) Modifier.focusOutline(interaction, shape, glow = false)
            else Modifier.border(if (focused) 2.dp else 0.dp, if (focused) lit else Color.Transparent, shape))
        .semantics { contentDescription = label }
        .selectable(selected, role = role, interactionSource = interaction,
            indication = androidx.compose.foundation.LocalIndication.current, onClick = onClick)
        .padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (leading != null) Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { leading() }
        else Icon(icon, null, tint = if (selected || focused) lit else app.reelstack.ui.theme.Muted, modifier = Modifier.size(24.dp))
        Text(label, color = if (selected || focused) MaterialTheme.colorScheme.onSurface else app.reelstack.ui.theme.Muted,
            style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 14.dp).wrapContentWidth(Alignment.Start, unbounded = true)
                .requiredWidth(106.dp).graphicsLayer { alpha = labelAlpha }
                .clearAndSetSemantics {})
    }
    }
}
