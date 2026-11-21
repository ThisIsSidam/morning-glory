package app.morning.glory.ui.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * The layout shared by every onboarding page after the welcome page: an icon, "Step n of N", a
 * big title and one line of text at the top, and a row of actions pinned to the bottom.
 */
@Composable
fun OnboardingPage(
    icon: ImageVector,
    stepLabel: String,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    bottomBar: @Composable RowScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 32.dp)
                .size(40.dp)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = stepLabel,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = title, style = MaterialTheme.typography.displaySmall)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            content = bottomBar
        )
    }
}

@Composable
fun OnboardingBackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
    }
}

/** Bottom actions of a permission page: back, "Not now" (skip) and a wide "Allow". */
@Composable
fun RowScope.PermissionBottomBar(
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onAllow: () -> Unit
) {
    OnboardingBackButton(onBack)
    Spacer(modifier = Modifier.weight(0.2f))
    TextButton(onClick = onSkip) {
        Text("Not now")
    }
    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
    Button(
        onClick = onAllow,
        modifier = Modifier
            .weight(1f)
            .height(56.dp)
    ) {
        Text("Allow", style = MaterialTheme.typography.titleMedium)
    }
}
