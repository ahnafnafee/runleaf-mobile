package dev.runleaf.mobile.ui.sessionchat.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.markdown.MarkdownDocument
import dev.runleaf.mobile.markdown.RunleafHighlightCoreCodeHighlighter
import dev.runleaf.mobile.markdown.RunleafMarkdownParser
import dev.runleaf.mobile.platform.AppClipboard
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafRenderedMarkdown
import dev.runleaf.mobile.ui.components.RunleafRenderedMarkdownVariant
import dev.runleaf.mobile.ui.components.openCodeBottomSheetContentInset
import dev.runleaf.mobile.ui.sessionchat.region.SessionChatSideQuestionAnswer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A `/btw` answer: the question, the rendered markdown answer, and Copy / Done. Closing the
 * sheet forgets the answer.
 */
@Composable
internal fun SessionChatSideQuestionSheet(
    answer: SessionChatSideQuestionAnswer?,
    onCopy: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    RunleafBottomSheet(
        visible = answer != null,
        title = SIDE_QUESTION_COMMAND,
        onDismissRequest = onClose,
        pinnedBottom = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunleafButton(
                    variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.session_chat_sheet_copy)),
                    contrast = RunleafButtonContrast.Low,
                    onClick = {
                        val text = answer?.answer ?: return@RunleafButton
                        if (AppClipboard.copyText(context, text)) onCopy()
                    },
                    modifier = Modifier.weight(1f),
                )
                RunleafButton(
                    variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.session_chat_sheet_side_question_done)),
                    onClick = onClose,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) {
        if (answer != null) SessionChatSideQuestionBody(answer)
    }
}

@Composable
private fun SessionChatSideQuestionBody(answer: SessionChatSideQuestionAnswer) {
    val document by produceState<MarkdownDocument?>(initialValue = null, answer.id) {
        value =
            withContext(Dispatchers.Default) {
                runCatching {
                    RunleafMarkdownParser.parse(answer.answer, codeHighlighter = RunleafHighlightCoreCodeHighlighter)
                }.getOrNull()
            }
    }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .openCodeBottomSheetContentInset()
                .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = answer.question,
            style = MaterialTheme.typography.titleMedium,
            color = openCodeColor("text-strong"),
            modifier = Modifier.semantics { heading() },
        )
        val rendered = document
        if (rendered != null) {
            RunleafRenderedMarkdown(document = rendered, variant = RunleafRenderedMarkdownVariant.Standalone)
        } else {
            Text(
                text = answer.answer,
                style = MaterialTheme.typography.bodyLarge,
                color = openCodeColor("text-strong"),
            )
        }
        Text(
            text = stringResource(R.string.session_chat_sheet_side_question_not_added),
            style = MaterialTheme.typography.bodySmall,
            color = openCodeColor("text-weak"),
        )
    }
}

/** The slash command name, shown as is. */
private const val SIDE_QUESTION_COMMAND = "/btw"
