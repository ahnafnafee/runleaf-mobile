package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.theme.openCodeColor

enum class RunleafInlineNoticeTone {
    Neutral,
    Error,
}

enum class RunleafInlineNoticeVariant {
    /** One line of type, no fill. */
    Plain,

    /** Padded tonal fill for a banner. */
    Banner,
}

data class RunleafInlineNoticeAction(
    val title: String,
    val onClick: () -> Unit,
)

/** Tonal inline message. An optional trailing action sits on the same row. */
@Composable
fun RunleafInlineNotice(
    message: String,
    modifier: Modifier = Modifier,
    tone: RunleafInlineNoticeTone = RunleafInlineNoticeTone.Neutral,
    variant: RunleafInlineNoticeVariant = RunleafInlineNoticeVariant.Plain,
    action: RunleafInlineNoticeAction? = null,
) {
    require(message.isNotBlank()) { "Inline Notice requires a non-blank message" }
    action?.let { require(it.title.isNotBlank()) { "Inline Notice action requires a non-blank title" } }

    val foreground = tone.foreground()
    val shape = RunleafSmallShape
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (variant == RunleafInlineNoticeVariant.Banner) {
                        Modifier
                            .clip(shape)
                            .background(tone.bannerFill(), shape)
                            .padding(12.dp)
                    } else {
                        Modifier
                    },
                ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = foreground,
        )
        if (action != null) {
            RunleafButton(
                variant = RunleafButtonVariant.CompactText(action.title),
                onClick = action.onClick,
                contrast = RunleafButtonContrast.Low,
            )
        }
    }
}

@Composable
private fun RunleafInlineNoticeTone.foreground(): Color =
    when (this) {
        RunleafInlineNoticeTone.Neutral -> openCodeColor("text-base")
        RunleafInlineNoticeTone.Error -> openCodeColor("error")
    }

@Composable
private fun RunleafInlineNoticeTone.bannerFill(): Color =
    when (this) {
        RunleafInlineNoticeTone.Neutral -> openCodeColor("surface-raised-base")
        RunleafInlineNoticeTone.Error -> openCodeColor("error").copy(alpha = 0.1f)
    }

@Preview(showBackground = true)
@Composable
private fun RunleafInlineNoticePreview() {
    RunleafTheme {
        RunleafInlineNotice(
            message = "Refresh failed: offline",
            action = RunleafInlineNoticeAction(title = "Retry", onClick = {}),
        )
    }
}
