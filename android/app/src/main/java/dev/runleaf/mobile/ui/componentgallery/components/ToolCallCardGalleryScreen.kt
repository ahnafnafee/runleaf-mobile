package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafToolCallCard
import dev.runleaf.mobile.ui.components.RunleafToolCallCardStatus

@Composable
fun ToolCallCardGalleryScreen(modifier: Modifier = Modifier) {
    var statusName by rememberSaveable { mutableStateOf(RunleafToolCallCardStatus.Completed.name) }
    var showSubtitle by rememberSaveable { mutableStateOf(true) }
    var showDiffCounts by rememberSaveable { mutableStateOf(true) }
    var showErrorText by rememberSaveable { mutableStateOf(false) }
    var tappable by rememberSaveable { mutableStateOf(false) }

    val status =
        try {
            RunleafToolCallCardStatus.valueOf(statusName)
        } catch (_: IllegalArgumentException) {
            RunleafToolCallCardStatus.Completed
        }

    val title =
        when (status) {
            RunleafToolCallCardStatus.Pending -> "Called bash"
            RunleafToolCallCardStatus.Running -> "Called task"
            RunleafToolCallCardStatus.Completed -> "Called edit"
            RunleafToolCallCardStatus.Error -> "Called webfetch"
            RunleafToolCallCardStatus.Interrupted -> "Called shell"
        }
    val subtitle = if (showSubtitle) "RunleafListItem.kt" else null
    val additions = if (showDiffCounts) 12 else null
    val deletions = if (showDiffCounts) 3 else null
    val errorText =
        if (showErrorText) {
            if (status == RunleafToolCallCardStatus.Interrupted) "Stopped" else "Request failed with status 403"
        } else {
            null
        }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Status",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RunleafToolCallCardStatus.entries.forEach { value ->
                    RunleafChoiceBadge(
                        label = value.name.lowercase().replaceFirstChar { it.titlecase() },
                        selected = status == value,
                        onClick = {
                            statusName = value.name
                            if (value == RunleafToolCallCardStatus.Error ||
                                value == RunleafToolCallCardStatus.Interrupted
                            ) {
                                showErrorText = true
                            }
                        },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Content",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunleafChoiceBadge(
                    label = "Subtitle",
                    selected = showSubtitle,
                    onClick = { showSubtitle = !showSubtitle },
                )
                RunleafChoiceBadge(
                    label = "+/−",
                    selected = showDiffCounts,
                    onClick = { showDiffCounts = !showDiffCounts },
                )
                RunleafChoiceBadge(
                    label = "Error text",
                    selected = showErrorText,
                    onClick = { showErrorText = !showErrorText },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Interaction",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            RunleafChoiceBadge(
                label = "Tappable",
                selected = tappable,
                onClick = { tappable = !tappable },
            )
        }

        RunleafToolCallCard(
            status = status,
            title = title,
            subtitle = subtitle,
            additions = additions,
            deletions = deletions,
            errorText = errorText,
            onClick = if (tappable) ({}) else null,
        )
    }
}
