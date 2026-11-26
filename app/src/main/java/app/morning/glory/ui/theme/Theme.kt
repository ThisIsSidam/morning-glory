package app.morning.glory.ui.theme

import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import app.morning.glory.core.utils.AppPreferences

/**
 * Material You colours on Android 12+ while the "Material You colours" setting is on; otherwise the
 * flower's blues (see `Color.kt`). The setting is read live, so switching it recolours the app at once.
 */
@Composable
fun MorningGloryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = rememberMaterialYouEnabled(),
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            val configuration = LocalConfiguration.current
            remember(context, configuration, darkTheme) { systemColorScheme(context, darkTheme) }
        }

        darkTheme -> FlowerDarkScheme
        else -> FlowerLightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

/** The "Material You colours" setting as state: it changes when the user flips the switch. */
@Composable
fun rememberMaterialYouEnabled(): Boolean {
    val context = LocalContext.current
    AppPreferences.init(context.applicationContext)
    var enabled by remember { mutableStateOf(AppPreferences.materialYouEnabled) }
    DisposableEffect(Unit) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == AppPreferences.MATERIAL_YOU_KEY) enabled = AppPreferences.materialYouEnabled
        }
        AppPreferences.registerListener(listener)
        onDispose { AppPreferences.unregisterListener(listener) }
    }
    return enabled
}
