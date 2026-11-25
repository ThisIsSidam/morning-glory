package app.morning.glory.ui.alarm

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.morning.glory.core.alarmscreen.AlarmBackground
import app.morning.glory.core.alarmscreen.AlarmImageStore
import app.morning.glory.core.alarmscreen.AlarmScreenStyle
import app.morning.glory.core.alarmscreen.GradientPreset
import app.morning.glory.core.alarmscreen.ImageMath
import app.morning.glory.core.alarmscreen.PatternMotion
import app.morning.glory.core.alarmscreen.PatternPreset
import app.morning.glory.core.alarmscreen.ThemeColor
import app.morning.glory.core.alarmscreen.gradientLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The colour a preset's role stands for in the current theme. */
fun ThemeColor.resolve(colors: ColorScheme): Color = when (this) {
    ThemeColor.PRIMARY -> colors.primary
    ThemeColor.SECONDARY -> colors.secondary
    ThemeColor.TERTIARY -> colors.tertiary
    ThemeColor.PRIMARY_CONTAINER -> colors.primaryContainer
    ThemeColor.SECONDARY_CONTAINER -> colors.secondaryContainer
    ThemeColor.TERTIARY_CONTAINER -> colors.tertiaryContainer
    ThemeColor.SURFACE -> colors.surface
}

/**
 * Everything behind the clock: a gradient, a pattern or the user's image. All colours are theme
 * roles. [imageStamp] only has to change when the saved image was replaced, so the new one is loaded.
 * If the chosen image is missing the theme gradient is drawn instead. A pattern the user set to
 * animate moves only when [animate] is true (the caller passes false for small swatches and when
 * the system has animations turned off).
 */
@Composable
fun AlarmBackdrop(
    style: AlarmScreenStyle,
    modifier: Modifier = Modifier,
    imageStamp: Long = 0L,
    animate: Boolean = false
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (val background = style.background) {
            is AlarmBackground.Gradient -> GradientBackdrop(background.preset)
            is AlarmBackground.Pattern -> PatternBackdrop(background.preset, animated = animate && background.animated)
            AlarmBackground.Image -> ImageBackdrop(style.blurPercent, imageStamp)
        }
    }
}

@Composable
private fun GradientBackdrop(preset: GradientPreset) {
    val colors = MaterialTheme.colorScheme
    val stops = preset.stops.map { it.resolve(colors) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val line = gradientLine(preset.direction, size.width, size.height)
                drawRect(
                    Brush.linearGradient(
                        colors = stops,
                        start = Offset(line.startX, line.startY),
                        end = Offset(line.endX, line.endY)
                    )
                )
            }
    )
}

// ---------------------------------------------------------------------------------- patterns

/**
 * Elapsed milliseconds for a moving pattern, rounded to about 30 frames a second, or 0 (the pattern's
 * resting pose) while it is not [running]. Read inside a draw block, so a new frame redraws the
 * canvas without recomposing anything.
 */
@Composable
private fun rememberPatternClock(running: Boolean): MutableLongState {
    val millis = remember { mutableLongStateOf(0L) }
    LaunchedEffect(running) {
        if (running) {
            val start = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    val stepped = PatternMotion.frameStep((now - start) / 1_000_000L, PatternMotion.FRAME_STEP_MILLIS)
                    if (stepped != millis.longValue) millis.longValue = stepped
                }
            }
        } else {
            millis.longValue = 0L
        }
    }
    return millis
}

@Composable
private fun PatternBackdrop(preset: PatternPreset, animated: Boolean) {
    val colors = MaterialTheme.colorScheme
    val clock = rememberPatternClock(animated)
    Box(
        modifier = Modifier
            .fillMaxSize()
            // Its own layer: a new frame of the pattern redraws only this, not the clock and buttons on top.
            .graphicsLayer()
            .drawWithCache {
                // Built once per size and colours; a frame then only draws what moves.
                val painter = patternPainter(preset, colors, animated)
                // Keeps the lower part, where the buttons are, calm and dark.
                val calmBottom = if (preset != PatternPreset.FLOWER) {
                    Brush.verticalGradient(0.45f to colors.surface.copy(alpha = 0f), 1f to colors.surface)
                } else {
                    null
                }
                onDrawBehind {
                    drawRect(colors.surface)
                    // Read here, in the draw phase, so a new frame redraws without recomposing.
                    painter(clock.longValue)
                    calmBottom?.let { drawRect(it) }
                }
            }
    )
}

// ---------------------------------------------------------------------------------- image

@Composable
private fun ImageBackdrop(blurPercent: Int, imageStamp: Long) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val hasImage = remember(imageStamp) { AlarmImageStore.exists(context) }
    if (!hasImage) {
        GradientBackdrop(GradientPreset.THEME)
        return
    }

    val realBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    // Android 12+ blurs the drawn picture; older versions load a shrunken copy that looks soft when stretched.
    val loadScale = if (realBlur) 1f else ImageMath.softScale(blurPercent)
    val image by produceState<ImageBitmap?>(initialValue = null, imageStamp, loadScale) {
        value = withContext(Dispatchers.IO) { AlarmImageStore.load(context, loadScale) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .clipToBounds()
    ) {
        image?.let { bitmap ->
            val bleed = ImageMath.edgeBleedScale(blurPercent)
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = bleed
                        scaleY = bleed
                    }
                    .then(
                        if (realBlur && blurPercent > 0) {
                            Modifier.blur(ImageMath.blurRadiusDp(blurPercent).dp, BlurredEdgeTreatment.Unbounded)
                        } else {
                            Modifier
                        }
                    )
            )
        }
        // Dims the picture so the light text on top always reads; a theme role, strongest at the bottom.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(colors.scrim.copy(alpha = 0.35f), colors.scrim.copy(alpha = 0.62f))
                    )
                )
        )
    }
}
