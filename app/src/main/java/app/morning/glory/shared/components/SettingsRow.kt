package app.morning.glory.shared.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

private val OuterCorner = 24.dp
private val InnerCorner = 6.dp

fun groupShape(position: GroupPosition): Shape = when (position) {
    GroupPosition.SINGLE -> RoundedCornerShape(OuterCorner)
    GroupPosition.FIRST -> RoundedCornerShape(
        topStart = OuterCorner, topEnd = OuterCorner,
        bottomStart = InnerCorner, bottomEnd = InnerCorner
    )

    GroupPosition.MIDDLE -> RoundedCornerShape(InnerCorner)
    GroupPosition.LAST -> RoundedCornerShape(
        topStart = InnerCorner, topEnd = InnerCorner,
        bottomStart = OuterCorner, bottomEnd = OuterCorner
    )
}

/** One row of a [SettingsSection]: tinted icon, title, optional subtitle and trailing content. */
@Composable
fun SettingsRow(
    title: String,
    position: GroupPosition,
    icon: ImageVector,
    onClick: () -> Unit,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    ListItem(
        modifier = Modifier
            .clip(groupShape(position))
            .clickable(onClick = onClick),
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            headlineColor = MaterialTheme.colorScheme.onSurfaceVariant,
            supportingColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        ),
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        headlineContent = {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
        },
        supportingContent = subtitle?.let {
            { Text(text = it, style = MaterialTheme.typography.bodySmall) }
        },
        trailingContent = trailing
    )
}

/** A right-pointing chevron for rows that open something. */
@Composable
fun SettingsChevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Accent-coloured current value followed by a chevron (down for a dropdown, right otherwise). */
@Composable
fun SettingsValueTrailing(value: String, dropdown: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )
        if (dropdown) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            SettingsChevron()
        }
    }
}

/** A row that shows its current value and lets the user pick another from a popup menu. */
@Composable
fun <T> SettingsDropdownRow(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    position: GroupPosition,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    SettingsRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        position = position,
        onClick = { expanded = true },
        trailing = {
            Box {
                SettingsValueTrailing(value = label(selected), dropdown = true)
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                ) {
                    options.forEach { option ->
                        val isSelected = option == selected
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label(option),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            },
                            onClick = {
                                onSelect(option)
                                expanded = false
                            },
                            modifier = if (isSelected) {
                                Modifier.background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                )
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }
        }
    )
}
