package app.morning.glory.core.alarmscreen

/**
 * Theme colour roles a preset may use. Presets name roles, never colour values, so every preset
 * follows the wallpaper colours; the UI layer maps each role to `MaterialTheme.colorScheme`.
 */
enum class ThemeColor {
    PRIMARY,
    SECONDARY,
    TERTIARY,
    PRIMARY_CONTAINER,
    SECONDARY_CONTAINER,
    TERTIARY_CONTAINER,
    SURFACE
}

/** Which way a gradient runs across the screen. */
enum class GradientDirection { DIAGONAL, ANTI_DIAGONAL, VERTICAL }

/** A gradient's endpoints in pixels, from the first stop to the last. */
data class GradientLine(val startX: Float, val startY: Float, val endX: Float, val endY: Float)

fun gradientLine(direction: GradientDirection, width: Float, height: Float): GradientLine = when (direction) {
    GradientDirection.DIAGONAL -> GradientLine(0f, 0f, width, height)
    GradientDirection.ANTI_DIAGONAL -> GradientLine(width, 0f, 0f, height)
    GradientDirection.VERTICAL -> GradientLine(0f, 0f, 0f, height)
}

/**
 * The premade gradients. The last stop is always the surface, so the lower part of the screen,
 * where the buttons sit, is dark and the light text stays readable. [THEME] is the look the alarm
 * screen has always had and the default.
 */
enum class GradientPreset(
    val key: String,
    val label: String,
    val stops: List<ThemeColor>,
    val direction: GradientDirection
) {
    THEME("theme", "Theme", listOf(ThemeColor.PRIMARY, ThemeColor.SURFACE), GradientDirection.DIAGONAL),
    SUNRISE("sunrise", "Sunrise", listOf(ThemeColor.TERTIARY, ThemeColor.PRIMARY_CONTAINER, ThemeColor.SURFACE), GradientDirection.VERTICAL),
    DUSK("dusk", "Dusk", listOf(ThemeColor.SECONDARY, ThemeColor.TERTIARY_CONTAINER, ThemeColor.SURFACE), GradientDirection.ANTI_DIAGONAL),
    AURORA("aurora", "Aurora", listOf(ThemeColor.PRIMARY_CONTAINER, ThemeColor.TERTIARY_CONTAINER, ThemeColor.SURFACE), GradientDirection.DIAGONAL),
    DEEP("deep", "Deep", listOf(ThemeColor.PRIMARY_CONTAINER, ThemeColor.SURFACE), GradientDirection.VERTICAL),
    MIDNIGHT("midnight", "Midnight", listOf(ThemeColor.SECONDARY_CONTAINER, ThemeColor.SURFACE), GradientDirection.ANTI_DIAGONAL)
}
