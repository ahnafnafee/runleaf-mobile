package dev.runleaf.mobile.ui.feedback

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.diagnostic.DiagnosticLogExportWindow
import dev.runleaf.mobile.domain.feedback.FeedbackKind
import dev.runleaf.mobile.domain.feedback.FeedbackReport
import dev.runleaf.mobile.domain.feedback.FeedbackScreen
import dev.runleaf.mobile.domain.feedback.FeedbackSharePayload
import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.domain.text.resolve
import dev.runleaf.mobile.platform.ExternalTarget
import dev.runleaf.mobile.platform.LocalExternalOpener
import dev.runleaf.mobile.platform.rememberGuardedLauncher
import dev.runleaf.mobile.theme.CodeTextStyle
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.ComposerDictationUiState
import dev.runleaf.mobile.ui.components.DictationNotice
import dev.runleaf.mobile.ui.components.RunleafAnchoredOverflowHost
import dev.runleaf.mobile.ui.components.RunleafAttachmentChip
import dev.runleaf.mobile.ui.components.RunleafAttachmentPresentation
import dev.runleaf.mobile.ui.components.RunleafAttachmentVariant
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeaderAction
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeight
import dev.runleaf.mobile.ui.components.RunleafBottomSheetKeyboard
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafDictationActionRow
import dev.runleaf.mobile.ui.components.RunleafDictationCard
import dev.runleaf.mobile.ui.components.RunleafDictationCardActions
import dev.runleaf.mobile.ui.components.RunleafDictationNoticeRow
import dev.runleaf.mobile.ui.components.RunleafDictationUnavailableReason
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeAction
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeTone
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeVariant
import dev.runleaf.mobile.ui.components.RunleafLayout
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntry
import dev.runleaf.mobile.ui.components.RunleafTextInput
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.sessionchat.dictation.ComposerSpeechModelsViewModel
import dev.runleaf.mobile.ui.sessionchat.dictation.DictationModelDownloader
import dev.runleaf.mobile.ui.sessionchat.dictation.DictationSessionEffects
import dev.runleaf.mobile.ui.sessionchat.dictation.DictationSupport
import dev.runleaf.mobile.ui.sessionchat.dictation.EngineComposerDictationSession
import dev.runleaf.mobile.ui.sessionchat.dictation.SystemComposerDictationSession
import dev.runleaf.mobile.ui.sessionchat.dictation.cardPhase
import dev.runleaf.mobile.ui.sessionchat.dictation.dictationLanguageLabel
import dev.runleaf.mobile.ui.sessionchat.dictation.hasRecordAudioPermission
import dev.runleaf.mobile.ui.sessionchat.dictation.probeDictationSupport
import dev.runleaf.mobile.ui.sessionchat.dictation.rememberDictationElapsedSeconds
import dev.runleaf.mobile.ui.text.ResourcesUiTextLookup
import dev.runleaf.mobile.ui.text.resolve
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** Opens the feedback sheet. Hoist with [rememberFeedbackSheetState] next to the entry point. */
@Stable
class FeedbackSheetState {
    internal var visible by mutableStateOf(false)
    internal var openRequests by mutableIntStateOf(0)

    fun open() {
        openRequests += 1
    }
}

@Composable
fun rememberFeedbackSheetState(): FeedbackSheetState = remember { FeedbackSheetState() }

/**
 * Report a problem sheet (#721). With [captureScreen], the window is captured before the
 * sheet opens: the sheet is an overlay on the decor view and would cover the screenshot.
 */
@Composable
fun FeedbackSheet(
    sheetState: FeedbackSheetState,
    screen: FeedbackScreen,
    captureScreen: Boolean,
    viewModel: FeedbackViewModel = hiltViewModel(key = "feedback"),
) {
    val context = LocalContext.current
    val externalOpener = LocalExternalOpener.current
    val shareChooserTitle = stringResource(R.string.feedback_share_chooser_title)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(sheetState.openRequests) {
        if (sheetState.openRequests == 0) return@LaunchedEffect
        val capture =
            if (captureScreen) {
                // Let the overflow menu's dismissal settle so it is not in the capture.
                withFrameNanos { }
                withFrameNanos { }
                context.findActivity()?.let { FeedbackScreenCapture.capture(it) }
            } else {
                null
            }
        viewModel.open(screen, capture)
        sheetState.visible = true
    }

    LaunchedEffect(state.pendingShare) {
        val payload = state.pendingShare ?: return@LaunchedEffect
        // Consume last: it changes this effect's key and would cancel the file writes.
        runCatching { shareIntent(context, payload) }.onSuccess { externalOpener.open(ExternalTarget.Share(it, shareChooserTitle)) }
        viewModel.consumeShare()
    }

    val photoPicker =
        rememberGuardedLauncher(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                coroutineScope.launch { FeedbackPhotoImport.load(context, uri)?.let(viewModel::attachScreenshot) }
            }
        }

    val dictation = rememberFeedbackDictation(viewModel, state.dictation, active = sheetState.visible)

    fun dismiss() {
        sheetState.visible = false
        viewModel.dismiss()
    }

    val page = if (state.status is FeedbackSendStatus.Sent) null else state.page
    val dictationCard = if (state.dictationTakesOverCompose) state.dictation else null
    val dictationActions =
        RunleafDictationCardActions(
            onCancelRecording = viewModel.dictation::cancelRecording,
            onDone = viewModel.dictation::done,
            onDiscard = viewModel.dictation::discard,
            onClearSelection = viewModel.dictation::clearSelection,
            onRecordMore = dictation.begin,
            onRerecord = dictation.begin,
            onInsert = viewModel.dictation::insert,
            onSelect = viewModel.dictation::select,
            onDelete = viewModel.dictation::deleteSelected,
            onClear = viewModel.dictation::clear,
            onCancel = viewModel.dictation::cancel,
            onOpenSettings = { externalOpener.open(ExternalTarget.AppSettings) },
            onDownload = dictation.download,
            onRetry = dictation.retry,
        )
    RunleafBottomSheet(
        visible = sheetState.visible,
        title = state.sheetTitle.resolve(),
        onDismissRequest = {
            if (page == FeedbackPage.HideParts || page == FeedbackPage.LogPreview) {
                viewModel.closePage()
            } else {
                dismiss()
            }
        },
        headerLeadingAction =
            if (page == FeedbackPage.HideParts || page == FeedbackPage.LogPreview) {
                RunleafBottomSheetHeaderAction(
                    RunleafIcons.ArrowBack,
                    stringResource(R.string.top_bar_back),
                    viewModel::closePage,
                )
            } else {
                null
            },
        height = RunleafBottomSheetHeight.Half,
        keyboard = if (page == FeedbackPage.Compose) RunleafBottomSheetKeyboard.Expand else RunleafBottomSheetKeyboard.Dismiss,
        pinnedTop = {
            when (page) {
                FeedbackPage.Compose ->
                    if (!state.dictationTakesOverCompose) {
                        KindSwitch(state.kind, viewModel::setKind)
                    }
                FeedbackPage.LogPreview -> LogWindowSwitch(state.logWindow, viewModel::setLogWindow)
                FeedbackPage.HideParts, null -> Unit
            }
        },
        pinnedBottom =
            if (dictationCard != null) {
                {
                    FeedbackDictationNotice(state.dictationNotice, viewModel)
                    // Pinned so a long transcript never scrolls Insert out of reach.
                    RunleafDictationActionRow(state = dictationCard, actions = dictationActions)
                }
            } else {
                {
                    if (page == FeedbackPage.Compose) FeedbackDictationNotice(state.dictationNotice, viewModel)
                    when (page) {
                        FeedbackPage.Compose ->
                            FeedbackActions(
                                state = state,
                                showsMic = dictation.showsMic,
                                onAddScreenshot = {
                                    if (state.addScreenshotPicksPhoto) {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    } else {
                                        viewModel.addCapturedScreenshot()
                                    }
                                },
                                onAddLogs = { viewModel.setIncludeLogs(true) },
                                onDictate = dictation.begin,
                                onSend = viewModel::send,
                            )
                        FeedbackPage.HideParts ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                RunleafButton(
                                    variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.feedback_undo)),
                                    contrast = RunleafButtonContrast.Low,
                                    enabled = state.screenshot?.hiddenRects?.isNotEmpty() == true,
                                    onClick = viewModel::undoHiddenArea,
                                    modifier = Modifier.weight(1f),
                                )
                                RunleafButton(
                                    variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.feedback_done)),
                                    onClick = viewModel::closePage,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        FeedbackPage.LogPreview -> Unit
                        null ->
                            FeedbackSentActions(
                                issue = (state.status as? FeedbackSendStatus.Sent)?.issue ?: FeedbackIssueState.Posting,
                                onDone = ::dismiss,
                                onOpenLink = { externalOpener.open(ExternalTarget.Web(it), offerCopy = false) },
                            )
                    }
                }
            },
    ) {
        AnimatedContent(
            targetState = dictationCard,
            transitionSpec = {
                fadeIn(tween(durationMillis = 240)) togetherWith fadeOut(tween(durationMillis = 160))
            },
            contentKey = { it != null },
            label = DICTATION_MORPH_ANIMATION_LABEL,
        ) { card ->
            if (card != null) {
                FeedbackDictation(
                    state = card,
                    elapsedSeconds = dictation.elapsedSeconds,
                    actions = dictationActions,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = RunleafLayout.SheetContentHorizontalInset)
                            .padding(top = 8.dp, bottom = 12.dp),
                )
            } else {
                when (page) {
                    FeedbackPage.Compose ->
                        ComposeBody(
                            state = state,
                            viewModel = viewModel,
                            onOpenGitHub = { externalOpener.open(ExternalTarget.Web(viewModel.gitHubIssueFormUrl())) },
                        )
                    FeedbackPage.HideParts -> HidePartsBody(state, viewModel)
                    FeedbackPage.LogPreview -> LogPreviewBody(state)
                    null ->
                        (state.status as? FeedbackSendStatus.Sent)?.let { sent ->
                            FeedbackSentBody(
                                kind = state.kind,
                                status = sent,
                                onOpenLink = { externalOpener.open(ExternalTarget.Web(it), offerCopy = false) },
                                onCopyLink = { copyFeedbackLink(context, it) },
                            )
                        }
                }
            }
        }
    }
}

@Composable
private fun KindSwitch(
    kind: FeedbackKind,
    onKindChange: (FeedbackKind) -> Unit,
) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FeedbackKind.entries.forEach { value ->
            RunleafChoiceBadge(
                label = stringResource(value.badgeLabelRes()),
                selected = kind == value,
                onClick = { onKindChange(value) },
            )
        }
    }
}

@Composable
private fun LogWindowSwitch(
    window: DiagnosticLogExportWindow,
    onWindowChange: (DiagnosticLogExportWindow) -> Unit,
) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DiagnosticLogExportWindow.entries.forEach { value ->
            RunleafChoiceBadge(
                label = pluralStringResource(R.plurals.feedback_log_window_minutes, value.minutes, value.minutes),
                selected = window == value,
                onClick = { onWindowChange(value) },
            )
        }
    }
}

@Composable
private fun ComposeBody(
    state: FeedbackUiState,
    viewModel: FeedbackViewModel,
    onOpenGitHub: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        state.status.errorNotice(onTryAgain = viewModel::send, onShareInstead = viewModel::shareInstead)?.let { notice ->
            RunleafInlineNotice(
                message = notice.first,
                tone = RunleafInlineNoticeTone.Error,
                variant = RunleafInlineNoticeVariant.Banner,
                action = notice.second,
            )
        }
        // While sending, the draft is frozen: what's on screen is what gets uploaded.
        val editable = state.status != FeedbackSendStatus.Sending
        // First in the body: the sheet opens at half height, where a banner under the
        // privacy note would sit below the fold.
        if (editable) {
            RunleafInlineNotice(
                message = stringResource(R.string.feedback_github_prompt),
                variant = RunleafInlineNoticeVariant.Banner,
                action = RunleafInlineNoticeAction(stringResource(R.string.feedback_github_open), onOpenGitHub),
            )
        }
        if (state.screenshot != null || state.includeLogs) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.screenshot?.let { shot ->
                    val hidden = shot.hiddenRects.size
                    RunleafAttachmentChip(
                        attachment =
                            RunleafAttachmentPresentation(
                                id = "screenshot",
                                filename =
                                    if (hidden == 0) {
                                        stringResource(R.string.feedback_attachment_screenshot)
                                    } else {
                                        pluralStringResource(R.plurals.feedback_attachment_screenshot_hidden, hidden, hidden)
                                    },
                                variant = RunleafAttachmentVariant.Image,
                                imageBytes = shot.jpeg,
                            ),
                        onRemove = { viewModel.removeScreenshot() },
                        onClick = viewModel::openHideParts,
                        onClickLabel = stringResource(R.string.feedback_title_hide_parts),
                        enabled = editable,
                    )
                }
                if (state.includeLogs) {
                    RunleafAttachmentChip(
                        attachment =
                            RunleafAttachmentPresentation(
                                id = "logs",
                                filename =
                                    pluralStringResource(
                                        R.plurals.feedback_attachment_logs_minutes,
                                        state.logWindow.minutes,
                                        state.logWindow.minutes,
                                    ),
                                variant = RunleafAttachmentVariant.Text,
                            ),
                        onRemove = { viewModel.setIncludeLogs(false) },
                        onClick = viewModel::openLogPreview,
                        onClickLabel = stringResource(R.string.feedback_title_log_preview),
                        enabled = editable,
                    )
                }
            }
        }
        RunleafTextInput(
            value = state.message,
            onValueChange = viewModel::updateMessage,
            hint = state.placeholder.resolve(),
            enabled = editable,
            minLines = FEEDBACK_MESSAGE_MIN_LINES,
            maxLines = FEEDBACK_MESSAGE_MAX_LINES,
            maxLength = FeedbackReport.MAX_MESSAGE_LENGTH,
        )
        Text(
            text = stringResource(R.string.feedback_privacy_note),
            style = MaterialTheme.typography.bodySmall,
            color = openCodeColor("text-weak"),
        )
    }
}

private const val DICTATION_MORPH_ANIMATION_LABEL = "feedback-dictation-morph"
private const val FEEDBACK_MESSAGE_MIN_LINES = 4
private const val FEEDBACK_MESSAGE_MAX_LINES = 8

/** Add attachment and dictation on the left, Send on the right. */
@Composable
private fun FeedbackActions(
    state: FeedbackUiState,
    showsMic: Boolean,
    onAddScreenshot: () -> Unit,
    onAddLogs: () -> Unit,
    onDictate: () -> Unit,
    onSend: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val sending = state.status == FeedbackSendStatus.Sending
    var addMenuOpen by remember { mutableStateOf(false) }
    val sendingLabel = stringResource(R.string.feedback_sending)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RunleafAnchoredOverflowHost(
            expanded = addMenuOpen,
            onDismissRequest = { addMenuOpen = false },
            entries =
                listOf(
                    RunleafOverflowMenuEntry(
                        title = stringResource(R.string.feedback_attachment_screenshot),
                        icon = null,
                        onClick = onAddScreenshot,
                        enabled = state.screenshot == null,
                    ),
                    RunleafOverflowMenuEntry(
                        title = stringResource(R.string.feedback_attachment_logs),
                        icon = null,
                        onClick = onAddLogs,
                        enabled = !state.includeLogs,
                    ),
                ),
        ) {
            RunleafButton(
                variant = RunleafButtonVariant.IconCircle(RunleafIcons.Add, stringResource(R.string.feedback_add_attachment)),
                contrast = RunleafButtonContrast.Low,
                enabled = !sending && (state.screenshot == null || !state.includeLogs),
                onClick = { addMenuOpen = true },
            )
        }
        if (showsMic) {
            RunleafButton(
                variant = RunleafButtonVariant.IconCircle(RunleafIcons.Mic, stringResource(R.string.feedback_dictate)),
                contrast = RunleafButtonContrast.Low,
                enabled = !sending,
                onClick = onDictate,
            )
        }
        Spacer(Modifier.weight(1f))
        if (sending) {
            Box(
                modifier = Modifier.size(40.dp).semantics { contentDescription = sendingLabel },
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = openCodeColor("icon-strong-base"),
                )
            }
        } else {
            RunleafButton(
                variant = RunleafButtonVariant.IconCircle(RunleafIcons.ArrowUpward, stringResource(R.string.feedback_send)),
                contrast = RunleafButtonContrast.Accent,
                enabled = state.canSend,
                onClick = {
                    focusManager.clearFocus()
                    onSend()
                },
            )
        }
    }
}

/** The Dictation Card replaces the compose form, so listening is the sheet rather than a second popup. */
@Composable
private fun FeedbackDictation(
    state: ComposerDictationUiState,
    elapsedSeconds: Long,
    actions: RunleafDictationCardActions,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { focusManager.clearFocus() }
    RunleafDictationCard(state = state, elapsedSeconds = elapsedSeconds, actions = actions, modifier = modifier, showsActions = false)
}

/** The sheet has no snackbar, so a dictation notice sits above the actions and dismisses itself. */
@Composable
private fun FeedbackDictationNotice(
    notice: DictationNotice?,
    viewModel: FeedbackViewModel,
) {
    if (notice == null) return
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(notice.id) {
        val timeout =
            accessibility?.calculateRecommendedTimeoutMillis(
                DICTATION_NOTICE_MS,
                containsIcons = false,
                containsText = true,
                containsControls = notice.canUndo,
            ) ?: DICTATION_NOTICE_MS
        delay(timeout)
        viewModel.dictation.dismissNotice()
    }
    RunleafDictationNoticeRow(
        notice = notice,
        onUndo = viewModel.dictation::undo,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

private const val DICTATION_NOTICE_MS = 4_000L

@Composable
private fun HidePartsBody(
    state: FeedbackUiState,
    viewModel: FeedbackViewModel,
) {
    val screenshot = state.screenshot ?: return
    val bitmap =
        remember(screenshot.jpeg) {
            BitmapFactory.decodeByteArray(screenshot.jpeg, 0, screenshot.jpeg.size)?.asImageBitmap()
        } ?: return
    val hidden = screenshot.hiddenRects.size
    val imageLabel = pluralStringResource(R.plurals.feedback_hide_parts_image_hidden, hidden, hidden)
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.feedback_hide_parts_instructions),
            style = MaterialTheme.typography.bodyMedium,
            color = openCodeColor("text-base"),
        )
        Box(
            modifier =
                Modifier
                    .widthIn(max = 280.dp)
                    .fillMaxWidth()
                    .aspectRatio(bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1))
                    .clip(RunleafSmallShape)
                    .semantics { contentDescription = imageLabel }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            viewModel.hideArea(offset.x / size.width, offset.y / size.height)
                        }
                    },
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize(),
            )
            Canvas(modifier = Modifier.matchParentSize()) {
                screenshot.hiddenRects.forEach { rect ->
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(rect.left * size.width, rect.top * size.height),
                        size = Size((rect.right - rect.left) * size.width, (rect.bottom - rect.top) * size.height),
                    )
                }
            }
        }
    }
}

@Composable
private fun LogPreviewBody(state: FeedbackUiState) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text =
                pluralStringResource(
                    R.plurals.feedback_log_preview_summary,
                    state.logWindow.minutes,
                    state.logWindow.minutes,
                ),
            style = MaterialTheme.typography.bodySmall,
            color = openCodeColor("text-base"),
        )
        val lines = state.logPreviewLines
        Text(
            text =
                when {
                    lines == null -> stringResource(R.string.feedback_log_preview_loading)
                    lines.isEmpty() ->
                        pluralStringResource(
                            R.plurals.feedback_log_preview_empty_message,
                            state.logWindow.minutes,
                            state.logWindow.minutes,
                        )
                    // Redacted log lines are log content, shown as is.
                    else -> lines.joinToString("\n")
                },
            style = CodeTextStyle,
            color = openCodeColor("text-strong"),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RunleafSmallShape)
                    .background(openCodeColor("surface-raised-base"))
                    .padding(12.dp),
        )
    }
}

/** Bug / Idea switch label. The domain label stays English: it names the report in the share subject. */
private fun FeedbackKind.badgeLabelRes(): Int =
    when (this) {
        FeedbackKind.Bug -> R.string.feedback_kind_bug
        FeedbackKind.Feedback -> R.string.feedback_kind_idea
    }

@Composable
private fun FeedbackSendStatus.errorNotice(
    onTryAgain: () -> Unit,
    onShareInstead: () -> Unit,
): Pair<String, RunleafInlineNoticeAction?>? {
    val tryAgain = stringResource(R.string.feedback_action_try_again)
    return when (this) {
        FeedbackSendStatus.Offline ->
            stringResource(R.string.feedback_error_offline) to RunleafInlineNoticeAction(tryAgain, onTryAgain)
        is FeedbackSendStatus.RateLimited ->
            pluralStringResource(R.plurals.feedback_error_rate_limited, retryAfterSeconds, retryAfterSeconds) to null
        FeedbackSendStatus.Unverified ->
            stringResource(R.string.feedback_error_unverified) to
                RunleafInlineNoticeAction(stringResource(R.string.feedback_action_share_instead), onShareInstead)
        FeedbackSendStatus.Failed ->
            stringResource(R.string.feedback_error_failed) to RunleafInlineNoticeAction(tryAgain, onTryAgain)
        FeedbackSendStatus.Idle, FeedbackSendStatus.Sending, is FeedbackSendStatus.Sent -> null
    }
}

/** Dictation glue for the sheet: the same engine and permission flow as Session Chat. */
private class FeedbackDictationHandle(
    val showsMic: Boolean,
    val elapsedSeconds: Long,
    val begin: () -> Unit,
    val download: () -> Unit,
    val retry: () -> Unit,
)

@Composable
private fun rememberFeedbackDictation(
    viewModel: FeedbackViewModel,
    dictation: ComposerDictationUiState?,
    active: Boolean,
): FeedbackDictationHandle {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val speechModels: ComposerSpeechModelsViewModel = hiltViewModel()
    val speech by speechModels.state.collectAsStateWithLifecycle()
    val locale =
        remember(speech.loaded, speech.spoken) { if (speech.loaded) Locale.forLanguageTag(speech.spoken) else Locale.getDefault() }
    // A downloaded model takes over from the recogniser; first-time setup happens in Session Chat or Settings.
    val session =
        remember(context, speech.usesEngine) {
            if (speech.usesEngine) {
                EngineComposerDictationSession(coroutineScope, speechModels::engine, speechModels::prepare)
            } else {
                SystemComposerDictationSession(context)
            }
        }
    val downloader = remember(context, coroutineScope) { DictationModelDownloader.system(context, coroutineScope) }
    var support by remember { mutableStateOf<DictationSupport>(DictationSupport.Hidden) }
    val controls = viewModel.dictation

    DictationSessionEffects(
        session = session,
        dictation = dictation.takeIf { active },
        languageTag = (support as? DictationSupport.Ready)?.languageTag,
        sink = controls,
    )

    fun showModelCard(downloading: Boolean) {
        controls.showUnavailable(
            if (downloading) RunleafDictationUnavailableReason.ModelDownloading else RunleafDictationUnavailableReason.ModelNotInstalled,
            languageLabel = dictationLanguageLabel(),
        )
    }

    // Assigned below: an installed model re-enters applyProbe, which can start a watch.
    lateinit var startModelDownload: (Boolean) -> Unit

    fun applyProbe(probed: DictationSupport) {
        support = probed
        when (probed) {
            is DictationSupport.Ready -> controls.startTake(probed.languageLabel)
            is DictationSupport.ModelNotInstalled -> showModelCard(downloading = false)
            is DictationSupport.ModelDownloading -> {
                showModelCard(downloading = true)
                startModelDownload(true)
            }
            DictationSupport.PermissionDenied -> controls.showUnavailable(RunleafDictationUnavailableReason.PermissionDenied)
            DictationSupport.Hidden -> controls.cancel()
        }
    }

    startModelDownload = { alreadyPending ->
        downloader.start(support.languageTag, alreadyPending) { update ->
            val card = update.cardPhase()
            if (card != null) {
                controls.modelDownload(card.first, card.second)
            } else if (viewModel.state.value.dictation
                    ?.unavailableReason
                    ?.isModelReason == true
            ) {
                coroutineScope.launch { applyProbe(probeDictationSupport(context, locale)) }
            }
        }
    }

    val permissionLauncher =
        rememberGuardedLauncher(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted && speechModels.state.value.usesEngine) {
                controls.startTake(dictationLanguageLabel(locale))
            } else if (granted) {
                coroutineScope.launch { applyProbe(probeDictationSupport(context, locale)) }
            } else {
                controls.showUnavailable(RunleafDictationUnavailableReason.PermissionDenied)
            }
        }

    fun begin() {
        if (speechModels.state.value.usesEngine) {
            if (hasRecordAudioPermission(context)) {
                controls.startTake(dictationLanguageLabel(locale))
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            return
        }
        when (val current = support) {
            DictationSupport.Hidden -> Unit
            is DictationSupport.ModelNotInstalled -> showModelCard(downloading = false)
            is DictationSupport.ModelDownloading -> {
                showModelCard(downloading = true)
                startModelDownload(true)
            }
            DictationSupport.PermissionDenied, is DictationSupport.Ready -> {
                val granted =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                when {
                    !granted -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    current is DictationSupport.Ready -> controls.startTake(current.languageLabel)
                    else -> coroutineScope.launch { applyProbe(probeDictationSupport(context, locale)) }
                }
            }
        }
    }

    LaunchedEffect(active, locale) {
        if (active) support = probeDictationSupport(context, locale)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.cancelDictationForBackground() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { downloader.setHostPaused(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { downloader.setHostPaused(false) }
    LaunchedEffect(active) {
        if (!active) downloader.close()
    }
    DisposableEffect(session) { onDispose { session.stop() } }
    return FeedbackDictationHandle(
        showsMic = support.showsMic || speech.usesEngine,
        elapsedSeconds = rememberDictationElapsedSeconds(dictation),
        begin = ::begin,
        download = { startModelDownload(false) },
        retry = {
            coroutineScope.launch {
                val probed = probeDictationSupport(context, locale)
                support = probed
                when (probed) {
                    is DictationSupport.Ready, DictationSupport.PermissionDenied -> begin()
                    is DictationSupport.ModelNotInstalled -> showModelCard(downloading = false)
                    is DictationSupport.ModelDownloading -> {
                        showModelCard(downloading = true)
                        startModelDownload(true)
                    }
                    DictationSupport.Hidden -> controls.cancel()
                }
            }
        },
    )
}

/** Writes the report files to the cache FileProvider path and builds the intent the share sheet sends. */
private suspend fun shareIntent(
    context: Context,
    payload: FeedbackSharePayload,
): Intent {
    val uris =
        withContext(Dispatchers.IO) {
            val directory = File(context.cacheDir, "feedback").apply { mkdirs() }
            payload.attachments.map { attachment ->
                val file = File(directory, attachment.name).apply { writeBytes(attachment.bytes) }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        }
    val send =
        if (uris.isEmpty()) {
            Intent(Intent.ACTION_SEND).apply { type = "text/plain" }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = if (uris.size == 1) payload.attachments.first().contentType else "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                clipData =
                    ClipData.newUri(context.contentResolver, payload.attachments.first().name, uris.first()).also { clip ->
                        uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                    }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    send.putExtra(Intent.EXTRA_SUBJECT, payload.subject.resolve(ResourcesUiTextLookup(context.resources)))
    send.putExtra(Intent.EXTRA_TEXT, payload.text)
    return send
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
