package app.morning.glory.core.alarmscreen

import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/** Pure numbers behind importing and blurring the custom alarm image (no Android types). */
object ImageMath {
    /** The saved copy's long edge in pixels: a little more than a phone screen, so it stays sharp but small. */
    const val MAX_EDGE = 1920

    /** Blur radius at 100 %. */
    const val MAX_BLUR_DP = 28f

    /** Blur shrinks the picture to this share of its size at 100 %, on Android 11 and older (no real blur there). */
    private const val SOFTEST_SCALE = 0.0625f

    /**
     * The `inSampleSize` that decodes a picture no smaller than [maxEdge] on its long edge: the largest
     * power of two that still leaves it at least that big. Huge photos are then never decoded in full.
     */
    fun sampleSizeFor(width: Int, height: Int, maxEdge: Int): Int {
        if (width <= 0 || height <= 0 || maxEdge <= 0) return 1
        val longEdge = max(width, height)
        var sample = 1
        while (longEdge / (sample * 2) >= maxEdge) sample *= 2
        return sample
    }

    /** The size to save: the long edge shrunk to [maxEdge], the shape kept, never enlarged, never zero. */
    fun scaledSize(width: Int, height: Int, maxEdge: Int): Pair<Int, Int> {
        val longEdge = max(width, height)
        if (longEdge <= maxEdge || longEdge <= 0) return width to height
        val scale = maxEdge.toFloat() / longEdge
        return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
    }

    /** Degrees to turn a picture clockwise to make it upright, from its EXIF orientation value. Mirrored ones are left alone. */
    fun exifRotationDegrees(orientation: Int): Int = when (orientation) {
        6 -> 90
        3 -> 180
        8 -> 270
        else -> 0
    }

    private fun clampPercent(percent: Int): Float = percent.coerceIn(0, 100) / 100f

    /** Blur radius for a 0-100 setting (real blur, Android 12+). */
    fun blurRadiusDp(percent: Int): Float = clampPercent(percent) * MAX_BLUR_DP

    /** How much the picture is shrunk before being stretched back, 1 (sharp) down to 1/16, on Android 11 and older. */
    fun softScale(percent: Int): Float = SOFTEST_SCALE.pow(clampPercent(percent))

    /**
     * Blurred edges fade towards transparent; zooming the picture a little hides that fade off the
     * screen. Grows with the blur.
     */
    fun edgeBleedScale(percent: Int): Float = 1f + blurRadiusDp(percent) * 2.2f / 360f
}
