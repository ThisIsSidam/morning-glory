package app.morning.glory.shared.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Where a row sits inside its section; decides which corners are rounded. */
enum class GroupPosition { SINGLE, FIRST, MIDDLE, LAST }

fun groupPosition(index: Int, count: Int): GroupPosition = when {
    count <= 1 -> GroupPosition.SINGLE
    index == 0 -> GroupPosition.FIRST
    index == count - 1 -> GroupPosition.LAST
    else -> GroupPosition.MIDDLE
}

/** Collects the rows of a [SettingsSection]; each row is told its [GroupPosition]. */
class SettingsSectionScope {
    internal val rows = mutableListOf<@Composable (GroupPosition) -> Unit>()

    fun row(content: @Composable (GroupPosition) -> Unit) {
        rows += content
    }
}

/**
 * A titled group of settings rows. Rows are joined into one rounded group: large outer corners,
 * small inner corners and a small gap between them.
 */
@Composable
fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: SettingsSectionScope.() -> Unit
) {
    val rows = SettingsSectionScope().apply(content).rows

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEachIndexed { index, row ->
                row(groupPosition(index, rows.size))
            }
        }
    }
}
