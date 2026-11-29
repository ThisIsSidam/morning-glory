package app.morning.glory.shared.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val OuterCorner = 24.dp
private val InnerCorner = 6.dp

// Every line gets a whole, untrimmed line box. With the default trimming the first line of the
// subtitle sat right under the title while its own wrapped lines kept their full leading, so the
// text looked unevenly spaced. Equal-height boxes give one even rhythm from title to last line.
private val RowLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)
private val RowTitleStyle = TextStyle(lineHeight = 20.sp, lineHeightStyle = RowLineHeightStyle)
private val RowSubtitleStyle = TextStyle(lineHeight = 18.sp, lineHeightStyle = RowLineHeightStyle)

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
    // Not a Material3 ListItem: that top-aligns its icon and trailing content as soon as there
    // are two lines of text, so rows with a long subtitle looked different from the rest.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(groupShape(position))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.merge(RowTitleStyle),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.merge(RowSubtitleStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

/** A row with an on/off switch; tapping anywhere on the row flips it. */
@Composable
fun SettingsSwitchRow(
    title: String,
    position: GroupPosition,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    SettingsRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        position = position,
        onClick = { onCheckedChange(!checked) },
        trailing = { Switch(checked = checked, onCheckedChange = null) }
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
                    onDismissRequest = { expanded = false }
                ) {
                    options.forEach { option ->
                        val isSelected = option == selected
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label(option),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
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
                                Modifier.background(MaterialTheme.colorScheme.primaryContainer)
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
