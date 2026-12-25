package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeAction
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeTone
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeVariant

@Composable
fun InlineNoticeGalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RunleafInlineNotice(message = "Selected model is unavailable.")
        RunleafInlineNotice(
            message = "Couldn't prepare diagnostic log for sharing.",
            tone = RunleafInlineNoticeTone.Error,
        )
        RunleafInlineNotice(
            message = "Sessions stay in Recent while Running or Ready.",
            variant = RunleafInlineNoticeVariant.Banner,
        )
        RunleafInlineNotice(
            message = "12 entries dropped under writer pressure.",
            tone = RunleafInlineNoticeTone.Error,
            variant = RunleafInlineNoticeVariant.Banner,
        )
        RunleafInlineNotice(
            message = "Refresh failed: offline",
            action = RunleafInlineNoticeAction(title = "Retry", onClick = {}),
        )
        RunleafInlineNotice(
            message = "Storage error: disk full.",
            tone = RunleafInlineNoticeTone.Error,
            variant = RunleafInlineNoticeVariant.Banner,
            action = RunleafInlineNoticeAction(title = "Retry", onClick = {}),
        )
    }
}
