package app.morning.glory.ui.onboarding

import kotlin.math.cos

/** Distance from the centre to the outline of a [petals]-lobed flower at angle [theta]. */
fun petalRadius(theta: Float, radius: Float, petals: Int, depth: Float): Float =
    radius * (1f + depth * cos(petals * theta))

/** The base radius that keeps the petal tips (radius · (1 + depth)) inside [limit]. */
fun outerRadiusFor(limit: Float, depth: Float): Float = limit / (1f + depth)
