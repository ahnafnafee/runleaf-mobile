package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.ui.components.RunleafPickerCard
import dev.runleaf.mobile.ui.components.RunleafPickerCardRow
import dev.runleaf.mobile.ui.components.RunleafPickerCardTile
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
fun PickerCardGalleryScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        PickerCardGalleryLocal()
        PickerCardGalleryNewWorktree()
        PickerCardGalleryNotGit()
    }
}

@Composable
internal fun PickerCardGalleryLocal() {
    RunleafPickerCard(
        caption = "Run session in",
        rows =
            listOf(
                pickerCardGalleryProject,
                RunleafPickerCardRow("Worktree", "Local", RunleafPickerCardTile.Icon(RunleafIcons.Terminal), onClick = {}),
            ),
        footnote = "/Users/example/project",
        footnoteIsPath = true,
    )
}

@Composable
internal fun PickerCardGalleryNewWorktree() {
    RunleafPickerCard(
        caption = "Run session in",
        rows =
            listOf(
                pickerCardGalleryProject,
                RunleafPickerCardRow(
                    "Worktree",
                    "New worktree",
                    RunleafPickerCardTile.Icon(RunleafIcons.Add, highlighted = true),
                    onClick = {},
                ),
                RunleafPickerCardRow(
                    "Starts from",
                    "main",
                    RunleafPickerCardTile.Icon(RunleafIcons.CallSplit),
                    monospaceValue = true,
                    onClick = {},
                ),
            ),
        footnote = "Created when you send",
        compact = true,
    )
}

@Composable
internal fun PickerCardGalleryNotGit() {
    RunleafPickerCard(
        caption = "Run session in",
        rows =
            listOf(
                pickerCardGalleryProject,
                RunleafPickerCardRow(
                    "Worktree",
                    "None · not a Git repo",
                    RunleafPickerCardTile.Icon(RunleafIcons.Folder),
                    enabled = false,
                ),
            ),
    )
}

private val pickerCardGalleryProject =
    RunleafPickerCardRow("Project", "opencode-mobile", RunleafPickerCardTile.Letter('O', LetterAccent.Cyan), onClick = {})
