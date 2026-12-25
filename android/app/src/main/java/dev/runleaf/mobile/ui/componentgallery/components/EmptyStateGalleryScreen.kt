package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafEmptyStateAction
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
fun EmptyStateGalleryScreen(modifier: Modifier = Modifier) {
    var showsIcon by rememberSaveable { mutableStateOf(true) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RunleafChoiceBadge(
            label = "Icon",
            selected = showsIcon,
            onClick = { showsIcon = !showsIcon },
        )
        RunleafEmptyState(
            title = "No projects yet",
            message = "Tap the Add project icon below to choose a folder on your server.",
            icon = if (showsIcon) RunleafIcons.CreateNewFolder else null,
            modifier = Modifier.height(280.dp),
        )
        RunleafEmptyState(
            title = "Unable to connect",
            message = "The server did not answer.",
            primaryAction = RunleafEmptyStateAction(title = "Retry", onClick = {}),
            secondaryAction = RunleafEmptyStateAction(title = "Edit connection", onClick = {}),
            modifier = Modifier.height(320.dp),
        )
    }
}
