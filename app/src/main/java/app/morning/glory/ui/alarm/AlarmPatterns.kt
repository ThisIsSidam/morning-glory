package app.morning.glory.ui.alarm

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import app.morning.glory.core.alarmscreen.PatternGeometry
import app.morning.glory.core.alarmscreen.PatternMotion
import app.morning.glory.core.alarmscreen.PatternPreset
import app.morning.glory.shared.flower.FlowerGeometry
import app.morning.glory.shared.logo.LogoGeometry
import app.morning.glory.shared.logo.drawLogo
import app.morning.glory.shared.logo.drawLogoSilhouette
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

/** Draws one frame of a pattern for the given elapsed milliseconds (0 is its resting pose). */
internal typealias PatternPainter = DrawScope.(millis: Long) -> Unit

/**
 * Builds the painter for [preset]. Everything that depends only on the screen size (positions,
 * bitmaps, colours) is worked out here once, in the draw cache, so a frame only does what actually
 * moves. All colours are theme roles from [colors].
 */
internal fun CacheDrawScope.patternPainter(preset: PatternPreset, colors: ColorScheme, animated: Boolean): PatternPainter =
    when (preset) {
        PatternPreset.FLOWER -> logoPainter(colors)
        PatternPreset.BLOOM_FIELD -> logoFieldPainter(colors)
        PatternPreset.DOTS -> dotPainter(colors, animated)
        PatternPreset.WAVES -> wavePainter(colors)
        PatternPreset.RINGS -> ringPainter(colors, animated)
    }

/**
 * One big logo peeking in from the top right: the six wedges with the flower heart inside. Moving,
 * the wedges drift round while the heart turns the other way, at the pace the welcome page's flower
 * drifts.
 */
private fun CacheDrawScope.logoPainter(colors: ColorScheme): PatternPainter {
    // Sized and placed so its lowest wedge stays above the "Morning Glory" label.
    val centre = Offset(size.width * 0.92f, size.height * 0.085f)
    val radius = size.width * 0.42f
    // The wedges are a little translucent, as the flower's petals were.
    val wedge = colors.primaryContainer.copy(alpha = LogoGeometry.DECORATION_ALPHA)
    return { millis ->
        drawLogo(
            center = centre,
            radius = radius,
            wedge = wedge,
            heart = colors.primary,
            rotationDegrees = FlowerGeometry.REST_ROTATION + FlowerGeometry.slowRotation(millis),
            heartRotationDegrees = FlowerGeometry.innerCounterRotation(millis)
        )
    }
}

/**
 * Small logos in rows; moving, neighbours turn opposite ways. One logo is drawn into a bitmap
 * once and stamped, tinted per row, rotated per logo (a row fades towards the bottom, so a row
 * shares one tone).
 */
private fun CacheDrawScope.logoFieldPainter(colors: ColorScheme): PatternPainter {
    val spacing = 64.dp.toPx()
    val radius = spacing * 0.30f
    val centres = PatternGeometry.bloomFieldCentres(size.width, size.height, spacing)

    val side = ceil(radius * 2f).toInt() + 2
    val stamp = ImageBitmap(side, side)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(stamp), Size(side.toFloat(), side.toFloat())) {
        drawLogoSilhouette(center = Offset(side / 2f, side / 2f), radius = radius, color = colors.primaryContainer)
    }

    val tones = HashMap<Float, ColorFilter>()
    val filters = centres.map { p ->
        tones.getOrPut(p.y) {
            val fade = PatternGeometry.dotFade(p.y, size.height)
            // Opaque, blended towards the surface, so overlapping petals never darken or lighten.
            ColorFilter.tint(lerp(colors.surface, colors.primaryContainer, 0.8f * fade), BlendMode.SrcIn)
        }
    }
    val half = side / 2f
    return { millis ->
        centres.forEachIndexed { i, p ->
            rotate(degrees = (i % 6) * 10f + PatternMotion.bloomSpin(i, millis), pivot = Offset(p.x, p.y)) {
                drawImage(stamp, topLeft = Offset(p.x - half, p.y - half), colorFilter = filters[i])
            }
        }
    }
}

/**
 * A grid of dots; moving, a soft wave of brightness travels diagonally across them. Positions are
 * worked out once and the dots go straight to the canvas with one reused paint, which is what makes
 * hundreds of dots a frame affordable.
 */
private fun CacheDrawScope.dotPainter(colors: ColorScheme, animated: Boolean): PatternPainter {
    val spacing = 26.dp.toPx()
    val dotRadius = 2.2.dp.toPx()
    val wavelength = 360.dp.toPx()
    val leftover = (size.width - floor(size.width / spacing) * spacing) / 2f
    val grid = PatternGeometry.dotGrid(size.width, size.height, spacing)
    val xs = FloatArray(grid.size) { grid[it].x + leftover }
    val ys = FloatArray(grid.size) { grid[it].y }
    val alphas = FloatArray(grid.size) { 0.5f * PatternGeometry.dotFade(ys[it], size.height) }
    val waveOffsets = FloatArray(grid.size) { (0.6f * xs[it] + 0.8f * ys[it]) / wavelength }
    val paint = Paint().apply { isAntiAlias = true }
    val dot = colors.primary
    return { millis ->
        val canvas = drawContext.canvas
        for (i in xs.indices) {
            val glow = if (animated) PatternMotion.dotGlow(waveOffsets[i], millis) else 1f
            paint.color = dot.copy(alpha = alphas[i] * glow)
            canvas.drawCircle(Offset(xs[i], ys[i]), dotRadius, paint)
        }
    }
}

private const val WAVE_LAYERS = 5
private const val WAVE_LAYER_ALPHA = 0.32f
private const val WAVE_STEP = 8f

/**
 * Layered waves; moving, each layer drifts sideways at its own pace, neighbours in opposite
 * directions. Five translucent layers stacked over the whole screen are a lot of blending, so each
 * layer is painted only where it shows (see [PatternGeometry.waveBottoms]) in the opaque colour the
 * stacking would have produced: the same picture, every pixel painted once.
 */
private fun CacheDrawScope.wavePainter(colors: ColorScheme): PatternPainter {
    val w = size.width
    val h = size.height
    val columns = ceil(w / WAVE_STEP).toInt() + 1
    val xs = FloatArray(columns) { min(it * WAVE_STEP, w) }
    val bases = FloatArray(WAVE_LAYERS) { h * (0.14f + 0.10f * it) }
    val amplitudes = FloatArray(WAVE_LAYERS) { (12 + 4 * it).dp.toPx() }
    val cycles = FloatArray(WAVE_LAYERS) { 1.1f + 0.3f * it }

    // What stacking layer 0..i over the surface looks like, as one opaque colour per layer.
    var under = colors.surface
    val tones = Array(WAVE_LAYERS) { i ->
        val band = if (i % 2 == 0) colors.primaryContainer else colors.tertiaryContainer
        under = lerp(under, band, WAVE_LAYER_ALPHA)
        under
    }

    val tops = Array(WAVE_LAYERS) { FloatArray(columns) }
    val bottoms = Array(WAVE_LAYERS) { FloatArray(columns) }
    val columnTops = FloatArray(WAVE_LAYERS)
    val columnBottoms = FloatArray(WAVE_LAYERS)
    val paths = Array(WAVE_LAYERS) { Path() }
    // A strip reaches a little under the next one, which is painted later, so no seam shows between them.
    val overlap = 2f
    return { millis ->
        for (c in 0 until columns) {
            for (i in 0 until WAVE_LAYERS) {
                val phase = i * 0.9f + PatternMotion.wavePhase(i, millis)
                tops[i][c] = PatternGeometry.waveY(xs[c], w, bases[i], amplitudes[i], cycles[i], phase)
                columnTops[i] = tops[i][c]
            }
            PatternGeometry.waveBottoms(columnTops, h, columnBottoms)
            for (i in 0 until WAVE_LAYERS) bottoms[i][c] = columnBottoms[i]
        }
        for (i in 0 until WAVE_LAYERS) {
            val path = paths[i]
            path.reset()
            path.moveTo(xs[0], tops[i][0])
            for (c in 1 until columns) path.lineTo(xs[c], tops[i][c])
            for (c in columns - 1 downTo 0) path.lineTo(xs[c], bottoms[i][c] + overlap)
            path.close()
            drawPath(path, tones[i])
        }
    }
}

private const val RING_COUNT = 8

/** Rings round a corner; moving, they ripple outward, fading in as they are born and out at the edge. */
private fun CacheDrawScope.ringPainter(colors: ColorScheme, animated: Boolean): PatternPainter {
    val centre = Offset(size.width * 0.85f, size.height * 0.14f)
    val maxRadius = size.height * 0.62f
    val radii = PatternGeometry.ringRadii(maxRadius, RING_COUNT)
    val stroke = Stroke(width = 1.5.dp.toPx())
    return { millis ->
        if (radii.isNotEmpty()) {
            drawCircle(colors.primaryContainer.copy(alpha = 0.45f), radius = radii.first(), center = centre)
            if (animated) {
                for (i in 0 until RING_COUNT) {
                    val fraction = PatternMotion.ringFraction(i, RING_COUNT, millis)
                    drawCircle(
                        color = colors.primary.copy(alpha = 0.36f * PatternMotion.ringAlpha(fraction, RING_COUNT)),
                        radius = maxRadius * fraction,
                        center = centre,
                        style = stroke
                    )
                }
            } else {
                radii.forEachIndexed { i, radius ->
                    drawCircle(
                        color = colors.primary.copy(alpha = 0.32f * (1f - i / RING_COUNT.toFloat())),
                        radius = radius,
                        center = centre,
                        style = stroke
                    )
                }
            }
        }
    }
}
