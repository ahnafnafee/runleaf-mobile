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
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafDialog
import dev.runleaf.mobile.ui.components.RunleafDialogNote
import dev.runleaf.mobile.ui.components.RunleafDialogNoteTone
import dev.runleaf.mobile.ui.components.RunleafDialogOption
import dev.runleaf.mobile.ui.components.RunleafDialogTextField

@Composable
fun DialogGalleryScreen(modifier: Modifier = Modifier) {
    var visible by rememberSaveable { mutableStateOf(false) }
    var showsSubtitle by rememberSaveable { mutableStateOf(true) }
    var showsTextField by rememberSaveable { mutableStateOf(false) }
    var optionsEnabled by rememberSaveable { mutableStateOf(true) }
    var destructivePrimary by rememberSaveable { mutableStateOf(true) }
    var showsNotes by rememberSaveable { mutableStateOf(false) }
    var draftTitle by rememberSaveable { mutableStateOf("Importing icons") }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Dialog",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunleafChoiceBadge(
                    label = "Subtitle",
                    selected = showsSubtitle,
                    onClick = { showsSubtitle = !showsSubtitle },
                )
                RunleafChoiceBadge(
                    label = "Text field",
                    selected = showsTextField,
                    onClick = { showsTextField = !showsTextField },
                )
                RunleafChoiceBadge(
                    label = "Options enabled",
                    selected = optionsEnabled,
                    onClick = { optionsEnabled = !optionsEnabled },
                )
                RunleafChoiceBadge(
                    label = "Notes",
                    selected = showsNotes && !showsTextField,
                    onClick = { showsNotes = !showsNotes },
                )
                RunleafChoiceBadge(
                    label = "Destructive",
                    selected = destructivePrimary && !showsTextField,
                    onClick = { destructivePrimary = !destructivePrimary },
                )
            }
        }

        RunleafButton(
            variant = RunleafButtonVariant.FullWidthText("Show dialog"),
            onClick = { visible = true },
        )
    }

    RunleafDialog(
        visible = visible,
        title = if (showsTextField) "Rename session" else "Clear all data?",
        subtitle =
            when {
                !showsSubtitle -> null
                showsTextField -> "Choose a short title for this session."
                else -> "This cannot be undone."
            },
        primaryOption =
            RunleafDialogOption(
                title = if (showsTextField) "Save" else "Clear",
                enabled = optionsEnabled,
                destructive = destructivePrimary && !showsTextField,
                onClick = { visible = false },
            ),
        secondaryOption =
            RunleafDialogOption(
                title = "Cancel",
                enabled = optionsEnabled,
                onClick = { visible = false },
            ),
        textField =
            if (showsTextField) {
                RunleafDialogTextField(
                    hint = "Title",
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    enabled = optionsEnabled,
                )
            } else {
                null
            },
        notes =
            if (showsNotes && !showsTextField) {
                dialogGalleryNotes
            } else {
                emptyList()
            },
        onDismissRequest = { visible = false },
    )
}

internal val dialogGalleryNotes =
    listOf(
        RunleafDialogNote("3 uncommitted changes will be lost.", RunleafDialogNoteTone.Warning),
        RunleafDialogNote("1 session uses this worktree. It stays on Home but can't run here again."),
    )
