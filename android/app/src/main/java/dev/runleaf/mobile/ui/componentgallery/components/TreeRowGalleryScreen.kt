package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import dev.runleaf.mobile.ui.components.RunleafTreeRow
import dev.runleaf.mobile.ui.components.RunleafTreeRowDisclosure
import dev.runleaf.mobile.ui.components.RunleafTreeRowIcon
import dev.runleaf.mobile.ui.components.RunleafTreeRowState
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
fun TreeRowGalleryScreen(modifier: Modifier = Modifier) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    var selected by rememberSaveable { mutableStateOf("src/main.kt") }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Interactive, file-type icons", style = MaterialTheme.typography.titleMedium)
        Column {
            RunleafTreeRow(
                title = "src",
                icon = RunleafTreeRowIcon.FileType("src"),
                disclosure = if (expanded) RunleafTreeRowDisclosure.Expanded else RunleafTreeRowDisclosure.Collapsed,
                onClick = { expanded = !expanded },
            )
            if (expanded) {
                listOf("src/main.kt", "src/Util.kt").forEach { path ->
                    RunleafTreeRow(
                        title = path.substringAfterLast('/'),
                        icon = RunleafTreeRowIcon.FileType(path),
                        depth = 1,
                        state = if (selected == path) RunleafTreeRowState.Selected else RunleafTreeRowState.Normal,
                        onClick = { selected = path },
                    )
                }
            }
        }
        Text("States, generic icons", style = MaterialTheme.typography.titleMedium)
        Column {
            RunleafTreeRow(title = "README.md", icon = RunleafIcons.Description)
            RunleafTreeRow(title = "Selected.kt", icon = RunleafIcons.Description, state = RunleafTreeRowState.Selected)
            RunleafTreeRow(
                title = "node_modules",
                icon = RunleafIcons.Folder,
                disclosure = RunleafTreeRowDisclosure.Collapsed,
                state = RunleafTreeRowState.Dimmed,
                tag = "ignored",
            )
            RunleafTreeRow(
                title = "docs",
                icon = RunleafIcons.Folder,
                disclosure = RunleafTreeRowDisclosure.Expanded,
                state = RunleafTreeRowState.Loading,
            )
            RunleafTreeRow(title = "Button.kt", icon = RunleafIcons.Description, subtitle = "ui/components")
        }
    }
}
