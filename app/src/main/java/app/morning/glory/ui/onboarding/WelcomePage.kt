package app.morning.glory.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The first page: a slowly turning morning glory above the welcome text. Everything fades and
 * grows in over a couple of seconds, then the flower keeps drifting. All colours come from the
 * theme, so it follows the wallpaper colours and light/dark mode.
 */
@Composable
fun WelcomePage(stepLabel: String, onBegin: () -> Unit) {
    val bloomReveal = remember { Animatable(0f) }
    val textReveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        bloomReveal.animateTo(1f, tween(durationMillis = 2_400, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        textReveal.snapTo(0f)
        textReveal.animateTo(
            1f,
            tween(durationMillis = 1_600, delayMillis = 900, easing = FastOutSlowInEasing)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            MorningGloryBloom(
                modifier = Modifier
                    .size(320.dp)
                    .graphicsLayer {
                        val scale = 0.7f + 0.3f * bloomReveal.value
                        scaleX = scale
                        scaleY = scale
                        alpha = bloomReveal.value
                    }
            )
        }

        Column(modifier = Modifier.graphicsLayer {
            alpha = textReveal.value
            translationY = (1f - textReveal.value) * 24.dp.toPx()
        }) {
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

private const val PETALS = 5
private const val PETAL_DEPTH = 0.12f
private const val OUTLINE_POINTS = 240

private fun lobedPath(center: Offset, radius: Float): Path {
    val path = Path()
    for (i in 0..OUTLINE_POINTS) {
        val theta = (i / OUTLINE_POINTS.toFloat()) * 2f * PI.toFloat()
        val r = petalRadius(theta, radius, PETALS, PETAL_DEPTH)
        val x = center.x + r * cos(theta)
        val y = center.y + r * sin(theta)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * A morning glory seen from above: a soft glow, three layers of five-lobed petals turning at
 * different, very slow speeds, pleat lines running to the petal tips and a bright centre. The
 * layers also breathe out of step with each other so the flower never looks mechanical.
 */
@Composable
fun MorningGloryBloom(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bloom")
    val backTurn by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 140_000, easing = LinearEasing)),
        label = "backTurn"
    )
    val midTurn by transition.animateFloat(
        initialValue = 0f,
        targetValue = -360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 200_000, easing = LinearEasing)),
        label = "midTurn"
    )
    val frontTurn by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 100_000, easing = LinearEasing)),
        label = "frontTurn"
    )
    val breatheBack by transition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 8_000, easing = FastOutSlowInEasing), RepeatMode.Reverse
        ),
        label = "breatheBack"
    )
    val breatheMid by transition.animateFloat(
        initialValue = 1.03f,
        targetValue = 0.97f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 11_000, easing = FastOutSlowInEasing), RepeatMode.Reverse
        ),
        label = "breatheMid"
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 9_000, easing = FastOutSlowInEasing), RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    val colors = MaterialTheme.colorScheme
    val glow = colors.primary
    val back = colors.secondaryContainer
    val mid = colors.primaryContainer
    val front = colors.tertiaryContainer
    val pleat = colors.primary
    val core = colors.tertiary

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val limit = size.minDimension / 2f

        drawGlow(center, limit * glowPulse, glow)

        val backRadius = outerRadiusFor(limit * 0.96f, PETAL_DEPTH) * breatheBack
        rotate(degrees = backTurn, pivot = center) {
            drawPath(lobedPath(center, backRadius), color = back.copy(alpha = 0.85f))
        }

        val midRadius = backRadius * 0.74f * breatheMid
        rotate(degrees = midTurn, pivot = center) {
            drawPath(lobedPath(center, midRadius), color = mid)
            val pleatStroke = Stroke(width = 2.dp.toPx())
            for (k in 0 until PETALS) {
                val angle = k * 2f * PI.toFloat() / PETALS
                val tip = petalRadius(angle, midRadius, PETALS, PETAL_DEPTH) * 0.92f
                drawLine(
                    color = pleat.copy(alpha = 0.5f),
                    start = Offset(center.x + midRadius * 0.14f * cos(angle), center.y + midRadius * 0.14f * sin(angle)),
                    end = Offset(center.x + tip * cos(angle), center.y + tip * sin(angle)),
                    strokeWidth = pleatStroke.width
                )
            }
        }

        val frontRadius = backRadius * 0.46f
        rotate(degrees = frontTurn, pivot = center) {
            drawPath(lobedPath(center, frontRadius), color = front)
        }

        drawCircle(color = core, radius = frontRadius * 0.34f, center = center)
    }
}

private fun DrawScope.drawGlow(center: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0f)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}
