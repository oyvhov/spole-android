package app.reelstack.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp

@Composable
internal fun isTelevision(): Boolean = LocalConfiguration.current.uiMode and
    Configuration.UI_MODE_TYPE_MASK == Configuration.UI_MODE_TYPE_TELEVISION

internal val LocalSettingsButtonStyle = staticCompositionLocalOf { false }

/** Secondary actions share a visible boundary and remote focus, including dialog actions. */
@Composable
internal fun SpoleSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = if (isTelevision() || LocalSettingsButtonStyle.current) RoundedCornerShape(app.reelstack.ui.theme.ReelLayout.ControlCorner) else ButtonDefaults.textShape,
    /** With an edge round it the button does not need the accent as well; a bare word on a phone does. */
    colors: ButtonColors = if (isTelevision() || LocalSettingsButtonStyle.current)
        ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface) else ButtonDefaults.textButtonColors(),
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (isTelevision() || LocalSettingsButtonStyle.current) {
        val interaction = interactionSource ?: remember { MutableInteractionSource() }
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        OutlinedButton(onClick, modifier.heightIn(min = 48.dp).focusOutline(interaction, shape, glow = false),
            enabled = enabled, shape = shape, interactionSource = interaction,
            border = BorderStroke(1.dp, if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant),
            colors = colors, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp), content = content)
        }
    } else {
        TextButton(onClick, modifier.heightIn(min = app.reelstack.ui.theme.ReelLayout.ControlMinHeight), enabled = enabled, shape = shape, colors = colors,
            contentPadding = contentPadding, interactionSource = interactionSource, content = content)
    }
}
