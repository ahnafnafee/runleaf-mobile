package dev.runleaf.mobile.ui.settings.speechmodels

import android.Manifest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.runleaf.mobile.R
import dev.runleaf.mobile.platform.rememberGuardedLauncher
import dev.runleaf.mobile.theme.RunleafLargeShape
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.DictationNotice
import dev.runleaf.mobile.ui.components.RunleafDictationCard
import dev.runleaf.mobile.ui.components.RunleafDictationCardActions
import dev.runleaf.mobile.ui.components.RunleafDictationNoticeRow
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSnackbarHost
import dev.runleaf.mobile.ui.components.RunleafSnackbarMessage
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.components.dictationNoticeTitle
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.sessionchat.dictation.DictationSessionEffects
import dev.runleaf.mobile.ui.sessionchat.dictation.EngineComposerDictationSession
import dev.runleaf.mobile.ui.sessionchat.dictation.SystemComposerDictationSession
import dev.runleaf.mobile.ui.sessionchat.dictation.hasRecordAudioPermission
import dev.runleaf.mobile.ui.sessionchat.dictation.rememberDictationElapsedSeconds
import dev.runleaf.mobile.ui.text.resolve
import kotlinx.coroutines.delay

/** Settings › Speech models, wired to its Screen Model. */
@Composable
fun SpeechModelsRoute(
    viewModel: SpeechModelsViewModel,
    onNavigateBack: () -> Unit,
    onOpenStorage: () -> Unit,
    detailControl: RunleafSplitPaneDetailControl? = null,
    /** Opened from the composer's Find more models: the search sheet opens once, not again after a rotation. */
    openSearch: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var searchOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openSearch) {
        if (openSearch && !searchOpened) {
            searchOpened = true
            viewModel.openSearch()
        }
    }
    val context = LocalContext.current
    val languageLabel = spokenLanguageName(state.spoken)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.endTryOut() }
    val permission =
        rememberGuardedLauncher(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) viewModel.startTryOut(languageLabel) else viewModel.tryOutDenied(languageLabel)
        }
    Box(Modifier.fillMaxSize()) {
        SpeechModelsScreen(
            state = state,
            onNavigateBack = onNavigateBack,
            detailControl = detailControl,
            onOpenLanguages = viewModel::openLanguages,
            onOpenPicker = viewModel::openPicker,
            onOpenStorage = onOpenStorage,
            cardActions =
                SpeechModelsCardActions(
                    onDownload = viewModel::download,
                    onCancel = viewModel::cancelDownload,
                    onUseMobileData = viewModel::useMobileData,
                    onTryIt = {
                        if (hasRecordAudioPermission(
                                context,
                            )
                        ) {
                            viewModel.startTryOut(languageLabel)
                        } else {
                            permission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onUseBuiltIn = viewModel::useBuiltIn,
                    onFindMore = viewModel::openSearch,
                    onChangeLanguage = viewModel::openLanguages,
                ),
        )
        SpeechLanguageSheet(state.sheet == SpeechModelsSheet.Language, state, viewModel::speak, viewModel::closeSheet)
        SpeechModelPickerSheet(
            state.sheet == SpeechModelsSheet.Picker,
            state,
            viewModel::pick,
            viewModel::openSearch,
            viewModel::closeSheet,
        )
        SpeechModelSearchSheet(
            visible = state.sheet == SpeechModelsSheet.Search,
            state = state,
            onQueryChange = viewModel::setQuery,
            onChoose = viewModel::choose,
            onRetry = viewModel::retrySearch,
            onDismiss = viewModel::closeSheet,
        )
        SpeechModelsTryOutDock(viewModel, state, Modifier.align(Alignment.BottomCenter))
        SpeechModelsSnackbar(
            snackbar = state.snackbar?.takeIf { it is SpeechModelsSnackbar.Ready },
            onDismissed = viewModel::consumeSnackbar,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        // A take that heard nothing closes the card; the reason stays as a snackbar.
        RunleafSnackbarHost(
            message = state.tryOutNotice?.takeIf { state.tryOut == null }?.let { tryOutNoticeMessage(it) },
            onDismissed = viewModel.tryOutDictation::dismissNotice,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun tryOutNoticeMessage(notice: DictationNotice): RunleafSnackbarMessage =
    RunleafSnackbarMessage(
        text = listOfNotNull(dictationNoticeTitle(notice.kind).resolve(), notice.detail?.resolve()).joinToString("\n"),
        id = notice.id,
    )

@Composable
fun SpeechModelsScreen(
    state: SpeechModelsUiState,
    onNavigateBack: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenPicker: () -> Unit,
    onOpenStorage: () -> Unit,
    cardActions: SpeechModelsCardActions,
    modifier: Modifier = Modifier,
    detailControl: RunleafSplitPaneDetailControl? = null,
) {
    Column(modifier = modifier.fillMaxSize()) {
        RunleafTopBar(
            title = stringResource(R.string.speech_models_title),
            leading = openCodeDetailLeading(detailControl, onNavigateBack),
            showDivider = true,
        )
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!state.loaded) return@Column
                val rowModifier = Modifier.padding(horizontal = 16.dp)
                RunleafSectionHeader(title = stringResource(R.string.speech_models_section_dictation))
                val speakTitle = stringResource(R.string.speech_models_spoken_language)
                RunleafListItem(
                    title = speakTitle,
                    subtitle = spokenLanguageName(state.spoken),
                    style = RunleafListItemStyle.Card,
                    startDecorator = StartDecorator.Icon(RunleafIcons.Language, speakTitle),
                    accessory = RunleafListItemAccessory.Disclosure,
                    onClick = onOpenLanguages,
                    modifier = rowModifier.testTag("speechModelsLanguage"),
                )
                state.card?.let { SpeechModelsCardView(it, state.spoken, cardActions, rowModifier) }
                RunleafSectionHeader(
                    title = stringResource(R.string.speech_models_section_models),
                    modifier = Modifier.padding(top = 12.dp),
                )
                val modelTitle = stringResource(R.string.speech_models_model)
                RunleafListItem(
                    title = modelTitle,
                    subtitle = state.chosen?.let { speechModelName(it) } ?: stringResource(R.string.speech_models_find_more),
                    style = RunleafListItemStyle.Card,
                    startDecorator = StartDecorator.Icon(RunleafIcons.List, modelTitle),
                    accessory = RunleafListItemAccessory.Disclosure,
                    onClick = onOpenPicker,
                    modifier = rowModifier.testTag("speechModelsModel"),
                )
                if (state.storage.isNotEmpty()) {
                    val storageTitle = stringResource(R.string.speech_models_storage)
                    RunleafListItem(
                        title = storageTitle,
                        subtitle = speechModelTotals(state.storage.size, state.storageBytes),
                        style = RunleafListItemStyle.Card,
                        startDecorator = StartDecorator.Icon(RunleafIcons.Archive, storageTitle),
                        accessory = RunleafListItemAccessory.Disclosure,
                        onClick = onOpenStorage,
                        modifier = rowModifier.testTag("speechModelsStorage"),
                    )
                }
            }
        }
    }
}

/** Try it: the dictation card docked at the bottom, as in a composer, on the chosen model. */
@Composable
private fun SpeechModelsTryOutDock(
    viewModel: SpeechModelsViewModel,
    state: SpeechModelsUiState,
    modifier: Modifier = Modifier,
) {
    val tryOut = state.tryOut ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session =
        remember(state.usesBuiltIn) {
            if (state.usesBuiltIn) {
                SystemComposerDictationSession(
                    context,
                )
            } else {
                EngineComposerDictationSession(scope, viewModel::tryOutEngine, viewModel::prepareTryOut)
            }
        }
    DictationSessionEffects(
        session = session,
        dictation = tryOut.dictation,
        languageTag = tryOut.spoken,
        sink = viewModel.tryOutDictation,
    )
    // Leaving the dock (Back to models, Discard, leaving the screen) ends the take with it.
    DisposableEffect(session) { onDispose { session.stop() } }
    val label =
        stringResource(R.string.speech_models_trying, speechModelName(tryOut.model), spokenLanguageName(tryOut.spoken))
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(12.dp)
                .navigationBarsPadding()
                .testTag("speechModelsTryOut"),
        shape = RunleafLargeShape,
        color = openCodeColor("surface-raised-base"),
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.tryOutNotice?.let { TryOutNoticeRow(it, viewModel) }
            TryOutCard(tryOut, label, viewModel)
        }
    }
}

/** The dock has no room for a snackbar, so a notice sits above the card and dismisses itself. */
@Composable
private fun TryOutNoticeRow(
    notice: DictationNotice,
    viewModel: SpeechModelsViewModel,
) {
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(notice.id) {
        delay(
            accessibility?.calculateRecommendedTimeoutMillis(
                TRY_OUT_NOTICE_MS,
                containsIcons = false,
                containsText = true,
                containsControls = notice.canUndo,
            ) ?: TRY_OUT_NOTICE_MS,
        )
        viewModel.tryOutDictation.dismissNotice()
    }
    RunleafDictationNoticeRow(notice = notice, onUndo = viewModel.tryOutDictation::undo)
}

private const val TRY_OUT_NOTICE_MS = 4_000L

@Composable
private fun TryOutCard(
    tryOut: SpeechModelsTryOut,
    label: String,
    viewModel: SpeechModelsViewModel,
) {
    val controls = viewModel.tryOutDictation
    RunleafDictationCard(
        state = tryOut.dictation.copy(tryOutLabel = label),
        elapsedSeconds = rememberDictationElapsedSeconds(tryOut.dictation),
        actions =
            RunleafDictationCardActions(
                onCancelRecording = controls::cancelRecording,
                onDone = controls::done,
                onDiscard = viewModel::endTryOut,
                onClearSelection = controls::clearSelection,
                onRecordMore = { controls.startTake(tryOut.dictation.languageLabel) },
                onRerecord = { controls.startTake(tryOut.dictation.languageLabel) },
                onInsert = viewModel::endTryOut,
                onSelect = controls::select,
                onDelete = controls::deleteSelected,
                onClear = controls::clear,
                onCancel = viewModel::endTryOut,
            ),
    )
}

@Composable
internal fun SpeechModelsSnackbar(
    snackbar: SpeechModelsSnackbar?,
    onDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message =
        snackbar?.let {
            RunleafSnackbarMessage(
                text =
                    when (it) {
                        is SpeechModelsSnackbar.Ready -> stringResource(R.string.speech_models_model_ready, it.name)
                        is SpeechModelsSnackbar.Removed -> stringResource(R.string.speech_models_removed, it.name)
                    },
                id = it.id,
            )
        }
    RunleafSnackbarHost(message = message, onDismissed = onDismissed, modifier = modifier)
}
