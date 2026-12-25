package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafSplitPane
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafSplitPaneState
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
fun SplitPaneGalleryScreen(modifier: Modifier = Modifier) {
    // Local state so the demo never touches the persisted Home or Settings geometry.
    var state by remember { mutableStateOf(RunleafSplitPaneState()) }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(420.dp)
                .border(1.dp, openCodeColor("border-weak-base")),
    ) {
        RunleafSplitPane(
            state = state,
            onStateChange = { state = it },
            leading = { SplitPaneGalleryLeading() },
            trailing = { control -> SplitPaneGalleryTrailing(control) },
        )
    }
}

// The panes below are shared with the debug Component Capture registry.

@Composable
internal fun SplitPaneGalleryLeading() {
    Column(modifier = Modifier.fillMaxSize()) {
        RunleafTopBar(title = "Sessions")
        RunleafEmptyState(
            title = "Leading pane",
            message =
                "Drag the handle to resize between 280 and 480dp. Release below 220dp to snap closed; tap to toggle. " +
                    "Home, Changes, and Terminals share this range.",
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
internal fun SplitPaneGalleryTrailing(control: RunleafSplitPaneDetailControl) {
    Column(modifier = Modifier.fillMaxSize()) {
        RunleafTopBar(
            title = "Detail",
            leading = openCodeDetailLeading(control) {},
        )
        RunleafEmptyState(
            title = "Trailing pane",
            message = "The sidebar button shows or hides the leading pane.",
            icon = RunleafIcons.Sidebar,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
