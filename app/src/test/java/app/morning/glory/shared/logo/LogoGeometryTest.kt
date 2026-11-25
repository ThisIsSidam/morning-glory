package app.morning.glory.shared.logo

import app.morning.glory.shared.flower.FlowerGeometry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoGeometryTest {

    private val eps = 0.001f
    private val points get() = (0 until LogoGeometry.outlinePoints)

    @Test
    fun outlineIsWholePointsAndEnoughToBeAShape() {
        assertEquals(0, WEDGE_OUTLINE.size % 2)
        assertTrue(LogoGeometry.outlinePoints >= 30)
    }

    @Test
    fun theFarthestPointIsAtOneSoTheRadiusMeansTheTipsOfTheWedges() {
        assertEquals(1f, points.maxOf { LogoGeometry.distance(it) }, eps)
    }

    @Test
    fun theWedgePointsUpAndStaysClearOfItsNeighbours() {
        // Six wedges turned 60 degrees apart only stay apart if each keeps inside +-30 degrees of its axis.
        assertTrue(points.all { LogoGeometry.angleFromUp(it) in -30f..30f })
        val left = points.minOf { LogoGeometry.angleFromUp(it) }
        val right = points.maxOf { LogoGeometry.angleFromUp(it) }
        assertTrue("a gap must remain between wedges", right < 29.5f && left > -29.5f)
        assertEquals("the wedge is symmetric about its axis", -left, right, 0.5f)
        assertTrue("the wedge points up", WEDGE_OUTLINE.indices.filter { it % 2 == 1 }.all { WEDGE_OUTLINE[it] < 0f })
    }

    @Test
    fun theWedgesLeaveAHoleInTheMiddle() {
        assertTrue("an open star between the wedges", points.minOf { LogoGeometry.distance(it) } > 0.1f)
    }

    @Test
    fun theWedgeIsAClosedOutlineWithoutRepeatedPoints() {
        val seen = HashSet<Pair<Float, Float>>()
        points.forEach { assertTrue(seen.add(WEDGE_OUTLINE[2 * it] to WEDGE_OUTLINE[2 * it + 1])) }
    }

    @Test
    fun sixWedgesSixtyDegreesApart() {
        assertEquals(listOf(0f, 60f, 120f, 180f, 240f, 300f), LogoGeometry.wedgeAngles(0f))
        assertEquals(listOf(14f, 74f, 134f, 194f, 254f, 314f), LogoGeometry.wedgeAngles(14f))
    }

    @Test
    fun theHeartIsTheFlowersInnerRingAndSitsInsideTheWedges() {
        val heartTip = FlowerGeometry.inner.tip * LogoGeometry.HEART_RADIUS
        assertTrue("the heart stays well inside the wedges", heartTip < 0.6f)
        assertTrue("the heart reaches past the hole in the middle", heartTip > points.minOf { LogoGeometry.distance(it) })
        assertTrue(LogoGeometry.HEART_ALPHA in 0.1f..0.5f)
    }

    @Test
    fun logoCodeDeclaresNoColoursAndDrawsTheHeartWithTheFlowersRing() {
        val dir = File("src/main/java/app/morning/glory/shared/logo")
        val art = File(dir, "LogoArt.kt").readText()
        assertTrue(art.contains("drawPetalRing"))
        assertTrue("the heart is clipped to the wedges", art.contains("clipPath"))
        val hardcoded = Regex("""Color\(\s*0x|Color\.(White|Black|Red|Green|Blue|Gray|Yellow|Cyan|Magenta)\b|colorResource|R\.color\.""")
        assertFalse(dir.listFiles { f -> f.extension == "kt" }.orEmpty().any { hardcoded.containsMatchIn(it.readText()) })
    }
}
