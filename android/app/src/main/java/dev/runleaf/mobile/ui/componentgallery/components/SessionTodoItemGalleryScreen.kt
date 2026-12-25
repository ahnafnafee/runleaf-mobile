package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafSessionTodoItem
import dev.runleaf.mobile.ui.components.RunleafSessionTodoItemStatus

@Composable
fun SessionTodoItemGalleryScreen(modifier: Modifier = Modifier) {
    var status by rememberSaveable { mutableStateOf(RunleafSessionTodoItemStatus.InProgress) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Interactive", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Review pending, in progress, completed, and cancelled Session Todo rows.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafSessionTodoItemStatus.entries.forEach { option ->
                RunleafChoiceBadge(
                    option.galleryLabel,
                    status == option,
                    onClick = { status = option },
                )
            }
        }
        RunleafSessionTodoItem(
            content = status.galleryContent,
            status = status,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(openCodeColor("surface-raised-base"), RoundedCornerShape(12.dp)),
        )
    }
}

private val RunleafSessionTodoItemStatus.galleryLabel: String
    get() =
        when (this) {
            RunleafSessionTodoItemStatus.Pending -> "Pending"
            RunleafSessionTodoItemStatus.InProgress -> "Active"
            RunleafSessionTodoItemStatus.Completed -> "Done"
            RunleafSessionTodoItemStatus.Cancelled -> "Cancel"
        }

internal val RunleafSessionTodoItemStatus.galleryContent: String
    get() =
        when (this) {
            RunleafSessionTodoItemStatus.Pending -> "Summarize what the README says in 2 sentences"
            RunleafSessionTodoItemStatus.InProgress -> "List the top-level files in this repo"
            RunleafSessionTodoItemStatus.Completed -> "Suggest one small follow-up improvement"
            RunleafSessionTodoItemStatus.Cancelled -> "Optional deep dive that was cancelled"
        }
