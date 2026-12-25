package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafSessionConnectionStatus
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarAction
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.components.RunleafTopBarSubtitleAccessory
import dev.runleaf.mobile.ui.components.RunleafTopBarSubtitleLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons

private enum class GalleryTopBarLeading {
    None,
    Back,
    Close,
}

private enum class GalleryTopBarActions {
    None,
    Icons,
    Paste,
    Label,
}

@Composable
fun TopBarGalleryScreen(modifier: Modifier = Modifier) {
    var leadingName by rememberSaveable { mutableStateOf(GalleryTopBarLeading.None.name) }
    var actionsName by rememberSaveable { mutableStateOf(GalleryTopBarActions.None.name) }
    var showDivider by rememberSaveable { mutableStateOf(false) }
    var showTwoLine by rememberSaveable { mutableStateOf(false) }
    var showStatusDot by rememberSaveable { mutableStateOf(false) }
    var showProjectMeta by rememberSaveable { mutableStateOf(false) }
    var showWorktreeCheckout by rememberSaveable { mutableStateOf(false) }
    var statusName by rememberSaveable { mutableStateOf(RunleafSessionConnectionStatus.Live.name) }
    var actionsEnabled by rememberSaveable { mutableStateOf(true) }
    var titleSwitcher by rememberSaveable { mutableStateOf(false) }
    var titleMenuExpanded by rememberSaveable { mutableStateOf(false) }

    val leadingSelection =
        try {
            GalleryTopBarLeading.valueOf(leadingName)
        } catch (_: IllegalArgumentException) {
            GalleryTopBarLeading.None
        }
    val actionsSelection =
        try {
            GalleryTopBarActions.valueOf(actionsName)
        } catch (_: IllegalArgumentException) {
            GalleryTopBarActions.None
        }
    val title =
        when (actionsSelection) {
            GalleryTopBarActions.None -> "Component Gallery"
            GalleryTopBarActions.Icons -> "Session actions"
            GalleryTopBarActions.Paste -> "Terminal"
            GalleryTopBarActions.Label -> "Project settings"
        }
    val subtitle =
        when {
            showWorktreeCheckout -> "crisp-cactus"
            showProjectMeta -> "opencode-mobile"
            showTwoLine -> "Importing icons explanation"
            else -> null
        }
    val connectionStatus =
        runCatching { RunleafSessionConnectionStatus.valueOf(statusName) }
            .getOrDefault(RunleafSessionConnectionStatus.Live)
    val subtitleAccessory =
        if (showStatusDot || showProjectMeta || showWorktreeCheckout) {
            RunleafTopBarSubtitleAccessory.StatusDot(connectionStatus)
        } else {
            null
        }
    val subtitleLeading =
        when {
            showWorktreeCheckout -> RunleafTopBarSubtitleLeading.Worktree
            showProjectMeta -> RunleafTopBarSubtitleLeading.Letter('O', dev.runleaf.mobile.theme.LetterAccent.Blue)
            else -> null
        }
    val leading =
        when (leadingSelection) {
            GalleryTopBarLeading.None -> RunleafTopBarLeading.None
            GalleryTopBarLeading.Back -> RunleafTopBarLeading.Back(onClick = {})
            GalleryTopBarLeading.Close -> RunleafTopBarLeading.Close(onClick = {})
        }
    val actions =
        when (actionsSelection) {
            GalleryTopBarActions.None -> emptyList()
            GalleryTopBarActions.Icons ->
                listOf(
                    RunleafTopBarAction.Icon(RunleafIcons.Search, "Search", enabled = actionsEnabled, onClick = {}),
                    RunleafTopBarAction.Icon(RunleafIcons.MoreVert, "More actions", enabled = actionsEnabled, onClick = {}),
                )
            GalleryTopBarActions.Paste ->
                listOf(
                    RunleafTopBarAction.Paste("Paste", enabled = actionsEnabled, onPaste = {}),
                    RunleafTopBarAction.Icon(RunleafIcons.TextSelect, "Select text", enabled = actionsEnabled, onClick = {}),
                )
            GalleryTopBarActions.Label ->
                listOf(RunleafTopBarAction.Label("Done", enabled = actionsEnabled, onClick = {}))
        }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = "Top bar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)

            ControlGroup(title = "Leading") {
                GalleryTopBarLeading.entries.forEach { option ->
                    RunleafChoiceBadge(
                        label =
                            when (option) {
                                GalleryTopBarLeading.None -> "None"
                                GalleryTopBarLeading.Back -> "Back"
                                GalleryTopBarLeading.Close -> "Close"
                            },
                        selected = option == leadingSelection,
                        onClick = { leadingName = option.name },
                    )
                }
            }

            ControlGroup(title = "Actions") {
                GalleryTopBarActions.entries.forEach { option ->
                    RunleafChoiceBadge(
                        label =
                            when (option) {
                                GalleryTopBarActions.None -> "None"
                                GalleryTopBarActions.Icons -> "Icons"
                                GalleryTopBarActions.Paste -> "Paste"
                                GalleryTopBarActions.Label -> "Label"
                            },
                        selected = option == actionsSelection,
                        onClick = { actionsName = option.name },
                    )
                }
            }

            ControlGroup(title = "State") {
                RunleafChoiceBadge(label = "Two-line", selected = showTwoLine, onClick = { showTwoLine = !showTwoLine })
                RunleafChoiceBadge(label = "Status dot", selected = showStatusDot, onClick = { showStatusDot = !showStatusDot })
                RunleafChoiceBadge(
                    label = "Project meta",
                    selected = showProjectMeta,
                    onClick = { showProjectMeta = !showProjectMeta },
                )
                RunleafChoiceBadge(
                    label = "Worktree checkout",
                    selected = showWorktreeCheckout,
                    onClick = { showWorktreeCheckout = !showWorktreeCheckout },
                )
                RunleafChoiceBadge(label = "Divider", selected = showDivider, onClick = { showDivider = !showDivider })
                RunleafChoiceBadge(
                    label = "Actions enabled",
                    selected = actionsEnabled,
                    onClick = { actionsEnabled = !actionsEnabled },
                )
                RunleafChoiceBadge(
                    label = "Title switcher",
                    selected = titleSwitcher,
                    onClick = { titleSwitcher = !titleSwitcher },
                )
            }

            if (showStatusDot || showProjectMeta || showWorktreeCheckout) {
                ControlGroup(title = "Connection") {
                    RunleafSessionConnectionStatus.entries.forEach { option ->
                        RunleafChoiceBadge(
                            label = stringResource(option.label),
                            selected = option == connectionStatus,
                            onClick = { statusName = option.name },
                        )
                    }
                }
            }

            Text(
                text =
                    "Switch controls to review title-only, two-line, status-dot subtitle, project meta + status, " +
                        "back, close, icon-action, labeled-action, divider, and disabled-action states.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        RunleafTopBar(
            modifier = Modifier.fillMaxWidth(),
            title = title,
            subtitle = subtitle,
            subtitleLeading = subtitleLeading,
            subtitleAccessory = subtitleAccessory,
            onTitleClick =
                if (titleSwitcher) {
                    { titleMenuExpanded = !titleMenuExpanded }
                } else {
                    null
                },
            titleMenuExpanded = titleMenuExpanded,
            leading = leading,
            actions = actions,
            showDivider = showDivider,
        )
    }
}

@Composable
private fun ControlGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            content()
        }
    }
}
