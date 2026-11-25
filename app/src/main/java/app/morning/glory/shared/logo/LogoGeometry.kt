package app.morning.glory.shared.logo

import kotlin.math.atan2
import kotlin.math.hypot

/**
 * The Morning Glory logo: six rounded wedges with thin gaps between them (the shape the app has
 * always had), and the flower's inner ring of petals showing faintly inside the wedges, its
 * "heart". The wedge outline is [WEDGE_OUTLINE], traced from the released icon; this object only
 * adds what is needed to turn it into six wedges. Pure numbers, so it can be tested without drawing.
 */
object LogoGeometry {
    const val WEDGES = 6

    /**
     * The flower heart is the flower's inner ring drawn for a flower whose outer radius is this share
     * of the logo's radius. The art was designed with the flower at 32 of the logo's 32.25 units.
     */
    const val HEART_RADIUS = 0.99f

    /** How strongly the heart shows against the wedges. */
    const val HEART_ALPHA = 0.30f

    /** How solid the wedges are when the logo is big decoration (the welcome page, the alarm screen's pattern). */
    const val DECORATION_ALPHA = 0.8f

    /** How many points one wedge's outline has. */
    val outlinePoints: Int get() = WEDGE_OUTLINE.size / 2

    /** Where each wedge points, in degrees clockwise from straight up, when the logo is turned by [rotationDegrees]. */
    fun wedgeAngles(rotationDegrees: Float): List<Float> =
        List(WEDGES) { rotationDegrees + it * 360f / WEDGES }

    /** Distance of outline point [index] from the logo's centre (the farthest point is at 1). */
    fun distance(index: Int): Float = hypot(WEDGE_OUTLINE[2 * index], WEDGE_OUTLINE[2 * index + 1])

    /** Angle of outline point [index] away from straight up, in degrees (negative to the left). */
    fun angleFromUp(index: Int): Float =
        Math.toDegrees(atan2(WEDGE_OUTLINE[2 * index].toDouble(), -WEDGE_OUTLINE[2 * index + 1].toDouble())).toFloat()
}
