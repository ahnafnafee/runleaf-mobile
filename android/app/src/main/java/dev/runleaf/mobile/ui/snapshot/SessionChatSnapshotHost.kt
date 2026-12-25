package dev.runleaf.mobile.ui.snapshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafAssistantMessage
import dev.runleaf.mobile.ui.components.RunleafOutgoingMessage
import dev.runleaf.mobile.ui.components.RunleafSessionComposer
import dev.runleaf.mobile.ui.components.RunleafSessionComposerState
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.sessionchat.view.SessionChatChildSessionRow

@Composable
fun SessionChatSnapshotHost(
    sessionTitle: String,
    messages: List<SnapshotEvidenceMessage>,
    composerState: RunleafSessionComposerState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        RunleafTopBar(
            title = sessionTitle,
            leading = RunleafTopBarLeading.Back(onClick = {}),
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            messages.forEach { message ->
                SnapshotEvidenceRow(message = message)
            }
        }
        RunleafSessionComposer(
            state = composerState,
            onAction = {},
        )
    }
}

@Composable
private fun SnapshotEvidenceRow(message: SnapshotEvidenceMessage) {
    when (message.role) {
        SnapshotEvidenceRole.User ->
            RunleafOutgoingMessage(
                text = message.text,
                metadataLabel = message.metadataLabel.orEmpty(),
                modifier = Modifier.fillMaxWidth(),
            )

        SnapshotEvidenceRole.Assistant ->
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                RunleafAssistantMessage(text = message.text)
            }

        SnapshotEvidenceRole.ChildSession ->
            message.childSession?.let { childSession ->
                SnapshotEvidenceChildSessionRow(mock = childSession)
            }
    }
}

@Composable
fun SnapshotEvidenceChildSessionRow(
    mock: SnapshotEvidenceChildSession,
    modifier: Modifier = Modifier,
) {
    SessionChatChildSessionRow(
        agentName = mock.agentName,
        isBackground = mock.isBackground,
        secondLine = mock.secondLine,
        timeStartEpochMs = mock.timeStartEpochMs,
        onClick = if (mock.showsChevron) ({}) else null,
        modifier = modifier.fillMaxWidth(),
    )
}
