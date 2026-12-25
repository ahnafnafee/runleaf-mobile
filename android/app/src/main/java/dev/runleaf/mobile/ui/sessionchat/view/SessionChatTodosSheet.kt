package dev.runleaf.mobile.ui.sessionchat.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.ProductPresentedScreenViewEffect
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.session.SessionTodo
import dev.runleaf.mobile.domain.session.SessionTodoStatus
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafSessionTodoItem
import dev.runleaf.mobile.ui.components.RunleafSessionTodoItemStatus
import dev.runleaf.mobile.ui.components.openCodeBottomSheetContentInset

@Composable
internal fun SessionChatTodosSheet(
    visible: Boolean,
    todos: List<SessionTodo>,
    completedCount: Int,
    totalCount: Int,
    onDismiss: () -> Unit,
) {
    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SESSION_TODOS,
        presentation = ProductAnalytics.Presentation.SHEET,
        visible = visible,
    )

    RunleafBottomSheet(
        visible = visible,
        title = stringResource(R.string.session_chat_sheet_todos_title),
        onDismissRequest = {
            ProductAnalytics.logUserAction(
                screenId = ProductAnalytics.Screen.SESSION_TODOS,
                actionId = ProductAnalytics.Action.TODOS_DISMISS,
            )
            onDismiss()
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            // The raw pattern (no arguments) keeps the translated word order; the counts are bold.
            val progressPattern = stringResource(R.string.session_chat_sheet_todos_progress)
            val progressDescription = stringResource(R.string.session_chat_sheet_todos_progress, completedCount, totalCount)
            val countStyle =
                SpanStyle(
                    color = openCodeColor("text-strong"),
                    fontWeight = FontWeight.SemiBold,
                )
            Text(
                text =
                    buildAnnotatedString {
                        appendPattern(progressPattern, listOf(completedCount.toString(), totalCount.toString()), countStyle)
                    },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .openCodeBottomSheetContentInset()
                        .padding(bottom = 4.dp)
                        .semantics {
                            contentDescription = progressDescription
                        },
                style = MaterialTheme.typography.labelMedium,
                color = openCodeColor("text-base"),
            )

            todos.forEach { todo ->
                RunleafSessionTodoItem(
                    content = todo.content,
                    status = todo.status.toSessionTodoItemStatus(),
                )
            }
        }
    }
}

private fun SessionTodoStatus.toSessionTodoItemStatus(): RunleafSessionTodoItemStatus =
    when (this) {
        SessionTodoStatus.Pending -> RunleafSessionTodoItemStatus.Pending
        SessionTodoStatus.InProgress -> RunleafSessionTodoItemStatus.InProgress
        SessionTodoStatus.Completed -> RunleafSessionTodoItemStatus.Completed
        SessionTodoStatus.Cancelled -> RunleafSessionTodoItemStatus.Cancelled
    }

private val PositionalPlaceholder = Regex("""%(\d+)\$[ds]""")

/** Appends [pattern] with each `%N$d` / `%N$s` replaced by `args[N - 1]` in [argStyle]. */
private fun AnnotatedString.Builder.appendPattern(
    pattern: String,
    args: List<String>,
    argStyle: SpanStyle,
) {
    var cursor = 0
    PositionalPlaceholder.findAll(pattern).forEach { match ->
        append(pattern.substring(cursor, match.range.first))
        withStyle(argStyle) { append(args.getOrElse(match.groupValues[1].toInt() - 1) { "" }) }
        cursor = match.range.last + 1
    }
    append(pattern.substring(cursor))
}
