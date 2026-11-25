package app.morning.glory.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import app.morning.glory.shared.flower.FlowerGeometry
import app.morning.glory.shared.flower.drawFlower

/**
 * The Morning Glory flower for the welcome page. With [animate] the outer petals drift round once
 * every two minutes while the inner ring turns the other way, so it is alive but never busy; without
 * it the flower rests in a fixed pose. It fills a square of twice [radius]; the caller positions it
 * and lets the screen edge cut it off. Colours: petals `primaryContainer`, inner glow `primary`,
 * centre `background`, all from the theme.
 */
@Composable
fun WelcomeFlower(radius: Dp, animate: Boolean, modifier: Modifier = Modifier) {
    var elapsedMillis by remember { mutableLongStateOf(0L) }
    LaunchedEffect(animate) {
        if (animate) {
            val start = withFrameNanos { it }
            while (true) {
                withFrameNanos { now -> elapsedMillis = (now - start) / 1_000_000L }
            }
        }
    }

    val colors = MaterialTheme.colorScheme
    val petal = colors.primaryContainer
    val glow = colors.primary
    val hub = colors.background

    Canvas(modifier = modifier.size(radius * 2)) {
        // Read inside the draw block, so a new frame redraws the canvas without recomposing.
        val millis = elapsedMillis
        drawFlower(
            center = center,
            radius = size.minDimension / 2f,
            rotationDegrees = FlowerGeometry.REST_ROTATION + FlowerGeometry.slowRotation(millis),
            innerRotationDegrees = FlowerGeometry.innerCounterRotation(millis),
            petal = petal,
            glow = glow,
            hub = hub
        )
    }
}
