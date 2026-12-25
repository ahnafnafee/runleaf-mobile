package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.BottomSheetEntryDecorator
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetEntry
import dev.runleaf.mobile.ui.components.RunleafBottomSheetEntryAction
import dev.runleaf.mobile.ui.components.RunleafBottomSheetEntryActionTone
import dev.runleaf.mobile.ui.components.RunleafBottomSheetEntrySelection
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeaderAction
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeaderTextAction
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeight
import dev.runleaf.mobile.ui.components.RunleafBottomSheetKeyboard
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafSkeletonIllustrationTopic
import dev.runleaf.mobile.ui.components.RunleafSwipeToReveal
import dev.runleaf.mobile.ui.components.RunleafSwipeToRevealContainer
import dev.runleaf.mobile.ui.components.RunleafTextInput
import dev.runleaf.mobile.ui.components.RunleafTextInputKind
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.components.openCodeBottomSheetContentInset
import dev.runleaf.mobile.ui.icons.RunleafIcons

private enum class GalleryBottomSheetDecoratorKind {
    None,
    Icon,
    Illustration,
}

@Composable
fun BottomSheetGalleryScreen(modifier: Modifier = Modifier) {
    var visible by rememberSaveable { mutableStateOf(false) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var selected by rememberSaveable { mutableStateOf(false) }
    var showsTag by rememberSaveable { mutableStateOf(false) }
    var showsNew by rememberSaveable { mutableStateOf(false) }
    var showsHeaderBack by rememberSaveable { mutableStateOf(false) }
    var showsHeaderTextAction by rememberSaveable { mutableStateOf(false) }
    var headerEditing by rememberSaveable { mutableStateOf(false) }
    var itemCount by rememberSaveable { mutableStateOf(2) }
    var startDecoratorName by rememberSaveable { mutableStateOf(GalleryBottomSheetDecoratorKind.Icon.name) }
    var endDecoratorName by rememberSaveable { mutableStateOf(GalleryBottomSheetDecoratorKind.None.name) }
    var heightName by rememberSaveable { mutableStateOf(RunleafBottomSheetHeight.FitContent.name) }
    var keyboardName by rememberSaveable { mutableStateOf(RunleafBottomSheetKeyboard.Dismiss.name) }
    var showsPinnedTop by rememberSaveable { mutableStateOf(false) }
    var showsPinnedBottom by rememberSaveable { mutableStateOf(false) }
    var formValue by rememberSaveable { mutableStateOf("http://10.0.2.2:4096/") }
    var keyboardExpandVisible by rememberSaveable { mutableStateOf(false) }
    var keyboardExpandFilter by rememberSaveable { mutableStateOf("") }

    val height = galleryEnumValue(heightName, RunleafBottomSheetHeight.FitContent)
    val keyboard = galleryEnumValue(keyboardName, RunleafBottomSheetKeyboard.Dismiss)
    val startDecoratorKind = galleryDecoratorKind(startDecoratorName)
    val endDecoratorKind = galleryDecoratorKind(endDecoratorName)
    val startDecorator =
        when (startDecoratorKind) {
            GalleryBottomSheetDecoratorKind.None -> BottomSheetEntryDecorator.None
            GalleryBottomSheetDecoratorKind.Icon -> BottomSheetEntryDecorator.Icon(RunleafIcons.Folder)
            GalleryBottomSheetDecoratorKind.Illustration ->
                BottomSheetEntryDecorator.Illustration(RunleafSkeletonIllustrationTopic.TimelineActivityCard)
        }
    val endDecorator =
        when (endDecoratorKind) {
            GalleryBottomSheetDecoratorKind.None -> BottomSheetEntryDecorator.None
            GalleryBottomSheetDecoratorKind.Icon -> BottomSheetEntryDecorator.Icon(RunleafIcons.ChevronRight)
            GalleryBottomSheetDecoratorKind.Illustration ->
                BottomSheetEntryDecorator.Illustration(RunleafSkeletonIllustrationTopic.TimelineStepRail)
        }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Bottom sheet", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunleafChoiceBadge(label = "Entry enabled", selected = enabled, onClick = { enabled = !enabled })
                RunleafChoiceBadge(label = "Entry selected", selected = selected, onClick = { selected = !selected })
                RunleafChoiceBadge(label = "Entry tag", selected = showsTag, onClick = { showsTag = !showsTag })
                RunleafChoiceBadge(label = "Entry new", selected = showsNew, onClick = { showsNew = !showsNew })
                RunleafChoiceBadge(label = "Header back", selected = showsHeaderBack, onClick = { showsHeaderBack = !showsHeaderBack })
                RunleafChoiceBadge(
                    label = "Header Edit",
                    selected = showsHeaderTextAction,
                    onClick = { showsHeaderTextAction = !showsHeaderTextAction },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunleafChoiceBadge(label = "Pinned top", selected = showsPinnedTop, onClick = { showsPinnedTop = !showsPinnedTop })
                RunleafChoiceBadge(
                    label = "Pinned bottom",
                    selected = showsPinnedBottom,
                    onClick = { showsPinnedBottom = !showsPinnedBottom },
                )
            }
        }

        ChoiceControls(
            title = "Height",
            options = RunleafBottomSheetHeight.entries,
            selected = height,
            onSelect = { heightName = it.name },
        )
        ChoiceControls(
            title = "Keyboard",
            options = RunleafBottomSheetKeyboard.entries,
            selected = keyboard,
            onSelect = { keyboardName = it.name },
        )

        DecoratorControls(
            title = "Start decorator",
            selected = startDecoratorKind,
            onSelect = { startDecoratorName = it.name },
        )
        DecoratorControls(
            title = "End decorator",
            selected = endDecoratorKind,
            onSelect = { endDecoratorName = it.name },
        )
        ItemCountControls(selected = itemCount, onSelect = { itemCount = it })

        RunleafButton(
            variant = RunleafButtonVariant.FullWidthText("Show bottom sheet"),
            onClick = { visible = true },
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Keyboard expand",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Half-height sheet that grows to the top inset while the keyboard is visible.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            RunleafButton(
                variant = RunleafButtonVariant.FullWidthText("Show keyboard expand sheet"),
                onClick = { keyboardExpandVisible = true },
            )
        }
    }

    KeyboardExpandBottomSheet(
        visible = keyboardExpandVisible,
        filter = keyboardExpandFilter,
        onFilterChange = { keyboardExpandFilter = it },
        onDismiss = { keyboardExpandVisible = false },
    )

    RunleafBottomSheet(
        visible = visible,
        title = if (showsHeaderBack) "Anthropic" else "Session actions",
        onDismissRequest = { visible = false },
        headerLeadingAction =
            if (showsHeaderBack) {
                RunleafBottomSheetHeaderAction(
                    imageVector = RunleafIcons.ArrowBack,
                    contentDescription = "Back to providers",
                    onClick = { showsHeaderBack = false },
                )
            } else {
                null
            },
        headerTrailingAction =
            if (showsHeaderTextAction) {
                RunleafBottomSheetHeaderTextAction(
                    title = if (headerEditing) "Done" else "Edit",
                    active = headerEditing,
                    onClick = { headerEditing = !headerEditing },
                )
            } else {
                null
            },
        height = height,
        keyboard = keyboard,
        pinnedTop = {
            if (showsPinnedTop) BottomSheetGalleryPinnedTop()
        },
        pinnedBottom =
            if (showsPinnedBottom) {
                {
                    RunleafButton(
                        variant = RunleafButtonVariant.FullWidthText("Add project"),
                        onClick = { visible = false },
                    )
                }
            } else {
                null
            },
    ) {
        // Keyboard policies other than Dismiss need a field to type into.
        if (keyboard != RunleafBottomSheetKeyboard.Dismiss) {
            BottomSheetGalleryForm(formValue = formValue, onFormValueChange = { formValue = it })
        }
        ActionSheetEntries(
            enabled = enabled,
            selected = selected,
            tag = if (showsTag) "Recommended" else null,
            isNew = showsNew,
            startDecorator = startDecorator,
            endDecorator = endDecorator,
            itemCount = itemCount,
            onDismiss = { visible = false },
        )
    }
}

@Composable
internal fun KeyboardExpandBottomSheet(
    visible: Boolean,
    filter: String,
    onFilterChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val folders = (1..20).map { index -> "Folder ${index.toString().padStart(2, '0')}" }
    RunleafBottomSheet(
        visible = visible,
        title = "Keyboard expand",
        onDismissRequest = onDismiss,
        height = RunleafBottomSheetHeight.Half,
        keyboard = RunleafBottomSheetKeyboard.Expand,
        pinnedTop = {
            RunleafTextInput(
                value = filter,
                onValueChange = onFilterChange,
                hint = "Folder path",
                kind = RunleafTextInputKind.Filter,
                modifier = Modifier.openCodeBottomSheetContentInset().padding(bottom = 8.dp),
            )
        },
    ) {
        folders.forEach { folder ->
            RunleafListItem(
                title = folder,
                startDecorator = StartDecorator.Icon(RunleafIcons.Folder, contentDescription = null),
                onClick = {},
            )
        }
    }
}

/** The sheet's sample entries; shared with the debug Component Capture registry. */
@Composable
internal fun ActionSheetEntries(
    enabled: Boolean,
    selected: Boolean,
    tag: String?,
    isNew: Boolean,
    startDecorator: BottomSheetEntryDecorator,
    endDecorator: BottomSheetEntryDecorator,
    itemCount: Int,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    destructive: Boolean = false,
    modelRows: Boolean = true,
) {
    RunleafBottomSheetEntry(
        title = "Open current project",
        enabled = enabled,
        startDecorator = startDecorator,
        endDecorator = endDecorator,
        selected = selected,
        tag = tag,
        subtitle = subtitle,
        onClick = onDismiss,
    )
    RunleafBottomSheetEntry(
        title = "Create new session",
        startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.Add),
        isNew = isNew,
        onClick = onDismiss,
    )
    if (modelRows) {
        var starred by remember { mutableStateOf(true) }
        var revealed by remember { mutableStateOf(false) }
        ModelSheetEntries(
            starred = starred,
            onStarredChange = { starred = it },
            revealed = revealed,
            onRevealedChange = { revealed = it },
            onDismiss = onDismiss,
        )
    }
    if (itemCount >= 4) {
        RunleafBottomSheetEntry(
            title = "Rename session",
            startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.Edit),
            onClick = onDismiss,
        )
        RunleafBottomSheetEntry(
            title = "Fork session",
            endDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.ChevronRight),
            onClick = onDismiss,
        )
    }
    if (itemCount >= 6) {
        RunleafBottomSheetEntry(
            title = "Review diff",
            startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.Description),
            onClick = onDismiss,
        )
        RunleafBottomSheetEntry(
            title = "Abort active work",
            startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.StopCircle),
            destructive = destructive,
            onClick = onDismiss,
        )
    }
    // Past the 420 compact limit: FitContent rests at half height, FitAllContent shows them all.
    if (itemCount >= 12) {
        repeat(6) { index ->
            RunleafBottomSheetEntry(title = "Extra action ${index + 1}", onClick = onDismiss)
        }
    }
}

/** The model sheet's rows: tags with a star, the tinted current choice, and swipe to remove. */
@Composable
internal fun ModelSheetEntries(
    starred: Boolean,
    onStarredChange: (Boolean) -> Unit,
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    // A model row: tags, a detail line, and a favorite star with its own tap (#1278).
    RunleafBottomSheetEntry(
        title = "Claude Sonnet",
        subtitle = "Anthropic · 200K context · $3 / $15 per 1M tokens",
        tags = listOf("Latest"),
        trailingAction =
            RunleafBottomSheetEntryAction.Favorite(
                starred = starred,
                contentDescription = if (starred) "Remove Claude Sonnet from favorites" else "Add Claude Sonnet to favorites",
                onClick = { onStarredChange(!starred) },
            ),
        onClick = onDismiss,
    )
    // The current choice tinted rather than checked (#1278), with a Remove action in edit modes.
    RunleafBottomSheetEntry(
        title = "GPT-5.5",
        subtitle = "OpenAI · 400K context",
        selected = true,
        selection = RunleafBottomSheetEntrySelection.Highlight,
        trailingAction =
            RunleafBottomSheetEntryAction.Text(
                title = "Remove",
                tone = RunleafBottomSheetEntryActionTone.Destructive,
                contentDescription = "Remove GPT-5.5 from favorites",
                onClick = {},
            ),
        onClick = onDismiss,
    )
    // Swipe toward the start reveals Remove; only a tap on it acts.
    RunleafSwipeToReveal(
        actionLabel = "Remove",
        actionDescription = "Remove Big Pickle from favorites",
        revealed = revealed,
        onRevealedChange = onRevealedChange,
        onAction = {},
        container = RunleafSwipeToRevealContainer.Sheet,
    ) {
        RunleafBottomSheetEntry(title = "Big Pickle", subtitle = "Swipe toward the start", onClick = onDismiss)
    }
}

@Composable
private fun DecoratorControls(
    title: String,
    selected: GalleryBottomSheetDecoratorKind,
    onSelect: (GalleryBottomSheetDecoratorKind) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GalleryBottomSheetDecoratorKind.entries.forEach { kind ->
                RunleafChoiceBadge(
                    label = kind.name,
                    selected = selected == kind,
                    onClick = { onSelect(kind) },
                )
            }
        }
    }
}

@Composable
private fun <T : Enum<T>> ChoiceControls(
    title: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                RunleafChoiceBadge(
                    label = option.name,
                    selected = selected == option,
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}

@Composable
private fun ItemCountControls(
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "Items", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(2, 4, 6, 12).forEach { count ->
                RunleafChoiceBadge(
                    label = count.toString(),
                    selected = selected == count,
                    onClick = { onSelect(count) },
                )
            }
        }
    }
}

private fun galleryDecoratorKind(name: String): GalleryBottomSheetDecoratorKind =
    try {
        GalleryBottomSheetDecoratorKind.valueOf(name)
    } catch (_: IllegalArgumentException) {
        GalleryBottomSheetDecoratorKind.None
    }

private inline fun <reified T : Enum<T>> galleryEnumValue(
    name: String,
    fallback: T,
): T = enumValues<T>().firstOrNull { it.name == name } ?: fallback

/** The sheet's pinned-top sample rows; shared with the debug Component Capture registry. */
@Composable
internal fun BottomSheetGalleryPinnedTop() {
    RunleafBottomSheetEntry(
        title = "Go up",
        startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.ArrowUpward),
        onClick = {},
    )
    RunleafBottomSheetEntry(
        title = "/Users/example/Projects",
        startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.FolderCheck),
        onClick = {},
    )
}

/** The fields the keyboard policies need; shared with the debug Component Capture registry. */
@Composable
internal fun BottomSheetGalleryForm(
    formValue: String,
    onFormValueChange: (String) -> Unit,
) {
    RunleafTextInput(
        value = formValue,
        onValueChange = onFormValueChange,
        hint = "Server URL",
        kind = RunleafTextInputKind.Url,
        modifier = Modifier.openCodeBottomSheetContentInset(),
    )
    RunleafTextInput(
        value = "gallery password",
        onValueChange = {},
        hint = "Password",
        kind = RunleafTextInputKind.Password,
        modifier = Modifier.openCodeBottomSheetContentInset(),
    )
}
