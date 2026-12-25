package dev.runleaf.mobile.ui.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.preferences.AppearanceTextRegion
import dev.runleaf.mobile.platform.ExternalTarget
import dev.runleaf.mobile.platform.LocalExternalOpener
import dev.runleaf.mobile.theme.LocalRunleafDarkTheme
import dev.runleaf.mobile.theme.ThemeManager
import dev.runleaf.mobile.theme.ThemeResolver
import dev.runleaf.mobile.theme.openCodeRegionTextSize
import dev.runleaf.mobile.ui.components.BadgeSubject
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafEmptyStateAction
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafStatusStack
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarAction
import dev.runleaf.mobile.ui.components.RunleafTopBarSubtitleLeading
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.components.resolvedBadge
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatMessageActionsTarget
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatSelectTextSheet

@Composable
fun TerminalScreen(
    worktree: String,
    projectTitle: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    ptyId: String? = null,
    detailControl: RunleafSplitPaneDetailControl? = null,
    usesReadableColumn: Boolean = true,
    viewModel: TerminalViewModel = hiltViewModel(key = "terminal-$worktree-${ptyId.orEmpty()}"),
) {
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        viewModel.appear(worktree, ptyId)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.disappear()
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val controller = remember { TerminalEmulatorController() }
    var selectTextTarget by remember { mutableStateOf<SessionChatMessageActionsTarget?>(null) }
    SessionChatSelectTextSheet(target = selectTextTarget, onDismiss = { selectTextTarget = null })
    val isLive = uiState is TerminalUiState.Live || uiState is TerminalUiState.Reconnecting
    val selectTextLabel = stringResource(R.string.terminal_select_text)
    val pasteLabel = stringResource(R.string.terminal_paste)
    Column(modifier = modifier.fillMaxSize()) {
        RunleafTopBar(
            title = stringResource(R.string.terminal_title),
            subtitle = projectTitle,
            subtitleLeading =
                resolvedBadge(BadgeSubject.project(path = worktree, name = projectTitle)).let { badge ->
                    RunleafTopBarSubtitleLeading.Letter(badge.glyph, badge.accent)
                },
            leading = openCodeDetailLeading(detailControl, onNavigateBack),
            actions =
                if (isLive) {
                    listOf(
                        RunleafTopBarAction.Paste(pasteLabel, onPaste = controller::paste),
                        RunleafTopBarAction.Icon(RunleafIcons.TextSelect, selectTextLabel) {
                            controller.readText { text ->
                                if (text.isNotEmpty()) selectTextTarget = terminalSelectTextTarget(text)
                            }
                        },
                    )
                } else {
                    emptyList()
                },
            showDivider = true,
        )
        val terminalBody: @Composable () -> Unit = {
            when (uiState) {
                TerminalUiState.Connecting ->
                    RunleafStatusStack(
                        title = stringResource(R.string.terminal_connecting_title),
                        subtitle = stringResource(R.string.terminal_connecting_subtitle),
                        modifier = Modifier.fillMaxSize(),
                    )
                is TerminalUiState.Live,
                is TerminalUiState.Reconnecting,
                ->
                    TerminalLivePane(viewModel = viewModel, controller = controller)
                TerminalUiState.ConnectFailed ->
                    TerminalErrorContent(
                        title = stringResource(R.string.terminal_connect_failed_title),
                        message = stringResource(R.string.terminal_connect_failed_message),
                        onRetry = viewModel::retry,
                    )
                TerminalUiState.Exited ->
                    TerminalErrorContent(
                        title = stringResource(R.string.terminal_exited),
                        message = stringResource(R.string.terminal_exited),
                        onRetry = viewModel::retry,
                    )
            }
        }
        if (usesReadableColumn) {
            RunleafReadableColumn(modifier = Modifier.weight(1f)) { terminalBody() }
        } else {
            Box(Modifier.weight(1f)) { terminalBody() }
        }
    }
}

@Composable
private fun TerminalLivePane(
    viewModel: TerminalViewModel,
    controller: TerminalEmulatorController,
) {
    val isDark = LocalRunleafDarkTheme.current
    val tokens = if (isDark) ThemeManager.resolvedDark else ThemeManager.resolvedLight
    val externalOpener = LocalExternalOpener.current
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .imePadding(),
    ) {
        // Code text size (#1044) over the phone's font scale; xterm takes CSS px, which are dp.
        val fontSizePx = openCodeRegionTextSize(AppearanceTextRegion.Code, TERMINAL_BASE_FONT_SIZE_PX.sp).value
        TerminalEmulator(
            output = viewModel.output,
            backgroundHex = tokens["background-base"],
            foregroundHex = tokens["text-strong"],
            fontSizePx = fontSizePx,
            controller = controller,
            onEvent = { event ->
                when (event) {
                    TerminalEmulatorEvent.Ready -> Unit
                    is TerminalEmulatorEvent.Data -> viewModel.sendInput(event.text)
                    is TerminalEmulatorEvent.Resize -> viewModel.resize(event.cols, event.rows)
                    is TerminalEmulatorEvent.OpenLink -> externalOpener.open(ExternalTarget.Web(event.url))
                }
            },
            modifier =
                Modifier
                    .weight(1f)
                    .background(ThemeResolver.parseHexColor(tokens["background-base"])),
        )
        TerminalControlStrip(onSend = viewModel::sendInput)
    }
}

/** The Select text sheet re-keys on the target id; the terminal only ever shows one. */
private fun terminalSelectTextTarget(text: String) =
    SessionChatMessageActionsTarget(id = "terminal", text = text, showsRevertMessage = false)

@Composable
private fun TerminalErrorContent(
    title: String,
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        RunleafEmptyState(
            title = title,
            message = message,
            primaryAction = RunleafEmptyStateAction(title = stringResource(R.string.terminal_retry), onClick = onRetry),
        )
    }
}
