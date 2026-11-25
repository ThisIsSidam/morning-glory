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
import app.morning.glory.shared.logo.LogoGeometry
import app.morning.glory.shared.logo.drawLogo

/**
 * The Morning Glory logo, large, for the welcome page. With [animate] the wedges drift round once
 * every two minutes while the flower heart inside them turns the other way, so it is alive but never
 * busy; without it the logo rests in a fixed pose. It fills a square of twice [radius]; the caller
 * positions it and lets the screen edge cut it off. Colours: wedges `primaryContainer`, heart
 * `primary`, both from the theme.
 */
@Composable
fun WelcomeLogo(radius: Dp, animate: Boolean, modifier: Modifier = Modifier) {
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
    val wedge = colors.primaryContainer.copy(alpha = LogoGeometry.DECORATION_ALPHA)
    val heart = colors.primary

    Canvas(modifier = modifier.size(radius * 2)) {
        // Read inside the draw block, so a new frame redraws the canvas without recomposing.
        val millis = elapsedMillis
        drawLogo(
            center = center,
            radius = size.minDimension / 2f,
            wedge = wedge,
            heart = heart,
            rotationDegrees = FlowerGeometry.REST_ROTATION + FlowerGeometry.slowRotation(millis),
            heartRotationDegrees = FlowerGeometry.innerCounterRotation(millis)
        )
    }
}
