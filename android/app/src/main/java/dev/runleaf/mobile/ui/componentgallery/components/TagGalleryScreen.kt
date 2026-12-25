package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafTag
import dev.runleaf.mobile.ui.components.RunleafTagSize
import dev.runleaf.mobile.ui.components.RunleafTagTone

@Composable
fun TagGalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Regular", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafTag(title = "Unofficial")
        RunleafTag(title = "Beta")
        Text(text = "Small", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "opencode-mobile", style = MaterialTheme.typography.bodyLarge)
            RunleafTag(title = "git", size = RunleafTagSize.Small)
        }
        RunleafTag(title = "new", size = RunleafTagSize.Small)
        Text(text = "Accent", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafTag(title = "Recommended", tone = RunleafTagTone.Accent)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "Activity Card", style = MaterialTheme.typography.bodyLarge)
            RunleafTag(title = "Recommended", size = RunleafTagSize.Small, tone = RunleafTagTone.Accent)
        }
    }
}
