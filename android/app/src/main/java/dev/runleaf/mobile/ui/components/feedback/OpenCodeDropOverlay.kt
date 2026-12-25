package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.icons.RunleafIcons

/** Whether the items being dragged can be dropped. */
enum class RunleafDropOverlayVariant {
    /** At least one item will be attached. */
    Accept,

    /** Nothing in the drag can be attached; the platform drop indicator shows no-drop. */
    Reject,
}

/**
 * Drag-over state for a drop target that covers a whole screen: the content dims and a centred
 * dashed card says what a drop would do. [previews] are the kinds of the first items that will be
 * accepted (at most four are shown); a [RunleafDropOverlayVariant.Reject] card shows none.
 */
@Composable
fun RunleafDropOverlay(
    variant: RunleafDropOverlayVariant,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    previews: List<RunleafAttachmentVariant> = emptyList(),
) {
    val accent = if (variant == RunleafDropOverlayVariant.Accept) openCodeColor("interactive") else openCodeColor("error")
    val dropDescription = stringResource(R.string.component_drop_overlay_accessibility_label, title, subtitle)
    Box(
        modifier = modifier.fillMaxSize().background(Color.Black.copy(alpha = DROP_OVERLAY_SCRIM_ALPHA)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier =
                Modifier
                    .padding(horizontal = 32.dp)
                    .widthIn(max = 420.dp)
                    .background(openCodeColor("surface-raised-base"), DropCardShape)
                    .dashedBorder(accent)
                    .padding(horizontal = 24.dp, vertical = 28.dp)
                    .semantics(mergeDescendants = true) {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = dropDescription
                    },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (variant == RunleafDropOverlayVariant.Accept) RunleafIcons.ArrowDownward else RunleafIcons.Close,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp),
            )
            if (variant == RunleafDropOverlayVariant.Accept && previews.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    previews.take(MAX_DROP_PREVIEWS).forEach { DropPreviewTile(it) }
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (variant == RunleafDropOverlayVariant.Accept) openCodeColor("text-strong") else accent,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = openCodeColor("text-base"),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DropPreviewTile(variant: RunleafAttachmentVariant) {
    Box(
        modifier =
            Modifier
                .size(44.dp)
                .background(openCodeColor("background-base"), RunleafSmallShape)
                .border(1.dp, openCodeColor("border-weak-base"), RunleafSmallShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (variant == RunleafAttachmentVariant.Image) "IMG" else variant.kindLabel(),
            style = MaterialTheme.typography.labelSmall,
            color = openCodeColor("text-weak"),
        )
    }
}

private fun Modifier.dashedBorder(color: Color): Modifier =
    drawWithContent {
        drawContent()
        val stroke = 2.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = CornerRadius(DropCardRadius.toPx()),
            style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
        )
    }

private const val DROP_OVERLAY_SCRIM_ALPHA = 0.32f
private const val MAX_DROP_PREVIEWS = 4
private val DropCardRadius = 22.dp
private val DropCardShape = RoundedCornerShape(DropCardRadius)

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun RunleafDropOverlayAcceptPreview() {
    RunleafTheme {
        RunleafDropOverlay(
            variant = RunleafDropOverlayVariant.Accept,
            title = "Drop to attach 2 files",
            subtitle = "1 will be skipped · Folders can't be attached.",
            previews = listOf(RunleafAttachmentVariant.Image, RunleafAttachmentVariant.Pdf),
        )
    }
}

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun RunleafDropOverlayRejectPreview() {
    RunleafTheme {
        RunleafDropOverlay(
            variant = RunleafDropOverlayVariant.Reject,
            title = "Can't attach this",
            subtitle = "Folders can't be attached.",
        )
    }
}
