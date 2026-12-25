package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafChatActivityState
import dev.runleaf.mobile.ui.components.RunleafPulsingDot
import dev.runleaf.mobile.ui.components.RunleafWorkingIndicator

@Composable
fun WorkingIndicatorGalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        WorkingSample("Working") {
            RunleafWorkingIndicator(label = "Working", state = RunleafChatActivityState.Working)
        }
        WorkingSample("Idle") {
            RunleafWorkingIndicator(label = "Idle", state = RunleafChatActivityState.Idle)
        }
        WorkingSample("Expanded") {
            RunleafWorkingIndicator(label = "Retrying", state = RunleafChatActivityState.Expanded)
        }
        WorkingSample("Fading") {
            RunleafWorkingIndicator(label = "Idle", state = RunleafChatActivityState.Idle, fading = true)
        }
        WorkingSample("Collapsed") {
            RunleafWorkingIndicator(label = "Idle", state = RunleafChatActivityState.Collapsed, turnEnded = true)
        }
        RunleafPulsingDot()
    }
}

@Composable
private fun WorkingSample(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}
