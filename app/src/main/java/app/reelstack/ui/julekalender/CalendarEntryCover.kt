package app.reelstack.ui.julekalender

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.delay

/**
 * A calm, dark field over the whole app while a calendar link from the launcher is being opened, so nothing
 * of what Spole showed before, nor Home on the way, is seen. Once the calendar page is there ([arrived]) it
 * waits a moment for the page's first frames and then fades away; if the calendar never comes, it lifts
 * after [CoverTimeoutMs] all the same. [onDone] is called when it has gone.
 */
@Composable
fun CalendarEntryCover(active: Boolean, arrived: Boolean, onDone: () -> Unit) {
    val alpha = remember { Animatable(if (active) 1f else 0f) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        alpha.snapTo(1f)
        delay(CoverTimeoutMs)
        alpha.animateTo(0f, tween(CoverFadeMs, easing = FastOutSlowInEasing))
        onDone()
    }
    LaunchedEffect(active, arrived) {
        if (!active || !arrived) return@LaunchedEffect
        delay(CoverSettleMs)
        alpha.animateTo(0f, tween(CoverFadeMs, easing = FastOutSlowInEasing))
        onDone()
    }
    if (alpha.value > 0f) {
        Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value }.background(CoverColor).testTag("julekalender-entry-cover"))
    }
}

/** The same deep night as an empty calendar page, so the fade reads as the page brightening. */
private val CoverColor = Color(0xFF0A0D12)
private const val CoverSettleMs = 320L
private const val CoverFadeMs = 520
private const val CoverTimeoutMs = 3_500L
