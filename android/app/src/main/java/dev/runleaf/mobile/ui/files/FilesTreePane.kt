package dev.runleaf.mobile.ui.files

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.R
import dev.runleaf.mobile.ProductRouteScreenViewEffect
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafEmptyStateAction
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeAction
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeTone
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntry
import dev.runleaf.mobile.ui.components.RunleafStatusStack
import dev.runleaf.mobile.ui.components.RunleafStatusStackStyle
import dev.runleaf.mobile.ui.components.RunleafTextInput
import dev.runleaf.mobile.ui.components.RunleafTextInputKind
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarAction
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.components.RunleafTopBarOverflowHost
import dev.runleaf.mobile.ui.components.RunleafTreeRow
import dev.runleaf.mobile.ui.components.RunleafTreeRowDisclosure
import dev.runleaf.mobile.ui.components.RunleafTreeRowIcon
import dev.runleaf.mobile.ui.components.RunleafTreeRowIndent
import dev.runleaf.mobile.ui.components.RunleafTreeRowState
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.resolve

internal class FilesTreeActions(
    val onNavigateBack: () -> Unit,
    val onToggleHidden: () -> Unit,
    val onRefresh: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val onToggleDirectory: (String) -> Unit,
    val onRetryFolder: (String) -> Unit,
    val onRetryFind: () -> Unit,
)

/** Leading pane (split) or whole screen (compact): top bar, find field, then tree or find results. */
@Composable
internal fun FilesTreePane(
    state: FilesUiState,
    actions: FilesTreeActions,
    selectedPath: String?,
    onOpenFile: (String) -> Unit,
) {
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    // Hoisted so the tree keeps its scroll position while find results are shown.
    val treeListState = rememberLazyListState()
    ProductRouteScreenViewEffect(screenId = ProductAnalytics.Screen.FILES)
    val showHiddenTitle = stringResource(R.string.files_show_hidden)
    val showHiddenLabel = stringResource(if (state.showHidden) R.string.files_show_hidden_on else R.string.files_show_hidden_off)
    val refreshTitle = stringResource(R.string.files_refresh)
    Column(Modifier.fillMaxSize()) {
        RunleafTopBarOverflowHost(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            entries =
                listOf(
                    RunleafOverflowMenuEntry(
                        title = showHiddenTitle,
                        icon = if (state.showHidden) RunleafIcons.Check else null,
                        accessibilityLabel = showHiddenLabel,
                        onClick = {
                            menuExpanded = false
                            actions.onToggleHidden()
                        },
                    ),
                    RunleafOverflowMenuEntry(
                        title = refreshTitle,
                        icon = null,
                        onClick = {
                            menuExpanded = false
                            actions.onRefresh()
                        },
                    ),
                ),
        ) {
            RunleafTopBar(
                title = stringResource(R.string.files_title),
                subtitle = state.projectName,
                leading = RunleafTopBarLeading.Back(onClick = actions.onNavigateBack),
                actions =
                    listOf(
                        RunleafTopBarAction.Icon(
                            imageVector = RunleafIcons.MoreVert,
                            contentDescription = stringResource(R.string.files_more_options),
                            onClick = { menuExpanded = true },
                        ),
                    ),
                showDivider = true,
            )
        }
        RunleafTextInput(
            value = state.query,
            onValueChange = actions.onQueryChange,
            hint = stringResource(R.string.files_find_hint),
            kind = RunleafTextInputKind.Filter,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Box(Modifier.weight(1f)) {
            if (state.isFinding) {
                FindResults(state, actions, selectedPath, onOpenFile)
            } else {
                Tree(state, actions, selectedPath, onOpenFile, treeListState)
            }
        }
    }
}

@Composable
private fun Tree(
    state: FilesUiState,
    actions: FilesTreeActions,
    selectedPath: String?,
    onOpenFile: (String) -> Unit,
    listState: LazyListState,
) {
    when (val root = state.root) {
        FilesFolderState.Loading ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                RunleafStatusStack(
                    title = stringResource(R.string.files_loading_title),
                    subtitle = stringResource(R.string.files_loading_subtitle),
                )
            }
        is FilesFolderState.Failed ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                RunleafEmptyState(
                    title = stringResource(R.string.files_folder_error),
                    message = root.message.resolve(),
                    primaryAction =
                        RunleafEmptyStateAction(title = stringResource(R.string.files_retry)) {
                            actions.onRetryFolder(FilesViewModel.ROOT)
                        },
                )
            }
        is FilesFolderState.Loaded ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(state.treeRows, key = { it.key }) { row ->
                    when (row) {
                        is FilesTreeRow.Entry ->
                            EntryRow(
                                row = row,
                                selected = row.entry.relativePath == selectedPath,
                                onClick = {
                                    if (row.entry.isDirectory) {
                                        actions.onToggleDirectory(row.entry.relativePath)
                                    } else {
                                        onOpenFile(row.entry.relativePath)
                                    }
                                },
                            )
                        is FilesTreeRow.EmptyFolder ->
                            Text(
                                text = stringResource(R.string.files_empty_folder),
                                style = MaterialTheme.typography.bodySmall,
                                color = openCodeColor("text-weak"),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = childContentInset(row.depth), top = 6.dp, bottom = 6.dp),
                            )
                        is FilesTreeRow.FolderError ->
                            RunleafInlineNotice(
                                message = stringResource(R.string.files_folder_error),
                                tone = RunleafInlineNoticeTone.Error,
                                action =
                                    RunleafInlineNoticeAction(title = stringResource(R.string.files_retry)) {
                                        actions.onRetryFolder(row.folderPath)
                                    },
                                modifier = Modifier.padding(start = childContentInset(row.depth), end = 16.dp),
                            )
                    }
                }
            }
    }
}

@Composable
private fun EntryRow(
    row: FilesTreeRow.Entry,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val entry = row.entry
    RunleafTreeRow(
        title = entry.name,
        icon = RunleafTreeRowIcon.FileType(entry.relativePath),
        depth = row.depth,
        disclosure =
            when {
                !entry.isDirectory -> RunleafTreeRowDisclosure.None
                row.isExpanded -> RunleafTreeRowDisclosure.Expanded
                else -> RunleafTreeRowDisclosure.Collapsed
            },
        state =
            when {
                row.isLoading -> RunleafTreeRowState.Loading
                selected -> RunleafTreeRowState.Selected
                entry.isIgnored -> RunleafTreeRowState.Dimmed
                else -> RunleafTreeRowState.Normal
            },
        tag = if (entry.isIgnored) stringResource(R.string.files_ignored) else null,
        onClick = onClick,
    )
}

@Composable
private fun FindResults(
    state: FilesUiState,
    actions: FilesTreeActions,
    selectedPath: String?,
    onOpenFile: (String) -> Unit,
) {
    when (val find = state.find) {
        FilesFindState.Idle, FilesFindState.Loading ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                RunleafStatusStack(title = stringResource(R.string.files_finding), style = RunleafStatusStackStyle.Spinner)
            }
        is FilesFindState.Failed ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                RunleafEmptyState(
                    title = stringResource(R.string.files_find_error),
                    message = find.message.resolve(),
                    primaryAction = RunleafEmptyStateAction(title = stringResource(R.string.files_retry), onClick = actions.onRetryFind),
                )
            }
        is FilesFindState.Results ->
            if (find.entries.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RunleafEmptyState(
                        title = stringResource(R.string.files_find_no_match, state.query.trim()),
                        message = stringResource(R.string.files_find_no_match_detail),
                        icon = RunleafIcons.Search,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(find.entries, key = { it.relativePath }) { entry ->
                        RunleafTreeRow(
                            title = entry.name,
                            icon = RunleafTreeRowIcon.FileType(entry.relativePath),
                            subtitle = entry.parentPath.ifEmpty { "/" },
                            state = if (entry.relativePath == selectedPath) RunleafTreeRowState.Selected else RunleafTreeRowState.Normal,
                            onClick = { onOpenFile(entry.relativePath) },
                        )
                    }
                }
            }
    }
}

/** Aligns inline child rows with the titles of entries one level deeper than their folder. */
private fun childContentInset(depth: Int): Dp = 8.dp + RunleafTreeRowIndent * depth + 20.dp + 6.dp
