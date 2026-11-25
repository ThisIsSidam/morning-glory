package app.morning.glory.core.alarmscreen

import kotlin.math.PI
import kotlin.math.sin

/** Where the premade patterns put their shapes. Pure numbers in pixels; `AlarmBackdrop` draws them. */
object PatternGeometry {
    data class Point(val x: Float, val y: Float)

    /** Dots in rows and columns, one per cell of [spacing], row by row from the top left. */
    fun dotGrid(width: Float, height: Float, spacing: Float): List<Point> {
        if (width <= 0f || height <= 0f || spacing <= 0f) return emptyList()
        val columns = (width / spacing).toInt()
        val rows = (height / spacing).toInt()
        return buildList {
            for (r in 0 until rows) for (c in 0 until columns) {
                add(Point((c + 0.5f) * spacing, (r + 0.5f) * spacing))
            }
        }
    }

    /** Opacity share for something at height [y] of [height]: full at the top, faint at the bottom, so the buttons stay clean. */
    fun dotFade(y: Float, height: Float): Float {
        if (height <= 0f) return 1f
        return 1f - 0.85f * (y / height).coerceIn(0f, 1f)
    }

    /** Height of a sine wave at [x]: [cycles] full waves over [width] around [baseY], [amplitude] high, shifted by [phase] radians. */
    fun waveY(x: Float, width: Float, baseY: Float, amplitude: Float, cycles: Float, phase: Float): Float =
        baseY + amplitude * sin(2f * PI.toFloat() * cycles * (x / width) + phase)

    /**
     * Where each wave layer's visible strip ends at one column of the screen, given where each layer
     * starts ([tops], layer 0 first). Stacking layers means a pixel takes the colour of the last
     * layer whose top is above it; so layer j shows from its top down to the highest top among the
     * later layers (or to the bottom of the screen, [height], for the last), and not at all if a
     * later layer starts higher. Painting those strips, each once, gives the same picture as stacking
     * the layers while touching every pixel only once. The result goes into [out], one per layer.
     */
    fun waveBottoms(tops: FloatArray, height: Float, out: FloatArray) {
        var highestLater = height
        for (i in tops.indices.reversed()) {
            out[i] = maxOf(tops[i], highestLater)
            highestLater = minOf(highestLater, tops[i])
        }
    }

    /** Radii of [count] evenly spaced rings, the outermost [maxRadius]. */
    fun ringRadii(maxRadius: Float, count: Int): List<Float> {
        if (count <= 0 || maxRadius <= 0f) return emptyList()
        return List(count) { maxRadius * (it + 1) / count }
    }

    /**
     * Centres of a field of small flowers: rows close together, every other row shifted by half a
     * [spacing], starting half a cell outside the screen so no edge is bare.
     */
    fun bloomFieldCentres(width: Float, height: Float, spacing: Float): List<Point> {
        if (width <= 0f || height <= 0f || spacing <= 0f) return emptyList()
        val rowStep = spacing * ROW_RATIO
        return buildList {
            var row = 0
            var y = -spacing / 2f
            while (y <= height + spacing / 2f) {
                var x = -spacing / 2f + if (row % 2 == 1) spacing / 2f else 0f
                while (x <= width + spacing / 2f) {
                    add(Point(x, y))
                    x += spacing
                }
                row++
                y += rowStep
            }
        }
    }

    /** Hexagonal packing: rows sit sin(60 degrees) of a spacing apart. */
    private const val ROW_RATIO = 0.866f
}
