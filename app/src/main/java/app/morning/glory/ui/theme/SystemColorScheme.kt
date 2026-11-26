package app.morning.glory.ui.theme

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import kotlin.math.max
import kotlin.math.min

/**
 * The colour scheme of the user's wallpaper: Material's tonal-spot scheme generated from the system's
 * accent colour (`system_accent1_500`, the wallpaper's primary).
 *
 * Compose's own `dynamicLightColorScheme` / `dynamicDarkColorScheme` copy the system's neutral palette,
 * and some phones (vivo's, for one) ship that palette without any tint, so the app turned out plain grey
 * or white. Generating the scheme from the accent keeps the surfaces the way Material You describes them
 * on every phone: a background that is nearly white or black but hinted with the accent colour, cards
 * a shade or two away from it, containers in stronger tints of the same hue.
 *
 * Falls back to Compose's scheme if the generated one would leave any text hard to read.
 */
@RequiresApi(Build.VERSION_CODES.S)
internal fun systemColorScheme(context: Context, darkTheme: Boolean): ColorScheme {
    val seed = Color(context.getColor(android.R.color.system_accent1_500))
    val generated = dynamicColorScheme(
        seedColor = seed,
        isDark = darkTheme,
        isAmoled = false,
        style = PaletteStyle.TonalSpot
    )
    if (generated.isReadable()) return generated
    return if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
}

/** WCAG contrast ratio of two colours, 1 (identical) to 21 (black on white). */
internal fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
}

/** The surface and accent pairs the UI draws text on; each must keep a contrast of at least [MIN_CONTRAST]. */
internal fun ColorScheme.textPairs(): List<Pair<Color, Color>> = listOf(
    background to onBackground,
    surface to onSurface,
    surfaceVariant to onSurfaceVariant,
    surfaceContainer to onSurface,
    surfaceContainerHigh to onSurface,
    primary to onPrimary,
    primaryContainer to onPrimaryContainer,
    secondary to onSecondary,
    secondaryContainer to onSecondaryContainer,
    tertiary to onTertiary,
    tertiaryContainer to onTertiaryContainer,
    error to onError,
    errorContainer to onErrorContainer
)

internal const val MIN_CONTRAST = 3f

internal fun ColorScheme.isReadable(): Boolean =
    textPairs().all { (surface, text) -> contrastRatio(surface, text) >= MIN_CONTRAST }
