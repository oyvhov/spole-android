package app.reelstack.ui.components

import android.view.KeyEvent
import android.view.ViewConfiguration
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent

/** Open the menu on release, so the held OK key cannot activate a newly focused menu item. */
@Composable
internal fun Modifier.tvCardPress(onClick: () -> Unit, onLongClick: (() -> Unit)?): Modifier {
    if (!isTelevision() || onLongClick == null) return this
    var pressedAt by remember { mutableStateOf<Long?>(null) }
    var held by remember { mutableStateOf(false) }
    return onFocusChanged { if (!it.hasFocus) { pressedAt = null; held = false } }.onPreviewKeyEvent { event ->
        val key = event.nativeKeyEvent
        if (key.keyCode !in setOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER)) false
        else {
            when (key.action) {
                KeyEvent.ACTION_DOWN -> {
                    if (pressedAt == null) pressedAt = key.eventTime
                    // A held key repeats, and the system marks the long press: either says "long" whatever the times say.
                    if (key.repeatCount > 0 || key.isLongPress) held = true
                }
                KeyEvent.ACTION_UP -> {
                    val start = pressedAt
                    val long = held
                    pressedAt = null
                    held = false
                    if (start != null && !key.isCanceled) {
                        if (long || key.eventTime - start >= ViewConfiguration.getLongPressTimeout()) onLongClick() else onClick()
                    }
                }
            }
            true
        }
    }
}
