package dev.runleaf.mobile.ui.components

import android.graphics.BitmapFactory
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.currentLocale

enum class RunleafAttachmentVariant(
    @param:StringRes val label: Int,
) {
    Image(R.string.component_attachment_kind_image),
    Pdf(R.string.component_attachment_kind_pdf),
    Text(R.string.component_attachment_kind_text),
    File(R.string.component_attachment_kind_file),
}

/** The kind as the chip shows it, in capitals. */
@Composable
internal fun RunleafAttachmentVariant.kindLabel(): String = stringResource(label).uppercase(currentLocale())

/** Where the full image of an attachment lives, so the timeline can show more than the thumbnail. */
sealed interface RunleafAttachmentImageSource {
    /** The bytes ride in a `data:` URL on the message. */
    data class DataUrl(
        val dataUrl: String,
        val mime: String,
    ) : RunleafAttachmentImageSource

    /** The bytes are on the server at an absolute [path]; loaded through [LocalRunleafAttachmentImageLoader]. */
    data class ServerPath(
        val path: String,
    ) : RunleafAttachmentImageSource
}

/** Composer chip state: an upload in flight shows progress on the detail line and a hairline. */
sealed interface RunleafAttachmentUploadState {
    data object Idle : RunleafAttachmentUploadState

    data class InProgress(
        val percent: Int?,
    ) : RunleafAttachmentUploadState
}

data class RunleafAttachmentPresentation(
    val id: String,
    val filename: String,
    val variant: RunleafAttachmentVariant,
    val imageBytes: ByteArray? = null,
    val imageSource: RunleafAttachmentImageSource? = null,
    val uploadState: RunleafAttachmentUploadState = RunleafAttachmentUploadState.Idle,
)

/** Loads a server-side image for timeline previews and the viewer; null degrades the preview to the chip. */
val LocalRunleafAttachmentImageLoader =
    staticCompositionLocalOf<suspend (RunleafAttachmentImageSource.ServerPath) -> ByteArray?> { { null } }

/**
 * Removable attachment row. [onClick], when set, makes the row open the attachment
 * (for example to mark up a screenshot or preview a log); [onClickLabel] names that action.
 * [enabled] false locks the row while its owner can't change attachments (for example mid-send).
 */
@Composable
fun RunleafAttachmentChip(
    attachment: RunleafAttachmentPresentation,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    enabled: Boolean = true,
) {
    val kindLabel = attachment.variant.kindLabel()
    val description = stringResource(R.string.component_attachment_accessibility_label, attachment.filename, kindLabel)
    val uploading = attachment.uploadState as? RunleafAttachmentUploadState.InProgress
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(AttachmentShape)
                .border(1.dp, openCodeColor("border-weaker-base"), AttachmentShape)
                .background(openCodeColor("surface-raised-base"), AttachmentShape),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (onClick != null) {
                            Modifier
                                .clip(AttachmentShape)
                                .openCodeFocusRing(AttachmentShape, enabled)
                                .clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
                        } else {
                            Modifier
                        },
                    ).padding(start = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AttachmentPreview(attachment, Modifier.size(36.dp))
            AttachmentLabels(
                attachment,
                Modifier
                    .weight(1f)
                    .semantics { contentDescription = description },
                detail = uploading?.let { uploadDetail(it) },
            )
            IconButton(onClick = { onRemove(attachment.id) }, enabled = enabled, modifier = Modifier.size(36.dp)) {
                Icon(
                    RunleafIcons.Close,
                    contentDescription =
                        if (uploading != null) {
                            stringResource(R.string.component_attachment_cancel_upload, attachment.filename)
                        } else {
                            stringResource(R.string.component_attachment_remove, attachment.filename)
                        },
                    tint = openCodeColor("icon-strong-base"),
                )
            }
        }
        if (uploading != null) {
            // Hairline along the bottom edge: the percent, or a full faint line until the first report.
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(((uploading.percent ?: 0) / 100f).coerceIn(0f, 1f))
                        .height(2.dp)
                        .background(openCodeColor("text-interactive-base")),
            )
        }
    }
}

@Composable
private fun uploadDetail(upload: RunleafAttachmentUploadState.InProgress): String =
    upload.percent?.let { stringResource(R.string.component_attachment_uploading_percent, it) }
        ?: stringResource(R.string.component_attachment_uploading)

/**
 * A sent attachment in the timeline. Images show inline at their own aspect ratio, capped in
 * height ([RunleafMessageImage]); everything else, and any image that cannot load, is a chip.
 * [onOpenImage], when set, is how a tap on the image opens the owner's viewer.
 */
@Composable
fun RunleafMessageAttachment(
    attachment: RunleafAttachmentPresentation,
    modifier: Modifier = Modifier,
    onOpenImage: (() -> Unit)? = null,
) {
    if (attachment.variant == RunleafAttachmentVariant.Image &&
        (attachment.imageBytes != null || attachment.imageSource != null)
    ) {
        RunleafMessageImage(attachment, modifier, onOpen = onOpenImage) { RunleafMessageAttachmentChip(attachment, modifier) }
    } else {
        RunleafMessageAttachmentChip(attachment, modifier)
    }
}

@Composable
private fun RunleafMessageAttachmentChip(
    attachment: RunleafAttachmentPresentation,
    modifier: Modifier,
) {
    val kindLabel = attachment.variant.kindLabel()
    val description = stringResource(R.string.component_attachment_accessibility_label, attachment.filename, kindLabel)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .border(1.dp, openCodeColor("border-weaker-base"), AttachmentShape)
                .background(openCodeColor("surface-raised-base"), AttachmentShape)
                .padding(8.dp)
                .semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AttachmentPreview(
            attachment,
            if (attachment.imageBytes != null) Modifier.size(width = 72.dp, height = 54.dp) else Modifier.size(40.dp),
        )
        AttachmentLabels(attachment, Modifier.weight(1f))
    }
}

@Composable
private fun AttachmentPreview(
    attachment: RunleafAttachmentPresentation,
    modifier: Modifier,
) {
    val bitmap =
        remember(attachment.id, attachment.imageBytes) {
            attachment.imageBytes?.let { bytes -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
        }
    Box(
        modifier = modifier.clip(AttachmentShape).background(openCodeColor("surface-raised-base")),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Icon(
                RunleafIcons.Description,
                contentDescription = null,
                tint = openCodeColor("icon-base"),
            )
        }
    }
}

@Composable
private fun AttachmentLabels(
    attachment: RunleafAttachmentPresentation,
    modifier: Modifier,
    detail: String? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = attachment.filename,
            style = MaterialTheme.typography.bodyMedium,
            color = openCodeColor("text-strong"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = detail ?: attachment.variant.kindLabel(),
            style = MaterialTheme.typography.bodySmall,
            color = openCodeColor("text-base"),
        )
    }
}

private val AttachmentShape = RunleafSmallShape
