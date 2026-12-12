package app.reelstack.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.reelstack.ui.theme.*
import app.reelstack.ui.theme.SpoleMotion
import app.reelstack.ui.theme.motionTween

/** A tablet's way out of the settings list to a page of its own, on the same lines as the categories around it: touch, keyboard and D-pad use the same focus/selection model. */
@Composable
internal fun WideDestination(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(16.dp)

    val targetTint = if (selected || focused) app.reelstack.ui.theme.Text else Muted
    val animatedTint by animateColorAsState(
        targetValue = targetTint,
        animationSpec = motionTween(SpoleMotion.FocusMs),
        label = "wide-destination-tint",
    )

    val targetTextColor = if (selected || focused) app.reelstack.ui.theme.Text else Muted
    val animatedTextColor by animateColorAsState(
        targetValue = targetTextColor,
        animationSpec = motionTween(SpoleMotion.FocusMs),
        label = "wide-destination-text",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .settingsSurface(interaction, shape, selected)
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingsIconBadge(icon, animatedTint, 32.dp)
        Text(
            label,
            modifier = Modifier.weight(1f),
            color = animatedTextColor,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}
