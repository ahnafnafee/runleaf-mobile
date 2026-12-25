package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.ui.components.RunleafChipRows
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafMenuChip
import dev.runleaf.mobile.ui.components.RunleafMenuChipLeading
import dev.runleaf.mobile.ui.components.RunleafMenuChipVariant
import dev.runleaf.mobile.ui.components.bleedHorizontally
import dev.runleaf.mobile.ui.icons.RunleafIcons

internal val chipRowsGalleryProjects =
    listOf(
        "acme-invoices" to LetterAccent.Cyan,
        "billing-service" to LetterAccent.Violet,
        "docs" to LetterAccent.Amber,
        "mobile-app" to LetterAccent.Blue,
        "infra" to LetterAccent.Green,
        "design-tokens" to LetterAccent.Rose,
        "search-indexer-with-a-long-name" to LetterAccent.Lime,
        "api" to LetterAccent.Red,
        "website" to LetterAccent.Violet,
    )

@Composable
fun ChipRowsGalleryScreen(modifier: Modifier = Modifier) {
    var many by rememberSaveable { mutableStateOf(true) }
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val projects = if (many) chipRowsGalleryProjects else chipRowsGalleryProjects.take(3)
    val selected = selectedIndex.coerceAtMost(projects.size)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Project filter", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Two rows split evenly, scrolling sideways together; the selected chip scrolls into view.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RunleafChoiceBadge(label = if (many) "10 items" else "4 items", selected = many, onClick = { many = !many })
        // The rows bring their own 16 dp edge, so they reach the screen edges.
        RunleafChipRows(selectedIndex = selected, modifier = Modifier.fillMaxWidth().bleedHorizontally(16.dp)) {
            RunleafMenuChip(
                title = "All",
                onClick = { selectedIndex = 0 },
                leading = RunleafMenuChipLeading.Icon(RunleafIcons.Widgets),
                selected = selected == 0,
                variant = RunleafMenuChipVariant.Choice,
            )
            projects.forEachIndexed { index, (title, accent) ->
                RunleafMenuChip(
                    title = title,
                    onClick = { selectedIndex = index + 1 },
                    leading = RunleafMenuChipLeading.Letter(title.first().uppercaseChar(), accent),
                    selected = selected == index + 1,
                    variant = RunleafMenuChipVariant.Choice,
                )
            }
        }
    }
}
