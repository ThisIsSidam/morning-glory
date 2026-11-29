package app.morning.glory.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme

/*
 * The app's own colours: a Material 3 tonal scheme generated from one blue. It is used on every
 * Android version unless the "Material You colours" setting is on (Android 12+), which swaps it for
 * the wallpaper's colours. This is the only colour literal in the app's UI code; everything else
 * reads the theme.
 */

internal val BrandBlue = Color(0xFF1E66F5)

internal fun brandColorScheme(darkTheme: Boolean): ColorScheme =
    dynamicColorScheme(
        seedColor = BrandBlue,
        isDark = darkTheme,
        isAmoled = false,
        style = PaletteStyle.TonalSpot
    )
