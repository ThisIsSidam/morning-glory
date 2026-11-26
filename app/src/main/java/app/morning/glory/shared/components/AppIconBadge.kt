package app.morning.glory.shared.components

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.morning.glory.R
import app.morning.glory.core.launchericon.LauncherIconPolicy
import app.morning.glory.core.launchericon.LauncherIconVariant
import app.morning.glory.ui.theme.rememberMaterialYouEnabled

/**
 * The app icon in a rounded square, in the same colours as the launcher icon (light or dark, and the
 * wallpaper's colours while the Material You setting is on). It draws the adaptive icon's foreground
 * vector on its background colour; the adaptive `mipmap/ic_launcher` XML itself cannot be used with
 * `painterResource`, but its foreground can.
 */
@Composable
fun AppIconBadge(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    val material = LauncherIconPolicy.variantFor(rememberMaterialYouEnabled(), Build.VERSION.SDK_INT) ==
            LauncherIconVariant.Material

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(colorResource(if (material) R.color.ic_launcher_material_background else R.color.ic_launcher_background)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(
                if (material) R.drawable.ic_launcher_foreground_material else R.drawable.ic_launcher_foreground
            ),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}
