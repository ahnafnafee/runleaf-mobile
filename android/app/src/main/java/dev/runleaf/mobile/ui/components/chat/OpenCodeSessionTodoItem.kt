package dev.runleaf.mobile.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.icons.RunleafIcons

enum class RunleafSessionTodoItemVariant {
    StatusRow,
}

enum class RunleafSessionTodoItemStatus {
    Pending,
    InProgress,
    Completed,
    Cancelled,
    ;

    /** Spoken after the todo's text. */
    val accessibilityPhrase: Int
        @StringRes get() =
            when (this) {
                Pending -> R.string.component_todo_item_status_pending
                InProgress -> R.string.component_todo_item_status_in_progress
                Completed -> R.string.component_todo_item_status_completed
                Cancelled -> R.string.component_todo_item_status_cancelled
            }
}

enum class SessionTodoItemPreviewCase(
    val content: String,
    val status: RunleafSessionTodoItemStatus,
    val darkTheme: Boolean,
) {
    PendingLight("Summarize README", RunleafSessionTodoItemStatus.Pending, false),
    InProgressDark("List top-level files", RunleafSessionTodoItemStatus.InProgress, true),
    CompletedLight("Suggest a follow-up", RunleafSessionTodoItemStatus.Completed, false),
    CancelledDark("Optional deep dive", RunleafSessionTodoItemStatus.Cancelled, true),
}

@Composable
fun RunleafSessionTodoItem(
    content: String,
    status: RunleafSessionTodoItemStatus,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") variant: RunleafSessionTodoItemVariant = RunleafSessionTodoItemVariant.StatusRow,
) {
    val finished =
        status == RunleafSessionTodoItemStatus.Completed ||
            status == RunleafSessionTodoItemStatus.Cancelled
    val bodyStyle = MaterialTheme.typography.bodyLarge
    val density = LocalDensity.current
    val markSize = 18.dp
    val markFirstLineOffset =
        with(density) {
            val lineHeightPx = bodyStyle.lineHeight.toPx()
            val markPx = markSize.toPx()
            ((lineHeightPx - markPx) / 2f).coerceAtLeast(0f).toDp()
        }
    val description =
        stringResource(R.string.component_todo_item_accessibility_label, content, stringResource(status.accessibilityPhrase))
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .semantics {
                    contentDescription = description
                },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RunleafSessionTodoItemMark(
            status = status,
            modifier = Modifier.padding(top = markFirstLineOffset),
        )
        Text(
            text = content,
            modifier =
                Modifier
                    .weight(1f)
                    .then(
                        if (status == RunleafSessionTodoItemStatus.Pending) {
                            Modifier.alpha(0.85f)
                        } else {
                            Modifier
                        },
                    ),
            style =
                bodyStyle.copy(
                    textDecoration = if (finished) TextDecoration.LineThrough else TextDecoration.None,
                ),
            color = if (finished) openCodeColor("text-base") else openCodeColor("text-strong"),
        )
    }
}

@Composable
private fun RunleafSessionTodoItemMark(
    status: RunleafSessionTodoItemStatus,
    modifier: Modifier = Modifier,
) {
    val interactive = openCodeColor("text-interactive-base")
    val border =
        when (status) {
            RunleafSessionTodoItemStatus.Pending -> openCodeColor("border-weaker-base")
            else -> interactive
        }
    val fill =
        when (status) {
            RunleafSessionTodoItemStatus.Pending -> Color.Transparent
            else -> interactive.copy(alpha = 0.15f)
        }
    Box(
        modifier =
            modifier
                .size(18.dp)
                .background(fill, RoundedCornerShape(4.dp))
                .border(1.5.dp, border, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        when (status) {
            RunleafSessionTodoItemStatus.Completed, RunleafSessionTodoItemStatus.Cancelled ->
                Icon(
                    imageVector = RunleafIcons.Check,
                    contentDescription = null,
                    tint = interactive,
                    modifier = Modifier.size(12.dp),
                )
            RunleafSessionTodoItemStatus.InProgress ->
                Box(
                    modifier =
                        Modifier
                            .size(width = 8.dp, height = 2.dp)
                            .background(interactive, RoundedCornerShape(1.dp)),
                )
            RunleafSessionTodoItemStatus.Pending -> Unit
        }
    }
}

@Composable
private fun SessionTodoItemPreview(case: SessionTodoItemPreviewCase) {
    RunleafTheme(darkTheme = case.darkTheme) {
        RunleafSessionTodoItem(content = case.content, status = case.status)
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafSessionTodoItemPendingLightPreview() {
    SessionTodoItemPreview(SessionTodoItemPreviewCase.PendingLight)
}

@Preview(showBackground = true)
@Composable
private fun RunleafSessionTodoItemInProgressDarkPreview() {
    SessionTodoItemPreview(SessionTodoItemPreviewCase.InProgressDark)
}

@Preview(showBackground = true)
@Composable
private fun RunleafSessionTodoItemCompletedLightPreview() {
    SessionTodoItemPreview(SessionTodoItemPreviewCase.CompletedLight)
}

@Preview(showBackground = true)
@Composable
private fun RunleafSessionTodoItemCancelledDarkPreview() {
    SessionTodoItemPreview(SessionTodoItemPreviewCase.CancelledDark)
}
