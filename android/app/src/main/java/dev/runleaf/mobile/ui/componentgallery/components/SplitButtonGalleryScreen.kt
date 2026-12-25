package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntry
import dev.runleaf.mobile.ui.components.RunleafSplitButton
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
fun SplitButtonGalleryScreen(modifier: Modifier = Modifier) {
    var contrastName by rememberSaveable { mutableStateOf(RunleafButtonContrast.Low.name) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var lastAction by rememberSaveable { mutableStateOf("None") }
    val contrast =
        runCatching { RunleafButtonContrast.valueOf(contrastName) }.getOrDefault(RunleafButtonContrast.Low)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafChoiceBadge(label = "Enabled", selected = enabled, onClick = { enabled = !enabled })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(RunleafButtonContrast.Low, RunleafButtonContrast.High).forEach { option ->
                RunleafChoiceBadge(
                    label = if (option == RunleafButtonContrast.Low) "Low contrast" else "High contrast",
                    selected = option == contrast,
                    onClick = { contrastName = option.name },
                )
            }
        }
        Text(
            "Last action: $lastAction",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RunleafAnchoredOverflowHost(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            entries =
                listOf(
                    RunleafOverflowMenuEntry(
                        title = "Deny",
                        icon = RunleafIcons.Close,
                        onClick = { lastAction = "Menu: Deny" },
                    ),
                    RunleafOverflowMenuEntry(
                        title = "Deny with a note…",
                        subtitle = "Tell the agent what to do instead",
                        icon = RunleafIcons.Edit,
                        onClick = { lastAction = "Menu: Deny with a note" },
                    ),
                ),
        ) {
            RunleafSplitButton(
                title = "Deny",
                menuContentDescription = "More deny options",
                onClick = { lastAction = "Deny" },
                onMenu = {
                    lastAction = "Menu"
                    menuOpen = true
                },
                enabled = enabled,
                contrast = contrast,
            )
        }
        Text("All states", style = MaterialTheme.typography.labelLarge)
        listOf(true, false).forEach { rowEnabled ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(RunleafButtonContrast.Low, RunleafButtonContrast.High).forEach { rowContrast ->
                    RunleafSplitButton(
                        title = "Deny",
                        menuContentDescription = "More deny options",
                        onClick = {},
                        onMenu = {},
                        enabled = rowEnabled,
                        contrast = rowContrast,
                    )
                }
            }
        }
    }
}
