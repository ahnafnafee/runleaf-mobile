package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.domain.command.ComposerShellCommand
import dev.runleaf.mobile.domain.featureflags.SessionComposerStyle
import dev.runleaf.mobile.ui.components.RunleafAttachmentPresentation
import dev.runleaf.mobile.ui.components.RunleafAttachmentVariant
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafSessionComposer
import dev.runleaf.mobile.ui.components.RunleafSessionComposerAction
import dev.runleaf.mobile.ui.components.RunleafSessionComposerNote
import dev.runleaf.mobile.ui.components.RunleafSessionComposerState
import dev.runleaf.mobile.ui.components.rememberRunleafSessionComposerFocus

private enum class SessionComposerGalleryScenario(
    val label: String,
) {
    Empty("Empty"),
    Prompt("Prompt"),
    SpeechModel("Mic, model 42%"),
    Mentions("Mentions"),
    Active("Active"),
    Attachments("Attachments"),
    Revert("Revert"),
    Shell("Shell"),
    SideQuestion("/btw"),
    CommandHint("Hint"),
    LimitNote("Limit"),
    ChildLockout("Child"),
    Permission("Permission"),
    PermissionEdit("Edit"),
    Queued("Queued"),
    SubagentPermission("Subagent"),
    Submitting("Submitting"),
    Error("Error"),
    DenyNote("Deny note"),
    Question("Question"),
    QuestionWizard("Wizard"),
    MultiSelect("Multi-select"),
    MultiSelectBounded("Up to 2"),
    Custom("Custom"),
    QuestionSubmitting("Q Submit"),
    QuestionError("Q Error"),
    SubagentQuestion("Q Subagent"),
}

internal const val MENTION_GALLERY_TEXT = "Ask @explore about this"
internal val MentionGalleryRanges = listOf(4 until 12)

private val SampleQuestionOptions =
    listOf(
        RunleafSessionComposerState.QuestionOption(
            label = "Minimal patch",
            description = "Touch only the failing path",
        ),
        RunleafSessionComposerState.QuestionOption(
            label = "Broader refactor",
            description = "Clean up nearby callers too",
        ),
        RunleafSessionComposerState.QuestionOption(
            label = "Investigate first",
            description = "Gather more evidence before changing code",
        ),
    )

@Composable
fun SessionComposerGalleryScreen(modifier: Modifier = Modifier) {
    var scenarioName by rememberSaveable { mutableStateOf(SessionComposerGalleryScenario.Empty.name) }
    var draftText by rememberSaveable { mutableStateOf("Summarize the current changes") }
    var mentionText by rememberSaveable { mutableStateOf(MENTION_GALLERY_TEXT) }
    var mentionsCleared by rememberSaveable { mutableStateOf(false) }
    var shellText by rememberSaveable { mutableStateOf("!git status") }
    var sideQuestionText by rememberSaveable { mutableStateOf("What did we change so far?") }
    var sideQuestionMode by rememberSaveable { mutableStateOf(true) }
    var lastAction by rememberSaveable { mutableStateOf("None") }
    val composerFocus = rememberRunleafSessionComposerFocus()
    var selectedLabels by rememberSaveable { mutableStateOf(listOf("Minimal patch")) }
    var customSelected by rememberSaveable { mutableStateOf(false) }
    var customText by rememberSaveable { mutableStateOf("") }
    var questionIndex by rememberSaveable { mutableIntStateOf(0) }
    var permissionNote by rememberSaveable { mutableStateOf<String?>(null) }
    var composerStyleName by rememberSaveable { mutableStateOf(SessionComposerStyle.OutlineFade.name) }
    val composerStyle =
        runCatching { SessionComposerStyle.valueOf(composerStyleName) }
            .getOrDefault(SessionComposerStyle.OutlineFade)
    val scenario =
        runCatching { SessionComposerGalleryScenario.valueOf(scenarioName) }
            .getOrDefault(SessionComposerGalleryScenario.Empty)
    val questionAnswered =
        if (customSelected) {
            customText.isNotBlank()
        } else {
            selectedLabels.isNotEmpty()
        }
    val state =
        when (scenario) {
            SessionComposerGalleryScenario.Empty -> promptState(text = "")
            SessionComposerGalleryScenario.Prompt -> promptState(text = draftText)
            SessionComposerGalleryScenario.SpeechModel ->
                promptState(text = "").copy(showDictationButton = true, dictationProgress = 0.42f)
            SessionComposerGalleryScenario.Mentions ->
                promptState(
                    text = mentionText,
                    mentionRanges = if (mentionsCleared) emptyList() else MentionGalleryRanges,
                )
            SessionComposerGalleryScenario.Active ->
                promptState(
                    text = draftText,
                    showStop = true,
                )
            SessionComposerGalleryScenario.Attachments ->
                promptState(
                    text = "",
                    attachments =
                        listOf(
                            RunleafAttachmentPresentation(
                                id = "pdf",
                                filename = "requirements.pdf",
                                variant = RunleafAttachmentVariant.Pdf,
                            ),
                            RunleafAttachmentPresentation(
                                id = "text",
                                filename = "notes.md",
                                variant = RunleafAttachmentVariant.Text,
                            ),
                        ),
                )
            SessionComposerGalleryScenario.Revert ->
                promptState(
                    text = "Add a dark mode toggle to Settings",
                    showPendingRevert = true,
                )
            SessionComposerGalleryScenario.Shell ->
                promptState(text = shellText, shellMode = ComposerShellCommand.isShellMode(shellText))
            SessionComposerGalleryScenario.SideQuestion ->
                promptState(text = sideQuestionText, showStop = true, sideQuestionMode = sideQuestionMode)
            // A command waiting for its argument, and a placeholder that asks for a reply.
            SessionComposerGalleryScenario.CommandHint ->
                promptState(text = "/goal ").copy(
                    sendEnabled = false,
                    argumentHint = "Describe what “done” looks like…",
                    placeholder = "Reply, then resume the goal…",
                )
            SessionComposerGalleryScenario.LimitNote ->
                promptState(text = "/goal " + "Keep the public API the same. ".repeat(12)).copy(
                    sendEnabled = false,
                    note = RunleafSessionComposerNote("4,312 / 4,000 characters · shorten the objective to send", isError = true),
                )
            SessionComposerGalleryScenario.ChildLockout ->
                RunleafSessionComposerState.ChildLockout(
                    selectedModelLabel = "Claude Sonnet 4",
                    selectedVariantLabel = "High",
                    showVariant = true,
                )
            SessionComposerGalleryScenario.Permission -> permissionState(note = permissionNote)
            SessionComposerGalleryScenario.PermissionEdit -> permissionState(edit = true, note = permissionNote)
            SessionComposerGalleryScenario.Queued -> permissionState(queueCount = 3, note = permissionNote, otherPendingInSessionCount = 2)
            SessionComposerGalleryScenario.SubagentPermission ->
                permissionState(
                    note = permissionNote,
                    queuePosition = 2,
                    queueCount = 3,
                    attribution =
                        RunleafSessionComposerState.RequestAttribution(
                            sessionId = "session-gallery-child",
                            letter = "G",
                            summary = "general · subagent wants to run: npm test",
                        ),
                )
            SessionComposerGalleryScenario.Submitting -> permissionState(submitting = true)
            SessionComposerGalleryScenario.Error ->
                permissionState(note = permissionNote, errorMessage = "The permission response failed. Try again.")
            SessionComposerGalleryScenario.DenyNote ->
                permissionState(
                    queueCount = 2,
                    note = permissionNote,
                    otherPendingInSessionCount = 1,
                )
            SessionComposerGalleryScenario.Question ->
                questionState(
                    questionIndex = 0,
                    questionCount = 1,
                    selectedLabels = selectedLabels,
                    customSelected = customSelected,
                    customText = customText,
                    submitEnabled = questionAnswered,
                )
            SessionComposerGalleryScenario.QuestionWizard ->
                questionState(
                    questionIndex = questionIndex,
                    questionCount = 2,
                    header = if (questionIndex == 0) "Approach" else "Tests",
                    question =
                        if (questionIndex == 0) {
                            "How should we implement this change?"
                        } else {
                            "Which tests should we prioritize?"
                        },
                    selectedLabels = selectedLabels,
                    customSelected = customSelected,
                    customText = customText,
                    backEnabled = questionIndex > 0,
                    nextEnabled = questionAnswered && questionIndex < 1,
                    submitEnabled = questionAnswered && questionIndex == 1,
                )
            SessionComposerGalleryScenario.MultiSelect ->
                questionState(
                    questionIndex = 0,
                    questionCount = 1,
                    multiple = true,
                    selectedLabels = selectedLabels,
                    customAllowed = false,
                    submitEnabled = selectedLabels.isNotEmpty(),
                )
            SessionComposerGalleryScenario.MultiSelectBounded ->
                questionState(
                    questionIndex = 0,
                    questionCount = 1,
                    multiple = true,
                    maxSelections = 2,
                    selectedLabels = selectedLabels.take(2),
                    customAllowed = false,
                    submitEnabled = selectedLabels.isNotEmpty(),
                )
            SessionComposerGalleryScenario.Custom ->
                questionState(
                    questionIndex = 0,
                    questionCount = 1,
                    selectedLabels = selectedLabels,
                    customSelected = true,
                    customText = customText.ifBlank { "Ship a focused fix tonight" },
                    submitEnabled = true,
                )
            SessionComposerGalleryScenario.QuestionSubmitting ->
                questionState(
                    questionIndex = 0,
                    questionCount = 1,
                    selectedLabels = listOf("Minimal patch"),
                    submitEnabled = true,
                    submitting = true,
                )
            SessionComposerGalleryScenario.QuestionError ->
                questionState(
                    questionIndex = 0,
                    questionCount = 1,
                    selectedLabels = listOf("Minimal patch"),
                    submitEnabled = true,
                    errorMessage = "The question response failed. Try again.",
                )
            SessionComposerGalleryScenario.SubagentQuestion ->
                questionState(
                    questionIndex = 0,
                    questionCount = 1,
                    selectedLabels = selectedLabels,
                    submitEnabled = questionAnswered,
                    requestPosition = 1,
                    requestCount = 2,
                    attribution =
                        RunleafSessionComposerState.RequestAttribution(
                            sessionId = "session-gallery-child",
                            letter = "E",
                            summary = "explore · subagent asks",
                        ),
                )
        }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("State", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SessionComposerGalleryScenario.entries.forEach { option ->
                    RunleafChoiceBadge(
                        label = option.label,
                        selected = option == scenario,
                        onClick = {
                            scenarioName = option.name
                            permissionNote =
                                if (option == SessionComposerGalleryScenario.DenyNote) "Run the tests first, then push." else null
                            when (option) {
                                SessionComposerGalleryScenario.MultiSelect -> {
                                    selectedLabels = listOf("Minimal patch", "Investigate first")
                                    customSelected = false
                                    customText = ""
                                }
                                SessionComposerGalleryScenario.Custom -> {
                                    selectedLabels = emptyList()
                                    customSelected = true
                                    customText = "Ship a focused fix tonight"
                                }
                                SessionComposerGalleryScenario.QuestionWizard -> {
                                    questionIndex = 0
                                    selectedLabels = listOf("Minimal patch")
                                    customSelected = false
                                    customText = ""
                                }
                                SessionComposerGalleryScenario.Question -> {
                                    selectedLabels = listOf("Minimal patch")
                                    customSelected = false
                                    customText = ""
                                }
                                else -> Unit
                            }
                        },
                    )
                }
            }
            Text("Style", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SessionComposerStyle.entries.forEach { option ->
                    RunleafChoiceBadge(
                        label = option.name,
                        selected = option == composerStyle,
                        onClick = { composerStyleName = option.name },
                    )
                }
            }
            Text(
                "Last action: $lastAction",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RunleafButton(
                    variant = RunleafButtonVariant.CompactText("Focus input"),
                    contrast = RunleafButtonContrast.Low,
                    enabled = composerFocus.canRequestFocus,
                    onClick = { composerFocus.requestFocus() },
                )
                Text(
                    if (composerFocus.isFocused) "Input focused" else "Input not focused",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        RunleafSessionComposer(
            state = state,
            focus = composerFocus,
            onAction = { action ->
                when (action) {
                    is RunleafSessionComposerAction.TextChanged ->
                        when (scenario) {
                            SessionComposerGalleryScenario.Mentions -> {
                                mentionText = action.text
                                mentionsCleared = true
                            }
                            SessionComposerGalleryScenario.Shell -> shellText = action.text
                            SessionComposerGalleryScenario.SideQuestion -> sideQuestionText = action.text
                            else -> draftText = action.text
                        }
                    RunleafSessionComposerAction.ExitShellMode -> shellText = ComposerShellCommand.exitShellMode(shellText)
                    RunleafSessionComposerAction.ExitSideQuestionMode -> sideQuestionMode = false
                    is RunleafSessionComposerAction.ToggleQuestionOption -> {
                        selectedLabels =
                            if (scenario == SessionComposerGalleryScenario.MultiSelect) {
                                if (action.label in selectedLabels) {
                                    selectedLabels - action.label
                                } else {
                                    selectedLabels + action.label
                                }
                            } else {
                                listOf(action.label)
                            }
                        customSelected = false
                    }
                    is RunleafSessionComposerAction.ToggleQuestionCustom -> {
                        customSelected = !customSelected
                        if (customSelected) {
                            selectedLabels = emptyList()
                        }
                    }
                    is RunleafSessionComposerAction.QuestionCustomTextChanged -> customText = action.text
                    is RunleafSessionComposerAction.OpenPermissionNote -> permissionNote = ""
                    is RunleafSessionComposerAction.PermissionNoteChanged -> permissionNote = action.text
                    is RunleafSessionComposerAction.CancelPermissionNote -> permissionNote = null
                    is RunleafSessionComposerAction.SendPermissionNote -> permissionNote = null
                    is RunleafSessionComposerAction.QuestionBack ->
                        questionIndex = (questionIndex - 1).coerceAtLeast(0)
                    is RunleafSessionComposerAction.QuestionNext ->
                        questionIndex = (questionIndex + 1).coerceAtMost(1)
                    else -> Unit
                }
                lastAction = action.label
            },
            style = composerStyle,
            // Docked applies the navigation bar inset inside its fill.
            modifier = if (composerStyle == SessionComposerStyle.Docked) Modifier else Modifier.navigationBarsPadding(),
        )
    }
}

// The sample-state builders below are shared with the debug Component Capture registry.
internal fun promptState(
    text: String,
    mentionRanges: List<IntRange> = emptyList(),
    attachments: List<RunleafAttachmentPresentation> = emptyList(),
    showPendingRevert: Boolean = false,
    showStop: Boolean = false,
    shellMode: Boolean = false,
    sideQuestionMode: Boolean = false,
) = RunleafSessionComposerState.Prompt(
    text = text,
    mentionRanges = mentionRanges,
    attachments = attachments,
    showPendingRevert = showPendingRevert,
    selectedModelLabel = "Claude Sonnet 4",
    selectedModeLabel = "Build",
    selectedVariantLabel = "Default",
    showVariant = true,
    sendEnabled =
        if (shellMode) ComposerShellCommand.command(text) != null else text.isNotBlank() || attachments.isNotEmpty(),
    attachEnabled = !shellMode && !sideQuestionMode,
    showStop = showStop,
    stopEnabled = showStop,
    shellMode = shellMode,
    sideQuestionMode = sideQuestionMode,
)

internal fun permissionState(
    queuePosition: Int = 1,
    queueCount: Int = 1,
    attribution: RunleafSessionComposerState.RequestAttribution? = null,
    submitting: Boolean = false,
    errorMessage: String? = null,
    edit: Boolean = false,
    note: String? = null,
    otherPendingInSessionCount: Int = 0,
) = RunleafSessionComposerState.Permission(
    requestId = "permission-gallery",
    sessionId = "session-gallery",
    permission = if (edit) "edit" else "bash",
    patterns = if (edit) listOf("README.md", "notes/todo.md") else listOf("git status --short", "git diff --stat"),
    files =
        if (edit) {
            listOf(
                RunleafSessionComposerState.PermissionFile("README.md", additions = 1, deletions = 1),
                RunleafSessionComposerState.PermissionFile("notes/todo.md", additions = 4, deletions = 0),
            )
        } else {
            emptyList()
        },
    alwaysPatterns = if (edit) listOf("*") else listOf("git status *", "git diff *"),
    queuePosition = queuePosition,
    queueCount = queueCount,
    attribution = attribution,
    submitting = submitting,
    errorMessage = errorMessage,
    note = note,
    otherPendingInSessionCount = otherPendingInSessionCount,
)

internal fun questionState(
    questionIndex: Int,
    questionCount: Int,
    header: String = "Approach",
    question: String = "How should we implement this change?",
    multiple: Boolean = false,
    maxSelections: Int? = null,
    customAllowed: Boolean = true,
    selectedLabels: List<String> = emptyList(),
    customText: String = "",
    customSelected: Boolean = false,
    backEnabled: Boolean = false,
    nextEnabled: Boolean = false,
    submitEnabled: Boolean = false,
    submitting: Boolean = false,
    errorMessage: String? = null,
    requestPosition: Int = 1,
    requestCount: Int = 1,
    attribution: RunleafSessionComposerState.RequestAttribution? = null,
) = RunleafSessionComposerState.Question(
    requestId = "question-gallery",
    sessionId = "session-gallery",
    questionIndex = questionIndex,
    questionCount = questionCount,
    header = header,
    question = question,
    options = SampleQuestionOptions,
    multiple = multiple,
    maxSelections = maxSelections,
    customAllowed = customAllowed,
    selectedLabels = selectedLabels,
    customText = customText,
    customSelected = customSelected,
    backEnabled = backEnabled,
    nextEnabled = nextEnabled,
    submitEnabled = submitEnabled,
    submitting = submitting,
    errorMessage = errorMessage,
    requestPosition = requestPosition,
    requestCount = requestCount,
    attribution = attribution,
)

private val RunleafSessionComposerAction.label: String
    get() =
        when (this) {
            is RunleafSessionComposerAction.TextChanged -> "Text changed"
            RunleafSessionComposerAction.SelectModel -> "Select model"
            RunleafSessionComposerAction.SelectMode -> "Select mode"
            RunleafSessionComposerAction.SelectVariant -> "Select variant"
            RunleafSessionComposerAction.Attach -> "Attach"
            RunleafSessionComposerAction.OpenCommands -> "Open commands"
            is RunleafSessionComposerAction.RemoveAttachment -> "Remove attachment"
            is RunleafSessionComposerAction.PasteContent -> "Paste attachment"
            RunleafSessionComposerAction.CancelRevert -> "Cancel revert"
            RunleafSessionComposerAction.ExitShellMode -> "Exit shell mode"
            RunleafSessionComposerAction.ExitSideQuestionMode -> "Exit side question mode"
            RunleafSessionComposerAction.Send -> "Send"
            RunleafSessionComposerAction.ToggleFollowUp -> "Toggle follow-up"
            RunleafSessionComposerAction.Stop -> "Stop"
            is RunleafSessionComposerAction.AllowPermissionOnce -> "Allow once"
            is RunleafSessionComposerAction.DenyPermission -> "Deny"
            is RunleafSessionComposerAction.AlwaysAllowPermission -> "Always"
            is RunleafSessionComposerAction.OpenPermissionNote -> "Deny with a note"
            is RunleafSessionComposerAction.PermissionNoteChanged -> "Note changed"
            is RunleafSessionComposerAction.CancelPermissionNote -> "Cancel note"
            is RunleafSessionComposerAction.SendPermissionNote -> "Send note"
            is RunleafSessionComposerAction.HidePermission -> "Hide permission"
            is RunleafSessionComposerAction.HideQuestion -> "Hide question"
            is RunleafSessionComposerAction.PageRequest -> if (delta < 0) "Previous request" else "Next request"
            is RunleafSessionComposerAction.OpenRequestSession -> "Open subagent session"
            is RunleafSessionComposerAction.ToggleQuestionOption -> "Toggle option"
            is RunleafSessionComposerAction.ToggleQuestionCustom -> "Toggle custom"
            is RunleafSessionComposerAction.QuestionCustomTextChanged -> "Custom text changed"
            is RunleafSessionComposerAction.QuestionBack -> "Back"
            is RunleafSessionComposerAction.QuestionNext -> "Next"
            is RunleafSessionComposerAction.SubmitQuestion -> "Submit"
            is RunleafSessionComposerAction.DismissQuestion -> "Dismiss"
            RunleafSessionComposerAction.BackToMainSession -> "Back to main session"
            RunleafSessionComposerAction.BeginDictation -> "Dictate"
            RunleafSessionComposerAction.DictationCancelRecording -> "Cancel recording"
            RunleafSessionComposerAction.DictationDone -> "Done"
            RunleafSessionComposerAction.DictationDiscard -> "Discard dictation"
            RunleafSessionComposerAction.DictationClearSelection -> "Clear selection"
            RunleafSessionComposerAction.DictationRecordMore -> "Record more"
            RunleafSessionComposerAction.DictationRerecord -> "Re-record"
            RunleafSessionComposerAction.DictationInsert -> "Insert"
            is RunleafSessionComposerAction.DictationSelect -> "Select recording"
            RunleafSessionComposerAction.DictationDelete -> "Delete recording"
            RunleafSessionComposerAction.DictationClear -> "Clear"
            RunleafSessionComposerAction.DictationCancel -> "Close dictation"
            RunleafSessionComposerAction.DictationOpenSettings -> "Open Settings"
            RunleafSessionComposerAction.DictationDownload -> "Download"
            RunleafSessionComposerAction.DictationRetry -> "Retry"
        }
