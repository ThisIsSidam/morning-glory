package app.morning.glory.ui.alarm

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.morning.glory.shared.flower.FlowerGeometry
import app.morning.glory.shared.logo.drawBloomingLogo
import app.morning.glory.shared.logo.drawLogoSilhouette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val PROGRESS_MILLIS = 520
private const val COLOUR_MILLIS = 500
private const val GHOST_LOGO_ALPHA = 0.17f
private const val GHOST_ROUTE_ALPHA = 0.42f

/** One effect on the route: the ripple (and specks) of a step, or the burst when the goal is reached. */
private class RouteEffect(
    val startNanos: Long,
    val at: Pt,
    val isBurst: Boolean,
    val specks: List<Speck>
) {
    val ringMillis get() = if (isBurst) StepsRouteFx.BURST_RING_MILLIS else StepsRouteFx.STEP_RING_MILLIS
    val speckMillis get() = if (isBurst) StepsRouteFx.BURST_SPECK_MILLIS else StepsRouteFx.STEP_SPECK_MILLIS
    val endNanos get() = startNanos + maxOf(ringMillis, speckMillis) * 1_000_000L
}

private class Speck(val angle: Float, val reach: Float, val millisFactor: Float)

/** The route's curve, measured once. */
private class RouteShape {
    val path = Path().apply {
        moveTo(StepsRouteGeometry.start.x, StepsRouteGeometry.start.y)
        for ((c1, c2, to) in StepsRouteGeometry.curves) cubicTo(c1.x, c1.y, c2.x, c2.y, to.x, to.y)
    }
    private val measure = PathMeasure().apply { setPath(path, false) }
    val length = measure.length

    fun pointAt(progress: Float): Offset = measure.getPosition(length * progress.coerceIn(0f, 1f))

    fun walked(progress: Float, into: Path): Path {
        into.reset()
        if (progress > 0f) measure.getSegment(0f, length * progress.coerceIn(0f, 1f), into, true)
        return into
    }
}

/**
 * The Steps alarm's picture: a dot travels a winding route to the Morning Glory logo, which blooms the
 * closer the walk gets, the way the splash screen's logo does. The goal is written under the logo; the
 * steps walked are never shown. Every step sends a ripple and a few petal specks off the dot, the dotted
 * route flows toward the flower, and reaching it bursts the flower open and turns the route to the accent.
 * Without [animate] (the system turned animations off) it only shows where the walk has got to.
 */
@Composable
fun StepsRoute(
    steps: Int,
    goal: Int,
    done: Boolean,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val target = if (done) 1f else StepsMessages.progress(steps, goal)

    // The dot eases to where the steps put it, so it never jumps.
    val progress = remember { Animatable(target) }
    LaunchedEffect(target, animate) {
        if (animate) progress.animateTo(target, tween(PROGRESS_MILLIS, easing = FastOutSlowInEasing)) else progress.snapTo(target)
    }

    val line by animateColorAsState(
        targetValue = if (done) colors.tertiary else colors.onSurface,
        animationSpec = tween(if (animate) COLOUR_MILLIS else 0),
        label = "route colour"
    )

    val shape = remember { RouteShape() }
    val effects = remember { mutableStateListOf<RouteEffect>() }
    val clock = remember { mutableLongStateOf(0L) }

    // One frame clock, read only while drawing, so a moving route never recomposes the screen.
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        while (true) {
            withFrameNanos { now ->
                clock.longValue = now
                if (effects.isNotEmpty()) effects.removeAll { it.endNanos < now }
            }
        }
    }

    // A ripple and some petal specks for each new step (not for the steps already walked when this was shown).
    var seenSteps by remember { mutableIntStateOf(steps) }
    LaunchedEffect(steps) {
        if (animate && steps > seenSteps) {
            val now = withFrameNanos { it }
            val at = shape.pointAt(target)
            effects.add(
                RouteEffect(
                    startNanos = now,
                    at = Pt(at.x, at.y),
                    isBurst = false,
                    specks = List(StepsRouteFx.STEP_SPECKS) {
                        Speck(
                            angle = (-PI / 2 + (Random.nextFloat() - 0.5f) * 2.4f).toFloat(),
                            reach = 14f + Random.nextFloat() * 14f,
                            millisFactor = 1f
                        )
                    }
                )
            )
        }
        seenSteps = steps
    }

    // And a burst round the logo when the goal is reached.
    LaunchedEffect(done) {
        if (animate && done) {
            val now = withFrameNanos { it }
            effects.add(
                RouteEffect(
                    startNanos = now,
                    at = StepsRouteGeometry.logoCentre,
                    isBurst = true,
                    specks = List(StepsRouteFx.BURST_SPECKS) {
                        Speck(
                            angle = Random.nextFloat() * 2f * PI.toFloat(),
                            reach = 34f * (0.6f + Random.nextFloat() * 0.7f),
                            millisFactor = 0.65f + Random.nextFloat() * 0.35f
                        )
                    }
                )
            )
        }
    }

    val textMeasurer = rememberTextMeasurer()
    val pillText = "$goal steps"
    val pillStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.inverseOnSurface)
    val walked = remember { Path() }

    Canvas(modifier = modifier.fillMaxWidth().aspectRatio(StepsRouteGeometry.WIDTH / StepsRouteGeometry.HEIGHT)) {
        val unit = size.width / StepsRouteGeometry.WIDTH
        val nanos = clock.longValue
        val millis = nanos / 1_000_000f
        val p = progress.value
        val head = shape.pointAt(p)

        withTransform({ scale(unit, unit, Offset.Zero) }) {
            val logo = StepsRouteGeometry.logoCentre
            val logoCentre = Offset(logo.x, logo.y)

            // The glow behind the flower, growing as the walk nears it.
            val halo = StepsRouteGeometry.haloAlpha(p)
            if (halo > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.tertiary.copy(alpha = halo), Color.Transparent),
                        center = logoCentre,
                        radius = StepsRouteGeometry.LOGO_RADIUS * 1.5f
                    ),
                    radius = StepsRouteGeometry.LOGO_RADIUS * 1.5f,
                    center = logoCentre
                )
            }

            // The route still to walk: dots marching toward the flower.
            val march = if (animate) -((millis % StepsRouteGeometry.MARCH_MILLIS) / StepsRouteGeometry.MARCH_MILLIS) *
                (StepsRouteGeometry.DASH_ON + StepsRouteGeometry.DASH_OFF) else 0f
            drawPath(
                path = shape.path,
                color = colors.onSurface.copy(alpha = GHOST_ROUTE_ALPHA),
                style = Stroke(
                    width = 3f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(StepsRouteGeometry.DASH_ON, StepsRouteGeometry.DASH_OFF), march)
                )
            )

            // The route walked: a glowing line behind the dot.
            if (p > 0f) {
                shape.walked(p, walked)
                drawPath(walked, line.copy(alpha = 0.10f), style = Stroke(width = 13f, cap = StrokeCap.Round))
                drawPath(walked, line.copy(alpha = 0.18f), style = Stroke(width = 9f, cap = StrokeCap.Round))
                drawPath(walked, line, style = Stroke(width = 5f, cap = StrokeCap.Round))
            }
            drawCircle(
                color = colors.onSurface.copy(alpha = 0.55f),
                radius = StepsRouteGeometry.START_RING_RADIUS,
                center = Offset(StepsRouteGeometry.start.x, StepsRouteGeometry.start.y),
                style = Stroke(width = 2f)
            )

            // The flower: a faint outline to walk toward, and the logo blooming over it.
            val breath = if (animate) StepsRouteGeometry.breath(millis) else 1f
            val drift = if (animate) FlowerGeometry.slowRotation(millis.toLong()) else 0f
            val radius = StepsRouteGeometry.LOGO_RADIUS * breath
            drawLogoSilhouette(logoCentre, radius, colors.onSurface.copy(alpha = GHOST_LOGO_ALPHA), drift)
            drawBloomingLogo(
                centre = logoCentre,
                radius = radius,
                millis = StepsRouteGeometry.bloomMillis(p),
                wedge = colors.onSurface,
                heart = colors.surface,
                rotationDegrees = drift,
                heartRotationDegrees = if (animate) FlowerGeometry.innerCounterRotation(millis.toLong()) else 0f
            )

            // The dot and its comet tail, or a ripple at the start while nothing has been walked.
            if (animate && p > 0f && !done) {
                for (i in 0 until StepsRouteGeometry.TAIL_DOTS) {
                    val at = shape.pointAt(StepsRouteGeometry.tailProgress(p, i))
                    drawCircle(line.copy(alpha = StepsRouteGeometry.tailAlpha(i)), StepsRouteGeometry.tailRadius(i), at)
                }
            }
            if (animate && p <= 0f) {
                drawCircle(
                    color = line.copy(alpha = EndlessRouteGeometry.rippleAlpha(millis)),
                    radius = StepsRouteGeometry.DOT_RADIUS * EndlessRouteGeometry.rippleScale(millis),
                    center = head,
                    style = Stroke(width = 2f)
                )
            }
            drawCircle(line.copy(alpha = 0.3f), StepsRouteGeometry.DOT_RADIUS + 4f, head)
            drawCircle(line, StepsRouteGeometry.DOT_RADIUS, head)

            for (effect in effects) drawEffect(effect, nanos, line)
        }

        // The goal, the only number on the screen, on a pill under the flower.
        val text = textMeasurer.measure(pillText, pillStyle)
        val pillWidth = text.size.width + 28.dp.toPx()
        val pillHeight = text.size.height + 8.dp.toPx()
        val centre = StepsRouteGeometry.pillCentre
        val topLeft = Offset(centre.x * unit - pillWidth / 2f, centre.y * unit - pillHeight / 2f)
        drawRoundRect(
            color = colors.inverseSurface.copy(alpha = 0.92f),
            topLeft = topLeft,
            size = Size(pillWidth, pillHeight),
            cornerRadius = CornerRadius(pillHeight / 2f)
        )
        drawText(text, topLeft = Offset(topLeft.x + (pillWidth - text.size.width) / 2f, topLeft.y + (pillHeight - text.size.height) / 2f))
    }
}

/** One ripple with its specks, at [nanos] on the frame clock. */
private fun DrawScope.drawEffect(effect: RouteEffect, nanos: Long, colour: Color) {
    val elapsedMillis = (nanos - effect.startNanos) / 1_000_000f
    if (elapsedMillis < 0f) return
    val centre = Offset(effect.at.x, effect.at.y)

    val ring = elapsedMillis / effect.ringMillis
    if (ring < 1f) {
        val to = if (effect.isBurst) 48f else 22f
        drawCircle(
            color = colour.copy(alpha = StepsRouteFx.ringAlpha(ring)),
            radius = StepsRouteFx.ringRadius(6f, to, ring),
            center = centre,
            style = Stroke(width = 2f)
        )
    }

    for (speck in effect.specks) {
        val fraction = elapsedMillis / (effect.speckMillis * speck.millisFactor)
        if (fraction >= 1f) continue
        val distance = StepsRouteFx.speckDistance(speck.reach, fraction)
        val at = Offset(centre.x + cos(speck.angle) * distance, centre.y + sin(speck.angle) * distance)
        val (rx, ry) = if (effect.isBurst) 2.2f to 3.4f else 1.6f to 2.6f
        rotate(degrees = Math.toDegrees(speck.angle.toDouble()).toFloat() + 90f, pivot = at) {
            drawOval(
                color = colour.copy(alpha = StepsRouteFx.speckAlpha(fraction)),
                topLeft = Offset(at.x - rx, at.y - ry),
                size = Size(rx * 2f, ry * 2f)
            )
        }
    }
}
