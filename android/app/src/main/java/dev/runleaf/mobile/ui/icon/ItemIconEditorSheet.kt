package dev.runleaf.mobile.ui.icon

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.runleaf.mobile.R
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeaderTextAction
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeight
import dev.runleaf.mobile.ui.components.RunleafBottomSheetKeyboard
import dev.runleaf.mobile.ui.components.RunleafIconEditorOptions
import dev.runleaf.mobile.ui.components.RunleafIconEditorPreview
import dev.runleaf.mobile.ui.components.openCodeBottomSheetContentInset

/**
 * The server or project icon editor sheet, shown while [viewModel] has a target open. Done saves
 * the draft; any dismissal discards it.
 */
@Composable
fun ItemIconEditorSheet(viewModel: ItemIconEditorViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val current = state
    RunleafBottomSheet(
        visible = current != null,
        title =
            when (current?.target) {
                is ItemIconTarget.Project -> stringResource(R.string.item_icon_title_project)
                else -> stringResource(R.string.item_icon_title_server)
            },
        onDismissRequest = viewModel::dismiss,
        headerTrailingAction =
            RunleafBottomSheetHeaderTextAction(
                title = stringResource(R.string.common_done),
                onClick = viewModel::done,
                testTag = ItemIconEditorTags.DONE,
            ),
        // Letter wraps its few rows; Emoji grows to show the grid without scrolling.
        height = RunleafBottomSheetHeight.FitAllContent,
        keyboard = RunleafBottomSheetKeyboard.Expand,
        pinnedTop = {
            // Stays under the header so the icon is in view while its color or emoji is picked.
            if (current != null) {
                RunleafIconEditorPreview(
                    state = current.editor,
                    onEmojiChange = viewModel::setEmoji,
                    modifier = Modifier.openCodeBottomSheetContentInset().padding(bottom = 16.dp),
                )
            }
        },
    ) {
        if (current != null) {
            RunleafIconEditorOptions(
                state = current.editor,
                onEmojiChange = viewModel::setEmoji,
                onColorChange = viewModel::setColor,
                onReset = viewModel::reset,
                modifier = Modifier.openCodeBottomSheetContentInset().padding(bottom = 16.dp),
            )
        }
    }
}

object ItemIconEditorTags {
    const val DONE = "item_icon_editor_done"
}
