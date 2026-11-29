package app.morning.glory.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import app.morning.glory.core.splash.BloomMotion
import app.morning.glory.shared.components.animationsEnabled
import app.morning.glory.shared.logo.drawBloomingLogo
import kotlinx.coroutines.delay

/** How long the finished logo stays before the splash fades away, and how long that fade takes. */
private const val HOLD_MILLIS = 100L
private const val FADE_MILLIS = 250

/** With system animations off, the finished logo is all there is, and it stays a little longer so it can be seen. */
private const val STILL_HOLD_MILLIS = 450L

/** The logo's radius as a share of the screen's width, and where its centre sits down the screen. */
private const val LOGO_RADIUS = 0.27f
private const val LOGO_CENTRE_Y = 0.46f

/**
 * The start-up splash: the logo blooming on the app's background (see [BloomMotion]), then fading away to
 * the screen underneath, when it calls [onFinished]. It covers the whole window and swallows touches while
 * it is there. With system animations off it shows only the finished logo. Colours: the wedges `primary`
 * and the heart `surface`, as in the launcher icon, on a `surface` background.
 */
@Composable
fun MorningGlorySplash(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val animate = animationsEnabled()
    val colors = MaterialTheme.colorScheme
    val finished by rememberUpdatedState(onFinished)
    var millis by remember { mutableFloatStateOf(if (animate) 0f else BloomMotion.DURATION_MILLIS.toFloat()) }
    val fade = remember { Animatable(1f) }

    LaunchedEffect(animate) {
        if (animate) {
            val start = withFrameNanos { it }
            do {
                withFrameNanos { now -> millis = ((now - start) / 1_000_000f).coerceAtMost(BloomMotion.DURATION_MILLIS.toFloat()) }
            } while (millis < BloomMotion.DURATION_MILLIS)
            delay(HOLD_MILLIS)
        } else {
            delay(STILL_HOLD_MILLIS)
        }
        fade.animateTo(0f, tween(FADE_MILLIS))
        finished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(colors.surface)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read inside the draw block, so each frame redraws the canvas without recomposing.
            drawBloomingLogo(
                centre = Offset(size.width / 2f, size.height * LOGO_CENTRE_Y),
                radius = size.width * LOGO_RADIUS,
                millis = millis,
                wedge = colors.primary,
                heart = colors.surface
            )
        }
    }
}
