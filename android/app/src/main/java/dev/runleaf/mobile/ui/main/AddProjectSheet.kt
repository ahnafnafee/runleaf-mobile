package dev.runleaf.mobile.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.project.ServerProjectSuggestions
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.BottomSheetWindowOverlay
import dev.runleaf.mobile.ui.components.RunleafActionBar
import dev.runleaf.mobile.ui.components.RunleafActionBarTarget
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeight
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonSize
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafEmptyStateAction
import dev.runleaf.mobile.ui.components.RunleafLayout
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafStatusStack
import dev.runleaf.mobile.ui.components.RunleafStatusStackStyle
import dev.runleaf.mobile.ui.components.RunleafTextInput
import dev.runleaf.mobile.ui.components.RunleafTextInputKind
import dev.runleaf.mobile.ui.components.RunleafTextInputSubmitAction
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.resolve

/** Add project actions; each maps to one Screen Model action. */
data class AddProjectSheetCallbacks(
    val onFieldChange: (String) -> Unit = {},
    val onUp: () -> Unit = {},
    val onSelectRoot: (String) -> Unit = {},
    val onOpenFolder: (String) -> Unit = {},
    val onSelectSuggestion: (String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onBrowse: () -> Unit = {},
    val onCloseBrowser: () -> Unit = {},
    /** Return / Go in the path field. */
    val onSubmitField: () -> Unit = {},
    val onFolderRowAppeared: (String) -> Unit = {},
    val onFolderRowDisappeared: (String) -> Unit = {},
)

@Composable
internal fun AddProjectSheet(
    visible: Boolean,
    sheet: AddProjectSheetUi,
    callbacks: AddProjectSheetCallbacks,
    onDismiss: () -> Unit,
) {
    if (visible && sheet.isBrowsing) {
        AddProjectBrowser(sheet = sheet, callbacks = callbacks)
    }
    RunleafBottomSheet(
        visible = visible && !sheet.isBrowsing,
        title = stringResource(R.string.add_project_title),
        onDismissRequest = {
            ProductAnalytics.logUserAction(
                screenId = ProductAnalytics.Screen.HOME_ADD_PROJECT,
                actionId = ProductAnalytics.Action.ADD_PROJECT_DISMISS,
            )
            onDismiss()
        },
        height = RunleafBottomSheetHeight.FitContent,
    ) {
        AddProjectSuggestions(sheet = sheet, callbacks = callbacks)
    }
}

/**
 * Browse folders first, then server projects in a fixed five-row frame. The card opens at
 * its final height and does not resize when the list arrives or comes back short.
 */
@Composable
private fun AddProjectSuggestions(
    sheet: AddProjectSheetUi,
    callbacks: AddProjectSheetCallbacks,
) {
    val isListError = sheet.listError != null && sheet.directory == null && !sheet.isValidating
    val isLoadingSuggestions = !sheet.isValidating && !isListError && !sheet.suggestionsResolved && !sheet.showSuggestions
    val showsEmptySuggestions = !sheet.isValidating && !isListError && sheet.suggestionsResolved && !sheet.showSuggestions
    Column(modifier = Modifier.fillMaxWidth()) {
        RunleafListItem(
            title = stringResource(R.string.add_project_browse_folders),
            subtitle = stringResource(R.string.add_project_browse_folders_subtitle),
            enabled = !sheet.isValidating,
            startDecorator = StartDecorator.Icon(RunleafIcons.Folder, contentDescription = null),
            accessory = RunleafListItemAccessory.Disclosure,
            onClick = callbacks.onBrowse,
        )
        sheet.fieldError?.let { message ->
            Text(
                text = message.resolve(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = RunleafLayout.SheetContentHorizontalInset)
                        .padding(bottom = 12.dp),
            )
        }
        RunleafSectionHeader(
            title = stringResource(R.string.add_project_on_this_server),
            modifier =
                Modifier
                    .alpha(if (isListError) 0f else 1f)
                    .then(if (isListError) Modifier.clearAndSetSemantics {} else Modifier),
        )
        SuggestionFrame(
            sheet = sheet,
            callbacks = callbacks,
            isListError = isListError,
            isLoadingSuggestions = isLoadingSuggestions,
            showsEmptySuggestions = showsEmptySuggestions,
        )
    }
}

@Composable
private fun SuggestionFrame(
    sheet: AddProjectSheetUi,
    callbacks: AddProjectSheetCallbacks,
    isListError: Boolean,
    isLoadingSuggestions: Boolean,
    showsEmptySuggestions: Boolean,
) {
    val loadingProjects = stringResource(R.string.add_project_loading_projects)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(
                    if (isLoadingSuggestions) {
                        Modifier.semantics(mergeDescendants = true) {
                            contentDescription = loadingProjects
                        }
                    } else {
                        Modifier
                    },
                ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            repeat(ServerProjectSuggestions.MAX_SUGGESTIONS) { index ->
                Box(modifier = Modifier.fillMaxWidth()) {
                    AddProjectSuggestionRuler()
                    if (isLoadingSuggestions) {
                        AddProjectSuggestionSkeleton(Modifier.align(Alignment.CenterStart))
                    } else if (
                        !sheet.isValidating &&
                        !isListError &&
                        sheet.showSuggestions &&
                        index < sheet.suggestions.size
                    ) {
                        val suggestion = sheet.suggestions[index]
                        RunleafListItem(
                            title = suggestion.name,
                            subtitle = suggestion.path,
                            caption = suggestion.activityLabel?.resolve(),
                            startDecorator = StartDecorator.Icon(RunleafIcons.Folder, contentDescription = null),
                            onClick = { callbacks.onSelectSuggestion(suggestion.path) },
                        )
                    }
                }
            }
        }
        when {
            sheet.isValidating ->
                RunleafStatusStack(
                    title = stringResource(R.string.add_project_checking_folder),
                    style = RunleafStatusStackStyle.Spinner,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )
            isListError ->
                RunleafEmptyState(
                    title = stringResource(R.string.add_project_list_error_title),
                    message = (sheet.listError ?: AddProjectSheetUi.LIST_ERROR_MESSAGE).resolve(),
                    primaryAction = RunleafEmptyStateAction(title = stringResource(R.string.common_retry), onClick = callbacks.onRetry),
                    modifier = Modifier.align(Alignment.TopCenter).padding(20.dp),
                )
            showsEmptySuggestions ->
                Text(
                    text = stringResource(R.string.add_project_no_other_projects),
                    style = MaterialTheme.typography.labelMedium,
                    color = openCodeColor("text-weak"),
                    modifier =
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(horizontal = RunleafLayout.SheetContentHorizontalInset)
                            .padding(top = 8.dp),
                )
        }
    }
}

private const val RULER_TITLE = "Project"
private const val RULER_SUBTITLE = "/Users/placeholder"

/** Hidden suggestion row. Every slot stays the height of a real row, loaded or not. */
@Composable
private fun AddProjectSuggestionRuler() {
    // Invisible and hidden from accessibility; it only sizes the slot, so it is not app text.
    RunleafListItem(
        title = RULER_TITLE,
        subtitle = RULER_SUBTITLE,
        caption = pluralStringResource(R.plurals.relative_time_days_ago, 1, 1),
        enabled = false,
        startDecorator = StartDecorator.Icon(RunleafIcons.Folder, contentDescription = null),
        modifier = Modifier.alpha(0f).clearAndSetSemantics {},
    )
}

@Composable
private fun AddProjectSuggestionSkeleton(modifier: Modifier = Modifier) {
    val bar = openCodeColor("text-weaker").copy(alpha = 0.35f)
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(bar),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.42f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(bar),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.62f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(bar),
            )
        }
    }
}

// List Item rows pad their content 16dp; this brings rows to the shared screen gutter.
private val BrowserRowExtraInset = RunleafLayout.ScreenGutter - 16.dp

// Top Bar pads its back button 12dp; this brings it to the shared screen gutter.
private val BrowserTopBarExtraInset = RunleafLayout.ScreenGutter - 12.dp

/**
 * Full-screen folder browser. Rows only navigate; the pinned action bar adds the folder it
 * names. Back returns to the suggestion sheet; it does not dismiss Add project.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddProjectBrowser(
    sheet: AddProjectSheetUi,
    callbacks: AddProjectSheetCallbacks,
) {
    val title = stringResource(R.string.add_project_title)
    BottomSheetWindowOverlay(paneTitle = title) {
        BackHandler(onBack = callbacks.onCloseBrowser)
        val keyboardVisible = WindowInsets.isImeVisible
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)),
        ) {
            RunleafTopBar(
                title = title,
                leading = RunleafTopBarLeading.Back(onClick = callbacks.onCloseBrowser),
                modifier = Modifier.padding(horizontal = BrowserTopBarExtraInset),
            )
            AddProjectPathChrome(sheet = sheet, callbacks = callbacks)
            AddProjectFolderList(
                sheet = sheet,
                callbacks = callbacks,
                modifier = Modifier.weight(1f),
            )
            // Rides the keyboard and fills under the navigation bar itself.
            RunleafActionBar(
                actionTitle = sheet.addTitle.resolve(),
                onAction = callbacks.onConfirm,
                target =
                    sheet.barTarget?.let { target ->
                        RunleafActionBarTarget(
                            title = target.name,
                            subtitle = target.path,
                            tag = stringResource(R.string.add_project_git_tag).takeIf { target.isGitRepository },
                        )
                    },
                enabled = sheet.addEnabled,
                compact = keyboardVisible,
            )
        }
    }
}

@Composable
private fun AddProjectPathChrome(
    sheet: AddProjectSheetUi,
    callbacks: AddProjectSheetCallbacks,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = RunleafLayout.ScreenGutter)
                .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RunleafTextInput(
            value = sheet.fieldText,
            onValueChange = callbacks.onFieldChange,
            hint = stringResource(R.string.add_project_folder_path),
            kind = RunleafTextInputKind.Filter,
            enabled = !sheet.isValidating,
            errorMessage = sheet.fieldError?.resolve(),
            submitAction = RunleafTextInputSubmitAction.Go,
            onSubmit = callbacks.onSubmitField,
            modifier = Modifier.weight(1f),
        )
        RunleafButton(
            variant = RunleafButtonVariant.IconSquare(RunleafIcons.ArrowUpward, stringResource(R.string.add_project_up_one_folder)),
            onClick = callbacks.onUp,
            enabled = sheet.upTarget != null && !sheet.isValidating,
            contrast = RunleafButtonContrast.Low,
            // Match the 48dp path field. Medium (40dp) sits short of it; iOS uses .large.
            size = RunleafButtonSize.Large,
        )
    }
    if (sheet.roots.isNotEmpty()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = RunleafLayout.ScreenGutter, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            sheet.roots.forEach { root ->
                RunleafChoiceBadge(
                    label = root.label.resolve(),
                    selected = root.selected,
                    enabled = !sheet.isValidating,
                    onClick = { callbacks.onSelectRoot(root.path) },
                )
            }
        }
    }
}

@Composable
private fun AddProjectFolderList(
    sheet: AddProjectSheetUi,
    callbacks: AddProjectSheetCallbacks,
    modifier: Modifier = Modifier,
) {
    when {
        sheet.isValidating -> {
            Box(modifier = modifier.fillMaxWidth()) {
                RunleafStatusStack(
                    title = stringResource(R.string.add_project_checking_folder),
                    style = RunleafStatusStackStyle.Spinner,
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                )
            }
        }
        sheet.listError != null -> {
            Box(modifier = modifier.fillMaxWidth()) {
                RunleafEmptyState(
                    title = stringResource(R.string.add_project_list_error_title),
                    message = sheet.listError.resolve(),
                    primaryAction = RunleafEmptyStateAction(title = stringResource(R.string.common_retry), onClick = callbacks.onRetry),
                    modifier = Modifier.padding(RunleafLayout.ScreenGutter),
                )
            }
        }
        sheet.isLoading -> {
            Box(modifier = modifier.fillMaxWidth()) {
                RunleafStatusStack(
                    title = stringResource(R.string.add_project_loading_folders),
                    style = RunleafStatusStackStyle.Spinner,
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                )
            }
        }
        sheet.emptyMessage != null -> {
            Box(modifier = modifier.fillMaxWidth()) {
                Text(
                    text = sheet.emptyMessage.resolve(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = openCodeColor("text-weak"),
                    modifier = Modifier.padding(horizontal = RunleafLayout.ScreenGutter, vertical = 24.dp),
                )
            }
        }
        else -> {
            LazyColumn(modifier = modifier.fillMaxWidth()) {
                items(sheet.entries, key = { it.path }) { folder ->
                    AddProjectFolderRow(folder = folder, callbacks = callbacks)
                }
                sheet.truncationHint?.let { hint ->
                    item(key = "truncation-hint") {
                        Text(
                            text = hint.resolve(),
                            style = MaterialTheme.typography.bodySmall,
                            color = openCodeColor("text-weak"),
                            modifier = Modifier.padding(horizontal = RunleafLayout.ScreenGutter, vertical = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

/** One folder. Reports on-screen time so its count and git tag load lazily. */
@Composable
private fun AddProjectFolderRow(
    folder: AddProjectFolderUi,
    callbacks: AddProjectSheetCallbacks,
) {
    val onAppeared by rememberUpdatedState(callbacks.onFolderRowAppeared)
    val onDisappeared by rememberUpdatedState(callbacks.onFolderRowDisappeared)
    DisposableEffect(folder.path) {
        onAppeared(folder.path)
        onDispose { onDisappeared(folder.path) }
    }
    RunleafListItem(
        title = folder.name,
        subtitle = folder.subtitle?.resolve(),
        titleTag = stringResource(R.string.add_project_git_tag).takeIf { folder.isGitRepository },
        startDecorator = StartDecorator.Icon(RunleafIcons.Folder, contentDescription = null),
        onClick = { callbacks.onOpenFolder(folder.path) },
        modifier = Modifier.padding(horizontal = BrowserRowExtraInset),
    )
}
