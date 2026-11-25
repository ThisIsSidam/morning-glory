package app.morning.glory.shared.flower

/**
 * One petal as an ellipse standing on a ray from the flower's centre. Every length is a share of the
 * flower's outer radius (the tips of the outer petals), so the same shape scales to any size.
 */
data class PetalShape(
    /** Distance from the flower's centre to the middle of the petal. */
    val centreDistance: Float,
    /** Half the petal's length, along the ray. */
    val radiusAlong: Float,
    /** Half the petal's width, across the ray. */
    val radiusAcross: Float
) {
    /** How far from the centre the petal's tip reaches. */
    val tip: Float get() = centreDistance + radiusAlong

    fun scaled(factor: Float) = PetalShape(centreDistance * factor, radiusAlong * factor, radiusAcross * factor)
}

/**
 * The Morning Glory flower art: six rounded petals, a smaller ring of six inside them and a small
 * hub. Pure shapes and timing, so they can be tested without drawing anything; [drawFlower] paints them.
 */
object FlowerGeometry {
    const val PETALS = 6

    /** The inner ring is the outer one scaled down. */
    const val INNER_SCALE = 0.52f

    /** Radius of the centre disc, a share of the outer radius. */
    const val HUB_RADIUS = 0.104f

    /** Opacity of the outer petals and of the inner ring (the inner ring is a soft glow). */
    const val OUTER_ALPHA = 0.8f
    const val INNER_ALPHA = 0.22f

    val outer = PetalShape(centreDistance = 0.521f, radiusAlong = 0.479f, radiusAcross = 0.281f)
    val inner = outer.scaled(INNER_SCALE)

    /** One full turn of the slow drift takes two minutes (three degrees a second). */
    const val TURN_MILLIS = 120_000L

    /** The pose of a flower that is not moving (system animations off), a little off upright like a real bloom. */
    const val REST_ROTATION = 14f

    /** Where each petal points, in degrees clockwise from straight up, when the ring is turned by [rotationDegrees]. */
    fun petalAngles(rotationDegrees: Float): List<Float> =
        List(PETALS) { rotationDegrees + it * 360f / PETALS }

    /** Rotation of the outer petals after [millis] of drifting, 0 up to (not including) 360 degrees. */
    fun slowRotation(millis: Long): Float {
        val within = ((millis % TURN_MILLIS) + TURN_MILLIS) % TURN_MILLIS
        return within * 360f / TURN_MILLIS
    }

    /** The inner ring turns the opposite way at the same pace, so the two layers slowly shear against each other. */
    fun innerCounterRotation(millis: Long): Float = -slowRotation(millis)
}
