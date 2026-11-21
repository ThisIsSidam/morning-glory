package app.morning.glory.core.onboarding

/**
 * Tries [candidates] in order with [launch], returning true at the first one that does not throw.
 * Settings screens differ between manufacturers, so a missing activity (or one that refuses with a
 * SecurityException) should fall back to a more general screen instead of crashing.
 */
fun <T> launchFirst(candidates: List<T>, launch: (T) -> Unit): Boolean {
    for (candidate in candidates) {
        try {
            launch(candidate)
            return true
        } catch (_: Exception) {
            // try the next, more general, candidate
        }
    }
    return false
}
