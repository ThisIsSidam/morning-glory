package app.morning.glory.core.alarmscreen

import kotlin.math.PI
import kotlin.math.sin

/**
 * How the premade patterns move when the user turns animation on. Pure numbers driven by elapsed
 * milliseconds; every movement is a seamless loop and a slow one, so the screen is alive but never
 * busy. `AlarmBackdrop` feeds in the time and draws the result.
 */
object PatternMotion {
    /** Time is rounded down to this step (about 30 frames a second), which is plenty for slow movement and saves battery. */
    const val FRAME_STEP_MILLIS = 33L

    /** One full turn of the small flowers in the blooms pattern. */
    const val BLOOM_TURN_MILLIS = 90_000L

    /** Time a brightness wave takes to cross one wavelength of the dots pattern. */
    const val DOT_WAVE_MILLIS = 7_000L

    /** Dimmest a dot gets (1 is full); dots never vanish. */
    const val DOT_GLOW_MIN = 0.35f

    /** Time a ring takes to grow to where the next one was. */
    const val RING_MILLIS = 9_000L

    private const val TWO_PI = 2f * PI.toFloat()

    /** Position in a repeating cycle of [periodMillis]: 0 at the start, up to just under 1, then round again. */
    fun loop(millis: Long, periodMillis: Long): Float {
        if (periodMillis <= 0L) return 0f
        val within = Math.floorMod(millis, periodMillis)
        return (within.toFloat() / periodMillis).coerceAtMost(Math.nextDown(1f))
    }

    /** [millis] rounded down to whole steps of [stepMillis], so the picture only changes that often. */
    fun frameStep(millis: Long, stepMillis: Long): Long =
        if (stepMillis <= 0L) millis else millis - Math.floorMod(millis, stepMillis)

    /** Extra turn, in degrees, of the [index]th small flower: even ones turn one way, odd ones the other. */
    fun bloomSpin(index: Int, millis: Long): Float {
        val direction = if (index % 2 == 0) 1f else -1f
        return direction * 360f * loop(millis, BLOOM_TURN_MILLIS)
    }

    /**
     * Brightness share (from [DOT_GLOW_MIN] to 1) of a dot. [waveOffset] is how far the dot is along
     * the wave's direction, in wavelengths, so the glow travels across the screen.
     */
    fun dotGlow(waveOffset: Float, millis: Long): Float {
        val wave = 0.5f + 0.5f * sin(TWO_PI * (loop(millis, DOT_WAVE_MILLIS) - waveOffset))
        return DOT_GLOW_MIN + (1f - DOT_GLOW_MIN) * wave
    }

    /** Time one wave layer takes to drift once round; every layer has its own pace. */
    fun wavePeriodMillis(layer: Int): Long = 14_000L + 3_000L * layer

    /** Extra phase, in radians, of the [layer]th wave: neighbouring layers drift opposite ways. */
    fun wavePhase(layer: Int, millis: Long): Float {
        val direction = if (layer % 2 == 0) 1f else -1f
        return direction * TWO_PI * loop(millis, wavePeriodMillis(layer))
    }

    /**
     * How far out, from 0 (centre) to just under 1 (the edge), the [index]th of [count] rings is.
     * All rings drift outward together; after [RING_MILLIS] each stands where the next one began.
     */
    fun ringFraction(index: Int, count: Int, millis: Long): Float {
        if (count <= 0) return 0f
        return (index + loop(millis, RING_MILLIS)) / count
    }

    /** Opacity share of a ring at [fraction] of the way out: fades in as it is born and out as it leaves. */
    fun ringAlpha(fraction: Float, count: Int): Float {
        val f = fraction.coerceIn(0f, 1f)
        val fadeIn = if (count <= 0) 1f else (f * count).coerceAtMost(1f)
        return fadeIn * (1f - f)
    }
}
