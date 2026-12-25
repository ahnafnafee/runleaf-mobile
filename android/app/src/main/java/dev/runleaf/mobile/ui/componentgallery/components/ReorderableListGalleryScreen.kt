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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafReorderableList
import dev.runleaf.mobile.ui.components.ReorderableListMath
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.icons.RunleafIcons

internal data class ReorderableGalleryProject(
    val id: String,
    val title: String,
    val path: String,
    val accent: LetterAccent,
) {
    val isAll: Boolean get() = id == "all"
}

@Composable
fun ReorderableListGalleryScreen(modifier: Modifier = Modifier) {
    var reorderEnabled by rememberSaveable { mutableStateOf(true) }
    var contextActionEnabled by rememberSaveable { mutableStateOf(true) }
    var lastEvent by rememberSaveable { mutableStateOf("Long-press a project row, then drag.") }
    var items by remember {
        mutableStateOf(
            reorderableGalleryProjects,
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Behavior", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunleafChoiceBadge(
                    label = "Reorder",
                    selected = reorderEnabled,
                    onClick = { reorderEnabled = !reorderEnabled },
                )
                RunleafChoiceBadge(
                    label = "Context action",
                    selected = contextActionEnabled,
                    onClick = { contextActionEnabled = !contextActionEnabled },
                )
            }
        }

        Text(lastEvent, style = MaterialTheme.typography.labelMedium)

        RunleafReorderableList(
            items = items,
            key = { it.id },
            onSelect = { lastEvent = "Selected ${it.title}." },
            canMove = { !it.isAll },
            onMove =
                if (reorderEnabled) {
                    { from, to ->
                        items = ReorderableListMath.move(items, from, to)
                        lastEvent = "Moved row $from to $to."
                    }
                } else {
                    null
                },
            onContextAction =
                if (contextActionEnabled) {
                    { lastEvent = "Context action on ${it.title}." }
                } else {
                    null
                },
            supportsContextAction = { !it.isAll },
        ) { item ->
            RunleafListItem(
                title = item.title,
                subtitle = item.path,
                subtitleReadsLeftToRight = !item.isAll,
                startDecorator =
                    if (item.isAll) {
                        StartDecorator.IconCircle(RunleafIcons.Widgets, null)
                    } else {
                        StartDecorator.Letter(item.title.first(), item.accent)
                    },
            )
        }
    }
}

internal val reorderableGalleryProjects =
    listOf(
        ReorderableGalleryProject("all", "All projects", "4 projects", LetterAccent.Violet),
        ReorderableGalleryProject(
            "/Users/example/Projects/opencode-mobile",
            "opencode-mobile",
            "~/Projects/opencode-mobile",
            LetterAccent.Violet,
        ),
        ReorderableGalleryProject("/Users/example/Projects/playground", "playground", "~/Projects/playground", LetterAccent.Cyan),
        ReorderableGalleryProject("/Users/example/Projects/website", "website", "~/Projects/website", LetterAccent.Amber),
        ReorderableGalleryProject("/Users/example/Projects/docs", "docs", "~/Projects/docs", LetterAccent.Blue),
    )
