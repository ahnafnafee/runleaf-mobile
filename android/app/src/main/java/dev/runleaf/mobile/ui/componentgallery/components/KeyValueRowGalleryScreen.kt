package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafKeyValueRow
import dev.runleaf.mobile.ui.components.RunleafKeyValueStyle

@Composable
fun KeyValueRowGalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RunleafKeyValueRow(label = "Outcome", value = "Highlighted")
        RunleafKeyValueRow(label = "Backend", value = "native")
        RunleafKeyValueRow(label = "Tokens", value = "12.4k", style = RunleafKeyValueStyle.Stacked)
        RunleafKeyValueRow(label = "Cost", value = "$0.02", style = RunleafKeyValueStyle.Stacked)
    }
}
