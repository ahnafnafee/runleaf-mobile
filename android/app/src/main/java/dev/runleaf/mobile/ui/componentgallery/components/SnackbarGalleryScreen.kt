package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafSnackbarHost
import dev.runleaf.mobile.ui.components.RunleafSnackbarMessage
import dev.runleaf.mobile.ui.components.RunleafSnackbarVariant

@Composable
fun SnackbarGalleryScreen(modifier: Modifier = Modifier) {
    var message by remember { mutableStateOf<RunleafSnackbarMessage?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Snackbar",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Fire a one-shot snackbar. It auto-dismisses after a few seconds.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafButton(
                variant = RunleafButtonVariant.CompactText("Default"),
                onClick = {
                    message =
                        RunleafSnackbarMessage(
                            text = "Session compacted.",
                            variant = RunleafSnackbarVariant.Default,
                        )
                },
            )
            RunleafButton(
                variant = RunleafButtonVariant.CompactText("Error"),
                onClick = {
                    message =
                        RunleafSnackbarMessage(
                            text = "Couldn't compact session context.",
                            variant = RunleafSnackbarVariant.Error,
                        )
                },
            )
            RunleafButton(
                variant = RunleafButtonVariant.CompactText("Action"),
                onClick = {
                    message =
                        RunleafSnackbarMessage(
                            text = "/btw failed: “What did we change so far?”",
                            variant = RunleafSnackbarVariant.Error,
                            actionLabel = "Retry",
                        )
                },
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(160.dp),
        ) {
            RunleafSnackbarHost(
                message = message,
                onDismissed = { message = null },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
