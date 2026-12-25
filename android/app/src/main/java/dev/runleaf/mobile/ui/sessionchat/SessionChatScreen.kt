package dev.runleaf.mobile.ui.sessionchat

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.ProductPresentedScreenViewEffect
import dev.runleaf.mobile.R
import dev.runleaf.mobile.SessionToolGroup
import dev.runleaf.mobile.domain.command.ClientSlashAction
import dev.runleaf.mobile.domain.command.ClientSlashActionCatalog
import dev.runleaf.mobile.domain.command.ClientSlashActionGroup
import dev.runleaf.mobile.domain.diagnostic.DiagnosticLogAttachment
import dev.runleaf.mobile.domain.diagnostic.DiagnosticLogBuffer
import dev.runleaf.mobile.domain.featureflags.FeatureFlag
import dev.runleaf.mobile.domain.featureflags.FeatureFlags
import dev.runleaf.mobile.domain.featureflags.SessionComposerStyle
import dev.runleaf.mobile.domain.feedback.FeedbackScreen
import dev.runleaf.mobile.domain.goal.SessionGoalDraft
import dev.runleaf.mobile.domain.goal.SessionGoalLimits
import dev.runleaf.mobile.domain.message.AttachmentDropContext
import dev.runleaf.mobile.domain.message.AttachmentDropRouting
import dev.runleaf.mobile.domain.message.AttachmentDropSummary
import dev.runleaf.mobile.domain.message.AttachmentIngestionService
import dev.runleaf.mobile.domain.message.FailureAction
import dev.runleaf.mobile.domain.message.MessageRole
import dev.runleaf.mobile.domain.message.attachmentRejection
import dev.runleaf.mobile.domain.model.ModelPickerContent
import dev.runleaf.mobile.domain.push.VisibleSessionTracker
import dev.runleaf.mobile.domain.session.OptimisticSessionCreate
import dev.runleaf.mobile.domain.session.SessionTodoList
import dev.runleaf.mobile.domain.session.SideQuestion
import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.domain.text.resolve
import dev.runleaf.mobile.domain.time.RelativeTimeFormatting
import dev.runleaf.mobile.platform.ExternalTarget
import dev.runleaf.mobile.platform.LocalExternalOpener
import dev.runleaf.mobile.platform.rememberGuardedLauncher
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.BottomSheetEntryDecorator
import dev.runleaf.mobile.ui.components.ComposerDictationCardModel
import dev.runleaf.mobile.ui.components.DictationNotice
import dev.runleaf.mobile.ui.components.LocalRunleafAttachmentImageLoader
import dev.runleaf.mobile.ui.components.RunleafActionTile
import dev.runleaf.mobile.ui.components.RunleafActionTileBadge
import dev.runleaf.mobile.ui.components.RunleafActionTileGrid
import dev.runleaf.mobile.ui.components.RunleafAttachmentImageSource
import dev.runleaf.mobile.ui.components.RunleafBottomFadeOverhang
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetEntry
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeaderAction
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeight
import dev.runleaf.mobile.ui.components.RunleafBottomSheetKeyboard
import dev.runleaf.mobile.ui.components.RunleafComposerPastedContent
import dev.runleaf.mobile.ui.components.RunleafComposerScrim
import dev.runleaf.mobile.ui.components.RunleafComposerSuggestionItem
import dev.runleaf.mobile.ui.components.RunleafComposerSuggestionOverlay
import dev.runleaf.mobile.ui.components.RunleafDialog
import dev.runleaf.mobile.ui.components.RunleafDialogOption
import dev.runleaf.mobile.ui.components.RunleafDialogTextField
import dev.runleaf.mobile.ui.components.RunleafDictationUnavailableReason
import dev.runleaf.mobile.ui.components.RunleafDropOverlay
import dev.runleaf.mobile.ui.components.RunleafDropOverlayVariant
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeAction
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeVariant
import dev.runleaf.mobile.ui.components.RunleafLayout
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntry
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSessionComposer
import dev.runleaf.mobile.ui.components.RunleafSessionComposerAction
import dev.runleaf.mobile.ui.components.RunleafSessionComposerNote
import dev.runleaf.mobile.ui.components.RunleafSessionComposerState
import dev.runleaf.mobile.ui.components.RunleafSessionConnectionStatus
import dev.runleaf.mobile.ui.components.RunleafSessionStatusBar
import dev.runleaf.mobile.ui.components.RunleafSnackbarHost
import dev.runleaf.mobile.ui.components.RunleafSnackbarMessage
import dev.runleaf.mobile.ui.components.RunleafSnackbarVariant
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarAction
import dev.runleaf.mobile.ui.components.RunleafTopBarOverflowHost
import dev.runleaf.mobile.ui.components.RunleafTopBarSubtitleAccessory
import dev.runleaf.mobile.ui.components.RunleafTopBarSubtitleLeading
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.components.copySessionIdToClipboard
import dev.runleaf.mobile.ui.components.dictationNoticeTitle
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.components.rememberRunleafSessionComposerFocus
import dev.runleaf.mobile.ui.components.resolvedBadge
import dev.runleaf.mobile.ui.feedback.FeedbackSheet
import dev.runleaf.mobile.ui.feedback.rememberFeedbackSheetState
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.keyboard.KeyboardInterruptHandler
import dev.runleaf.mobile.ui.keyboard.KeyboardShortcutAction
import dev.runleaf.mobile.ui.keyboard.KeyboardShortcutHandler
import dev.runleaf.mobile.ui.keyboard.rememberKeyboardInterruptArmed
import dev.runleaf.mobile.ui.main.AddProjectSheet
import dev.runleaf.mobile.ui.main.AddProjectSheetCallbacks
import dev.runleaf.mobile.ui.main.AddProjectSheetUi
import dev.runleaf.mobile.ui.sessionchat.dictation.ComposerMicRoute
import dev.runleaf.mobile.ui.sessionchat.dictation.ComposerSpeechModelsViewModel
import dev.runleaf.mobile.ui.sessionchat.dictation.ComposerSpeechPill
import dev.runleaf.mobile.ui.sessionchat.dictation.DictationModelDownloader
import dev.runleaf.mobile.ui.sessionchat.dictation.DictationSessionEffects
import dev.runleaf.mobile.ui.sessionchat.dictation.DictationSupport
import dev.runleaf.mobile.ui.sessionchat.dictation.EngineComposerDictationSession
import dev.runleaf.mobile.ui.sessionchat.dictation.SystemComposerDictationSession
import dev.runleaf.mobile.ui.sessionchat.dictation.cardPhase
import dev.runleaf.mobile.ui.sessionchat.dictation.composerSpeechModelsCardActions
import dev.runleaf.mobile.ui.sessionchat.dictation.dictationLanguageLabel
import dev.runleaf.mobile.ui.sessionchat.dictation.hasRecordAudioPermission
import dev.runleaf.mobile.ui.sessionchat.dictation.probeDictationSupport
import dev.runleaf.mobile.ui.sessionchat.dictation.rememberDictationElapsedSeconds
import dev.runleaf.mobile.ui.sessionchat.region.SessionChatOverflowMenuState
import dev.runleaf.mobile.ui.sessionchat.region.SessionChatWorktreeMoveTags
import dev.runleaf.mobile.ui.sessionchat.region.SessionChatWorktreeMoveUiState
import dev.runleaf.mobile.ui.sessionchat.region.SessionOverflowItem
import dev.runleaf.mobile.ui.sessionchat.region.sessionChatOverflowMenuEntries
import dev.runleaf.mobile.ui.sessionchat.view.ComposerPickerKind
import dev.runleaf.mobile.ui.sessionchat.view.LocalSessionChatToolDetailResolver
import dev.runleaf.mobile.ui.sessionchat.view.ModelPickerLocation
import dev.runleaf.mobile.ui.sessionchat.view.NewSessionDraftCallbacks
import dev.runleaf.mobile.ui.sessionchat.view.NewSessionDraftSheets
import dev.runleaf.mobile.ui.sessionchat.view.NewSessionDraftTags
import dev.runleaf.mobile.ui.sessionchat.view.RunSessionInCard
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatBackgroundWorkSheet
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatGoalSheet
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatMcpServersSheetContent
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatMessageActionsSheet
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatMessageActionsTarget
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatPendingPromptsSheet
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatPickerSheet
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatSelectTextSheet
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatShellOutputSheet
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatSideQuestionSheet
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatTimelineStylePickerSheet
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatTimelineView
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatTimelineViewProps
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatTodosSheet
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatToolDetailResolver
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatToolDetailSheet
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatToolDetailTarget
import dev.runleaf.mobile.ui.sessionchat.view.SessionRetryCountdown
import dev.runleaf.mobile.ui.sessionchat.view.sessionChatPanelPulse
import dev.runleaf.mobile.ui.sessionchat.view.sessionFailureDetailTarget
import dev.runleaf.mobile.ui.sessionchat.view.toActionTileBadge
import dev.runleaf.mobile.ui.sessionchat.view.toRoute
import dev.runleaf.mobile.ui.settings.speechmodels.SpeechModelsCardView
import dev.runleaf.mobile.ui.text.currentLocale
import dev.runleaf.mobile.ui.text.rememberUiTextLookup
import dev.runleaf.mobile.ui.text.resolve
import dev.runleaf.mobile.ui.viewoptions.SessionChatViewOptionsCallbacks
import dev.runleaf.mobile.ui.viewoptions.SessionChatViewOptionsSheet
import dev.runleaf.mobile.ui.worktree.NewWorktreeRow
import dev.runleaf.mobile.ui.worktree.WorktreeCreateFormActions
import dev.runleaf.mobile.ui.worktree.WorktreeCreateFormBody
import dev.runleaf.mobile.ui.worktree.WorktreeCreateFormCallbacks
import dev.runleaf.mobile.ui.worktree.WorktreeCreateTags
import dev.runleaf.mobile.ui.worktree.worktreeCreateBackAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * A title that replaces the session title and opens a menu when tapped. The Session Chat
 * Playground names its scenario this way; the app passes none.
 */
data class SessionChatTitleMenu(
    val title: String,
    /** Entries listed first in the overflow menu, above the session's own. */
    val menuEntries: List<RunleafOverflowMenuEntry> = emptyList(),
    val onClick: () -> Unit,
)

/** Session Chat; gives the timeline the loader for images that live on the server. */
@Composable
fun SessionChatScreen(
    sessionId: String,
    sessionTitle: String,
    worktree: String,
    modifier: Modifier = Modifier,
    optimisticNavigationInstanceId: String? = null,
    parentId: String? = null,
    onNavigateBack: () -> Unit = {},
    /** Ctrl+N: open the New session draft (its checkout is [worktree]) the way Home's New session does; null turns Ctrl+N off. */
    onNewSessionRequested: ((worktree: String) -> Unit)? = null,
    onSessionContextClick: () -> Unit = {},
    onReviewChangesClick: (ChangesNavigationTarget) -> Unit = {},
    onChildSessionClick: (ChildSessionNavigationTarget) -> Unit = {},
    onToolGroupClick: (SessionToolGroup) -> Unit = {},
    onSessionReplaceRequested: (ChildSessionNavigationTarget) -> Unit = {},
    onTerminalRequested: (worktree: String, projectTitle: String) -> Unit = { _, _ -> },
    onFilesRequested: (worktree: String) -> Unit = {},
    /** Settings › Speech models, from the dictation setup card. */
    onOpenSpeechModels: (search: Boolean) -> Unit = {},
    detailControl: RunleafSplitPaneDetailControl? = null,
    /** Replaces the "Report a problem" sheet; the Session Chat Playground sends no reports. Null opens the sheet. */
    onReportProblem: (() -> Unit)? = null,
    titleMenu: SessionChatTitleMenu? = null,
    viewModel: SessionChatViewModel =
        hiltViewModel(
            key = sessionChatViewModelKey(sessionId, worktree, optimisticNavigationInstanceId),
        ),
) {
    val attachmentImageLoader =
        remember(viewModel) {
            val loader: suspend (RunleafAttachmentImageSource.ServerPath) -> ByteArray? =
                { source -> viewModel.loadAttachmentPreview(source.path) }
            loader
        }
    val fullImageLoader =
        remember(viewModel) {
            val loader: suspend (String, String) -> ByteArray = { messageId, imageId -> viewModel.loadFullImage(messageId, imageId) }
            loader
        }
    val toolDetails = remember(viewModel) { SessionChatToolDetailResolver(viewModel::toolDetail) }
    // A push about this session isn't shown while it is on screen (#1171).
    LifecycleResumeEffect(sessionId) {
        VisibleSessionTracker.show(sessionId)
        onPauseOrDispose { VisibleSessionTracker.hide(sessionId) }
    }
    CompositionLocalProvider(
        LocalRunleafAttachmentImageLoader provides attachmentImageLoader,
        LocalSessionChatFullImageLoader provides fullImageLoader,
        LocalSessionChatToolDetailResolver provides toolDetails,
    ) {
        SessionChatScreenBody(
            sessionId = sessionId,
            sessionTitle = sessionTitle,
            worktree = worktree,
            modifier = modifier,
            optimisticNavigationInstanceId = optimisticNavigationInstanceId,
            parentId = parentId,
            onNavigateBack = onNavigateBack,
            onNewSessionRequested = onNewSessionRequested,
            onSessionContextClick = onSessionContextClick,
            onReviewChangesClick = onReviewChangesClick,
            onChildSessionClick = onChildSessionClick,
            onToolGroupClick = onToolGroupClick,
            onSessionReplaceRequested = onSessionReplaceRequested,
            onTerminalRequested = onTerminalRequested,
            onFilesRequested = onFilesRequested,
            onOpenSpeechModels = onOpenSpeechModels,
            detailControl = detailControl,
            onReportProblem = onReportProblem,
            titleMenu = titleMenu,
            viewModel = viewModel,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SessionChatScreenBody(
    sessionId: String,
    sessionTitle: String,
    worktree: String,
    modifier: Modifier,
    optimisticNavigationInstanceId: String?,
    parentId: String?,
    onNavigateBack: () -> Unit,
    onNewSessionRequested: ((worktree: String) -> Unit)?,
    onSessionContextClick: () -> Unit,
    onReviewChangesClick: (ChangesNavigationTarget) -> Unit,
    onChildSessionClick: (ChildSessionNavigationTarget) -> Unit,
    onToolGroupClick: (SessionToolGroup) -> Unit,
    onSessionReplaceRequested: (ChildSessionNavigationTarget) -> Unit,
    onTerminalRequested: (worktree: String, projectTitle: String) -> Unit,
    onFilesRequested: (worktree: String) -> Unit,
    onOpenSpeechModels: (search: Boolean) -> Unit,
    detailControl: RunleafSplitPaneDetailControl?,
    onReportProblem: (() -> Unit)?,
    titleMenu: SessionChatTitleMenu?,
    viewModel: SessionChatViewModel,
) {
    val context = LocalContext.current
    val externalOpener = LocalExternalOpener.current
    val coroutineScope = rememberCoroutineScope()
    val attachmentIngestion = remember(context) { AttachmentIngestionService(context.contentResolver) }

    LaunchedEffect(sessionId, sessionTitle, worktree) {
        viewModel.bind(sessionId, sessionTitle, worktree)
    }
    // The entry stays on the back stack (and keeps its ViewModel) while a child route
    // is on top, so clear Ready focus whenever the screen leaves composition, not only
    // in onCleared (parity with iOS stopObserving onDisappear).
    DisposableEffect(viewModel) {
        onDispose {
            viewModel.cancelDictationForDismiss()
            viewModel.clearSessionReadyFocus()
            viewModel.leaveSideQuestions()
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // After `session.moved` the route still names the old directory; actions follow the session.
    val currentWorktree = uiState.worktree.ifEmpty { worktree }
    val attachmentSources = uiState.composer.attachmentSources
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val feedbackSheet = rememberFeedbackSheetState()
    var activePicker by remember { mutableStateOf<ComposerPickerKind?>(null) }
    var modelPickerLocation by remember { mutableStateOf(ModelPickerLocation()) }
    var modelFilterText by remember { mutableStateOf("") }
    var messageActionsTarget by remember { mutableStateOf<SessionChatMessageActionsTarget?>(null) }
    var selectTextTarget by remember { mutableStateOf<SessionChatMessageActionsTarget?>(null) }
    var showPendingPromptsSheet by rememberSaveable { mutableStateOf(false) }
    var toolDetailTarget by remember { mutableStateOf<SessionChatToolDetailTarget?>(null) }
    var showSessionTodosSheet by rememberSaveable { mutableStateOf(false) }
    var showSubagentsSheet by rememberSaveable { mutableStateOf(false) }
    var showViewOptionsSheet by rememberSaveable { mutableStateOf(false) }
    var holdingFinishedTodos by remember { mutableStateOf(false) }
    var sawUnfinishedTodos by remember { mutableStateOf(false) }
    var composerOverlayHeightPx by remember { mutableStateOf(0) }
    // Flags are snapshot state, so a change in Settings applies on return without a restart.
    val composerStyle =
        SessionComposerStyle.resolve(docked = FeatureFlags.isEnabled(FeatureFlag.SessionComposerDocked))
    val density = LocalDensity.current
    val composerOverlayHeight = with(density) { composerOverlayHeightPx.toDp() }
    val timelineBottomInset =
        if (composerOverlayHeight > 0.dp) {
            composerOverlayHeight + RunleafBottomFadeOverhang
        } else {
            0.dp
        }
    // A shown snackbar floats above the composer; lift the end-pinned last row
    // over it so the row keeps the same end gap instead of sitting under the card.
    var snackbarOverlayHeight by remember { mutableStateOf(0.dp) }
    var dictationSnackbarHeight by remember { mutableStateOf(0.dp) }
    val animatedSnackbarOverlayHeight by animateDpAsState(
        targetValue = snackbarOverlayHeight + dictationSnackbarHeight,
        animationSpec = tween(durationMillis = 200),
        label = SNACKBAR_INSET_ANIMATION_LABEL,
    )
    val sessionCreated = !OptimisticSessionCreate.isPlaceholder(uiState.sessionId)
    // New session before its first send (#1004): nothing exists on the server yet.
    val drafting = uiState.newSessionDraft != null
    val newSessionDraftCallbacks =
        remember(viewModel) {
            NewSessionDraftCallbacks(
                onOpenProject = viewModel::openNewSessionProjectSheet,
                onOpenWorktree = viewModel::openNewSessionWorktreeSheet,
                onOpenBaseBranch = viewModel::openNewSessionBaseBranchSheet,
                onDismissSheet = viewModel::dismissNewSessionSheet,
                onProjectQueryChange = viewModel::updateNewSessionProjectQuery,
                onSelectProject = viewModel::selectNewSessionProject,
                onAddProject = viewModel::requestNewSessionAddProject,
                onSelectPlace = viewModel::selectNewSessionPlace,
                onSelectBaseBranch = viewModel::selectNewSessionBaseBranch,
            )
        }
    val lifecycleActionsEnabled = sessionCreated && !uiState.isLifecycleActionInFlight
    var showAttachmentSource by rememberSaveable { mutableStateOf(false) }

    val blocksSessionTodosSheet = uiState.permissionRequest != null || uiState.questionRequest != null
    val sessionTodosPillVisible = uiState.sessionTodosVisible || holdingFinishedTodos

    LaunchedEffect(uiState.permissionRequest?.id, uiState.questionRequest?.id) {
        if (blocksSessionTodosSheet) {
            showSessionTodosSheet = false
        }
    }

    LaunchedEffect(uiState.pendingPrompts.size) {
        if (uiState.pendingPrompts.isEmpty()) {
            showPendingPromptsSheet = false
        }
    }

    LaunchedEffect(uiState.sessionTodosFinished, uiState.sessionTodos.isEmpty()) {
        if (uiState.sessionTodos.isEmpty()) {
            sawUnfinishedTodos = false
            holdingFinishedTodos = false
            showSessionTodosSheet = false
            return@LaunchedEffect
        }
        if (!uiState.sessionTodosFinished) {
            sawUnfinishedTodos = true
            holdingFinishedTodos = false
            return@LaunchedEffect
        }
        if (!SessionTodoList.shouldHoldFinished(sawUnfinishedTodos, uiState.sessionTodos)) {
            holdingFinishedTodos = false
            return@LaunchedEffect
        }
        holdingFinishedTodos = true
        delay(1_500)
        holdingFinishedTodos = false
        showSessionTodosSheet = false
    }

    fun ingestAttachments(uris: List<android.net.Uri>) {
        if (uris.isEmpty()) return
        val uploadAvailable = viewModel.attachmentUploadAvailable()
        coroutineScope.launch {
            val result = withContext(Dispatchers.IO) { attachmentIngestion.ingest(uris, uploadAvailable) }
            viewModel.addAttachments(result.attachments)
            result.errors.firstOrNull()?.let(viewModel::reportAttachmentError)
        }
    }

    fun attachPasted(content: RunleafComposerPastedContent) {
        val uploadAvailable = viewModel.attachmentUploadAvailable()
        val names =
            viewModel.uiState.value.composer.attachments
                .map { it.filename }
                .toMutableList()
        coroutineScope.launch {
            val (folders, result) =
                try {
                    withContext(Dispatchers.IO) {
                        val (folders, uris) = content.uris.partition { context.contentResolver.isFolder(it) }
                        folders to
                            attachmentIngestion.ingest(uris, uploadAvailable) { mime ->
                                // An unnamed pasted image is `Pasted image N.png`; other content keeps its URI name.
                                if (mime?.startsWith("image/") != true) return@ingest null
                                AttachmentDropRouting.pastedImageName(names).also { names += it }
                            }
                    }
                } finally {
                    content.release()
                }
            if (viewModel.addPastedOrDroppedAttachments(result, skippedFolders = folders.size)) {
                logAttachmentSourceAction(ProductAnalytics.Action.ATTACH_PASTE)
            }
        }
    }

    fun attachDropped(files: SessionChatDroppedFiles) {
        val uploadAvailable = viewModel.attachmentUploadAvailable()
        coroutineScope.launch {
            val (folders, result) =
                try {
                    withContext(Dispatchers.IO) {
                        val (folders, uris) = files.uris.partition { context.contentResolver.isFolder(it) }
                        folders to attachmentIngestion.ingest(uris, uploadAvailable)
                    }
                } finally {
                    files.release()
                }
            if (viewModel.addPastedOrDroppedAttachments(result, skippedFolders = folders.size)) {
                logAttachmentSourceAction(ProductAnalytics.Action.ATTACH_DROP)
            }
        }
    }

    var attachDropEnabled by remember { mutableStateOf(false) }
    var attachDropSummary by remember { mutableStateOf<AttachmentDropSummary?>(null) }
    LaunchedEffect(attachDropEnabled) {
        if (!attachDropEnabled) attachDropSummary = null
    }

    fun attachmentDropContext(): AttachmentDropContext {
        val composer = viewModel.uiState.value.composer
        val option = composer.selectedModel?.option
        return AttachmentDropContext(
            imagesSupported = option?.supportsImageInput != false,
            pdfSupported = option?.supportsPdfInput != false,
            uploadAvailable = viewModel.attachmentUploadAvailable(),
            draft = composer.attachments,
        )
    }

    fun attachDiagnosticLog() {
        coroutineScope.launch {
            val attachment =
                runCatching {
                    withContext(Dispatchers.Default) {
                        DiagnosticLogAttachment.from(DiagnosticLogBuffer.shared, viewModel.diagnosticLogKnownValues())
                    }
                }.getOrElse {
                    viewModel.reportAttachmentError(it.attachmentRejection())
                    return@launch
                }
            viewModel.addAttachments(listOf(attachment))
        }
    }

    val photoPicker =
        rememberGuardedLauncher(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
            ingestAttachments(uris)
        }
    val documentPicker =
        rememberGuardedLauncher(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            ingestAttachments(uris)
        }
    val speechModels: ComposerSpeechModelsViewModel = hiltViewModel()
    val speechState by speechModels.state.collectAsStateWithLifecycle()
    // The "I speak" language once Speech models knows it; the system recogniser uses it too.
    val dictationLocale =
        remember(speechState.loaded, speechState.spoken) {
            if (speechState.loaded) Locale.forLanguageTag(speechState.spoken) else Locale.getDefault()
        }
    val dictationSession =
        remember(context, speechState.usesEngine) {
            if (speechState.usesEngine) {
                EngineComposerDictationSession(coroutineScope, speechModels::engine, speechModels::prepare)
            } else {
                SystemComposerDictationSession(context)
            }
        }
    val dictationModelDownloader =
        remember(context, coroutineScope) { DictationModelDownloader.system(context, coroutineScope) }
    var dictationSupport by remember { mutableStateOf<DictationSupport>(DictationSupport.Hidden) }
    val dictationElapsedSeconds = rememberDictationElapsedSeconds(uiState.dictation)
    DictationSessionEffects(
        session = dictationSession,
        dictation = uiState.dictation,
        languageTag = (dictationSupport as? DictationSupport.Ready)?.languageTag,
        sink = viewModel.dictation,
    )

    fun startReadyDictation(support: DictationSupport.Ready) {
        viewModel.dictation.startTake(support.languageLabel)
    }

    fun showDictationModelCard(downloading: Boolean) {
        viewModel.dictation.showUnavailable(
            if (downloading) RunleafDictationUnavailableReason.ModelDownloading else RunleafDictationUnavailableReason.ModelNotInstalled,
            languageLabel = dictationLanguageLabel(),
        )
    }

    // Assigned below: an installed model re-enters applyProbedDictation, which can start a watch.
    lateinit var startDictationModelDownload: (Boolean) -> Unit

    fun applyProbedDictation(
        support: DictationSupport,
        startIfReady: Boolean,
    ) {
        dictationSupport = support
        if (!startIfReady) return
        when (support) {
            is DictationSupport.Ready -> startReadyDictation(support)
            is DictationSupport.ModelNotInstalled -> showDictationModelCard(downloading = false)
            is DictationSupport.ModelDownloading -> {
                showDictationModelCard(downloading = true)
                startDictationModelDownload(true)
            }
            DictationSupport.PermissionDenied ->
                viewModel.dictation.showUnavailable(RunleafDictationUnavailableReason.PermissionDenied)
            DictationSupport.Hidden -> viewModel.dictation.cancel()
        }
    }

    startDictationModelDownload = { alreadyPending ->
        dictationModelDownloader.start(dictationSupport.languageTag, alreadyPending) { update ->
            val card = update.cardPhase()
            if (card != null) {
                viewModel.dictation.modelDownload(card.first, card.second)
            } else if (viewModel.uiState.value.dictation
                    ?.unavailableReason
                    ?.isModelReason == true
            ) {
                coroutineScope.launch {
                    applyProbedDictation(probeDictationSupport(context, dictationLocale), startIfReady = true)
                }
            }
        }
    }

    fun startEngineDictation() {
        viewModel.dictation.startTake(dictationLanguageLabel(dictationLocale))
    }

    val recordAudioPermissionLauncher =
        rememberGuardedLauncher(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted && speechModels.state.value.usesEngine) {
                startEngineDictation()
            } else if (granted) {
                coroutineScope.launch {
                    applyProbedDictation(probeDictationSupport(context, dictationLocale), startIfReady = true)
                }
            } else {
                viewModel.dictation.showUnavailable(RunleafDictationUnavailableReason.PermissionDenied)
            }
        }

    fun requestDictationOrStart() {
        when (speechModels.micTapped()) {
            ComposerMicRoute.Setup -> return
            ComposerMicRoute.SpeechModels -> {
                onOpenSpeechModels(false)
                return
            }
            ComposerMicRoute.Engine -> {
                if (hasRecordAudioPermission(context)) {
                    startEngineDictation()
                } else {
                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
                return
            }
            ComposerMicRoute.System -> Unit
        }
        when (val support = dictationSupport) {
            DictationSupport.Hidden -> Unit
            is DictationSupport.ModelNotInstalled -> showDictationModelCard(downloading = false)
            is DictationSupport.ModelDownloading -> {
                showDictationModelCard(downloading = true)
                startDictationModelDownload(true)
            }
            DictationSupport.PermissionDenied,
            is DictationSupport.Ready,
            -> {
                val granted =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                when {
                    !granted -> recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    support is DictationSupport.Ready -> startReadyDictation(support)
                    else ->
                        coroutineScope.launch {
                            applyProbedDictation(probeDictationSupport(context, dictationLocale), startIfReady = true)
                        }
                }
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.cancelDictationForBackground()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { dictationModelDownloader.setHostPaused(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { dictationModelDownloader.setHostPaused(false) }
    LaunchedEffect(dictationLocale) {
        dictationSupport = probeDictationSupport(context, dictationLocale)
    }
    val isChildSession = parentId != null || uiState.sessionParentId != null
    val composerKindForDictation =
        SessionChatComposerKind.resolve(
            isChildSession = isChildSession,
            hasPermission = uiState.permissionRequest != null && !uiState.permissionDockHidden,
            hasQuestion = uiState.questionRequest != null && !uiState.questionDockHidden,
        )
    LaunchedEffect(composerKindForDictation) {
        if (composerKindForDictation != SessionChatComposerKind.Prompt) {
            viewModel.cancelDictationForModeChange()
        }
    }
    DisposableEffect(dictationSession, dictationModelDownloader) {
        onDispose {
            dictationSession.stop()
            dictationModelDownloader.close()
        }
    }

    LaunchedEffect(activePicker) {
        if (activePicker != ComposerPickerKind.Model) {
            modelPickerLocation = ModelPickerLocation()
            modelFilterText = ""
        }
    }

    LaunchedEffect(uiState.shouldLeaveSession) {
        if (uiState.shouldLeaveSession) {
            onNavigateBack()
        }
    }

    LaunchedEffect(uiState.pendingSessionReplace) {
        uiState.pendingSessionReplace?.let { target ->
            onSessionReplaceRequested(target)
            viewModel.consumePendingSessionReplace()
        }
    }

    LaunchedEffect(uiState.pendingFilesOpen) {
        uiState.pendingFilesOpen?.let { target ->
            onFilesRequested(target)
            viewModel.consumePendingFilesOpen()
        }
    }

    LaunchedEffect(uiState.pendingTerminalOpen) {
        uiState.pendingTerminalOpen?.let { target ->
            onTerminalRequested(target.worktree, target.projectTitle)
            viewModel.consumePendingTerminalOpen()
        }
    }

    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SESSION_OVERFLOW,
        presentation = ProductAnalytics.Presentation.OVERLAY,
        visible = menuExpanded,
    )
    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SESSION_COMMANDS,
        presentation = ProductAnalytics.Presentation.SHEET,
        visible = uiState.commandsSheetVisible,
    )
    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SESSION_RENAME,
        presentation = ProductAnalytics.Presentation.DIALOG,
        visible = uiState.rename.isDialogVisible,
    )
    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SESSION_FORK,
        presentation = ProductAnalytics.Presentation.DIALOG,
        visible = uiState.forkDialogVisible,
    )
    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SESSION_FORK_RESULT,
        presentation = ProductAnalytics.Presentation.DIALOG,
        visible = uiState.forkResultVisible,
    )
    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SESSION_DELETE_CONFIRM,
        presentation = ProductAnalytics.Presentation.DIALOG,
        visible = showDeleteConfirmation,
    )
    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SESSION_ATTACHMENT_SOURCE,
        presentation = ProductAnalytics.Presentation.SHEET,
        visible = showAttachmentSource,
    )

    FeedbackSheet(
        sheetState = feedbackSheet,
        screen = FeedbackScreen.SessionChat,
        captureScreen = true,
    )

    RunleafDialog(
        visible = showDeleteConfirmation,
        title = stringResource(R.string.session_chat_delete_dialog_title),
        subtitle = stringResource(R.string.session_chat_delete_dialog_message, OptimisticSessionCreate.displayTitle(uiState.sessionTitle).resolve()),
        primaryOption =
            RunleafDialogOption(
                title = stringResource(R.string.session_chat_delete_dialog_confirm),
                enabled = lifecycleActionsEnabled,
                onClick = {
                    showDeleteConfirmation = false
                    viewModel.deleteSession()
                },
            ),
        secondaryOption =
            RunleafDialogOption(
                title = stringResource(R.string.common_cancel),
                enabled = lifecycleActionsEnabled,
                onClick = {
                    ProductAnalytics.logUserAction(
                        screenId = ProductAnalytics.Screen.SESSION_DELETE_CONFIRM,
                        actionId = ProductAnalytics.Action.CHAT_DELETE_CANCEL,
                    )
                    showDeleteConfirmation = false
                },
            ),
        onDismissRequest = {
            if (lifecycleActionsEnabled) {
                showDeleteConfirmation = false
            }
        },
    )

    NewSessionDraftSheets(state = uiState.newSessionDraft, callbacks = newSessionDraftCallbacks)
    val addProjectCallbacks =
        remember(viewModel) {
            AddProjectSheetCallbacks(
                onFieldChange = viewModel::updateNewSessionAddProjectField,
                onUp = viewModel::newSessionAddProjectUp,
                onSelectRoot = viewModel::selectNewSessionAddProjectRoot,
                onOpenFolder = viewModel::openNewSessionAddProjectFolder,
                onSelectSuggestion = viewModel::selectNewSessionAddProjectSuggestion,
                onRetry = viewModel::retryNewSessionAddProjectListing,
                onConfirm = viewModel::confirmNewSessionAddProject,
                onBrowse = viewModel::browseNewSessionAddProjectFolders,
                onCloseBrowser = viewModel::closeNewSessionAddProjectBrowser,
                onSubmitField = viewModel::submitNewSessionAddProjectField,
                onFolderRowAppeared = viewModel::newSessionAddProjectFolderRowAppeared,
                onFolderRowDisappeared = viewModel::newSessionAddProjectFolderRowDisappeared,
            )
        }
    AddProjectSheet(
        visible = uiState.newSessionAddProjectSheet != null,
        sheet = uiState.newSessionAddProjectSheet ?: AddProjectSheetUi.empty(),
        callbacks = addProjectCallbacks,
        onDismiss = viewModel::dismissNewSessionAddProject,
    )

    SessionChatMoveToWorktreeSheet(
        state = uiState.moveToWorktree,
        onDismiss = viewModel::dismissMoveToWorktree,
        onMove = viewModel::moveToWorktree,
        onNewWorktree = viewModel::openMoveToNewWorktree,
        formCallbacks =
            WorktreeCreateFormCallbacks(
                onNameChange = viewModel::updateNewWorktreeName,
                onShowBasePicker = viewModel::showNewWorktreeBasePicker,
                onHideBasePicker = viewModel::hideNewWorktreeBasePicker,
                onSelectBase = viewModel::selectNewWorktreeBase,
                onSubmit = viewModel::submitNewWorktree,
                onBack = viewModel::closeNewWorktreeForm,
            ),
    )

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .sessionChatAttachmentDropTarget(
                    enabled = attachDropEnabled,
                    dropContext = ::attachmentDropContext,
                    onSummaryChange = { attachDropSummary = it },
                    onDrop = ::attachDropped,
                ),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            RunleafTopBarOverflowHost(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                entries =
                    buildList {
                        if (drafting) {
                            // A draft has nothing on the server to act on; it can only be thrown away.
                            add(
                                RunleafOverflowMenuEntry(
                                    title = stringResource(R.string.new_session_discard_draft),
                                    icon = RunleafIcons.Delete,
                                    destructive = true,
                                    testTag = NewSessionDraftTags.DISCARD,
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.discardNewSessionDraft()
                                        onNavigateBack()
                                    },
                                ),
                            )
                            return@buildList
                        }
                        // The menu closes before a caller's entry acts, as it does for the session's own.
                        val leading =
                            titleMenu?.menuEntries.orEmpty().map { entry ->
                                entry.copy(
                                    onClick = {
                                        menuExpanded = false
                                        entry.onClick()
                                    },
                                )
                            }
                        addAll(leading)
                        addAll(
                            sessionChatOverflowMenuEntries(
                                state =
                                    SessionChatOverflowMenuState(
                                        sessionCreated = sessionCreated,
                                        canStartNewSession = sessionCreated && uiState.canMutate,
                                        lifecycleActionsEnabled = lifecycleActionsEnabled,
                                        supportsArchive = uiState.supportsSessionArchive,
                                        visibleSlashActions = uiState.visibleClientSlashActions,
                                        workingTreeChanges = uiState.sessionBranchPill?.summary,
                                        moveToWorktree = uiState.moveToWorktree.availability,
                                        followsCallerEntries = leading.isNotEmpty(),
                                    ),
                                onSelect = { item ->
                                    menuExpanded = false
                                    when (item) {
                                        SessionOverflowItem.NewSession -> viewModel.startNewSessionFromMenu()
                                        SessionOverflowItem.ForkSession -> viewModel.openForkSession()
                                        SessionOverflowItem.RenameSession -> viewModel.openRenameSession()
                                        SessionOverflowItem.MoveToWorktree -> viewModel.openMoveToWorktree()
                                        SessionOverflowItem.ReviewChanges -> {
                                            logOverflowAction(ProductAnalytics.Action.CHAT_OVERFLOW_REVIEW_CHANGES)
                                            onReviewChangesClick(uiState.changesNavigationTarget(currentWorktree))
                                        }
                                        SessionOverflowItem.SessionContext -> {
                                            logOverflowAction(ProductAnalytics.Action.CHAT_OVERFLOW_SESSION_CONTEXT)
                                            onSessionContextClick()
                                        }
                                        SessionOverflowItem.CopySessionId -> {
                                            logOverflowAction(ProductAnalytics.Action.CHAT_OVERFLOW_COPY_SESSION_ID)
                                            copySessionIdToClipboard(context, uiState.sessionId)
                                        }
                                        SessionOverflowItem.ViewOptions -> {
                                            logChatAction(ProductAnalytics.Action.CHAT_OPEN_VIEW_OPTIONS)
                                            showViewOptionsSheet = true
                                        }
                                        SessionOverflowItem.ReportProblem ->
                                            if (onReportProblem != null) onReportProblem() else feedbackSheet.open()
                                        SessionOverflowItem.Archive -> viewModel.archiveSession()
                                        SessionOverflowItem.Delete -> {
                                            logOverflowAction(ProductAnalytics.Action.CHAT_OVERFLOW_DELETE)
                                            showDeleteConfirmation = true
                                        }
                                    }
                                },
                            ),
                        )
                    },
            ) {
                RunleafTopBar(
                    title =
                        if (drafting) {
                            stringResource(R.string.new_session_title)
                        } else {
                            titleMenu?.title ?: OptimisticSessionCreate.displayTitle(uiState.sessionTitle.ifBlank { sessionTitle }).resolve()
                        },
                    onTitleClick = titleMenu?.onClick,
                    subtitle = if (drafting) stringResource(R.string.new_session_draft_subtitle) else uiState.projectLabel,
                    subtitleLeading =
                        if (drafting) {
                            null
                        } else if (uiState.worktreeCheckout) {
                            RunleafTopBarSubtitleLeading.Worktree
                        } else {
                            uiState.projectBadge?.let { subject ->
                                resolvedBadge(subject).let { badge -> RunleafTopBarSubtitleLeading.Letter(badge.glyph, badge.accent) }
                            }
                        },
                    subtitleAccessory =
                        RunleafTopBarSubtitleAccessory.StatusDot(
                            uiState.connectionStatus.toRunleafSessionConnectionStatus(),
                        ),
                    leading =
                        openCodeDetailLeading(detailControl) {
                            logChatAction(ProductAnalytics.Action.CHAT_BACK)
                            onNavigateBack()
                        },
                    actions =
                        listOf(
                            RunleafTopBarAction.Icon(
                                imageVector = RunleafIcons.MoreVert,
                                contentDescription = stringResource(R.string.session_chat_more_options),
                                onClick = {
                                    logChatAction(ProductAnalytics.Action.CHAT_OPEN_OVERFLOW)
                                    menuExpanded = true
                                },
                            ),
                        ),
                    showDivider = true,
                )
            }
            // Hidden for now: status bar currently only shows context usage.
            // Session context remains available from the overflow menu.
            if (ShowsSessionStatusBar) {
                SessionStatusBar(
                    contextUsageFraction = uiState.contextUsageFraction,
                    onContextClick = {
                        logChatAction(ProductAnalytics.Action.CHAT_OPEN_SESSION_CONTEXT)
                        onSessionContextClick()
                    },
                )
            }
            uiState.archivedAtEpochMs?.let { archivedAt ->
                RunleafInlineNotice(
                    message = stringResource(R.string.session_chat_archived_banner, RelativeTimeFormatting.format(archivedAt).resolve()),
                    variant = RunleafInlineNoticeVariant.Banner,
                    action =
                        if (uiState.supportsArchivedSessions) {
                            RunleafInlineNoticeAction(
                                title = stringResource(R.string.archived_sessions_unarchive),
                                onClick = viewModel::unarchiveSession,
                            )
                        } else {
                            null
                        },
                    modifier =
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .widthIn(max = RunleafLayout.ContentMaxWidth)
                            .padding(horizontal = 14.dp)
                            .padding(top = 8.dp, bottom = 8.dp)
                            .testTag(SessionChatArchivedBannerTag),
                )
            }
            uiState.composer.modelNotice?.let { notice ->
                RunleafInlineNotice(
                    message = notice.resolve(),
                    modifier =
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .widthIn(max = RunleafLayout.ContentMaxWidth)
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 8.dp),
                )
            }

            val modelOptions = uiState.composer.modelOptions
            val noticeModelNames = remember(modelOptions) { SessionChatNoticeModelNames.from(modelOptions) }
            // The keyboard above the navigation bar lifts the whole chat area. Inset padding updates
            // in layout only, so a keyboard animation never recomposes the screen. It also consumes
            // that part of the inset: the composer below keeps a constant measured height instead of
            // writing a new one into composerOverlayHeightPx on every frame.
            RunleafReadableColumn(
                modifier =
                    Modifier
                        .weight(1f)
                        .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars)),
            ) {
                val draftState = uiState.newSessionDraft
                if (draftState != null) {
                    // The draft's empty timeline: the Run session in card between the header and the composer.
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(bottom = timelineBottomInset)
                                .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        RunSessionInCard(
                            state = draftState,
                            callbacks = newSessionDraftCallbacks,
                            compact = WindowInsets.isImeVisible,
                        )
                    }
                    if (composerStyle == SessionComposerStyle.OutlineFade) {
                        RunleafComposerScrim(composerOverlayHeight, Modifier.align(Alignment.BottomCenter))
                    }
                } else {
                    SessionChatTimelineView(
                        props =
                            SessionChatTimelineViewProps(
                                timeline = uiState.timeline,
                                messages = uiState.messages,
                                timelineFrame = uiState.timelineFrame,
                                isRefreshing = uiState.isRefreshing,
                                hasOlder = uiState.hasOlder,
                                isLoadingOlder = uiState.isLoadingOlder,
                                errorMessage = uiState.errorMessage?.resolve(),
                                sessionBranchPill = uiState.sessionBranchPill,
                                syncingIndicatorLabel = uiState.syncingIndicatorLabel,
                                workingIndicatorLabel = uiState.workingIndicatorLabel,
                                workingIndicatorFading = uiState.workingIndicatorFading,
                                isThinking = uiState.liveThoughtPartId != null,
                                sessionTodosVisible = sessionTodosPillVisible,
                                sessionTodoCompletedCount = uiState.sessionTodoCompletedCount,
                                sessionTodoTotalCount = uiState.sessionTodoTotalCount,
                                sessionTodoActivePreview = uiState.sessionTodoActivePreview?.content,
                                hideFloatStack =
                                    showSessionTodosSheet ||
                                        showSubagentsSheet ||
                                        uiState.shellOutput != null ||
                                        uiState.goal?.sheetOpen == true,
                                hideLiveRetryFailures = uiState.retryCard != null,
                                hideRetryCountdown = uiState.isRetrying,
                                noticeModelNames = noticeModelNames,
                                // Composer (+ shown snackbar) + 16 end-pin gap; Scroll to end
                                // uses this as-is (no extra scrollToEndPillBottomPadding).
                                bottomOverlayInset = timelineBottomInset + animatedSnackbarOverlayHeight,
                                composerStyle = composerStyle,
                                composerHeight = composerOverlayHeight,
                                activityItems =
                                    sessionChatActivityItems(
                                        uiState = uiState,
                                        speechPill = speechState.pill,
                                        composerKind =
                                            SessionChatComposerKind.resolve(
                                                isChildSession = isChildSession,
                                                hasPermission = uiState.permissionRequest != null && !uiState.permissionDockHidden,
                                                hasQuestion = uiState.questionRequest != null && !uiState.questionDockHidden,
                                            ),
                                    ),
                                isAwaitingUser = uiState.permissionRequest != null || uiState.questionRequest != null,
                                keyboardVisible = WindowInsets.isImeVisible,
                                onActivityClick = { item ->
                                    when (item) {
                                        SessionChatActivityItem.ReviewPermission -> viewModel.showPermissionDock()
                                        SessionChatActivityItem.AnswerQuestion -> viewModel.showQuestionDock()
                                        is SessionChatActivityItem.Subagents -> {
                                            if (!item.pill.needsInput || !viewModel.openWaitingSubagentRequest()) {
                                                logChatAction(ProductAnalytics.Action.CHAT_OPEN_SUBAGENTS)
                                                showSubagentsSheet = true
                                            }
                                        }
                                        is SessionChatActivityItem.SideQuestionsFailed -> viewModel.retrySideQuestions()
                                        is SessionChatActivityItem.SideQuestionsReady -> viewModel.openSideQuestionAnswer()
                                        is SessionChatActivityItem.Queued -> showPendingPromptsSheet = true
                                        SessionChatActivityItem.Thinking -> viewModel.openLiveThought()
                                        is SessionChatActivityItem.SpeechModelDownloading,
                                        SessionChatActivityItem.SpeechModelFailed,
                                        -> speechModels.openCard()
                                        SessionChatActivityItem.DictationReady -> {
                                            speechModels.readyShown()
                                            requestDictationOrStart()
                                        }
                                        SessionChatActivityItem.TryDictation -> requestDictationOrStart()
                                        else -> Unit
                                    }
                                },
                                onActivityClose = { item ->
                                    if (item is SessionChatActivityItem.SideQuestionsFailed) {
                                        viewModel.dismissFailedSideQuestions()
                                    } else if (item is SessionChatActivityItem.TryDictation) {
                                        speechModels.dismissInvite()
                                    }
                                },
                                onRefresh = viewModel::refreshMessages,
                                onRetry = viewModel::retryFailedTimeline,
                                onLoadOlder = viewModel::loadOlderMessages,
                                onSessionBranchClick = {
                                    logChatAction(ProductAnalytics.Action.CHAT_OPEN_CHANGES)
                                    onReviewChangesClick(uiState.changesNavigationTarget(currentWorktree))
                                },
                                onSessionBranchCopied = viewModel::branchNameCopied,
                                onSessionTodosClick = {
                                    logChatAction(ProductAnalytics.Action.CHAT_OPEN_TODOS)
                                    if (!blocksSessionTodosSheet) {
                                        showSessionTodosSheet = true
                                    }
                                },
                                onMessageActionsTap = {
                                    logChatAction(ProductAnalytics.Action.CHAT_OPEN_MESSAGE_ACTIONS)
                                    messageActionsTarget = it
                                },
                                onToolDetailTap = {
                                    logChatAction(ProductAnalytics.Action.CHAT_OPEN_TOOL_DETAIL)
                                    toolDetailTarget = it
                                },
                                onToolGroupTap = { target ->
                                    logChatAction(ProductAnalytics.Action.CHAT_OPEN_TOOL_GROUP)
                                    onToolGroupClick(
                                        target.toRoute(
                                            sessionId = sessionId,
                                            worktree = currentWorktree,
                                            transcriptWorktree = viewModel.transcriptDirectory() ?: currentWorktree,
                                            parentId = parentId ?: uiState.sessionParentId,
                                            owningTurnMessageId = uiState.owningTurnMessageId(target.messageId),
                                            supportsSessionMessageDiff = uiState.supportsSessionMessageDiff,
                                            lastTurnDiffUnavailable =
                                                uiState
                                                    .owningTurnMessageId(target.messageId)
                                                    ?.let(uiState::lastTurnSpansLocationChange) == true,
                                        ),
                                    )
                                },
                                onChildSessionTap = { childSessionId, childTitle ->
                                    logChatAction(ProductAnalytics.Action.CHAT_OPEN_CHILD_SESSION)
                                    onChildSessionClick(
                                        ChildSessionNavigationTarget(
                                            sessionId = childSessionId,
                                            sessionTitle = childTitle,
                                            worktree = currentWorktree,
                                        ),
                                    )
                                },
                                onChangesReviewTap = changesReview@{ assistantMessageId, initialFilePath ->
                                    logChatAction(ProductAnalytics.Action.CHAT_OPEN_CHANGES_FROM_TOOL)
                                    val target =
                                        uiState.fileChangeNavigationTarget(
                                            worktree = currentWorktree,
                                            assistantMessageId = assistantMessageId,
                                            initialFilePath = initialFilePath,
                                        ) ?: return@changesReview
                                    if (target.messageId?.let(uiState::lastTurnSpansLocationChange) == true) {
                                        viewModel.presentTurnDiffUnavailable()
                                        return@changesReview
                                    }
                                    onReviewChangesClick(target)
                                },
                                supportsSessionMessageDiff = uiState.supportsSessionMessageDiff,
                                unfoldedStepRails = uiState.unfoldedStepRails,
                                onToggleStepRailFold = viewModel::toggleStepRailFold,
                                presentedActivityCard = uiState.presentedActivityCard,
                                activityCardChildren = uiState.activityCardChildren,
                                activityCardFooters = uiState.activityCardFooters,
                                debouncedStepIds = uiState.debouncedStepIds,
                                onOpenActivityCard = { blockId ->
                                    logChatAction(ProductAnalytics.Action.CHAT_OPEN_TOOL_DETAIL)
                                    viewModel.openActivityCard(blockId)
                                },
                                onDismissActivityCard = viewModel::dismissActivityCard,
                                activityCardDetailStepId = uiState.activityCardDetailStepId,
                                onOpenActivityCardStep = { stepId ->
                                    logChatAction(ProductAnalytics.Action.CHAT_OPEN_TOOL_DETAIL)
                                    viewModel.openActivityCardStep(stepId)
                                },
                                onCloseActivityCardStep = viewModel::closeActivityCardStep,
                                imageViewer = uiState.imageViewer,
                                onOpenImageViewer = viewModel::openImageViewer,
                                onShowFullMessage = { target ->
                                    logChatAction(ProductAnalytics.Action.CHAT_SHOW_FULL_MESSAGE)
                                    selectTextTarget = target
                                },
                                onImageViewerPageChange = viewModel::showImageViewerPage,
                                onDismissImageViewer = viewModel::dismissImageViewer,
                                goal = uiState.goal,
                                onGoalClick = viewModel::openGoalSheet,
                                onGoalAction = viewModel::sendGoalAction,
                                onNewGoal = viewModel::startNewGoal,
                            ),
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                RunleafSnackbarHost(
                    message = uiState.snackbar?.toRunleafSnackbarMessage(),
                    onDismissed = viewModel::consumeSnackbar,
                    onAction = { message ->
                        val snackbar = uiState.snackbar?.takeIf { it.id == message.id }
                        when (val action = snackbar?.action) {
                            is SessionChatSnackbarAction.RetrySideQuestion -> viewModel.retrySideQuestions(action.id)
                            SessionChatSnackbarAction.RetryNewSessionDraft -> viewModel.sendPrompt()
                            null -> Unit
                        }
                    },
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = composerOverlayHeight),
                    onHeightChange = { snackbarOverlayHeight = it },
                )
                // Dictation notices have their own snackbar, stacked above the other one, so Undo never
                // waits behind another message and no other message replaces it.
                RunleafSnackbarHost(
                    message = uiState.dictationNotice?.toRunleafSnackbarMessage(),
                    onDismissed = viewModel.dictation::dismissNotice,
                    onAction = { viewModel.dictation.undo() },
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = composerOverlayHeight + snackbarOverlayHeight),
                    onHeightChange = { dictationSnackbarHeight = it },
                )

                Column(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                ) {
                    val overlayComposerKind =
                        SessionChatComposerKind.resolve(
                            isChildSession = isChildSession,
                            hasPermission = uiState.permissionRequest != null && !uiState.permissionDockHidden,
                            hasQuestion = uiState.questionRequest != null && !uiState.questionDockHidden,
                        )
                    if (overlayComposerKind == SessionChatComposerKind.Prompt) {
                        when {
                            uiState.atSuggestionsVisible ->
                                RunleafComposerSuggestionOverlay(
                                    items =
                                        uiState.atSuggestions.map { suggestion ->
                                            RunleafComposerSuggestionItem(
                                                id = suggestion.id,
                                                title = suggestion.title,
                                                subtitle =
                                                    suggestion.subtitle
                                                        ?: if (suggestion.filePath != null) stringResource(R.string.session_chat_suggestion_file) else null,
                                                leadingIcon = suggestion.leadingIcon,
                                            )
                                        },
                                    onSelect = { item ->
                                        viewModel.selectAtSuggestion(item.id)
                                    },
                                    emptyMessage = stringResource(R.string.session_chat_suggestion_no_matches),
                                    modifier =
                                        Modifier
                                            .padding(horizontal = 12.dp)
                                            .padding(bottom = 4.dp),
                                )
                            uiState.slashSuggestionsVisible ->
                                RunleafComposerSuggestionOverlay(
                                    items =
                                        uiState.slashSuggestions.map { suggestion ->
                                            RunleafComposerSuggestionItem(
                                                id = suggestion.id,
                                                title = suggestion.title,
                                                subtitle =
                                                    SessionChatGoalCopy
                                                        .commandSubtitle(uiState.goal?.goal)
                                                        ?.takeIf { suggestion.commandName == SessionGoalLimits.COMMAND }
                                                        ?.resolve()
                                                        ?: suggestion.subtitle,
                                                badge = suggestion.badge?.resolve(),
                                            )
                                        },
                                    onSelect = { item ->
                                        viewModel.selectSlashSuggestion(item.id)
                                    },
                                    emptyMessage = stringResource(R.string.session_chat_suggestion_no_commands),
                                    modifier =
                                        Modifier
                                            .padding(horizontal = 12.dp)
                                            .padding(bottom = 4.dp),
                                )
                        }
                    }

                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    val height = coordinates.size.height
                                    if (height != composerOverlayHeightPx) {
                                        composerOverlayHeightPx = height
                                    }
                                }.then(
                                    // Docked applies this inset inside its fill.
                                    if (composerStyle == SessionComposerStyle.Docked) {
                                        Modifier
                                    } else {
                                        Modifier.windowInsetsPadding(
                                            WindowInsets.ime.union(WindowInsets.navigationBars),
                                        )
                                    },
                                ),
                    ) {
                        // Suggestions float above this column. Corner pills float over the
                        // timeline, which reserves their row (SessionChatCornerSlotsLayout).
                        if (overlayComposerKind == SessionChatComposerKind.Prompt) {
                            uiState.sideQuestions.unsupportedNotice?.let { notice ->
                                RunleafInlineNotice(
                                    message = notice.resolve(),
                                    variant = RunleafInlineNoticeVariant.Banner,
                                    modifier =
                                        Modifier
                                            .padding(horizontal = 12.dp)
                                            .padding(bottom = 6.dp),
                                )
                            }
                        }

                        val sideQuestionMode = uiState.sideQuestions.composerMode
                        // A `/goal <objective>` draft (#1007): Send stays off while it is empty or over the limit.
                        val goalObjective =
                            if (uiState.goalCommandAvailable && !sideQuestionMode) {
                                SessionGoalDraft.objective(uiState.composer.text)
                            } else {
                                null
                            }
                        val blockedGoal = goalObjective != null && !SessionGoalDraft.canSend(goalObjective)
                        val blockedSideQuestion =
                            !uiState.sideQuestions.supported &&
                                SideQuestion.questionInDraft(uiState.composer.text) != null
                        val composerKind =
                            SessionChatComposerKind.resolve(
                                isChildSession = isChildSession,
                                hasPermission = uiState.permissionRequest != null && !uiState.permissionDockHidden,
                                hasQuestion = uiState.questionRequest != null && !uiState.questionDockHidden,
                            )
                        // This session's sent prompts, oldest first, for ↑ / ↓ recall in the composer.
                        val promptHistory =
                            remember(uiState.messages) {
                                uiState.messages
                                    .filter { it.role == MessageRole.User && !it.isPending && it.text.isNotBlank() }
                                    .map { it.text }
                            }
                        val composerState =
                            when (composerKind) {
                                SessionChatComposerKind.Permission -> {
                                    val request = uiState.permissionRequest
                                    RunleafSessionComposerState.Permission(
                                        requestId = request?.id.orEmpty(),
                                        sessionId = request?.sessionId.orEmpty(),
                                        permission = request?.permission.orEmpty(),
                                        patterns = request?.patterns.orEmpty(),
                                        files =
                                            request?.fileChanges.orEmpty().map { file ->
                                                RunleafSessionComposerState.PermissionFile(
                                                    path = file.path,
                                                    additions = file.additions,
                                                    deletions = file.deletions,
                                                )
                                            },
                                        alwaysPatterns = request?.always.orEmpty(),
                                        queuePosition = uiState.permissionQueuePosition,
                                        queueCount = uiState.permissionQueueCount,
                                        attribution =
                                            uiState.permissionAttribution?.let { attribution ->
                                                attribution.toComposerAttribution(
                                                    attribution.permissionSummary(
                                                        permission = request?.permission.orEmpty(),
                                                        target =
                                                            request?.fileChanges?.firstOrNull()?.path
                                                                ?: request?.patterns?.firstOrNull(),
                                                    ),
                                                )
                                            },
                                        submitting = uiState.permissionSubmitting,
                                        actionsEnabled = uiState.canMutate,
                                        errorMessage = uiState.permissionErrorMessage?.resolve(),
                                        note = uiState.permissionNote?.text,
                                        otherPendingInSessionCount = uiState.permissionOtherPendingInSession,
                                    )
                                }
                                SessionChatComposerKind.Question -> {
                                    val request = uiState.questionRequest
                                    val question = request?.questions?.getOrNull(uiState.questionWizardIndex)
                                    val questionCount = request?.questions?.size?.coerceAtLeast(1) ?: 1
                                    val index = uiState.questionWizardIndex.coerceIn(0, questionCount - 1)
                                    val answered =
                                        question != null &&
                                            isQuestionAnswerValid(
                                                question,
                                                QuestionAnswerDraft(
                                                    selectedLabels = uiState.questionSelectedLabels,
                                                    customText = uiState.questionCustomText,
                                                    customSelected = uiState.questionCustomSelected,
                                                ),
                                            )
                                    val submitting = uiState.questionSubmitting
                                    RunleafSessionComposerState.Question(
                                        requestId = request?.id.orEmpty(),
                                        sessionId = request?.sessionId.orEmpty(),
                                        questionIndex = index,
                                        questionCount = questionCount,
                                        header = question?.header.orEmpty(),
                                        question = question?.question.orEmpty(),
                                        options =
                                            question?.options.orEmpty().map { option ->
                                                RunleafSessionComposerState.QuestionOption(
                                                    label = option.label,
                                                    description = option.description,
                                                )
                                            },
                                        multiple = question?.multiple == true,
                                        minSelections = question?.minSelections,
                                        maxSelections = question?.maxSelections,
                                        customAllowed = question?.custom != false,
                                        selectedLabels = uiState.questionSelectedLabels,
                                        customText = uiState.questionCustomText,
                                        customSelected = uiState.questionCustomSelected,
                                        backEnabled = index > 0 && !submitting,
                                        nextEnabled = answered && index < questionCount - 1 && !submitting,
                                        submitEnabled = answered && index == questionCount - 1 && !submitting,
                                        submitting = submitting,
                                        errorMessage = uiState.questionErrorMessage?.resolve(),
                                        requestPosition = uiState.questionQueuePosition,
                                        requestCount = uiState.questionQueueCount,
                                        attribution =
                                            uiState.questionAttribution?.let {
                                                it.toComposerAttribution(it.questionSummary)
                                            },
                                    )
                                }
                                SessionChatComposerKind.ChildLockout ->
                                    RunleafSessionComposerState.ChildLockout(
                                        selectedModelLabel = uiState.composer.selectedModelLabel.resolve(),
                                        selectedVariantLabel = uiState.composer.selectedVariantLabel.resolve(),
                                        showVariant = uiState.composer.canSelectVariant,
                                    )
                                SessionChatComposerKind.Prompt ->
                                    RunleafSessionComposerState.Prompt(
                                        text = uiState.composer.text,
                                        mentionRanges = uiState.composer.mentionRanges,
                                        selectionStart = uiState.composer.cursor,
                                        selectionEnd = uiState.composer.cursor,
                                        selectionRevision = uiState.composer.selectionRevision,
                                        attachments =
                                            uiState.composer.attachments.map(AttachmentPresentationMapper::from),
                                        showPendingRevert = uiState.hasPendingRevert,
                                        selectedModelLabel = uiState.composer.selectedModelLabel.resolve(),
                                        selectedModeLabel = uiState.composer.selectedModeLabel,
                                        selectedVariantLabel = uiState.composer.selectedVariantLabel.resolve(),
                                        showVariant = uiState.composer.canSelectVariant,
                                        sendEnabled =
                                            (
                                                if (sideQuestionMode) {
                                                    // A side question answers with the session's own model.
                                                    uiState.composer.text.isNotBlank()
                                                } else {
                                                    uiState.composer.canSend &&
                                                        uiState.composer.selectedModel != null &&
                                                        uiState.composer.isModelSelectionReady &&
                                                        !uiState.isSending &&
                                                        !blockedSideQuestion &&
                                                        !blockedGoal
                                                }
                                            ) &&
                                                (sessionCreated || drafting) &&
                                                uiState.composerEnabled,
                                        attachEnabled =
                                            attachmentSources.isAttachEnabled &&
                                                (sessionCreated || drafting) &&
                                                uiState.composer.isModelSelectionReady &&
                                                !uiState.composer.isShellMode &&
                                                !sideQuestionMode,
                                        showStop = uiState.sessionStatusLabel != null,
                                        stopEnabled =
                                            !uiState.isAborting &&
                                                uiState.canMutate,
                                        followUpDelivery =
                                            uiState.composer.followUpDelivery.takeIf {
                                                uiState.composer.supportsFollowUpDelivery && !sideQuestionMode
                                            },
                                        showDictationButton = dictationSupport.showsMic || speechState.downloadable,
                                        dictationProgress = speechState.micProgress,
                                        shellMode = uiState.composer.isShellMode && !sideQuestionMode,
                                        sideQuestionMode = sideQuestionMode,
                                        suggestionsOpen = uiState.atSuggestionsVisible || uiState.slashSuggestionsVisible,
                                        promptHistory = promptHistory,
                                        placeholder =
                                            stringResource(R.string.session_chat_goal_resume_placeholder)
                                                .takeIf { SessionChatGoalCopy.resumesAfterReply(uiState.goal) && !sideQuestionMode },
                                        argumentHint =
                                            stringResource(R.string.session_chat_goal_objective_hint).takeIf {
                                                goalObjective != null && SessionGoalDraft.awaitsObjective(uiState.composer.text)
                                            },
                                        note = goalObjective?.let { goalObjectiveNote(it) },
                                    )
                            }
                        // Drops attach only where the Attach button would: a prompt composer that takes attachments.
                        val promptAttachEnabled =
                            (composerState as? RunleafSessionComposerState.Prompt)?.attachEnabled == true &&
                                uiState.dictation == null
                        SideEffect { attachDropEnabled = promptAttachEnabled }
                        val composerFocus = rememberRunleafSessionComposerFocus()
                        KeyboardShortcutHandler(
                            KeyboardShortcutAction.FocusComposer,
                            enabled = composerKind == SessionChatComposerKind.Prompt,
                        ) {
                            composerFocus.requestFocus()
                        }
                        // Esc twice interrupts a busy turn, through the same abort as Stop.
                        KeyboardInterruptHandler(
                            enabled = uiState.sessionStatusLabel != null && !uiState.isAborting && uiState.canMutate,
                        ) {
                            viewModel.abort()
                        }
                        val interruptArmed = rememberKeyboardInterruptArmed()
                        val openModelPicker: () -> Unit = {
                            if (uiState.composer.modelOptions.isEmpty()) {
                                viewModel.retryModelCatalog()
                            } else {
                                logChatAction(ProductAnalytics.Action.COMPOSER_OPEN_MODEL_PICKER)
                                modelPickerLocation =
                                    ModelPickerLocation.opening(
                                        ModelPickerContent.build(
                                            uiState.composer.modelOptions,
                                            uiState.composer.modelPreferences,
                                            uiState.composer.selectedModel?.option,
                                        ),
                                    )
                                activePicker = ComposerPickerKind.Model
                            }
                        }
                        val promptComposerShown = composerKind == SessionChatComposerKind.Prompt && uiState.dictation == null
                        // Ctrl+N: a new session in this chat's project (a subagent's too), opened like
                        // Home's New session. Home stands down while this chat shows beside it.
                        KeyboardShortcutHandler(
                            KeyboardShortcutAction.NewSession,
                            enabled = onNewSessionRequested != null && sessionCreated && currentWorktree.isNotEmpty(),
                        ) {
                            onNewSessionRequested?.invoke(viewModel.prepareNewSessionDraft())
                        }
                        KeyboardShortcutHandler(KeyboardShortcutAction.CommandPalette, enabled = promptComposerShown) {
                            viewModel.openCommands()
                        }
                        KeyboardShortcutHandler(KeyboardShortcutAction.ModelPicker, enabled = promptComposerShown) {
                            openModelPicker()
                        }
                        val dictationCard =
                            uiState.dictation?.let { ComposerDictationCardModel(it, dictationElapsedSeconds) }
                        RunleafSessionComposer(
                            state = composerState,
                            modifier = Modifier.sessionChatPanelPulse(uiState.inboxPanelPulse),
                            focus = composerFocus,
                            dictation = dictationCard,
                            takeover =
                                speechState.setup?.let { card ->
                                    {
                                        SpeechModelsCardView(
                                            card = card,
                                            spoken = speechState.spoken,
                                            actions = composerSpeechModelsCardActions(speechModels, onOpenSpeechModels),
                                            docked = true,
                                        )
                                    }
                                },
                            interruptArmed = interruptArmed,
                            style = composerStyle,
                            onAction = { action ->
                                when (action) {
                                    is RunleafSessionComposerAction.TextChanged ->
                                        viewModel.updateComposerText(action.text, action.selectionStart)
                                    RunleafSessionComposerAction.SelectModel -> openModelPicker()
                                    RunleafSessionComposerAction.SelectMode -> {
                                        logChatAction(ProductAnalytics.Action.COMPOSER_OPEN_MODE_PICKER)
                                        activePicker = ComposerPickerKind.Mode
                                    }
                                    RunleafSessionComposerAction.SelectVariant -> {
                                        logChatAction(ProductAnalytics.Action.COMPOSER_OPEN_VARIANT_PICKER)
                                        activePicker = ComposerPickerKind.Variant
                                    }
                                    RunleafSessionComposerAction.OpenCommands -> viewModel.openCommands()
                                    RunleafSessionComposerAction.Attach -> {
                                        logChatAction(ProductAnalytics.Action.COMPOSER_ATTACH)
                                        when {
                                            attachmentSources.showsSourceSheet -> showAttachmentSource = true
                                            attachmentSources.photos -> photoPicker.launch(attachmentSources.galleryRequest())
                                            attachmentSources.files -> documentPicker.launch(arrayOf("*/*"))
                                        }
                                    }
                                    is RunleafSessionComposerAction.RemoveAttachment -> viewModel.removeAttachment(action.id)
                                    is RunleafSessionComposerAction.PasteContent -> attachPasted(action.content)
                                    RunleafSessionComposerAction.CancelRevert -> viewModel.cancelRevert()
                                    RunleafSessionComposerAction.ExitShellMode -> viewModel.exitShellMode()
                                    RunleafSessionComposerAction.ExitSideQuestionMode -> viewModel.exitSideQuestionMode()
                                    RunleafSessionComposerAction.Send -> viewModel.sendPrompt()
                                    RunleafSessionComposerAction.ToggleFollowUp -> viewModel.toggleFollowUp()
                                    RunleafSessionComposerAction.Stop -> viewModel.abort()
                                    is RunleafSessionComposerAction.AllowPermissionOnce ->
                                        viewModel.allowPermissionOnce(action.requestId, action.sessionId)
                                    is RunleafSessionComposerAction.DenyPermission ->
                                        viewModel.denyPermission(action.requestId, action.sessionId)
                                    is RunleafSessionComposerAction.AlwaysAllowPermission ->
                                        viewModel.alwaysAllowPermission(action.requestId, action.sessionId)
                                    is RunleafSessionComposerAction.OpenPermissionNote ->
                                        viewModel.openPermissionNote(action.requestId, action.sessionId)
                                    is RunleafSessionComposerAction.PermissionNoteChanged ->
                                        viewModel.updatePermissionNote(action.requestId, action.text)
                                    is RunleafSessionComposerAction.CancelPermissionNote ->
                                        viewModel.cancelPermissionNote(action.requestId)
                                    is RunleafSessionComposerAction.SendPermissionNote ->
                                        viewModel.sendPermissionNote(action.requestId, action.sessionId)
                                    is RunleafSessionComposerAction.HidePermission ->
                                        viewModel.hidePermissionDock(action.requestId)
                                    is RunleafSessionComposerAction.HideQuestion ->
                                        viewModel.hideQuestionDock(action.requestId)
                                    is RunleafSessionComposerAction.PageRequest ->
                                        if (composerKind == SessionChatComposerKind.Permission) {
                                            viewModel.pagePermission(action.delta)
                                        } else {
                                            viewModel.pageQuestion(action.delta)
                                        }
                                    is RunleafSessionComposerAction.OpenRequestSession -> {
                                        val attribution =
                                            listOfNotNull(uiState.permissionAttribution, uiState.questionAttribution)
                                                .firstOrNull { it.sessionId == action.sessionId }
                                        if (attribution != null) {
                                            logChatAction(ProductAnalytics.Action.CHAT_OPEN_CHILD_SESSION)
                                            onChildSessionClick(
                                                ChildSessionNavigationTarget(
                                                    sessionId = attribution.sessionId,
                                                    sessionTitle = attribution.sessionTitle,
                                                    worktree = currentWorktree,
                                                ),
                                            )
                                        }
                                    }
                                    is RunleafSessionComposerAction.ToggleQuestionOption ->
                                        viewModel.toggleQuestionOption(action.requestId, action.sessionId, action.label)
                                    is RunleafSessionComposerAction.ToggleQuestionCustom ->
                                        viewModel.toggleQuestionCustom(action.requestId, action.sessionId)
                                    is RunleafSessionComposerAction.QuestionCustomTextChanged ->
                                        viewModel.updateQuestionCustomText(action.requestId, action.sessionId, action.text)
                                    is RunleafSessionComposerAction.QuestionBack ->
                                        viewModel.questionBack(action.requestId, action.sessionId)
                                    is RunleafSessionComposerAction.QuestionNext ->
                                        viewModel.questionNext(action.requestId, action.sessionId)
                                    is RunleafSessionComposerAction.SubmitQuestion ->
                                        viewModel.submitQuestion(action.requestId, action.sessionId)
                                    is RunleafSessionComposerAction.DismissQuestion ->
                                        viewModel.dismissQuestion(action.requestId, action.sessionId)
                                    RunleafSessionComposerAction.BackToMainSession -> {
                                        logChatAction(ProductAnalytics.Action.CHAT_BACK)
                                        onNavigateBack()
                                    }
                                    RunleafSessionComposerAction.BeginDictation -> requestDictationOrStart()
                                    RunleafSessionComposerAction.DictationCancelRecording -> viewModel.dictation.cancelRecording()
                                    RunleafSessionComposerAction.DictationDone -> viewModel.dictation.done()
                                    RunleafSessionComposerAction.DictationDiscard -> viewModel.dictation.discard()
                                    RunleafSessionComposerAction.DictationClearSelection -> viewModel.dictation.clearSelection()
                                    RunleafSessionComposerAction.DictationRecordMore,
                                    RunleafSessionComposerAction.DictationRerecord,
                                    -> requestDictationOrStart()
                                    RunleafSessionComposerAction.DictationInsert -> viewModel.dictation.insert()
                                    is RunleafSessionComposerAction.DictationSelect -> viewModel.dictation.select(action.recordingId)
                                    RunleafSessionComposerAction.DictationDelete -> viewModel.dictation.deleteSelected()
                                    RunleafSessionComposerAction.DictationClear -> viewModel.dictation.clear()
                                    RunleafSessionComposerAction.DictationCancel -> viewModel.dictation.cancel()
                                    RunleafSessionComposerAction.DictationOpenSettings -> {
                                        externalOpener.open(ExternalTarget.AppSettings)
                                    }
                                    RunleafSessionComposerAction.DictationDownload ->
                                        startDictationModelDownload(false)
                                    RunleafSessionComposerAction.DictationRetry -> {
                                        coroutineScope.launch {
                                            val support = probeDictationSupport(context, dictationLocale)
                                            dictationSupport = support
                                            when (support) {
                                                is DictationSupport.Ready -> requestDictationOrStart()
                                                is DictationSupport.ModelNotInstalled ->
                                                    showDictationModelCard(downloading = false)
                                                is DictationSupport.ModelDownloading -> {
                                                    showDictationModelCard(downloading = true)
                                                    startDictationModelDownload(true)
                                                }
                                                DictationSupport.PermissionDenied -> requestDictationOrStart()
                                                DictationSupport.Hidden -> viewModel.dictation.cancel()
                                            }
                                        }
                                    }
                                }
                            },
                            status = uiState.retryCard?.let { card ->
                                {
                                    val liveBody =
                                        SessionChatTimelineBlocks.newestLiveRetryProviderBody(uiState.messages)
                                    SessionRetryCountdown(
                                        card = card,
                                        onOpenLink = { externalOpener.open(ExternalTarget.Web(it)) },
                                        onOpenBody =
                                            liveBody?.let { body ->
                                                {
                                                    toolDetailTarget =
                                                        sessionFailureDetailTarget(
                                                            text =
                                                                card.message?.let(UiText::verbatim)
                                                                    ?: UiText.resource(R.string.session_list_status_retrying),
                                                            providerBody = body,
                                                            action = null,
                                                            actionLabel = null,
                                                            linkLabel = card.actionLabel,
                                                            link = card.actionLink,
                                                        )
                                                }
                                            },
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }

        SessionChatMessageActionsSheet(
            target = messageActionsTarget,
            onDismiss = { messageActionsTarget = null },
            onRevertMessage = viewModel::revertMessage,
            onForkFromMessage = viewModel::forkFromMessage,
            onSelectText = { selectTextTarget = it },
        )

        SessionChatSelectTextSheet(
            target = selectTextTarget,
            onDismiss = { selectTextTarget = null },
        )

        SessionChatPendingPromptsSheet(
            visible = showPendingPromptsSheet,
            prompts = uiState.pendingPrompts,
            onDismiss = { showPendingPromptsSheet = false },
            onSteer = viewModel::steerPendingPrompt,
            onQueue = viewModel::queuePendingPrompt,
            onDelete = viewModel::cancelPendingPrompt,
            onClearAll = viewModel::clearPendingPrompts,
        )

        SessionChatSideQuestionSheet(
            answer = uiState.sideQuestions.presentedAnswer,
            onCopy = viewModel::sideQuestionAnswerCopied,
            onClose = viewModel::closeSideQuestionAnswer,
        )

        SessionChatToolDetailSheet(
            target = toolDetailTarget,
            onDismiss = { toolDetailTarget = null },
            onFailureAction = { action ->
                when (action) {
                    FailureAction.PickModel ->
                        activePicker = ComposerPickerKind.Model
                    FailureAction.Compact -> viewModel.compactCurrentSession()
                    FailureAction.Copy -> Unit
                }
            },
            onOpenLink = { externalOpener.open(ExternalTarget.Web(it)) },
        )
        // The thought opened from the Thinking pill. The Screen Model owns it, so the text keeps
        // streaming in and settles in place (#1118). It rests at half height from the first
        // frame, so streaming grows the body inside it and never moves the sheet or its footer.
        val thinkingLabel = stringResource(R.string.component_thinking_ellipsis)
        SessionChatToolDetailSheet(
            target = uiState.presentedThought?.detailTarget(thinkingLabel, rememberUiTextLookup()),
            onDismiss = viewModel::closeThought,
            onOpenLink = { externalOpener.open(ExternalTarget.Web(it)) },
            height = RunleafBottomSheetHeight.Half,
            followsBottom = uiState.presentedThought?.isStreaming == true,
        )

        // Waits for any screen-local sheet to close so the Timeline Style picker never
        // stacks on one.
        val screenSheetOpen =
            messageActionsTarget != null ||
                showPendingPromptsSheet ||
                toolDetailTarget != null ||
                uiState.presentedThought != null ||
                showSessionTodosSheet ||
                showSubagentsSheet ||
                showViewOptionsSheet ||
                uiState.shellOutput != null ||
                uiState.goal?.sheetOpen == true ||
                showAttachmentSource ||
                activePicker != null ||
                showDeleteConfirmation
        LaunchedEffect(screenSheetOpen) { viewModel.setScreenSheetOpen(screenSheetOpen) }
        SessionChatViewOptionsSheet(
            visible = showViewOptionsSheet,
            supportsFollowUpDelivery = uiState.composer.supportsFollowUpDelivery,
            onDismiss = { showViewOptionsSheet = false },
            callbacks = SessionChatViewOptionsCallbacks(onFollowUpDeliveryChange = viewModel::setFollowUpDelivery),
        )
        SessionChatTimelineStylePickerSheet(
            visible = uiState.timelineStylePickerVisible && !screenSheetOpen,
            options = uiState.timelineStylePickerOptions,
            onUse = viewModel::chooseTimelineStyleFromPicker,
            onDismiss = viewModel::dismissTimelineStylePicker,
        )

        SessionChatBackgroundWorkSheet(
            visible = showSubagentsSheet,
            subagents = uiState.subagents,
            shells = uiState.shells,
            onOpenShell = { shell -> viewModel.openShellOutput(shell.id) },
            onOpenSubagent = { subagent ->
                val childId = subagent.childSessionId ?: return@SessionChatBackgroundWorkSheet
                logChatAction(ProductAnalytics.Action.CHAT_OPEN_CHILD_SESSION)
                onChildSessionClick(
                    ChildSessionNavigationTarget(
                        sessionId = childId,
                        sessionTitle = subagent.title ?: subagent.agentName,
                        worktree = currentWorktree,
                    ),
                )
            },
            onDismiss = { showSubagentsSheet = false },
            doneUnseen = uiState.backgroundWorkDoneUnseen,
            onDoneVisibleChange = viewModel::setBackgroundWorkDoneVisible,
        )

        SessionChatShellOutputSheet(
            sheet = uiState.shellOutput,
            onCopy = viewModel::copyShellOutput,
            onStop = viewModel::stopShell,
            onObservedChange = viewModel::setShellOutputObserved,
            onDismiss = viewModel::closeShellOutput,
        )

        SessionChatGoalSheet(
            state = uiState.goal,
            onDismiss = viewModel::closeGoalSheet,
            onAction = viewModel::sendGoalAction,
            onNewGoal = viewModel::startNewGoal,
            onToggleObjective = viewModel::toggleGoalObjective,
        )

        SessionChatTodosSheet(
            visible = showSessionTodosSheet,
            todos = uiState.sessionTodos,
            completedCount = uiState.sessionTodoCompletedCount,
            totalCount = maxOf(uiState.sessionTodoTotalCount, 1),
            onDismiss = { showSessionTodosSheet = false },
        )

        RunleafBottomSheet(
            visible = showAttachmentSource,
            title = stringResource(R.string.session_chat_attachment_source_title),
            onDismissRequest = {
                logAttachmentSourceAction(ProductAnalytics.Action.ATTACH_SOURCE_DISMISS)
                showAttachmentSource = false
            },
        ) {
            if (attachmentSources.photos) {
                RunleafBottomSheetEntry(
                    title =
                        stringResource(
                            if (attachmentSources.acceptsAnyType) {
                                R.string.session_chat_attachment_source_media
                            } else {
                                R.string.session_chat_attachment_source_photos
                            },
                        ),
                    startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.Description),
                    onClick = {
                        logAttachmentSourceAction(ProductAnalytics.Action.ATTACH_PICK_PHOTOS)
                        showAttachmentSource = false
                        photoPicker.launch(attachmentSources.galleryRequest())
                    },
                )
            }
            if (attachmentSources.files) {
                RunleafBottomSheetEntry(
                    title = stringResource(R.string.session_chat_attachment_source_files),
                    startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.Folder),
                    onClick = {
                        logAttachmentSourceAction(ProductAnalytics.Action.ATTACH_PICK_FILES)
                        showAttachmentSource = false
                        documentPicker.launch(arrayOf("*/*"))
                    },
                )
            }
            if (attachmentSources.logFile) {
                RunleafBottomSheetEntry(
                    title = stringResource(R.string.session_chat_attachment_source_log_file),
                    startDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.List),
                    onClick = {
                        logAttachmentSourceAction(ProductAnalytics.Action.ATTACH_PICK_LOG_FILE)
                        showAttachmentSource = false
                        attachDiagnosticLog()
                    },
                )
            }
        }

        SessionChatPickerSheet(
            activePicker = activePicker,
            modelLocation = modelPickerLocation,
            modelFilterText = modelFilterText,
            modelOptions = uiState.composer.modelOptions,
            modelPreferences = uiState.composer.modelPreferences,
            selectedModel = uiState.composer.selectedModel,
            selectedMode = uiState.composer.selectedMode,
            selectableAgents = uiState.composer.selectableAgents,
            selectedVariant = uiState.composer.selectedVariant,
            variantOptions = uiState.composer.variantOptions,
            onDismiss = {
                activePicker = null
                modelPickerLocation = ModelPickerLocation()
                modelFilterText = ""
            },
            onModelLocationChange = { modelPickerLocation = it },
            onModelFilterTextChange = { modelFilterText = it },
            onSelectModel = { model ->
                viewModel.selectModel(model)
                activePicker = null
                modelPickerLocation = ModelPickerLocation()
                modelFilterText = ""
            },
            onToggleFavorite = viewModel::toggleFavoriteModel,
            onSetModelVisible = viewModel::setModelVisible,
            onSetProviderVisibility = viewModel::setProviderVisibility,
            onSelectMode = { mode ->
                viewModel.selectMode(mode)
                activePicker = null
            },
            onApplyModelOptions = { variant, fast ->
                viewModel.applyModelOptions(variant, fast)
                activePicker = null
            },
        )

        RunleafDialog(
            visible = uiState.rename.isDialogVisible,
            title = stringResource(R.string.session_chat_rename_dialog_title),
            primaryOption =
                RunleafDialogOption(
                    title = stringResource(R.string.session_chat_rename_dialog_save),
                    enabled =
                        !uiState.rename.isSubmitting &&
                            uiState.canMutate,
                    onClick = viewModel::confirmRenameSession,
                ),
            secondaryOption =
                RunleafDialogOption(
                    title = stringResource(R.string.common_cancel),
                    enabled = !uiState.rename.isSubmitting,
                    onClick = viewModel::cancelRenameSession,
                ),
            textField =
                RunleafDialogTextField(
                    value = uiState.rename.draftTitle,
                    onValueChange = viewModel::updateRenameDraft,
                    hint = stringResource(R.string.session_chat_title_hint),
                    enabled = !uiState.rename.isSubmitting,
                    errorMessage = uiState.rename.errorMessage?.resolve(),
                ),
            onDismissRequest = {
                if (!uiState.rename.isSubmitting) {
                    viewModel.cancelRenameSession()
                }
            },
        )

        RunleafBottomSheet(
            visible = uiState.commandsSheetVisible,
            title =
                stringResource(
                    if (uiState.mcpPageVisible) R.string.session_chat_commands_mcp_title else R.string.session_chat_commands_title,
                ),
            onDismissRequest = viewModel::dismissCommands,
            headerLeadingAction =
                if (uiState.mcpPageVisible) {
                    RunleafBottomSheetHeaderAction(
                        imageVector = RunleafIcons.ArrowBack,
                        contentDescription = stringResource(R.string.session_chat_commands_back),
                        onClick = viewModel::closeMcpServers,
                    )
                } else {
                    null
                },
        ) {
            if (uiState.mcpPageVisible) {
                BackHandler(onBack = viewModel::closeMcpServers)
                SessionChatMcpServersSheetContent(
                    servers = uiState.mcpServers,
                    loading = uiState.mcpLoading,
                    errorMessage = uiState.mcpErrorMessage?.resolve(),
                    summary = uiState.mcpSummary,
                )
            } else {
                CommandsActionTileGrid(
                    actions = uiState.visibleClientSlashActions,
                    canMutate = sessionCreated && uiState.canMutate,
                    mcpBadge = uiState.mcpSummary.toActionTileBadge(),
                    onAction = viewModel::runClientSlashAction,
                )
            }
        }

        RunleafDialog(
            visible = uiState.forkDialogVisible,
            title = stringResource(R.string.session_chat_fork_dialog_title),
            primaryOption =
                RunleafDialogOption(
                    title = stringResource(R.string.session_chat_fork_dialog_confirm),
                    enabled =
                        !uiState.forkSubmitting &&
                            uiState.canMutate,
                    onClick = viewModel::confirmFork,
                ),
            secondaryOption =
                RunleafDialogOption(
                    title = stringResource(R.string.common_cancel),
                    enabled = !uiState.forkSubmitting,
                    onClick = viewModel::cancelForkDialog,
                ),
            textField =
                RunleafDialogTextField(
                    value = uiState.forkDraftTitle,
                    onValueChange = viewModel::updateForkDraft,
                    hint = stringResource(R.string.session_chat_title_hint),
                    enabled = !uiState.forkSubmitting,
                    errorMessage = uiState.forkErrorMessage?.resolve(),
                ),
            onDismissRequest = {
                if (!uiState.forkSubmitting) {
                    viewModel.cancelForkDialog()
                }
            },
        )

        RunleafDialog(
            visible = uiState.forkResultVisible,
            title = stringResource(R.string.session_chat_fork_result_title),
            subtitle = stringResource(R.string.session_chat_fork_result_message_ready, uiState.forkedSessionTitle),
            primaryOption =
                RunleafDialogOption(
                    title = stringResource(R.string.session_chat_fork_result_open),
                    onClick = viewModel::chooseForkOpen,
                ),
            secondaryOption =
                RunleafDialogOption(
                    title = stringResource(R.string.session_chat_fork_result_stay_here),
                    onClick = viewModel::chooseForkStay,
                ),
            onDismissRequest = viewModel::chooseForkStay,
        )

        AnimatedVisibility(
            visible = attachDropSummary != null,
            enter = fadeIn(tween(durationMillis = 120)),
            exit = fadeOut(tween(durationMillis = 120)),
        ) {
            // Keeps the last summary while fading out.
            val summary = remember { mutableStateOf<AttachmentDropSummary?>(null) }
            attachDropSummary?.let { summary.value = it }
            summary.value?.let { shown ->
                RunleafDropOverlay(
                    variant = if (shown.rejected) RunleafDropOverlayVariant.Reject else RunleafDropOverlayVariant.Accept,
                    title = shown.title.resolve(),
                    subtitle = shown.subtitle.resolve(),
                    previews = shown.previews.map { it.toAttachmentVariant() },
                )
            }
        }
    }
}


@Composable
private fun SessionStatusBar(
    contextUsageFraction: Float?,
    onContextClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RunleafSessionStatusBar(
        contextUsageFraction = contextUsageFraction,
        onContextClick = onContextClick,
        modifier = modifier,
    )
}

/** Temporarily off: bar currently only shows context usage. */
private const val ShowsSessionStatusBar = false

/** Animation label for tooling; not shown to users. */
private const val SNACKBAR_INSET_ANIMATION_LABEL = "sessionChatSnackbarInset"

private fun logChatAction(actionId: String) {
    ProductAnalytics.logUserAction(
        screenId = ProductAnalytics.Screen.SESSION_CHAT,
        actionId = actionId,
    )
}

private fun logOverflowAction(actionId: String) {
    ProductAnalytics.logUserAction(
        screenId = ProductAnalytics.Screen.SESSION_OVERFLOW,
        actionId = actionId,
    )
}

private fun logAttachmentSourceAction(actionId: String) {
    ProductAnalytics.logUserAction(
        screenId = ProductAnalytics.Screen.SESSION_ATTACHMENT_SOURCE,
        actionId = actionId,
    )
}

private fun SessionConnectionStatus.toRunleafSessionConnectionStatus(): RunleafSessionConnectionStatus =
    when (this) {
        SessionConnectionStatus.Live -> RunleafSessionConnectionStatus.Live
        SessionConnectionStatus.Connecting -> RunleafSessionConnectionStatus.Connecting
        SessionConnectionStatus.Offline -> RunleafSessionConnectionStatus.Offline
        SessionConnectionStatus.AuthFailed -> RunleafSessionConnectionStatus.AuthFailed
    }

@Composable
private fun SessionChatSnackbar.toRunleafSnackbarMessage(): RunleafSnackbarMessage =
    RunleafSnackbarMessage(
        text = message.resolve(),
        variant =
            when (tone) {
                SessionChatSnackbarTone.Default -> RunleafSnackbarVariant.Default
                SessionChatSnackbarTone.Error -> RunleafSnackbarVariant.Error
            },
        actionLabel = action?.label,
        id = id,
    )

/** A dictation notice: its title, a one-line detail, and Undo while it can be undone. */
@Composable
private fun DictationNotice.toRunleafSnackbarMessage(): RunleafSnackbarMessage =
    RunleafSnackbarMessage(
        text = listOfNotNull(dictationNoticeTitle(kind).resolve(), detail?.resolve()?.let(::snackbarDetailLine)).joinToString("\n"),
        actionLabel = if (canUndo) stringResource(R.string.dictation_undo) else null,
        id = id,
    )

/** The detail on one short line, so a long recording does not fill the snackbar. */
private fun snackbarDetailLine(detail: String): String {
    val line = detail.lines().first().trim()
    if (line.length <= SNACKBAR_DETAIL_MAX_CHARS) return line
    return line.take(SNACKBAR_DETAIL_MAX_CHARS).trimEnd() + "…"
}

private const val SNACKBAR_DETAIL_MAX_CHARS = 80

/** The Commands sheet: the visible actions as tiles in headed groups (Session, History, Project). */
@Composable
private fun CommandsActionTileGrid(
    actions: List<ClientSlashAction>,
    canMutate: Boolean,
    mcpBadge: RunleafActionTileBadge?,
    onAction: (ClientSlashAction) -> Unit,
) {
    Column(modifier = Modifier.padding(bottom = 4.dp)) {
        ClientSlashActionCatalog.sections(actions).forEach { section ->
            RunleafSectionHeader(
                title = stringResource(section.group.titleRes()),
                modifier = Modifier.testTag(commandsSectionTestTag(section.group)),
            )
            RunleafActionTileGrid(
                itemCount = section.actions.size,
                modifier = Modifier.padding(vertical = 4.dp),
            ) { index ->
                val action = section.actions[index]
                val requiresLive =
                    action == ClientSlashAction.New ||
                        action == ClientSlashAction.Fork ||
                        action == ClientSlashAction.Terminal ||
                        action == ClientSlashAction.Files
                RunleafActionTile(
                    icon = action.tileIcon(),
                    label = stringResource(action.tileLabelRes()),
                    onClick = { onAction(action) },
                    enabled = !requiresLive || canMutate,
                    accessibilityLabel = stringResource(action.descriptionRes()),
                    badge = if (action == ClientSlashAction.Mcp) mcpBadge else null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Test tag of a Commands sheet group header. */
internal fun commandsSectionTestTag(group: ClientSlashActionGroup): String = "sessionCommandsSection_${group.name}"

private fun ClientSlashActionGroup.titleRes(): Int =
    when (this) {
        ClientSlashActionGroup.Session -> R.string.session_chat_commands_group_session
        ClientSlashActionGroup.History -> R.string.session_chat_commands_group_history
        ClientSlashActionGroup.Project -> R.string.session_chat_commands_group_project
    }

private fun ClientSlashAction.tileLabelRes(): Int =
    when (this) {
        ClientSlashAction.New -> R.string.session_chat_commands_new_label
        ClientSlashAction.Fork -> R.string.session_chat_commands_fork_label
        ClientSlashAction.Undo -> R.string.session_chat_commands_undo_label
        ClientSlashAction.Redo -> R.string.session_chat_commands_redo_label
        ClientSlashAction.Compact -> R.string.session_chat_commands_compact_label
        ClientSlashAction.Terminal -> R.string.session_chat_commands_terminal_label
        ClientSlashAction.Files -> R.string.session_chat_commands_files_label
        ClientSlashAction.Mcp -> R.string.session_chat_commands_mcp_label
        ClientSlashAction.Btw -> R.string.session_chat_commands_btw_label
    }

private fun ClientSlashAction.descriptionRes(): Int =
    when (this) {
        ClientSlashAction.New -> R.string.session_chat_commands_new_description
        ClientSlashAction.Fork -> R.string.session_chat_commands_fork_description
        ClientSlashAction.Undo -> R.string.session_chat_commands_undo_description
        ClientSlashAction.Redo -> R.string.session_chat_commands_redo_description
        ClientSlashAction.Compact -> R.string.session_chat_commands_compact_description
        ClientSlashAction.Terminal -> R.string.session_chat_commands_terminal_description
        ClientSlashAction.Files -> R.string.session_chat_commands_files_description
        ClientSlashAction.Mcp -> R.string.session_chat_commands_mcp_description
        ClientSlashAction.Btw -> R.string.session_chat_commands_btw_description
    }

private fun ClientSlashAction.tileIcon(): ImageVector =
    when (this) {
        ClientSlashAction.New -> RunleafIcons.Add
        ClientSlashAction.Terminal -> RunleafIcons.Terminal
        ClientSlashAction.Files -> RunleafIcons.Folder
        ClientSlashAction.Fork -> RunleafIcons.CallSplit
        ClientSlashAction.Undo -> RunleafIcons.Undo
        ClientSlashAction.Redo -> RunleafIcons.Redo
        ClientSlashAction.Compact -> RunleafIcons.VerticalAlignCenter
        ClientSlashAction.Mcp -> RunleafIcons.Plug
        ClientSlashAction.Btw -> RunleafIcons.SubdirectoryArrowRight
    }

internal fun sessionChatViewModelKey(
    sessionId: String,
    worktree: String,
    optimisticNavigationInstanceId: String?,
): String = optimisticNavigationInstanceId?.let { "$sessionId-$worktree-$it" } ?: "$sessionId-$worktree"

@Preview(showBackground = true)
@Composable
private fun SessionChatScreenPreview() {
    RunleafTheme(darkTheme = false) {
        SessionChatScreen(
            sessionId = "1",
            sessionTitle = "Importing icons explanation",
            worktree = "/Users/demo/opencode-mobile",
        )
    }
}

/**
 * Session Chat ⋯ → "Move to worktree…": the project's worktrees, the current one checked, then
 * "New worktree…", whose form replaces the list in the same sheet.
 */
@Composable
private fun SessionChatMoveToWorktreeSheet(
    state: SessionChatWorktreeMoveUiState,
    onDismiss: () -> Unit,
    onMove: (String) -> Unit,
    onNewWorktree: () -> Unit,
    formCallbacks: WorktreeCreateFormCallbacks,
) {
    val form = state.form
    RunleafBottomSheet(
        visible = state.sheetVisible,
        title = if (form != null) stringResource(R.string.worktree_form_title) else stringResource(R.string.session_chat_move_worktree_sheet_title),
        onDismissRequest = onDismiss,
        headerTrailingAction = form?.let { worktreeCreateBackAction(it, formCallbacks) },
        keyboard = if (form != null && !form.basePickerVisible) RunleafBottomSheetKeyboard.Keep else RunleafBottomSheetKeyboard.Dismiss,
        pinnedBottom = if (form != null) ({ WorktreeCreateFormActions(form, formCallbacks) }) else null,
    ) {
        if (form != null) {
            WorktreeCreateFormBody(form, formCallbacks)
        } else {
            SessionChatMoveToWorktreeRows(state, onMove, onNewWorktree)
        }
    }
}

@Composable
private fun SessionChatMoveToWorktreeRows(
    state: SessionChatWorktreeMoveUiState,
    onMove: (String) -> Unit,
    onNewWorktree: () -> Unit,
) {
    state.rows.forEach { row ->
        RunleafListItem(
            title = row.title,
            subtitle = row.subtitle.resolve(),
            selected = row.isCurrent,
            enabled = state.submittingDirectory == null || state.submittingDirectory == row.directory,
            startDecorator = StartDecorator.Icon(RunleafIcons.CallSplit, null),
            onClick = if (row.isCurrent || state.submittingDirectory != null) null else ({ onMove(row.directory) }),
            modifier = Modifier.testTag(SessionChatWorktreeMoveTags.row(row.title)),
            trailing =
                if (row.isCurrent) {
                    {
                        Icon(
                            imageVector = RunleafIcons.Check,
                            contentDescription = stringResource(R.string.session_chat_move_worktree_current),
                            tint = openCodeColor("icon-strong-base"),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    null
                },
        )
    }
    NewWorktreeRow(
        // Inert like the other rows while a move is in flight.
        availability = if (state.submittingDirectory != null) state.newWorktree.copy(enabled = false) else state.newWorktree,
        testTag = WorktreeCreateTags.MOVE_ROW,
        onClick = onNewWorktree,
    )
}

private fun InboxRequestAttribution.toComposerAttribution(summary: String) =
    RunleafSessionComposerState.RequestAttribution(sessionId = sessionId, letter = letter, summary = summary)

/**
 * Bottom-left activity the screen owns: collapsed requests, subagents, `/btw` side questions and queued prompts.
 * Collapsed requests show whatever the composer shows, so a child session's lockout cannot strand one.
 */
internal fun sessionChatActivityItems(
    uiState: SessionChatUiState,
    composerKind: SessionChatComposerKind,
    speechPill: ComposerSpeechPill? = null,
): List<SessionChatActivityItem> =
    buildList {
        if (uiState.permissionDockHidden) add(SessionChatActivityItem.ReviewPermission)
        if (uiState.questionDockHidden) add(SessionChatActivityItem.AnswerQuestion)
        uiState.backgroundWorkPill?.let { add(SessionChatActivityItem.Subagents(it)) }
        if (composerKind == SessionChatComposerKind.Prompt) {
            val sideQuestions = uiState.sideQuestions
            if (sideQuestions.failedCount > 0) add(SessionChatActivityItem.SideQuestionsFailed(sideQuestions.failedCount))
            if (sideQuestions.readyCount > 0) add(SessionChatActivityItem.SideQuestionsReady(sideQuestions.readyCount))
            if (sideQuestions.pendingCount > 0) add(SessionChatActivityItem.SideQuestionsRunning(sideQuestions.pendingCount))
            if (uiState.pendingPrompts.isNotEmpty()) add(SessionChatActivityItem.Queued(uiState.pendingPrompts.size))
            when (speechPill) {
                is ComposerSpeechPill.Downloading -> add(SessionChatActivityItem.SpeechModelDownloading(speechPill.fraction))
                ComposerSpeechPill.Failed -> add(SessionChatActivityItem.SpeechModelFailed)
                ComposerSpeechPill.Ready -> add(SessionChatActivityItem.DictationReady)
                ComposerSpeechPill.Invite -> if (uiState.isQuietForSuggestion) add(SessionChatActivityItem.TryDictation)
                null -> Unit
            }
        }
    }

/** No turn, dictation or draft under way, so a suggestion doesn't get in the way. */
private val SessionChatUiState.isQuietForSuggestion: Boolean
    get() =
        workingIndicatorLabel == null &&
            sessionStatusLabel == null &&
            dictation == null &&
            composer.text.isBlank() &&
            composer.attachments.isEmpty()

/** Test tag of Session Chat's archived banner. */
internal const val SessionChatArchivedBannerTag = "sessionChatArchivedBanner"

/** The gallery adds videos once streamed uploads take any file. */
private fun ComposerAttachmentSources.galleryRequest(): PickVisualMediaRequest =
    PickVisualMediaRequest(
        if (acceptsAnyType) {
            ActivityResultContracts.PickVisualMedia.ImageAndVideo
        } else {
            ActivityResultContracts.PickVisualMedia.ImageOnly
        },
    )

/** "3,812 / 4,000 characters" near the goal objective limit; null below it. */
@Composable
private fun goalObjectiveNote(objective: String): RunleafSessionComposerNote? {
    if (!SessionGoalDraft.showsCount(objective)) return null
    val format = java.text.NumberFormat.getIntegerInstance()
    val count = format.format(objective.length)
    val limit = format.format(SessionGoalLimits.MAX_OBJECTIVE)
    val over = objective.length > SessionGoalLimits.MAX_OBJECTIVE
    return RunleafSessionComposerNote(
        text =
            stringResource(
                if (over) R.string.session_chat_goal_count_over else R.string.session_chat_goal_count,
                count,
                limit,
            ),
        isError = over,
    )
}
