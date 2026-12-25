package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.runleaf.mobile.theme.RunleafTheme

private val DialogCornerRadius = RoundedCornerShape(16.dp)
private val DialogMaxWidth = 360.dp
private val DialogPaddingHorizontal = 20.dp
private val DialogPaddingVertical = 20.dp
private val DialogContentSpacing = 16.dp
private val DialogTitleSubtitleSpacing = 8.dp
private val DialogOptionSpacing = 8.dp

data class RunleafDialogOption(
    val title: String,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

enum class RunleafDialogNoteTone {
    /** What else happens, such as sessions that stay. */
    Info,

    /** What is lost, such as uncommitted changes. */
    Warning,
}

/** A callout under the subtitle of a confirmation. */
data class RunleafDialogNote(
    val text: String,
    val tone: RunleafDialogNoteTone = RunleafDialogNoteTone.Info,
)

data class RunleafDialogTextField(
    val value: String,
    val onValueChange: (String) -> Unit,
    val hint: String = "",
    val accessibilityLabel: String? = null,
    val kind: RunleafTextInputKind = RunleafTextInputKind.Text,
    val enabled: Boolean = true,
    val errorMessage: String? = null,
)

@Composable
fun RunleafDialog(
    visible: Boolean,
    title: String,
    primaryOption: RunleafDialogOption,
    secondaryOption: RunleafDialogOption,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    textField: RunleafDialogTextField? = null,
    notes: List<RunleafDialogNote> = emptyList(),
) {
    if (!visible) return

    Dialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = true,
                usePlatformDefaultWidth = false,
            ),
    ) {
        Surface(
            modifier =
                modifier
                    .widthIn(max = DialogMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .imePadding(),
            shape = DialogCornerRadius,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = DialogPaddingHorizontal,
                            vertical = DialogPaddingVertical,
                        ),
                verticalArrangement = Arrangement.spacedBy(DialogContentSpacing),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(DialogTitleSubtitleSpacing),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (notes.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(DialogOptionSpacing),
                    ) {
                        notes.forEach { note ->
                            RunleafInlineNotice(
                                message = note.text,
                                tone =
                                    when (note.tone) {
                                        RunleafDialogNoteTone.Info -> RunleafInlineNoticeTone.Neutral
                                        RunleafDialogNoteTone.Warning -> RunleafInlineNoticeTone.Error
                                    },
                                variant = RunleafInlineNoticeVariant.Banner,
                            )
                        }
                    }
                }

                if (textField != null) {
                    RunleafTextInput(
                        value = textField.value,
                        onValueChange = textField.onValueChange,
                        hint = textField.hint,
                        accessibilityLabel = textField.accessibilityLabel,
                        kind = textField.kind,
                        enabled = textField.enabled,
                        errorMessage = textField.errorMessage,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DialogOptionSpacing),
                ) {
                    RunleafButton(
                        variant = RunleafButtonVariant.FullWidthText(secondaryOption.title),
                        onClick = secondaryOption.onClick,
                        enabled = secondaryOption.enabled,
                        contrast = RunleafButtonContrast.Low,
                        modifier = Modifier.weight(1f),
                    )
                    RunleafButton(
                        variant = RunleafButtonVariant.FullWidthText(primaryOption.title),
                        onClick = primaryOption.onClick,
                        enabled = primaryOption.enabled,
                        contrast =
                            if (primaryOption.destructive) {
                                RunleafButtonContrast.Destructive
                            } else {
                                RunleafButtonContrast.High
                            },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafDialogConfirmationPreview() {
    RunleafTheme {
        RunleafDialog(
            visible = true,
            title = "Clear all data?",
            subtitle = "This cannot be undone.",
            primaryOption =
                RunleafDialogOption(
                    title = "Clear",
                    onClick = {},
                ),
            secondaryOption =
                RunleafDialogOption(
                    title = "Cancel",
                    onClick = {},
                ),
            onDismissRequest = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafDialogNotesPreview() {
    RunleafTheme {
        RunleafDialog(
            visible = true,
            title = "Remove worktree?",
            subtitle = "Deletes the folder on the server.",
            notes =
                listOf(
                    RunleafDialogNote("3 uncommitted changes will be lost.", RunleafDialogNoteTone.Warning),
                    RunleafDialogNote("1 session uses this worktree. It stays on Home but can't run here again."),
                ),
            primaryOption = RunleafDialogOption(title = "Remove anyway", destructive = true, onClick = {}),
            secondaryOption = RunleafDialogOption(title = "Cancel", onClick = {}),
            onDismissRequest = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafDialogFormPreview() {
    RunleafTheme {
        RunleafDialog(
            visible = true,
            title = "Rename session",
            primaryOption =
                RunleafDialogOption(
                    title = "Save",
                    onClick = {},
                ),
            secondaryOption =
                RunleafDialogOption(
                    title = "Cancel",
                    onClick = {},
                ),
            textField =
                RunleafDialogTextField(
                    hint = "Title",
                    value = "Importing icons",
                    onValueChange = {},
                ),
            onDismissRequest = {},
        )
    }
}
