package app.morning.glory.ui.onboarding

import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Test

class BloomGeometryTest {

    @Test
    fun petalTip_reachesRadiusPlusDepth() =
        assertEquals(110f, petalRadius(theta = 0f, radius = 100f, petals = 5, depth = 0.1f), 0.001f)

    @Test
    fun valleyBetweenPetals_dipsBelowRadius() {
        val valley = (PI / 5).toFloat()
        assertEquals(90f, petalRadius(theta = valley, radius = 100f, petals = 5, depth = 0.1f), 0.001f)
    }

    @Test
    fun outlineRepeatsOncePerPetal() {
        val step = (2 * PI / 5).toFloat()
        assertEquals(
            petalRadius(0.3f, 100f, 5, 0.1f),
            petalRadius(0.3f + step, 100f, 5, 0.1f),
            0.001f
        )
    }

    @Test
    fun outerRadiusFor_leavesRoomForThePetalTips() =
        assertEquals(100f, outerRadiusFor(limit = 110f, depth = 0.1f), 0.001f)
}
