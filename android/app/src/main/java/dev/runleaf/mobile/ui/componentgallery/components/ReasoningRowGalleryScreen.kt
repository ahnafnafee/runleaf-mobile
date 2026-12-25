package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafChatActivityState
import dev.runleaf.mobile.ui.components.RunleafReasoningRow

@Composable
fun ReasoningRowGalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RunleafReasoningRow(state = RunleafChatActivityState.Working)
        RunleafReasoningRow(
            state = RunleafChatActivityState.Expanded,
            durationLabel = "1.2s",
            onClick = {},
        )
        RunleafReasoningRow(state = RunleafChatActivityState.Expanded, onClick = {})
        RunleafReasoningRow(state = RunleafChatActivityState.Idle)
        RunleafReasoningRow(state = RunleafChatActivityState.Collapsed)
    }
}
