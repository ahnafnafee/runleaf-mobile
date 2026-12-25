package dev.runleaf.mobile.ui.sessionchat.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.ProductPresentedScreenViewEffect
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.app.NewFeature
import dev.runleaf.mobile.domain.app.NewFeatures
import dev.runleaf.mobile.platform.AppClipboard
import dev.runleaf.mobile.ui.components.BottomSheetEntryDecorator
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetEntry
import dev.runleaf.mobile.ui.icons.RunleafIcons

internal data class SessionChatMessageActionsTarget(
    val id: String,
    val text: String,
    val showsRevertMessage: Boolean,
    /** The code block the tap landed on, offered as its own copy action. */
    val codeBlock: String? = null,
    /** Select text only: opened from a cut message's Show full message row, titled Full message. */
    val isFullMessage: Boolean = false,
)

@Composable
internal fun SessionChatMessageActionsSheet(
    target: SessionChatMessageActionsTarget?,
    onDismiss: () -> Unit,
    onRevertMessage: (String) -> Unit,
    onForkFromMessage: (messageId: String, messageText: String) -> Unit,
    onSelectText: (SessionChatMessageActionsTarget) -> Unit,
) {
    val context = LocalContext.current
    val messageLabel = stringResource(R.string.session_chat_sheet_message_actions_title)
    val codeLabel = stringResource(R.string.session_chat_sheet_message_actions_clip_label_code)
    // Read here, not in the sheet body, so the badge stays put while the sheet closes.
    val selectTextIsNew = NewFeatures.isNew(NewFeature.SelectMessageText)

    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SESSION_MESSAGE_ACTIONS,
        presentation = ProductAnalytics.Presentation.SHEET,
        visible = target != null,
    )

    RunleafBottomSheet(
        visible = target != null,
        title = messageLabel,
        onDismissRequest = {
            logMessageActionsAction(ProductAnalytics.Action.MESSAGE_ACTIONS_DISMISS)
            onDismiss()
        },
    ) {
        if (target?.showsRevertMessage == true) {
            RunleafBottomSheetEntry(
                title = stringResource(R.string.session_chat_sheet_message_actions_revert),
                startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.Undo),
                onClick = {
                    logMessageActionsAction(ProductAnalytics.Action.MESSAGE_ACTIONS_REVERT)
                    onRevertMessage(target.id)
                    onDismiss()
                },
            )
            RunleafBottomSheetEntry(
                title = stringResource(R.string.session_chat_sheet_message_actions_fork),
                startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.CallSplit),
                onClick = {
                    logMessageActionsAction(ProductAnalytics.Action.MESSAGE_ACTIONS_FORK)
                    onForkFromMessage(target.id, target.text)
                    onDismiss()
                },
            )
        }
        target?.codeBlock?.let { code ->
            RunleafBottomSheetEntry(
                title = stringResource(R.string.session_chat_sheet_message_actions_copy_code_block),
                startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.Code),
                onClick = {
                    logMessageActionsAction(ProductAnalytics.Action.MESSAGE_ACTIONS_COPY_CODE_BLOCK)
                    AppClipboard.copyText(context, label = codeLabel, text = code)
                    onDismiss()
                },
            )
        }
        RunleafBottomSheetEntry(
            title = stringResource(R.string.session_chat_sheet_message_actions_copy_message),
            startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.ContentCopy),
            onClick = {
                logMessageActionsAction(ProductAnalytics.Action.MESSAGE_ACTIONS_COPY)
                target?.text?.let { text -> AppClipboard.copyText(context, label = messageLabel, text = text) }
                onDismiss()
            },
        )
        RunleafBottomSheetEntry(
            title = stringResource(R.string.session_chat_sheet_message_actions_select_text),
            startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.TextSelect),
            isNew = selectTextIsNew,
            onClick = {
                logMessageActionsAction(ProductAnalytics.Action.MESSAGE_ACTIONS_SELECT_TEXT)
                NewFeatures.markUsed(NewFeature.SelectMessageText)
                target?.let(onSelectText)
                onDismiss()
            },
        )
    }
}

private fun logMessageActionsAction(actionId: String) {
    ProductAnalytics.logUserAction(
        screenId = ProductAnalytics.Screen.SESSION_MESSAGE_ACTIONS,
        actionId = actionId,
    )
}
