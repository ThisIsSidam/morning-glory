package app.morning.glory.ui.home.components.sheets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import app.morning.glory.core.about.AboutInfo
import app.morning.glory.core.extensions.openUrl
import app.morning.glory.shared.components.AppIconBadge
import app.morning.glory.shared.components.SettingsChevron
import app.morning.glory.shared.components.SettingsRow
import app.morning.glory.shared.components.SettingsSection

@Composable
fun AboutSheetBody() {
    val context = LocalContext.current
    val versionText = remember {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            AboutInfo.formatVersion(info.versionName, PackageInfoCompat.getLongVersionCode(info))
        } catch (e: Exception) {
            null
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        AppIconBadge()
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Morning Glory", style = MaterialTheme.typography.headlineSmall)
        if (versionText != null) {
            Text(
                text = versionText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "A minimalist alarm app for people who have trouble waking up.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        SettingsSection("Links") {
            row { position ->
                SettingsRow(
                    title = "Source code",
                    subtitle = "View the project on GitHub",
                    icon = Icons.Default.Code,
                    position = position,
                    onClick = { context.openUrl(AboutInfo.REPO_URL) },
                    trailing = { SettingsChevron() }
                )
            }
            row { position ->
                SettingsRow(
                    title = "Report an issue",
                    subtitle = "Open an issue on GitHub",
                    icon = Icons.Default.BugReport,
                    position = position,
                    onClick = { context.openUrl(AboutInfo.ISSUES_URL) },
                    trailing = { SettingsChevron() }
                )
            }
            row { position ->
                SettingsRow(
                    title = "License",
                    subtitle = "GNU GPL v3",
                    icon = Icons.Default.Gavel,
                    position = position,
                    onClick = { context.openUrl(AboutInfo.LICENSE_URL) },
                    trailing = { SettingsChevron() }
                )
            }
        }

        Text(
            text = "Open-source libraries",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
        )
        AboutInfo.libraries.forEach { library ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(text = library.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = library.license,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
