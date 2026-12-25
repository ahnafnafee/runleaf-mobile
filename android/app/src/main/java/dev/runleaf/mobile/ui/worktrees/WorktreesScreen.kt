package dev.runleaf.mobile.ui.worktrees

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.text.resolve
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.BadgeSubject
import dev.runleaf.mobile.ui.components.BottomSheetEntryDecorator
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetEntry
import dev.runleaf.mobile.ui.components.RunleafBottomSheetKeyboard
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafDialog
import dev.runleaf.mobile.ui.components.RunleafDialogNote
import dev.runleaf.mobile.ui.components.RunleafDialogNoteTone
import dev.runleaf.mobile.ui.components.RunleafDialogOption
import dev.runleaf.mobile.ui.components.RunleafFeatureItem
import dev.runleaf.mobile.ui.components.RunleafLayout
import dev.runleaf.mobile.ui.components.RunleafListGroup
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemCaptionMark
import dev.runleaf.mobile.ui.components.RunleafListItemStatus
import dev.runleaf.mobile.ui.components.RunleafListItemStatusTone
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSnackbarHost
import dev.runleaf.mobile.ui.components.RunleafSnackbarMessage
import dev.runleaf.mobile.ui.components.RunleafSnackbarVariant
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarAction
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.components.badgeDecorator
import dev.runleaf.mobile.ui.components.openCodeBottomSheetContentInset
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.ResourcesUiTextLookup
import dev.runleaf.mobile.ui.worktree.NewWorktreeRow
import dev.runleaf.mobile.ui.worktree.WorktreeCreateFormActions
import dev.runleaf.mobile.ui.worktree.WorktreeCreateFormBody
import dev.runleaf.mobile.ui.worktree.WorktreeCreateFormCallbacks
import dev.runleaf.mobile.ui.worktree.WorktreeCreateFormState
import dev.runleaf.mobile.ui.worktree.worktreeCreateBackAction

object WorktreesTags {
    const val LIST = "worktreesList"
    const val MENU_ENTRY = "homeMenuWorktrees"
    const val ABOUT_SHEET = "worktreesAbout"
    const val ACTIONS_PATH = "worktreeActionsPath"

    fun group(projectKey: String) = "worktreesGroup:$projectKey"

    fun newWorktree(projectKey: String) = "worktreesNewWorktree:$projectKey"

    fun row(directory: String) = "worktreeRow:$directory"

    fun more(directory: String) = "worktreeMore:$directory"
}

/** Every worktree of Home's projects, one group per project, with creating and removing one. */
@Composable
fun WorktreesScreen(
    onNavigateBack: () -> Unit,
    onOpenSession: (sessionId: String, title: String, directory: String) -> Unit,
    homeShowsWorktrees: Boolean,
    modifier: Modifier = Modifier,
    viewModel: WorktreesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    viewModel.homeShowsWorktrees = homeShowsWorktrees
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                WorktreesEvent.Close -> onNavigateBack()
                is WorktreesEvent.OpenSession -> onOpenSession(event.sessionId, event.title, event.directory)
            }
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            RunleafTopBar(
                title = stringResource(R.string.worktrees_title),
                subtitle =
                    stringResource(
                        R.string.worktrees_subtitle,
                        pluralStringResource(R.plurals.worktrees_count, state.worktreeCount, state.worktreeCount),
                        pluralStringResource(R.plurals.home_project_count, state.projectCount, state.projectCount),
                    ),
                leading = RunleafTopBarLeading.Back(onClick = onNavigateBack),
                // A text action: the icon catalog has no info glyph.
                actions = listOf(RunleafTopBarAction.Label(stringResource(R.string.settings_about_title), onClick = viewModel::openAbout)),
                showDivider = true,
            )
            RunleafReadableColumn(modifier = Modifier.weight(1f)) {
                WorktreesList(
                    groups = state.groups,
                    onOpenActions = viewModel::openActions,
                    onNewWorktree = viewModel::openCreate,
                )
            }
        }
        WorktreesSnackbar(
            snackbar = state.snackbar,
            onShown = viewModel::snackbarShown,
            onRetry = viewModel::retry,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
        )
    }
    WorktreeActionsSheet(state.actions, viewModel)
    WorktreeCreateSheet(state.createForm, viewModel)
    WorktreesAboutSheet(state.aboutVisible, viewModel::dismissAbout)
    WorktreeRemoveDialog(state.dialog, viewModel)
}

@Composable
private fun WorktreesList(
    groups: List<WorktreesGroupUi>,
    onOpenActions: (String) -> Unit,
    onNewWorktree: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(WorktreesTags.LIST),
        contentPadding =
            PaddingValues(
                start = RunleafLayout.ScreenGutter,
                top = RunleafLayout.ScreenGutter,
                end = RunleafLayout.ScreenGutter,
                bottom = 88.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(groups, key = { "group:${it.projectKey}" }) { group ->
            WorktreesGroup(group, onOpenActions, onNewWorktree, Modifier.animateItem())
        }
    }
}

/** One project: its row, its worktrees, then "New worktree…". An empty project is the two outer rows. */
@Composable
private fun WorktreesGroup(
    group: WorktreesGroupUi,
    onOpenActions: (String) -> Unit,
    onNewWorktree: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val worktrees = group.worktrees
    RunleafListGroup(
        itemCount = worktrees.size + 2,
        modifier = modifier.fillMaxWidth().testTag(WorktreesTags.group(group.projectKey)),
    ) { index ->
        when (index) {
            0 ->
                RunleafListItem(
                    title = group.displayName,
                    subtitle = stringResource(R.string.worktrees_main_checkout),
                    captionMark = RunleafListItemCaptionMark(RunleafIcons.Lock, stringResource(R.string.worktrees_cannot_remove)),
                    startDecorator = badgeDecorator(BadgeSubject.project(path = group.primaryPath, name = group.displayName)),
                )
            worktrees.size + 1 ->
                NewWorktreeRow(
                    availability = group.newWorktree,
                    testTag = WorktreesTags.newWorktree(group.projectKey),
                    onClick = { onNewWorktree(group.projectKey) },
                )
            else -> WorktreeRow(worktrees[index - 1], onOpenActions)
        }
    }
}

@Composable
private fun WorktreeRow(
    row: WorktreeRowUi,
    onOpenActions: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // No session count: Home lists a window of sessions, so it could only count those (#981).
    // The change count is unknown until the server answers; the path is in the actions sheet.
    val changes =
        row.changeCount?.takeIf { !row.isRemoving }?.let { count ->
            if (count > 0) pluralStringResource(R.plurals.worktrees_changed, count, count) else stringResource(R.string.worktrees_no_changes)
        }
    RunleafListItem(
        title = row.name,
        subtitle = changes,
        status =
            when {
                row.isRemoving -> RunleafListItemStatus(stringResource(R.string.worktrees_removing), RunleafListItemStatusTone.Stale)
                row.isRunning -> RunleafListItemStatus(stringResource(R.string.session_list_status_running), RunleafListItemStatusTone.Interactive)
                else -> null
            },
        enabled = !row.isRemoving,
        startDecorator = StartDecorator.Icon(RunleafIcons.CallSplit, null),
        onClick = { onOpenActions(row.directory) },
        trailing = {
            if (row.isRemoving) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(horizontal = 12.dp).size(18.dp),
                    strokeWidth = 2.dp,
                    color = openCodeColor("text-weak"),
                )
            } else {
                RunleafButton(
                    variant =
                        RunleafButtonVariant.IconCircle(
                            RunleafIcons.MoreVert,
                            stringResource(R.string.worktrees_more, row.name),
                        ),
                    contrast = RunleafButtonContrast.Low,
                    onClick = { onOpenActions(row.directory) },
                    modifier = Modifier.testTag(WorktreesTags.more(row.directory)),
                )
            }
        },
        modifier = modifier.testTag(WorktreesTags.row(row.directory)),
    )
}

@Composable
private fun WorktreeActionsSheet(
    actions: WorktreeActionsUi?,
    viewModel: WorktreesViewModel,
) {
    // The sheet keeps its last target while it plays its exit motion.
    val shown = remember { arrayOfNulls<WorktreeActionsUi>(1) }
    if (actions != null) shown[0] = actions
    val target = actions ?: shown[0]
    RunleafBottomSheet(
        visible = actions != null,
        title = target?.name.orEmpty(),
        onDismissRequest = viewModel::dismissActions,
        pinnedTop = {
            if (target != null) {
                Column(modifier = Modifier.openCodeBottomSheetContentInset()) {
                    Text(
                        text = target.projectName,
                        style = MaterialTheme.typography.bodySmall,
                        color = openCodeColor("text-weak"),
                    )
                    // The whole server path: this is the one place the screen shows it.
                    Text(
                        text = target.directory,
                        style = MaterialTheme.typography.bodySmall,
                        color = openCodeColor("text-weak"),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag(WorktreesTags.ACTIONS_PATH),
                    )
                }
            }
        },
    ) {
        if (target == null) return@RunleafBottomSheet
        if (target.canShowOnHome) {
            RunleafBottomSheetEntry(
                title = stringResource(R.string.worktrees_actions_show_on_home),
                startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.List),
                onClick = { viewModel.showOnHome(target.directory) },
            )
        }
        RunleafBottomSheetEntry(
            title = stringResource(R.string.worktrees_actions_new_session),
            startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.Add),
            onClick = { viewModel.newSessionHere(target.directory) },
        )
        RunleafBottomSheetEntry(
            title = stringResource(R.string.worktrees_actions_remove),
            destructive = true,
            startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.Delete),
            onClick = { viewModel.requestRemove(target.directory) },
        )
    }
}

/** "New worktree…": the form Move to worktree uses, in its own sheet. Back and close both leave it. */
@Composable
private fun WorktreeCreateSheet(
    form: WorktreeCreateFormState?,
    viewModel: WorktreesViewModel,
) {
    // The sheet keeps its last form while it plays its exit motion.
    val shown = remember { arrayOfNulls<WorktreeCreateFormState>(1) }
    if (form != null) shown[0] = form
    val target = form ?: shown[0]
    val callbacks =
        remember(viewModel) {
            WorktreeCreateFormCallbacks(
                onNameChange = viewModel::updateCreateName,
                onShowBasePicker = viewModel::showCreateBasePicker,
                onHideBasePicker = viewModel::hideCreateBasePicker,
                onSelectBase = viewModel::selectCreateBase,
                onSubmit = viewModel::submitCreate,
                onBack = viewModel::dismissCreate,
            )
        }
    RunleafBottomSheet(
        visible = form != null,
        title = stringResource(R.string.worktree_form_title),
        onDismissRequest = viewModel::dismissCreate,
        // Only the base list has somewhere to go back to; the form itself closes.
        headerTrailingAction = target?.takeIf { it.basePickerVisible }?.let { worktreeCreateBackAction(it, callbacks) },
        keyboard = if (target?.basePickerVisible == false) RunleafBottomSheetKeyboard.Keep else RunleafBottomSheetKeyboard.Dismiss,
        pinnedBottom = target?.let { { WorktreeCreateFormActions(it, callbacks) } },
    ) {
        if (target != null) WorktreeCreateFormBody(target, callbacks)
    }
}

/** What a worktree is and what removing one does: the screen's former captions. */
@Composable
private fun WorktreesAboutSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
) {
    RunleafBottomSheet(
        visible = visible,
        title = stringResource(R.string.worktrees_about_title),
        onDismissRequest = onDismiss,
    ) {
        Column(modifier = Modifier.testTag(WorktreesTags.ABOUT_SHEET)) {
            RunleafFeatureItem(
                title = stringResource(R.string.worktrees_about_copy_title),
                body = stringResource(R.string.worktrees_about_copy_body),
                icon = RunleafIcons.CallSplit,
            )
            RunleafFeatureItem(
                title = stringResource(R.string.worktrees_about_remove_title),
                body = stringResource(R.string.worktrees_about_remove_body),
                icon = RunleafIcons.Delete,
            )
        }
    }
}

@Composable
private fun WorktreeRemoveDialog(
    dialog: WorktreeRemoveDialogUi?,
    viewModel: WorktreesViewModel,
) {
    when (dialog) {
        null -> Unit
        is WorktreeRemoveDialogUi.Blocked ->
            RunleafDialog(
                visible = true,
                title = stringResource(R.string.worktrees_blocked_title, dialog.name),
                subtitle = stringResource(R.string.worktrees_blocked_message),
                primaryOption =
                    RunleafDialogOption(
                        title = stringResource(R.string.worktrees_blocked_show_session),
                        onClick = viewModel::showRunningSession,
                    ),
                secondaryOption =
                    RunleafDialogOption(
                        title = stringResource(R.string.worktrees_blocked_ok),
                        onClick = viewModel::dismissDialog,
                    ),
                onDismissRequest = viewModel::dismissDialog,
            )
        is WorktreeRemoveDialogUi.Confirm -> {
            val changes = dialog.changeCount?.takeIf { it > 0 }
            val notes =
                buildList {
                    when {
                        changes != null ->
                            add(
                                RunleafDialogNote(
                                    pluralStringResource(R.plurals.worktrees_remove_changes, changes, changes),
                                    RunleafDialogNoteTone.Warning,
                                ),
                            )
                        dialog.changesUnknown ->
                            add(RunleafDialogNote(stringResource(R.string.worktrees_remove_changes_unknown), RunleafDialogNoteTone.Warning))
                        dialog.changesUnchecked ->
                            add(RunleafDialogNote(stringResource(R.string.worktrees_remove_changes_unchecked), RunleafDialogNoteTone.Warning))
                    }
                    if (dialog.hasSessions) {
                        add(RunleafDialogNote(stringResource(R.string.worktrees_remove_sessions_stay)))
                    }
                }
            RunleafDialog(
                visible = true,
                title = stringResource(R.string.worktrees_remove_title, dialog.name),
                subtitle = stringResource(R.string.worktrees_remove_message, dialog.directory),
                notes = notes,
                primaryOption =
                    RunleafDialogOption(
                        title = stringResource(if (dialog.warnsAboutChanges) R.string.worktrees_remove_confirm_anyway else R.string.common_remove),
                        destructive = true,
                        onClick = viewModel::confirmRemove,
                    ),
                secondaryOption =
                    RunleafDialogOption(
                        title = stringResource(R.string.common_cancel),
                        onClick = viewModel::dismissDialog,
                    ),
                onDismissRequest = viewModel::dismissDialog,
            )
        }
    }
}

@Composable
private fun WorktreesSnackbar(
    snackbar: WorktreesSnackbarUi?,
    onShown: (Long) -> Unit,
    onRetry: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val message =
        when (snackbar) {
            null -> null
            is WorktreesSnackbarUi.Removed ->
                RunleafSnackbarMessage(
                    text = resources.getString(R.string.worktrees_removed, snackbar.name),
                    id = snackbar.id,
                )
            is WorktreesSnackbarUi.Failed ->
                RunleafSnackbarMessage(
                    text =
                        snackbar.message?.let {
                            resources.getString(R.string.worktrees_remove_failed, snackbar.name, it.resolve(ResourcesUiTextLookup(resources)))
                        }
                            ?: resources.getString(R.string.worktrees_remove_failed_connection, snackbar.name),
                    variant = RunleafSnackbarVariant.Error,
                    actionLabel = resources.getString(R.string.common_retry),
                    id = snackbar.id,
                )
        }
    RunleafSnackbarHost(
        message = message,
        onDismissed = { snackbar?.let { onShown(it.id) } },
        onAction = {
            (snackbar as? WorktreesSnackbarUi.Failed)?.let { failed -> onRetry(failed.directory) }
        },
        modifier = modifier,
    )
}
