package dev.runleaf.mobile.ui.sessionchat

import dev.runleaf.mobile.domain.message.Attachment
import dev.runleaf.mobile.domain.message.AttachmentKind
import dev.runleaf.mobile.domain.message.AttachmentPreviewCache
import dev.runleaf.mobile.domain.message.AttachmentUpload
import dev.runleaf.mobile.domain.message.MessagePart
import dev.runleaf.mobile.ui.components.RunleafAttachmentImageSource
import dev.runleaf.mobile.ui.components.RunleafAttachmentPresentation
import dev.runleaf.mobile.ui.components.RunleafAttachmentUploadState
import dev.runleaf.mobile.ui.components.RunleafAttachmentVariant
import java.security.MessageDigest

internal object AttachmentPresentationMapper {
    fun from(attachment: Attachment): RunleafAttachmentPresentation =
        RunleafAttachmentPresentation(
            id = attachment.id,
            filename = attachment.filename,
            variant = attachment.kind.presentationVariant,
            imageBytes = attachment.previewBytes,
            uploadState =
                (attachment.upload as? AttachmentUpload.Uploading)
                    ?.let { RunleafAttachmentUploadState.InProgress(it.percent) }
                    ?: RunleafAttachmentUploadState.Idle,
        )

    fun toItem(attachment: Attachment): SessionChatAttachmentItem =
        SessionChatAttachmentItem(
            id = attachment.id,
            filename = attachment.filename,
            variant = attachment.kind.presentationVariant,
            signature = signature(attachment.mime, attachment.id),
            imageBytes = attachment.previewBytes,
            imageSource =
                attachment.uploadedServerPath
                    ?.takeIf { attachment.kind == AttachmentKind.Image }
                    ?.let(RunleafAttachmentImageSource::ServerPath),
        )

    fun from(file: MessagePart.File): SessionChatAttachmentItem {
        val imageBytes = AttachmentPreviewCache.shared.preview(file)
        return SessionChatAttachmentItem(
            id = file.id,
            filename = file.filename,
            variant = file.kind.presentationVariant,
            signature = signature(file.mime, file.serverPath ?: file.id),
            imageBytes = imageBytes,
            imageSource = imageSource(file),
            thumbnailPath = file.thumbnailPath?.takeIf { file.kind == AttachmentKind.Image },
        )
    }

    /** Only images get a source: the timeline draws everything else as a chip. */
    private fun imageSource(file: MessagePart.File): RunleafAttachmentImageSource? =
        when {
            file.kind != AttachmentKind.Image -> null
            file.serverPath != null -> RunleafAttachmentImageSource.ServerPath(file.serverPath)
            file.dataUrl.isNotEmpty() -> RunleafAttachmentImageSource.DataUrl(file.dataUrl, file.mime)
            else -> null
        }

    fun from(item: SessionChatAttachmentItem): RunleafAttachmentPresentation =
        RunleafAttachmentPresentation(
            id = item.id,
            filename = item.filename,
            variant = item.variant,
            imageBytes = item.imageBytes,
            imageSource = item.imageSource,
        )

    private val AttachmentKind.presentationVariant: RunleafAttachmentVariant
        get() =
            when (this) {
                AttachmentKind.Image -> RunleafAttachmentVariant.Image
                AttachmentKind.Pdf -> RunleafAttachmentVariant.Pdf
                AttachmentKind.Text -> RunleafAttachmentVariant.Text
                AttachmentKind.File -> RunleafAttachmentVariant.File
            }

    private fun signature(
        mime: String,
        dataUrl: String,
    ): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("$mime\u0000$dataUrl".toByteArray())
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }
}
