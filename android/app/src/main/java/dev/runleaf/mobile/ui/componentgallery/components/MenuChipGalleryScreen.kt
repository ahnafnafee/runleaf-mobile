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
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.ui.components.RunleafAnchoredOverflowHost
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafMenuChip
import dev.runleaf.mobile.ui.components.RunleafMenuChipLeading
import dev.runleaf.mobile.ui.components.RunleafMenuChipVariant
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntry
import dev.runleaf.mobile.ui.icons.RunleafIcons

private data class GalleryScope(
    val title: String,
    val letter: Char?,
    val accent: LetterAccent?,
)

private val galleryScopes =
    listOf(
        GalleryScope("All projects", null, null),
        GalleryScope("acme-invoices", 'A', LetterAccent.Cyan),
        GalleryScope("billing-service", 'B', LetterAccent.Violet),
    )

private val galleryChoices = listOf(GalleryScope("All", null, null)) + galleryScopes.drop(1)

@Composable
fun MenuChipGalleryScreen(modifier: Modifier = Modifier) {
    var selectedIndex by rememberSaveable { mutableStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var toggled by rememberSaveable { mutableStateOf(false) }
    var choiceIndex by rememberSaveable { mutableStateOf(0) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Interactive", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Menu shows the current choice (tinted when not the default) and opens a menu. Toggle turns a filter on and off.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RunleafChoiceBadge(label = "Enabled", selected = enabled, onClick = { enabled = !enabled })

        val scope = galleryScopes[selectedIndex]
        RunleafAnchoredOverflowHost(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            entries =
                galleryScopes.mapIndexed { index, option ->
                    RunleafOverflowMenuEntry(
                        title = option.title,
                        icon = if (index == selectedIndex) RunleafIcons.Check else null,
                        accessibilityLabel = if (index == selectedIndex) "${option.title}, selected" else null,
                        onClick = { selectedIndex = index },
                    )
                },
        ) {
            RunleafMenuChip(
                title = scope.title,
                onClick = { expanded = true },
                leading = scope.leading(),
                selected = selectedIndex != 0,
                enabled = enabled,
            )
        }

        Text(text = "Toggle", style = MaterialTheme.typography.titleMedium)
        RunleafMenuChip(
            title = "Include archived · 3",
            onClick = { toggled = !toggled },
            leading = RunleafMenuChipLeading.Icon(RunleafIcons.Archive),
            selected = toggled,
            enabled = enabled,
            variant = RunleafMenuChipVariant.Toggle,
        )

        Text(text = "Choice", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "One option of a single choice, such as a project filter: no chevron, the chosen one tinted.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            galleryChoices.forEachIndexed { index, option ->
                RunleafMenuChip(
                    title = option.title,
                    onClick = { choiceIndex = index },
                    leading = option.leading(),
                    selected = index == choiceIndex,
                    enabled = enabled,
                    variant = RunleafMenuChipVariant.Choice,
                )
            }
        }

        Text(text = "States", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            galleryScopes.take(2).forEachIndexed { index, option ->
                RunleafMenuChip(title = option.title, onClick = {}, leading = option.leading(), selected = index != 0)
            }
        }
    }
}

private fun GalleryScope.leading(): RunleafMenuChipLeading =
    if (letter != null && accent != null) {
        RunleafMenuChipLeading.Letter(letter, accent)
    } else {
        RunleafMenuChipLeading.Icon(RunleafIcons.Widgets)
    }
