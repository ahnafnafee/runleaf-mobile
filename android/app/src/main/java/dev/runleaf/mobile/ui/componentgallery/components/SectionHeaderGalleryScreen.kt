package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafListGroup
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderInset
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderTrailing
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderVariant

@Composable
fun SectionHeaderGalleryScreen(modifier: Modifier = Modifier) {
    var clearCount by rememberSaveable { mutableIntStateOf(0) }
    var windowIndex by rememberSaveable { mutableIntStateOf(2) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GalleryHeading("Label", "Uppercase group label above rows.")
        Column {
            RunleafSectionHeader(title = "Server")
            RunleafListItem(title = "Servers", subtitle = "Manage connection profiles")
            RunleafListItem(title = "Reconnect on launch", subtitle = "Restore the last live session")
        }

        GalleryHeading("Plain with count", "Free text kept as written, with a quiet item count.")
        Column {
            val files = listOf("SessionChatScreen.kt", "SessionChatViewModel.kt", "Timeline.kt")
            RunleafSectionHeader(
                title = "app/src/main/java/ui/sessionchat",
                variant = RunleafSectionHeaderVariant.Plain,
                trailing = RunleafSectionHeaderTrailing.Count(files.size),
            )
            RunleafListGroup(itemCount = files.size, modifier = Modifier.padding(horizontal = 16.dp)) { index ->
                RunleafListItem(title = files[index])
            }
        }

        GalleryHeading("Label with detail", "A quiet detail, such as how much of the group below is on.")
        Column {
            val models = listOf("Globex Large 2", "Globex Medium 2", "Globex Small 2")
            RunleafSectionHeader(
                title = "Globex",
                trailing = RunleafSectionHeaderTrailing.Detail("3 of 5"),
            )
            RunleafListGroup(itemCount = models.size, modifier = Modifier.padding(horizontal = 16.dp)) { index ->
                RunleafListItem(title = models[index])
            }
        }

        GalleryHeading("Plain with action", "Compact text action scoped to the group below.")
        Column {
            RunleafSectionHeader(
                title = "${maxOf(3 - clearCount, 0)} waiting",
                variant = RunleafSectionHeaderVariant.Plain,
                trailing = RunleafSectionHeaderTrailing.Action("Clear all") { clearCount += 1 },
            )
            RunleafListItem(title = "Add unit tests for the parser")
            RunleafListItem(title = "Update the README")
        }

        GalleryHeading("Label with value", "A value after the title; the header opens its picker.")
        Column {
            val windows = listOf("4h", "12h", "24h", "3d")
            RunleafSectionHeader(
                title = "Recent",
                value = windows[windowIndex % windows.size],
                valueDescription = "Recent window: ${windows[windowIndex % windows.size]}",
                onClick = { windowIndex += 1 },
                trailing = RunleafSectionHeaderTrailing.Action("All sessions") {},
            )
            RunleafListItem(title = "Fix the login redirect")
            RunleafListItem(title = "Refactor the settings store")
        }

        GalleryHeading("Flush", "No horizontal inset when the container already positions it.")
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            RunleafSectionHeader(title = "Context breakdown", inset = RunleafSectionHeaderInset.Flush)
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(openCodeColor("border-weak-base"), RoundedCornerShape(4.dp)),
            )
        }
    }
}

@Composable
private fun GalleryHeading(
    title: String,
    detail: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
