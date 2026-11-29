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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import app.morning.glory.core.splash.BloomMotion
import app.morning.glory.shared.components.animationsEnabled
import app.morning.glory.shared.flower.FlowerGeometry
import app.morning.glory.shared.flower.drawPetalRing
import app.morning.glory.shared.flower.withLayerAlpha
import app.morning.glory.shared.logo.LogoGeometry
import app.morning.glory.shared.logo.WEDGE_OUTLINE
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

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
            drawBloom(millis, wedge = colors.primary, heart = colors.surface)
        }
    }
}

private fun DrawScope.drawBloom(millis: Float, wedge: Color, heart: Color) {
    val centre = Offset(size.width / 2f, size.height * LOGO_CENTRE_Y)
    val radius = size.width * LOGO_RADIUS

    val shown = Path()
    for (k in 0 until LogoGeometry.WEDGES) {
        val state = BloomMotion.wedge(k, millis)
        if (state.alpha <= 0f || state.scale <= 0f) continue
        val path = wedgePath(centre, radius * state.scale, state.degrees)
        drawPath(path, wedge, alpha = state.alpha)
        shown.addPath(path)
    }

    val heartState = BloomMotion.heart(millis)
    if (heartState.alpha > 0f) {
        clipPath(shown) {
            withLayerAlpha(LogoGeometry.HEART_ALPHA * heartState.alpha) {
                drawPetalRing(
                    shape = FlowerGeometry.inner,
                    center = centre,
                    radius = radius * heartState.scale * LogoGeometry.HEART_RADIUS,
                    rotation = heartState.degrees,
                    color = heart
                )
            }
        }
    }
}

/** One wedge of the logo, [radius] long, pointing [degrees] clockwise from straight up. */
private fun wedgePath(centre: Offset, radius: Float, degrees: Float): Path {
    val turn = Math.toRadians(degrees.toDouble())
    val c = cos(turn).toFloat()
    val s = sin(turn).toFloat()
    val path = Path()
    for (i in 0 until WEDGE_OUTLINE.size / 2) {
        val x = WEDGE_OUTLINE[2 * i]
        val y = WEDGE_OUTLINE[2 * i + 1]
        // Turning clockwise on a screen whose y axis points down.
        val px = centre.x + (x * c - y * s) * radius
        val py = centre.y + (x * s + y * c) * radius
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    return path
}
