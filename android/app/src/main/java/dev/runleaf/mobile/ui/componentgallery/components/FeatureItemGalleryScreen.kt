package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafFeatureItem
import dev.runleaf.mobile.ui.components.RunleafFeatureItemTone
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
fun FeatureItemGalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Neutral", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Column {
            RunleafFeatureItem(
                title = "Start a session as a draft",
                body = "Write first, then pick the project and worktree. The session is created when you send.",
                icon = RunleafIcons.Edit,
            )
            RunleafFeatureItem(
                title = "Title only",
                icon = RunleafIcons.Star,
            )
        }
        Text(text = "Success", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Column {
            RunleafSectionHeader(title = "Fixes")
            RunleafFeatureItem(
                title = "Back gesture fix",
                body = "Going back no longer opens message actions.",
                icon = RunleafIcons.Check,
                tone = RunleafFeatureItemTone.Success,
            )
        }
    }
}
