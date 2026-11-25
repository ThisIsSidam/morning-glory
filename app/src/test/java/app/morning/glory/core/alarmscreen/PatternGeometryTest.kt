package app.morning.glory.core.alarmscreen

import kotlin.math.PI
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternGeometryTest {

    private val eps = 0.001f

    @Test
    fun dotGrid_fillsTheScreenInRowsAndColumns() {
        val dots = PatternGeometry.dotGrid(400f, 800f, 100f)
        assertEquals(32, dots.size)
        assertEquals(PatternGeometry.Point(50f, 50f), dots.first())
        assertEquals(PatternGeometry.Point(350f, 750f), dots.last())
    }

    @Test
    fun dotGrid_staysInsideTheScreen() {
        for (p in PatternGeometry.dotGrid(411f, 891f, 37f)) {
            assertTrue(p.x in 0f..411f && p.y in 0f..891f)
        }
    }

    @Test
    fun dotGrid_isEmptyForNonsenseSizes() {
        assertTrue(PatternGeometry.dotGrid(400f, 800f, 0f).isEmpty())
        assertTrue(PatternGeometry.dotGrid(0f, 0f, 20f).isEmpty())
        assertTrue(PatternGeometry.dotGrid(400f, 800f, -5f).isEmpty())
    }

    @Test
    fun dotFade_isStrongAtTheTopAndWeakAtTheBottom() {
        assertEquals(1f, PatternGeometry.dotFade(0f, 800f), eps)
        assertTrue(PatternGeometry.dotFade(400f, 800f) < PatternGeometry.dotFade(100f, 800f))
        assertTrue(PatternGeometry.dotFade(800f, 800f) in 0.05f..0.3f)
        assertEquals(1f, PatternGeometry.dotFade(-50f, 800f), eps)
    }

    @Test
    fun waveY_swingsAroundItsBaseLine() {
        assertEquals(300f, PatternGeometry.waveY(0f, 400f, 300f, 20f, 2f, 0f), eps)
        for (x in 0..400 step 20) {
            val y = PatternGeometry.waveY(x.toFloat(), 400f, 300f, 20f, 2f, 1.3f)
            assertTrue("x=$x y=$y", y in 280f..320f)
        }
    }

    @Test
    fun waveY_hasTheRequestedNumberOfCycles() {
        // Two cycles over the width: back on the base line at the quarter marks of the first cycle's end.
        assertEquals(300f, PatternGeometry.waveY(200f, 400f, 300f, 20f, 1f, 0f), eps)
        assertEquals(320f, PatternGeometry.waveY(100f, 400f, 300f, 20f, 1f, 0f), eps)
        assertEquals(300f, PatternGeometry.waveY(400f, 400f, 300f, 20f, 1f, 0f), eps)
        assertEquals(300f + 20f * kotlin.math.sin(PI.toFloat() / 4f), PatternGeometry.waveY(50f, 400f, 300f, 20f, 1f, 0f), eps)
    }

    @Test
    fun ringRadii_growOutwardToTheMaximum() {
        val radii = PatternGeometry.ringRadii(300f, 6)
        assertEquals(6, radii.size)
        assertEquals(300f, radii.last(), eps)
        assertEquals(50f, radii.first(), eps)
        assertTrue(radii.zipWithNext().all { (a, b) -> b > a })
    }

    @Test
    fun ringRadii_isEmptyWithoutRings() {
        assertTrue(PatternGeometry.ringRadii(300f, 0).isEmpty())
        assertTrue(PatternGeometry.ringRadii(0f, 5).isEmpty())
    }

    @Test
    fun bloomField_shiftsEveryOtherRowByHalfASpacing() {
        val spacing = 100f
        val centres = PatternGeometry.bloomFieldCentres(400f, 400f, spacing)
        val rows = centres.groupBy { it.y }.toSortedMap()
        val xs = rows.values.map { row -> row.minOf { it.x } }
        assertEquals(xs[0] + spacing / 2f, xs[1], eps)
        assertEquals(xs[0], xs[2], eps)
    }

    @Test
    fun bloomField_coversTheScreenWithAMarginSoEdgesAreNotBare() {
        val spacing = 90f
        val centres = PatternGeometry.bloomFieldCentres(411f, 891f, spacing)
        assertTrue(centres.isNotEmpty())
        assertTrue(centres.any { it.x <= spacing && it.y <= spacing })
        assertTrue(centres.any { it.x >= 411f - spacing && it.y >= 891f - spacing })
        assertTrue(centres.all { it.x >= -spacing && it.x <= 411f + spacing && it.y >= -spacing && it.y <= 891f + spacing })
    }

    @Test
    fun bloomField_isEmptyForNonsenseSizes() =
        assertTrue(PatternGeometry.bloomFieldCentres(400f, 400f, 0f).isEmpty())

    // ---- wave bands: every pixel painted once, same result as stacking the layers

    private fun bottomsOf(vararg tops: Float, height: Float = 1000f): FloatArray {
        val out = FloatArray(tops.size)
        PatternGeometry.waveBottoms(floatArrayOf(*tops), height, out)
        return out
    }

    @Test
    fun waveBottoms_layersInOrderMeetEdgeToEdge() {
        assertArrayEquals(floatArrayOf(200f, 300f, 1000f), bottomsOf(100f, 200f, 300f), eps)
    }

    @Test
    fun waveBottoms_aLayerBelowALaterOneIsHidden() {
        // Layer 2's top (200) is above layer 1's (300), so layer 1 never shows.
        val bottoms = bottomsOf(100f, 300f, 200f)
        assertArrayEquals(floatArrayOf(200f, 300f, 1000f), bottoms, eps)
        assertEquals("hidden layer has no thickness", 300f, bottoms[1], eps)
    }

    @Test
    fun waveBottoms_theLastLayerFillsDownToTheBottom() {
        assertEquals(800f, bottomsOf(50f, 120f, 400f, height = 800f).last(), eps)
        assertEquals(800f, bottomsOf(50f, height = 800f).single(), eps)
    }

    @Test
    fun waveBottoms_neverEndsAboveItsOwnTop() {
        val random = Random(7)
        repeat(200) {
            val tops = FloatArray(5) { random.nextFloat() * 900f }
            val bottoms = FloatArray(5)
            PatternGeometry.waveBottoms(tops, 1000f, bottoms)
            for (i in tops.indices) assertTrue("$i: ${tops[i]} .. ${bottoms[i]}", bottoms[i] >= tops[i])
        }
    }

    @Test
    fun waveBottoms_paintEveryPixelOnceWithTheSameLayerStackingWould() {
        val random = Random(11)
        repeat(100) {
            val tops = FloatArray(5) { random.nextFloat() * 700f + 50f }
            val bottoms = FloatArray(5)
            PatternGeometry.waveBottoms(tops, 1000f, bottoms)
            var y = 0f
            while (y < 1000f) {
                // Stacking translucent layers: the last layer whose top is above the pixel decides its colour.
                val expected = tops.indices.lastOrNull { tops[it] <= y } ?: -1
                val covering = tops.indices.filter { tops[it] <= y && y < bottoms[it] }
                if (expected == -1) {
                    assertTrue("y=$y should be bare", covering.isEmpty())
                } else {
                    assertEquals("y=$y tops=${tops.toList()}", listOf(expected), covering)
                }
                y += 3.7f
            }
        }
    }
}
