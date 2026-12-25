package dev.runleaf.mobile.ui.componentgallery.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.util.Base64
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafAttachmentChip
import dev.runleaf.mobile.ui.components.RunleafAttachmentPresentation
import dev.runleaf.mobile.ui.components.RunleafAttachmentUploadState
import dev.runleaf.mobile.ui.components.RunleafAttachmentVariant
import dev.runleaf.mobile.ui.components.RunleafMessageAttachment
import java.io.ByteArrayOutputStream

@Composable
fun AttachmentGalleryScreen() {
    var chips by remember { mutableStateOf(AttachmentExamples) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Pending", style = MaterialTheme.typography.titleMedium)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            chips.forEach { attachment ->
                RunleafAttachmentChip(
                    attachment = attachment,
                    onRemove = { id -> chips = chips.filterNot { it.id == id } },
                )
            }
        }

        Text("Uploading", style = MaterialTheme.typography.titleMedium)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            UploadingExamples.forEach { attachment ->
                RunleafAttachmentChip(attachment = attachment, onRemove = {})
            }
        }

        Text("Sent", style = MaterialTheme.typography.titleMedium)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AttachmentExamples.forEach { attachment ->
                RunleafMessageAttachment(attachment)
            }
        }

        Text("Sent images (aspect kept, height capped, tap to view)", style = MaterialTheme.typography.titleMedium)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ImageRatioExamples.forEach { attachment ->
                RunleafMessageAttachment(attachment)
            }
        }
    }
}

private val UploadingExamples =
    listOf(
        RunleafAttachmentPresentation(
            id = "uploading",
            filename = "build-output.zip",
            variant = RunleafAttachmentVariant.File,
            uploadState = RunleafAttachmentUploadState.InProgress(42),
        ),
        RunleafAttachmentPresentation(
            id = "starting",
            filename = "recording.mov",
            variant = RunleafAttachmentVariant.File,
            uploadState = RunleafAttachmentUploadState.InProgress(null),
        ),
    )

internal fun ratioImage(
    id: String,
    label: String,
    width: Int,
    height: Int,
    color: Int,
): RunleafAttachmentPresentation {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    Canvas(bitmap).apply {
        drawColor(color)
        val paint =
            Paint().apply {
                this.color = android.graphics.Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
        drawRect(3f, 3f, width - 3f, height - 3f, paint)
        drawLine(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }
    val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    return RunleafAttachmentPresentation(
        id = id,
        filename = label,
        variant = RunleafAttachmentVariant.Image,
        imageBytes = bytes,
    )
}

private val ImageRatioExamples =
    listOf(
        ratioImage("r169", "16:9.png", 640, 360, 0xFF3B6EA8.toInt()),
        ratioImage("r34", "3:4.png", 300, 400, 0xFF7A4E9A.toInt()),
        ratioImage("r11", "square.png", 400, 400, 0xFF4E8A5B.toInt()),
        ratioImage("pano", "panorama.png", 1200, 300, 0xFFA8693B.toInt()),
        ratioImage("phone", "phone-screenshot.png", 360, 780, 0xFF8A4E4E.toInt()),
    )

private val AttachmentExamples =
    listOf(
        RunleafAttachmentPresentation(
            id = "image",
            filename = "workspace-screenshot.png",
            variant = RunleafAttachmentVariant.Image,
            imageBytes =
                Base64.decode(
                    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
                    Base64.DEFAULT,
                ),
        ),
        RunleafAttachmentPresentation("pdf", "architecture-notes.pdf", RunleafAttachmentVariant.Pdf),
        RunleafAttachmentPresentation("text", "debug-output.txt", RunleafAttachmentVariant.Text),
        RunleafAttachmentPresentation("file", "build-output.zip", RunleafAttachmentVariant.File),
        RunleafAttachmentPresentation(
            "long",
            "a-very-long-filename-that-demonstrates-single-line-truncation-in-the-chip.md",
            RunleafAttachmentVariant.Text,
        ),
    )
