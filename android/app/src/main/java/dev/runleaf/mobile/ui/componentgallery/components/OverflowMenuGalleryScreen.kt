package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafAnchoredOverflowHost
import dev.runleaf.mobile.ui.components.RunleafAnchoredOverflowPlacement
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntry
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntryTrailing
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarAction
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.components.RunleafTopBarOverflowHost
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
fun OverflowMenuGalleryScreen(modifier: Modifier = Modifier) {
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    var anchoredExpanded by rememberSaveable { mutableStateOf(false) }
    var endAnchoredExpanded by rememberSaveable { mutableStateOf(false) }
    var entriesEnabled by rememberSaveable { mutableStateOf(true) }
    var selectionRowsEnabled by rememberSaveable { mutableStateOf(false) }
    var showDestructive by rememberSaveable { mutableStateOf(false) }
    var showDivider by rememberSaveable { mutableStateOf(false) }
    var showHeadings by rememberSaveable { mutableStateOf(false) }
    var itemCount by rememberSaveable { mutableStateOf(2) }

    val entries =
        overflowMenuGalleryEntries(
            enabled = entriesEnabled,
            selectionRows = selectionRowsEnabled,
            destructive = showDestructive,
            divider = showDivider,
            itemCount = itemCount,
            headings = showHeadings,
            onClick = { menuExpanded = false },
        )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Overflow menu",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            ControlGroup(title = "State") {
                RunleafChoiceBadge(
                    label = "Entries enabled",
                    selected = entriesEnabled,
                    onClick = { entriesEnabled = !entriesEnabled },
                )
                RunleafChoiceBadge(
                    label = "Selection rows",
                    selected = selectionRowsEnabled,
                    onClick = { selectionRowsEnabled = !selectionRowsEnabled },
                )
                RunleafChoiceBadge(
                    label = "Destructive",
                    selected = showDestructive,
                    onClick = { showDestructive = !showDestructive },
                )
                RunleafChoiceBadge(
                    label = "Divider",
                    selected = showDivider,
                    onClick = { showDivider = !showDivider },
                )
                RunleafChoiceBadge(
                    label = "Headings & trailing",
                    selected = showHeadings,
                    onClick = { showHeadings = !showHeadings },
                )
            }

            ControlGroup(title = "Entry count") {
                listOf(2, 3, 4).forEach { count ->
                    RunleafChoiceBadge(
                        label = count.toString(),
                        selected = itemCount == count,
                        onClick = { itemCount = count },
                    )
                }
            }

            Text(
                text =
                    "Use the overflow icon in the live top bar preview, or the + button for the anchored " +
                        "menu. Switch controls to review enabled, disabled, and aligned selection states.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        RunleafTopBarOverflowHost(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            entries = entries,
        ) {
            RunleafTopBar(
                title = "Session",
                leading = RunleafTopBarLeading.Back(onClick = {}),
                actions =
                    listOf(
                        RunleafTopBarAction.Icon(
                            imageVector = RunleafIcons.MoreVert,
                            contentDescription = "More options",
                            onClick = { menuExpanded = true },
                        ),
                    ),
                showDivider = true,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RunleafAnchoredOverflowHost(
                expanded = anchoredExpanded,
                onDismissRequest = { anchoredExpanded = false },
                entries = entries.map { it.copy(onClick = { anchoredExpanded = false }) },
            ) {
                RunleafButton(
                    variant = RunleafButtonVariant.IconCircle(RunleafIcons.Add, "Add attachment"),
                    contrast = RunleafButtonContrast.Low,
                    onClick = { anchoredExpanded = true },
                )
            }
            // A More button at the end of a row: the menu hangs below it from the end edge.
            RunleafAnchoredOverflowHost(
                expanded = endAnchoredExpanded,
                onDismissRequest = { endAnchoredExpanded = false },
                entries = entries.map { it.copy(onClick = { endAnchoredExpanded = false }) },
                placement = RunleafAnchoredOverflowPlacement.BelowEnd,
            ) {
                RunleafButton(
                    variant = RunleafButtonVariant.IconCircle(RunleafIcons.MoreVert, "More options"),
                    contrast = RunleafButtonContrast.Text,
                    onClick = { endAnchoredExpanded = true },
                )
            }
        }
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

/**
 * The menu's sample entries; shared with the debug Component Capture registry. [itemCount] counts the
 * plain entries; [reason] adds the disabled entry with its reason, [textOnly] drops the icons, and
 * [headings] groups the entries under headings with trailing details.
 */
internal fun overflowMenuGalleryEntries(
    enabled: Boolean,
    selectionRows: Boolean,
    destructive: Boolean,
    divider: Boolean,
    itemCount: Int,
    onClick: () -> Unit,
    reason: Boolean = true,
    textOnly: Boolean = false,
    headings: Boolean = false,
): List<RunleafOverflowMenuEntry> =
    buildList {
        if (headings) {
            add(
                RunleafOverflowMenuEntry(
                    title = "Start a new session",
                    icon = RunleafIcons.Add,
                    enabled = enabled,
                    heading = "Session",
                    trailing = RunleafOverflowMenuEntryTrailing.Shortcut("/new"),
                    onClick = onClick,
                ),
            )
        }
        add(
            RunleafOverflowMenuEntry(
                title = "Session context",
                icon = if (selectionRows) RunleafIcons.Check else RunleafIcons.Architecture,
                enabled = enabled,
                accessibilityLabel = if (selectionRows) "Session context, selected" else null,
                heading = if (headings) "Inspect" else null,
                trailing = if (headings) RunleafOverflowMenuEntryTrailing.Count(3, "3 uncommitted files") else null,
                onClick = onClick,
            ),
        )
        if (reason) {
            add(
                RunleafOverflowMenuEntry(
                    title = "Move to worktree\u2026",
                    icon = RunleafIcons.CallSplit,
                    enabled = false,
                    subtitle = "Needs an opencode v2 server",
                    onClick = onClick,
                ),
            )
        }
        add(
            RunleafOverflowMenuEntry(
                title = "Copy session ID",
                icon = if (selectionRows) null else RunleafIcons.ContentCopy,
                enabled = enabled,
                dividerAbove = divider,
                onClick = onClick,
            ),
        )
        if (itemCount >= 3) {
            add(
                RunleafOverflowMenuEntry(
                    title = "Settings",
                    icon = RunleafIcons.Settings,
                    enabled = enabled,
                    onClick = onClick,
                ),
            )
        }
        if (itemCount >= 4) {
            add(
                RunleafOverflowMenuEntry(
                    title = "Search",
                    icon = RunleafIcons.Search,
                    enabled = enabled,
                    onClick = onClick,
                ),
            )
        }
        if (destructive) {
            add(
                RunleafOverflowMenuEntry(
                    title = "Delete",
                    icon = RunleafIcons.Close,
                    enabled = enabled,
                    destructive = true,
                    onClick = onClick,
                ),
            )
        }
    }.map { if (textOnly) it.copy(icon = null) else it }
