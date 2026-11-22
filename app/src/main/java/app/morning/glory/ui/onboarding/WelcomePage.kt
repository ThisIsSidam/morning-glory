package app.morning.glory.ui.onboarding

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.morning.glory.R
import kotlinx.coroutines.launch

/**
 * The first page: the app logo alone at the top left, about half of an analog clock peeking in
 * from the top right with its hands ticking, and the welcome text at the bottom. The clock slides
 * in and the text fades up over a couple of seconds. With system animations off everything is
 * simply there and the clock is a static picture of the time. All colours come from the theme.
 */
@Composable
fun WelcomePage(stepLabel: String, onBegin: () -> Unit) {
    val animate = animationsEnabled()
    val clockSlide = remember { Animatable(if (animate) 0f else 1f) }
    val clockFade = remember { Animatable(if (animate) 0f else 1f) }
    val textReveal = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (animate) {
            launch { clockSlide.animateTo(1f, tween(1_800, easing = CubicBezierEasing(0.2f, 0.7f, 0.3f, 1f))) }
            launch { clockFade.animateTo(1f, tween(1_200)) }
            textReveal.animateTo(
                1f,
                tween(durationMillis = 1_600, delayMillis = 900, easing = FastOutSlowInEasing)
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val placement = clockPlacement(maxWidth.value, maxHeight.value)
        WelcomeClock(
            radius = placement.radius.dp,
            animate = animate,
            modifier = Modifier
                .offset(
                    x = (placement.centerX - placement.radius).dp,
                    y = (placement.centerY - placement.radius).dp
                )
                .graphicsLayer {
                    translationX = (1f - clockSlide.value) * 80.dp.toPx()
                    alpha = clockFade.value
                }
        )

        // The launcher art fills 64/108 of its image, so 78 dp shows about 46 dp of logo, and the
        // 8 dp start padding lines the art up with the 24 dp text margin.
        Image(
            painter = painterResource(R.mipmap.ic_launcher_foreground),
            contentDescription = null,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .systemBarsPadding()
                .padding(start = 8.dp)
                .size(78.dp)
                .graphicsLayer { alpha = clockFade.value }
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .graphicsLayer {
                    alpha = textReveal.value
                    translationY = (1f - textReveal.value) * 24.dp.toPx()
                }
        ) {
            Text(
                text = stepLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Welcome to Morning Glory",
                style = MaterialTheme.typography.displaySmall
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "A minimalist alarm for people who struggle to wake up. " +
                        "Let's set up a few things so your alarm rings reliably.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onBegin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("Begin setup", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

/** False when the user turned system animations off (animator duration scale 0). */
@Composable
private fun animationsEnabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
}
