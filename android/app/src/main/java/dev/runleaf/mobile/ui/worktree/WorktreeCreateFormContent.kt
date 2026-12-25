package dev.runleaf.mobile.ui.worktree

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeaderTextAction
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeTone
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeVariant
import dev.runleaf.mobile.ui.components.RunleafLayout
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafTextInput
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.resolve

/** User actions of the New worktree form. */
data class WorktreeCreateFormCallbacks(
    val onNameChange: (String) -> Unit = {},
    val onShowBasePicker: () -> Unit = {},
    val onHideBasePicker: () -> Unit = {},
    val onSelectBase: (String?) -> Unit = {},
    val onSubmit: () -> Unit = {},
    /** Back to the sheet's list. */
    val onBack: () -> Unit = {},
)

/** "New worktree…" at the end of a Run in or Move list; disabled rows say why. */
@Composable
fun NewWorktreeRow(
    availability: NewWorktreeAvailability,
    testTag: String,
    onClick: () -> Unit,
) {
    RunleafListItem(
        title = stringResource(R.string.worktree_new_row),
        subtitle = availability.subtitle?.resolve(),
        enabled = availability.enabled,
        startDecorator = StartDecorator.Icon(RunleafIcons.Add, null),
        onClick = if (availability.enabled) onClick else null,
        modifier = Modifier.testTag(testTag),
    )
}

/** Header "Back": from the base list to the form, from the form to the list. */
@Composable
fun worktreeCreateBackAction(
    state: WorktreeCreateFormState,
    callbacks: WorktreeCreateFormCallbacks,
): RunleafBottomSheetHeaderTextAction =
    RunleafBottomSheetHeaderTextAction(
        title = stringResource(R.string.top_bar_back),
        onClick = if (state.basePickerVisible) callbacks.onHideBasePicker else callbacks.onBack,
        testTag = WorktreeCreateTags.BACK,
    )

/** The form (name, branch, base) or, on v2, the base list. */
@Composable
fun ColumnScope.WorktreeCreateFormBody(
    state: WorktreeCreateFormState,
    callbacks: WorktreeCreateFormCallbacks,
) {
    if (state.basePickerVisible) {
        WorktreeBaseList(state, callbacks)
        return
    }
    RunleafSectionHeader(title = stringResource(R.string.worktree_name))
    RunleafTextInput(
        value = state.name,
        onValueChange = callbacks.onNameChange,
        hint = stringResource(R.string.worktree_name),
        enabled = !state.submitting,
        errorMessage = state.nameError?.resolve(),
        onSubmit = callbacks.onSubmit,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = RunleafLayout.ScreenGutter)
                .testTag(WorktreeCreateTags.NAME),
    )
    RunleafSectionHeader(title = stringResource(R.string.worktree_branch))
    RunleafListItem(
        title = state.branchValue.resolve(),
        subtitle = state.branchNote.resolve(),
        enabled = false,
        startDecorator = StartDecorator.Icon(RunleafIcons.CallSplit, null),
        modifier = Modifier.testTag(WorktreeCreateTags.BRANCH),
    )
    RunleafSectionHeader(title = stringResource(R.string.worktree_base))
    RunleafListItem(
        title = state.baseValue.resolve(),
        subtitle = state.baseNote.resolve(),
        enabled = state.baseSelectable && !state.submitting,
        accessory = if (state.baseSelectable) RunleafListItemAccessory.Disclosure else null,
        onClick = if (state.baseSelectable && !state.submitting) callbacks.onShowBasePicker else null,
        modifier = Modifier.testTag(WorktreeCreateTags.BASE),
    )
}

/** Pinned under the form: the create error, then the submit button. Nothing under the base list. */
@Composable
fun WorktreeCreateFormActions(
    state: WorktreeCreateFormState,
    callbacks: WorktreeCreateFormCallbacks,
) {
    if (state.basePickerVisible) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.errorMessage?.let { message ->
            RunleafInlineNotice(
                message = message.resolve(),
                tone = RunleafInlineNoticeTone.Error,
                variant = RunleafInlineNoticeVariant.Banner,
                modifier = Modifier.testTag(WorktreeCreateTags.ERROR),
            )
        }
        RunleafButton(
            variant = RunleafButtonVariant.FullWidthText(state.submitLabel.resolve()),
            onClick = callbacks.onSubmit,
            enabled = state.canSubmit,
            modifier = Modifier.testTag(WorktreeCreateTags.SUBMIT),
        )
    }
}

@Composable
private fun WorktreeBaseList(
    state: WorktreeCreateFormState,
    callbacks: WorktreeCreateFormCallbacks,
) {
    state.baseRows.forEach { row ->
        RunleafListItem(
            title = row.title.resolve(),
            selected = row.checked,
            startDecorator = StartDecorator.Icon(RunleafIcons.CallSplit, null),
            onClick = { callbacks.onSelectBase(row.ref) },
            modifier = Modifier.testTag(row.testTag),
            trailing =
                if (row.checked) {
                    {
                        Icon(
                            imageVector = RunleafIcons.Check,
                            contentDescription = stringResource(R.string.common_selected),
                            tint = openCodeColor("icon-strong-base"),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    null
                },
        )
    }
    state.baseStatus?.let { status ->
        RunleafListItem(title = status.resolve(), enabled = false)
    }
}
