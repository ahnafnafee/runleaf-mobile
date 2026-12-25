package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafAttachmentVariant
import dev.runleaf.mobile.ui.components.RunleafDropOverlay
import dev.runleaf.mobile.ui.components.RunleafDropOverlayVariant

@Composable
fun DropOverlayGalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.fillMaxWidth().height(320.dp)) {
            DropOverlayGalleryImages()
        }
        Box(Modifier.fillMaxWidth().height(320.dp)) {
            DropOverlayGalleryMixed()
        }
        Box(Modifier.fillMaxWidth().height(320.dp)) {
            DropOverlayGalleryReject()
        }
    }
}

@Composable
internal fun DropOverlayGalleryImages() {
    RunleafDropOverlay(
        variant = RunleafDropOverlayVariant.Accept,
        title = "Drop to attach 3 images",
        subtitle = "Adds them to the message you are writing",
        previews = List(3) { RunleafAttachmentVariant.Image },
    )
}

@Composable
internal fun DropOverlayGalleryMixed() {
    RunleafDropOverlay(
        variant = RunleafDropOverlayVariant.Accept,
        title = "Drop to attach 2 files",
        subtitle = "1 will be skipped · Folders can't be attached.",
        previews = listOf(RunleafAttachmentVariant.Image, RunleafAttachmentVariant.Text),
    )
}

@Composable
internal fun DropOverlayGalleryReject() {
    RunleafDropOverlay(
        variant = RunleafDropOverlayVariant.Reject,
        title = "Can't attach this",
        subtitle = "Folders can't be attached.",
    )
}
