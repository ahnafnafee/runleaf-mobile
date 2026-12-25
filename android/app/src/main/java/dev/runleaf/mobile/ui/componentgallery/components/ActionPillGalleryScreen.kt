package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafActionPill
import dev.runleaf.mobile.ui.components.RunleafActionPillVariant
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge

@Composable
fun ActionPillGalleryScreen(modifier: Modifier = Modifier) {
    var enabled by rememberSaveable { mutableStateOf(true) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Interactive", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Floating pill for contextual overlay actions such as scroll to end.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        RunleafChoiceBadge(
            label = "Enabled",
            selected = enabled,
            onClick = { enabled = !enabled },
        )

        RunleafActionPillVariant.entries.forEach { variant ->
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                RunleafActionPill(
                    variant = variant,
                    enabled = enabled,
                    onClick = {},
                )
            }
        }
    }
}
