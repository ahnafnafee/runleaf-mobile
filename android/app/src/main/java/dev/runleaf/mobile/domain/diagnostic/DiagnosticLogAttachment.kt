package dev.runleaf.mobile.domain.diagnostic

import dev.runleaf.mobile.domain.feedback.FeedbackLogRedactor
import dev.runleaf.mobile.domain.message.Attachment
import dev.runleaf.mobile.domain.message.AttachmentKind
import dev.runleaf.mobile.domain.message.AttachmentLimits
import dev.runleaf.mobile.domain.message.AttachmentRejectedException
import dev.runleaf.mobile.domain.message.AttachmentRejection
import java.util.UUID

object DiagnosticLogAttachment {
    const val FILENAME = "opencode-diagnostic-logs.jsonl"
    const val MIME = "text/plain"

    /** Masked like the Settings export; [known] is [FeedbackLogRedactor.knownValues] of the active profile. */
    fun from(
        buffer: DiagnosticLogBuffer,
        known: List<String>,
    ): Attachment {
        val bytes = FeedbackLogRedactor.redactJsonl(buffer.exportJsonl(), known).toByteArray(Charsets.UTF_8)
        if (bytes.size.toLong() > AttachmentLimits.MAX_DECODED_BYTES) {
            throw AttachmentRejectedException(AttachmentRejection.TooLarge())
        }
        val directory = java.io.File(System.getProperty("java.io.tmpdir"), AttachmentLimits.STORE_DIRECTORY_NAME).apply { mkdirs() }
        val file = java.io.File(directory, "${UUID.randomUUID()}-$FILENAME").apply { writeBytes(bytes) }
        return Attachment(
            id = UUID.randomUUID().toString(),
            filename = FILENAME,
            mime = MIME,
            kind = AttachmentKind.Text,
            dataUrl = "",
            byteCount = bytes.size.toLong(),
            localPath = file.absolutePath,
        )
    }
}
