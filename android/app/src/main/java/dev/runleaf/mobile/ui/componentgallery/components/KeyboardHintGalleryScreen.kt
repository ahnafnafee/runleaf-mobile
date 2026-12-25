package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafKeyboardHint
import dev.runleaf.mobile.ui.components.RunleafKeyboardHintTone

@Composable
fun KeyboardHintGalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RunleafKeyboardHint(text = "Press Tab to answer with the keyboard")
        RunleafKeyboardHint(text = "Esc again to interrupt", tone = RunleafKeyboardHintTone.Warning)
    }
}
