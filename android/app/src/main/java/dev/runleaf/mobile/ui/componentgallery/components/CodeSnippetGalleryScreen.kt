package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafCodeSnippet
import dev.runleaf.mobile.ui.components.RunleafCodeSnippetSurface

@Composable
fun CodeSnippetGalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RunleafCodeSnippet(code = "opencode serve")
        RunleafCodeSnippet(code = "opencode2 pair", surface = RunleafCodeSnippetSurface.Base)
        RunleafCodeSnippet(code = "OPENCODE_SERVER_PASSWORD=secret opencode serve")
    }
}
