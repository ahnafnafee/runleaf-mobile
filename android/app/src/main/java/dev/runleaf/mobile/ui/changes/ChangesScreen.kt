package dev.runleaf.mobile.ui.changes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.ProductRouteScreenViewEffect
import dev.runleaf.mobile.R
import dev.runleaf.mobile.backwardRouteTransition
import dev.runleaf.mobile.domain.preferences.AppearanceTextRegion
import dev.runleaf.mobile.domain.session.FileDiff
import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.forwardRouteTransition
import dev.runleaf.mobile.theme.RunleafTextRegion
import dev.runleaf.mobile.ui.components.RunleafDiffStat
import dev.runleaf.mobile.ui.components.RunleafDiffStatSeparator
import dev.runleaf.mobile.ui.components.RunleafDiffStatStyle
import dev.runleaf.mobile.ui.components.RunleafHunkNavigationPill
import dev.runleaf.mobile.ui.components.RunleafListGroup
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafEmptyStateAction
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeAction
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeVariant
import dev.runleaf.mobile.ui.components.openCodeDiffStatAnnotatedString
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafStatusStack
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntry
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderInset
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderTrailing
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderVariant
import dev.runleaf.mobile.ui.components.RunleafTextInput
import dev.runleaf.mobile.ui.components.RunleafSplitPane
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafSplitPaneScreen
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarAction
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.components.RunleafTopBarOverflowHost
import dev.runleaf.mobile.ui.components.currentRunleafUsesSplitLayout
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.components.RunleafUnifiedDiff
import dev.runleaf.mobile.ui.components.UnifiedDiffContextMode
import dev.runleaf.mobile.ui.text.resolve
import kotlinx.serialization.Serializable

@Serializable
private data object ChangedFilesRoute : NavKey

@Serializable
private data class FileViewerRoute(
    val path: String,
) : NavKey

@Composable
fun ChangesScreen(
    sessionId: String,
    worktree: String,
    messageId: String?,
    initialSource: ChangeSource = ChangeSource.LastTurn,
    initialFilePath: String? = null,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChangesViewModel = hiltViewModel(key = "$sessionId-$worktree-$messageId-$initialSource-$initialFilePath"),
) {
    LaunchedEffect(sessionId, worktree, messageId, initialSource) {
        viewModel.bind(sessionId, worktree, messageId, initialSource)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(ChangedFilesRoute)
    var didAttemptDeepLink by rememberSaveable(initialFilePath) { mutableStateOf(false) }
    var selectedPath by rememberSaveable { mutableStateOf<String?>(null) }
    val useSplitLayout = currentRunleafUsesSplitLayout()
    val exitChanges = {
        viewModel.clearFilter()
        onNavigateBack()
    }

    LaunchedEffect(state.phase, initialFilePath, didAttemptDeepLink, useSplitLayout) {
        if (didAttemptDeepLink || initialFilePath.isNullOrEmpty()) return@LaunchedEffect
        val content = (state.phase as? ChangesPhase.Content)?.changeSet ?: return@LaunchedEffect
        if (content.files.any { it.path == initialFilePath }) {
            if (useSplitLayout) selectedPath = initialFilePath else backStack.add(FileViewerRoute(initialFilePath))
        }
        didAttemptDeepLink = true
    }
    LaunchedEffect(useSplitLayout) {
        if (useSplitLayout) {
            val viewer = backStack.lastOrNull() as? FileViewerRoute
            if (viewer != null) {
                selectedPath = viewer.path
                backStack.removeLastOrNull()
            }
        } else {
            val path = selectedPath
            if (path != null) {
                selectedPath = null
                backStack.add(FileViewerRoute(path))
            }
        }
    }

    if (useSplitLayout) {
        RunleafSplitPane(
            screen = RunleafSplitPaneScreen.Changes,
            modifier = modifier,
            leading = {
                ChangedFilesScreen(
                    state = state,
                    viewModel = viewModel,
                    onNavigateBack = exitChanges,
                    onOpenFile = { selectedPath = it },
                    onSourceChanged = { selectedPath = null },
                    selectedPath = selectedPath,
                    constrainToReadableColumn = false,
                )
            },
            trailing = { control ->
                val file = state.content?.files?.firstOrNull { it.path == selectedPath }
                if (file != null) {
                    FileViewerScreen(
                        file = file,
                        onNavigateBack = { selectedPath = null },
                        detailControl = control,
                        usesReadableColumn = false,
                    )
                } else {
                    Column(Modifier.fillMaxSize()) {
                        RunleafTopBar(leading = openCodeDetailLeading(control) {})
                        RunleafEmptyState(
                            title = stringResource(R.string.changes_select_file_title),
                            message = stringResource(R.string.changes_select_file_message),
                            icon = RunleafIcons.List,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            },
        )
        return
    }

    NavDisplay(
        modifier = modifier.fillMaxSize(),
        backStack = backStack,
        onBack = { if (backStack.size > 1) backStack.removeLastOrNull() else exitChanges() },
        transitionSpec = { forwardRouteTransition() },
        popTransitionSpec = { backwardRouteTransition() },
        predictivePopTransitionSpec = { backwardRouteTransition() },
        entryProvider =
            entryProvider {
                entry<ChangedFilesRoute> {
                    ChangedFilesScreen(
                        state = state,
                        viewModel = viewModel,
                        onNavigateBack = exitChanges,
                        onOpenFile = { backStack.add(FileViewerRoute(it)) },
                        onSourceChanged = { if (backStack.size > 1) backStack.removeLastOrNull() },
                    )
                }
                entry<FileViewerRoute> { route ->
                    state.content?.files?.firstOrNull { it.path == route.path }?.let { file ->
                        FileViewerScreen(file = file, onNavigateBack = { backStack.removeLastOrNull() })
                    }
                }
            },
    )
}

private val ChangesUiState.content: ChangesContentState?
    get() = (phase as? ChangesPhase.Content)?.changeSet

private fun logChangesAction(actionId: String) {
    ProductAnalytics.logUserAction(
        screenId = ProductAnalytics.Screen.CHANGES,
        actionId = actionId,
    )
}

private fun logFileViewerAction(actionId: String) {
    ProductAnalytics.logUserAction(
        screenId = ProductAnalytics.Screen.CHANGES_FILE_VIEWER,
        actionId = actionId,
    )
}

@Composable
private fun ChangedFilesScreen(
    state: ChangesUiState,
    viewModel: ChangesViewModel,
    onNavigateBack: () -> Unit,
    onOpenFile: (String) -> Unit,
    onSourceChanged: () -> Unit = {},
    selectedPath: String? = null,
    constrainToReadableColumn: Boolean = true,
) {
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    var listResetToken by rememberSaveable { mutableIntStateOf(0) }
    ProductRouteScreenViewEffect(screenId = ProductAnalytics.Screen.CHANGES)
    Column(Modifier.fillMaxSize()) {
        RunleafTopBarOverflowHost(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            entries =
                state.availableSources.map { source ->
                    val selected = source == state.selectedSource
                    val sourceName = source.displayName.resolve()
                    RunleafOverflowMenuEntry(
                        title = sourceName,
                        icon = if (selected) RunleafIcons.Check else null,
                        accessibilityLabel =
                            if (selected) stringResource(R.string.changes_source_menu_selected, sourceName) else sourceName,
                        onClick = {
                            if (source != state.selectedSource) {
                                listResetToken += 1
                                onSourceChanged()
                            }
                            viewModel.selectSource(source)
                        },
                    )
                },
        ) {
            RunleafTopBar(
                title = stringResource(R.string.changes_title),
                subtitle = state.selectedSource.displayName.resolve(),
                leading =
                    RunleafTopBarLeading.Back(
                        onClick = {
                            logChangesAction(ProductAnalytics.Action.CHANGES_BACK)
                            onNavigateBack()
                        },
                    ),
                actions =
                    listOf(
                        RunleafTopBarAction.Icon(
                            imageVector = RunleafIcons.MoreVert,
                            contentDescription = stringResource(R.string.changes_source_menu_label),
                            onClick = {
                                logChangesAction(ProductAnalytics.Action.CHANGES_OPEN_SOURCE_MENU)
                                menuExpanded = true
                            },
                        ),
                    ),
                showDivider = true,
            )
        }
        val phaseContent: @Composable () -> Unit = {
            when (val phase = state.phase) {
                ChangesPhase.Loading ->
                    RunleafStatusStack(
                        title = stringResource(R.string.changes_loading_title),
                        subtitle = stringResource(R.string.changes_loading_message),
                        modifier = Modifier.fillMaxSize(),
                    )
                ChangesPhase.NoTurn ->
                    RefreshableMessage(
                        state.isRefreshing,
                        {
                            logChangesAction(ProductAnalytics.Action.CHANGES_REFRESH)
                            viewModel.refresh()
                        },
                        stringResource(R.string.changes_no_turn_title),
                        stringResource(R.string.changes_no_turn_message),
                    )
                ChangesPhase.NoChanges -> {
                    val hint = state.otherSourceHint
                    RefreshableMessage(
                        state.isRefreshing,
                        {
                            logChangesAction(ProductAnalytics.Action.CHANGES_REFRESH)
                            viewModel.refresh()
                        },
                        state.selectedSource.emptyTitle.resolve(),
                        hint?.let {
                            UiText.resource(R.string.changes_empty_detail_with_hint, state.selectedSource.emptyDetail, it.message)
                        }?.resolve() ?: state.selectedSource.emptyDetail.resolve(),
                        hint?.let {
                            RunleafEmptyStateAction(title = it.actionTitle.resolve()) { viewModel.selectSource(it.source) }
                        },
                    )
                }
                is ChangesPhase.Content ->
                    ChangedFilesContent(phase.changeSet, state, listResetToken, viewModel, onOpenFile, selectedPath)
                is ChangesPhase.Error ->
                    RunleafEmptyState(
                        title = stringResource(R.string.changes_error_title),
                        message = phase.message.resolve().ifBlank { stringResource(R.string.changes_error_fallback) },
                        primaryAction =
                            RunleafEmptyStateAction(title = stringResource(R.string.common_retry)) {
                                logChangesAction(ProductAnalytics.Action.CHANGES_RETRY)
                                viewModel.retry()
                            },
                        modifier = Modifier.fillMaxSize(),
                    )
            }
        }
        if (constrainToReadableColumn) {
            RunleafReadableColumn(modifier = Modifier.weight(1f)) { phaseContent() }
        } else {
            Box(Modifier.weight(1f)) { phaseContent() }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ChangedFilesContent(
    changeSet: ChangesContentState,
    state: ChangesUiState,
    listResetToken: Int,
    viewModel: ChangesViewModel,
    onOpenFile: (String) -> Unit,
    selectedPath: String? = null,
) {
    val listState =
        rememberSaveable(state.selectedSource, listResetToken, saver = androidx.compose.foundation.lazy.LazyListState.Saver) {
            androidx.compose.foundation.lazy
                .LazyListState()
        }
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = {
            logChangesAction(ProductAnalytics.Action.CHANGES_REFRESH)
            viewModel.refresh()
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding =
                androidx.compose.foundation.layout
                    .PaddingValues(16.dp),
        ) {
            item {
                val summary = changeSet.summary.resolve()
                val aggregateLabel = changeSet.aggregateAccessibilityLabel.resolve()
                Text(
                    text =
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                                append("$summary  ")
                            }
                            append(
                                openCodeDiffStatAnnotatedString(
                                    additions = changeSet.additions,
                                    deletions = changeSet.deletions,
                                    separator = RunleafDiffStatSeparator.Wide,
                                ),
                            )
                        },
                    modifier = Modifier.semantics { contentDescription = aggregateLabel },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            state.refreshError?.let { error ->
                item {
                    RunleafInlineNotice(
                        message = stringResource(R.string.changes_refresh_failed, error.resolve()),
                        action =
                            RunleafInlineNoticeAction(title = stringResource(R.string.common_retry)) {
                                logChangesAction(ProductAnalytics.Action.CHANGES_RETRY)
                                viewModel.refresh()
                            },
                    )
                }
            }
            item {
                RunleafTextInput(
                    value = changeSet.filter,
                    onValueChange = viewModel::updateFilter,
                    hint = stringResource(R.string.changes_filter_hint),
                    accessibilityLabel = stringResource(R.string.changes_filter_accessibility_label),
                )
            }
            if (changeSet.filteredFiles.isEmpty()) {
                item {
                    RunleafEmptyState(
                        title = stringResource(R.string.changes_no_matches_title),
                        message = stringResource(R.string.changes_no_matches_message),
                        primaryAction =
                            RunleafEmptyStateAction(title = stringResource(R.string.changes_no_matches_clear_filter)) {
                                // clearFilter() also runs when leaving Changes, so log the tap here.
                                logChangesAction(ProductAnalytics.Action.CHANGES_CLEAR_FILTER)
                                viewModel.clearFilter()
                            },
                    )
                }
            } else {
                changeSet.fileGroups.forEach { group ->
                    item(key = group.directory) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            RunleafSectionHeader(
                                title = group.directory,
                                variant = RunleafSectionHeaderVariant.Plain,
                                trailing = RunleafSectionHeaderTrailing.Count(group.files.size),
                                inset = RunleafSectionHeaderInset.Flush,
                            )
                            RunleafListGroup(itemCount = group.files.size) { index ->
                                FileRow(group.files[index], changeSet, onOpenFile, selectedPath)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FileRow(
    file: FileDiff,
    changeSet: ChangesContentState,
    onOpenFile: (String) -> Unit,
    selectedPath: String? = null,
) {
    val accessibilityLabel = changeSet.fileAccessibilityLabel(file).resolve()
    RunleafListItem(
        title = changedFileName(file.path),
        selected = file.path == selectedPath,
        onClick = {
            logChangesAction(ProductAnalytics.Action.CHANGES_OPEN_FILE)
            onOpenFile(file.path)
        },
        modifier = Modifier.semantics { contentDescription = accessibilityLabel },
        accessory = RunleafListItemAccessory.Disclosure,
        trailing = {
            RunleafDiffStat(
                additions = file.additions,
                deletions = file.deletions,
                style = RunleafDiffStatStyle.Label,
                separator = RunleafDiffStatSeparator.Split,
            )
        },
    )
}

@Composable
private fun FileViewerScreen(
    file: FileDiff,
    onNavigateBack: () -> Unit,
    detailControl: RunleafSplitPaneDetailControl? = null,
    usesReadableColumn: Boolean = true,
) {
    var viewer by remember(file.path) { mutableStateOf(FileViewerState(file)) }
    val scrollState = rememberScrollState()
    var selectedHunkOffset by remember(file.path) { mutableIntStateOf(0) }
    // Open at the top (diff header visible, like iOS); follow the hunk only once the user navigates.
    var hunkNavigated by remember(file.path) { mutableStateOf(false) }
    LaunchedEffect(viewer.selectedHunkId, selectedHunkOffset, hunkNavigated) {
        if (hunkNavigated) scrollState.animateScrollTo(selectedHunkOffset)
    }
    ProductRouteScreenViewEffect(screenId = ProductAnalytics.Screen.CHANGES_FILE_VIEWER)
    Column(Modifier.fillMaxSize()) {
        RunleafTopBar(
            title = file.path,
            leading =
                openCodeDetailLeading(detailControl) {
                    logFileViewerAction(ProductAnalytics.Action.FILE_VIEWER_BACK)
                    onNavigateBack()
                },
            showDivider = true,
        )
        val viewerBody: @Composable () -> Unit = {
            if (!viewer.hasPreview) {
                Centered {
                    RunleafEmptyState(
                        title = stringResource(R.string.changes_preview_unavailable_title),
                        message = stringResource(R.string.changes_preview_unavailable_message),
                    )
                }
            } else {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val trailingScrollSpace = maxOf(84.dp, maxHeight - 20.dp)
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(start = 16.dp, top = 16.dp, end = 16.dp),
                    ) {
                        if (viewer.isTruncated) {
                            RunleafInlineNotice(
                                message = stringResource(R.string.changes_file_viewer_truncated),
                                variant = RunleafInlineNoticeVariant.Banner,
                                modifier = Modifier.padding(bottom = 12.dp),
                            )
                        }
                        // Code text size (#1044).
                        RunleafTextRegion(AppearanceTextRegion.Code) {
                            RunleafUnifiedDiff(
                                file = file,
                                document = viewer.document,
                                contextMode = viewer.contextMode,
                                selectedHunkId = viewer.selectedHunkId,
                                onSelectedHunkOffset = { selectedHunkOffset = it },
                                revealSelectedHunk = hunkNavigated,
                            )
                        }
                        Spacer(Modifier.height(trailingScrollSpace))
                    }
                    RunleafHunkNavigationPill(
                        previousEnabled = viewer.canSelectPreviousHunk,
                        nextEnabled = viewer.canSelectNextHunk,
                        contextEnabled = viewer.canExpandContext,
                        contextExpanded = viewer.contextMode == UnifiedDiffContextMode.Expanded,
                        onPrevious = {
                            logFileViewerAction(ProductAnalytics.Action.FILE_VIEWER_HUNK_PREVIOUS)
                            hunkNavigated = true
                            viewer = viewer.selectPreviousHunk()
                        },
                        onToggleContext = {
                            logFileViewerAction(ProductAnalytics.Action.FILE_VIEWER_TOGGLE_CONTEXT)
                            viewer = viewer.toggleContextMode()
                        },
                        onNext = {
                            logFileViewerAction(ProductAnalytics.Action.FILE_VIEWER_HUNK_NEXT)
                            hunkNavigated = true
                            viewer = viewer.selectNextHunk()
                        },
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 12.dp),
                    )
                }
            }
        }
        if (usesReadableColumn) {
            RunleafReadableColumn(modifier = Modifier.weight(1f)) { viewerBody() }
        } else {
            Box(Modifier.weight(1f)) { viewerBody() }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun RefreshableMessage(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    title: String,
    detail: String,
    action: RunleafEmptyStateAction? = null,
) {
    PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        Centered {
            RunleafEmptyState(title = title, message = detail, primaryAction = action)
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) =
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) { content() }

