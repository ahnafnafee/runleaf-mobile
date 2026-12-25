package dev.runleaf.mobile.ui.sessionchat.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.ProductPresentedScreenViewEffect
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.preferences.AppearanceTextRegion
import dev.runleaf.mobile.platform.AppClipboard
import dev.runleaf.mobile.theme.CodeTextStyle
import dev.runleaf.mobile.theme.RunleafTextRegion
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeight
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.openCodeBottomSheetContentInset
import dev.runleaf.mobile.ui.sessionchat.region.SessionChatShellOutputUiState
import dev.runleaf.mobile.ui.sessionchat.region.SessionChatShellsCopy
import dev.runleaf.mobile.ui.text.resolve
import kotlinx.coroutines.delay

/**
 * One shell's output at half height: the command, a live status line, the output following
 * the bottom while the reader stays there, then Copy and (where the server can) Stop shell.
 * The sheet stays open when the shell ends and shows how it ended.
 *
 * [onObservedChange] reports whether the sheet is up while the app is in the foreground; the
 * output is read only then.
 */
@Composable
internal fun SessionChatShellOutputSheet(
    sheet: SessionChatShellOutputUiState?,
    onCopy: () -> Unit,
    onStop: (String) -> Unit,
    onObservedChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val observed = sheet != null && lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    val currentOnObservedChange by rememberUpdatedState(onObservedChange)
    LaunchedEffect(observed) { currentOnObservedChange(observed) }
    DisposableEffect(Unit) { onDispose { currentOnObservedChange(false) } }

    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SESSION_SHELL_OUTPUT,
        presentation = ProductAnalytics.Presentation.SHEET,
        visible = sheet != null,
    )

    val context = LocalContext.current
    RunleafBottomSheet(
        visible = sheet != null,
        title = stringResource(R.string.session_chat_sheet_shell_title),
        onDismissRequest = onDismiss,
        height = RunleafBottomSheetHeight.Half,
        scrollTargetKey = sheet?.shell?.id,
        followsBottom = true,
        pinnedTop = { if (sheet != null) SessionChatShellOutputHeader(sheet) },
        pinnedBottom = {
            if (sheet != null) {
                SessionChatShellOutputActions(
                    sheet = sheet,
                    onCopy = {
                        val output = sheet.output?.text.orEmpty()
                        if (AppClipboard.copyText(context, output)) onCopy()
                    },
                    onStop = { onStop(sheet.shell.id) },
                )
            }
        },
    ) {
        // Shell output reads at the Code text size (#1044).
        if (sheet != null) RunleafTextRegion(AppearanceTextRegion.Code) { SessionChatShellOutputBody(sheet) }
    }
}

@Composable
private fun SessionChatShellOutputHeader(sheet: SessionChatShellOutputUiState) {
    val running = sheet.shell.isRunning
    val nowMs by produceState(initialValue = System.currentTimeMillis(), running) {
        value = System.currentTimeMillis()
        while (running) {
            delay(1_000)
            value = System.currentTimeMillis()
        }
    }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .openCodeBottomSheetContentInset()
                .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = sheet.shell.command,
            style = CodeTextStyle,
            color = openCodeColor("text-strong"),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = SessionChatShellsCopy.status(sheet.shell, nowMs).resolve(),
            style = MaterialTheme.typography.bodySmall,
            color =
                if (SessionChatShellsCopy.isProblem(sheet.shell.status)) {
                    MaterialTheme.colorScheme.error
                } else {
                    openCodeColor("text-weak")
                },
            maxLines = 1,
        )
    }
}

@Composable
private fun SessionChatShellOutputBody(sheet: SessionChatShellOutputUiState) {
    val output = sheet.output
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .openCodeBottomSheetContentInset()
                .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (output?.isTruncated == true) {
            Text(
                text = stringResource(R.string.session_chat_sheet_shell_truncated),
                style = MaterialTheme.typography.bodySmall,
                color = openCodeColor("text-weak"),
            )
        }
        val text = output?.text.orEmpty()
        if (text.isEmpty()) {
            Text(
                text = stringResource(R.string.session_chat_sheet_shell_no_output),
                style = MaterialTheme.typography.bodyMedium,
                color = openCodeColor("text-weak"),
            )
        } else {
            Text(
                text = text.trimEnd('\n'),
                style = CodeTextStyle,
                color = openCodeColor("text-base"),
            )
        }
    }
}

@Composable
private fun SessionChatShellOutputActions(
    sheet: SessionChatShellOutputUiState,
    onCopy: () -> Unit,
    onStop: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sheet.stopError?.let { error ->
            Text(
                text = error.resolve(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafButton(
                variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.session_chat_sheet_copy)),
                contrast = RunleafButtonContrast.Low,
                enabled = !sheet.output?.text.isNullOrEmpty(),
                onClick = onCopy,
                modifier = Modifier.weight(1f),
            )
            if (sheet.showsStop) {
                RunleafButton(
                    variant =
                        RunleafButtonVariant.FullWidthText(
                            stringResource(
                                if (sheet.isStopping) {
                                    R.string.session_chat_sheet_shell_stopping
                                } else {
                                    R.string.session_chat_sheet_shell_stop
                                },
                            ),
                        ),
                    contrast = RunleafButtonContrast.Destructive,
                    enabled = !sheet.isStopping,
                    onClick = onStop,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
