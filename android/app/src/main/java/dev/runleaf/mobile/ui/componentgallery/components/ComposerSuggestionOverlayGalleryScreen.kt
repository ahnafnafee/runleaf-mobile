package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafComposerSuggestionItem
import dev.runleaf.mobile.ui.components.RunleafComposerSuggestionLeadingIcon
import dev.runleaf.mobile.ui.components.RunleafComposerSuggestionOverlay
import dev.runleaf.mobile.ui.icons.RunleafFileIconKind
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
fun ComposerSuggestionOverlayGalleryScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Populated",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RunleafComposerSuggestionOverlay(
            items = composerSuggestionGalleryCommands,
            onSelect = {},
        )

        Text(
            text = "Mentions",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RunleafComposerSuggestionOverlay(
            items = composerSuggestionGalleryMentions,
            onSelect = {},
        )

        Text(
            text = "Empty",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RunleafComposerSuggestionOverlay(
            items = emptyList(),
            onSelect = {},
            emptyMessage = "No commands",
        )
    }
}

internal val composerSuggestionGalleryCommands: List<RunleafComposerSuggestionItem> =
    (1..8).map { index ->
        RunleafComposerSuggestionItem(
            id = "cmd-$index",
            title = "/command-$index",
            subtitle = "Description $index",
            badge =
                when {
                    index % 3 == 0 -> "skill"
                    index % 2 == 0 -> "mcp"
                    else -> null
                },
        )
    }

internal val composerSuggestionGalleryMentions: List<RunleafComposerSuggestionItem> =
    listOf(
        RunleafComposerSuggestionItem(
            id = "build",
            title = "@build",
            subtitle = "Default agent",
            leadingIcon = RunleafComposerSuggestionLeadingIcon.Icon(RunleafIcons.Agent),
        ),
    ) +
        listOf("Package.swift", "app/build.gradle", "src/main.kt", "web/App.tsx", "README.md", "src").map { path ->
            RunleafComposerSuggestionItem(
                id = "file:$path",
                title = path,
                subtitle = "File",
                leadingIcon =
                    RunleafComposerSuggestionLeadingIcon.File(
                        path = path,
                        kind = if ('.' in path) RunleafFileIconKind.File else RunleafFileIconKind.Directory,
                    ),
            )
        }
