package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafDiffStat
import dev.runleaf.mobile.ui.components.RunleafDiffStatSeparator
import dev.runleaf.mobile.ui.components.RunleafDiffStatStyle

@Composable
fun DiffStatGalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DiffStatSample("Mixed") {
            RunleafDiffStat(additions = 12, deletions = 3)
        }
        DiffStatSample("Additions only") {
            RunleafDiffStat(additions = 12)
        }
        DiffStatSample("Deletions only") {
            RunleafDiffStat(deletions = 3)
        }
        DiffStatSample("Zeros shown") {
            RunleafDiffStat(additions = 0, deletions = 0, separator = RunleafDiffStatSeparator.Split)
        }
        DiffStatSample("Disabled") {
            RunleafDiffStat(
                additions = 12,
                deletions = 3,
                enabled = false,
                style = RunleafDiffStatStyle.Button,
            )
        }
        DiffStatSample("File row") {
            RunleafDiffStat(
                additions = 8,
                deletions = 2,
                style = RunleafDiffStatStyle.Label,
                separator = RunleafDiffStatSeparator.Split,
            )
        }
    }
}

@Composable
private fun DiffStatSample(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}
