package dev.runleaf.mobile.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.message.AttachmentDataUrl
import dev.runleaf.mobile.theme.RunleafSmallShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

/**
 * Inline timeline image: whole picture at its own aspect ratio, never cropped, at most
 * [RunleafMessageImageMaxHeight] tall. Tap calls [onOpen] when the owner shows the viewer;
 * otherwise it opens [RunleafImageViewer] itself. While the bytes load (a server preview), and
 * when they cannot be loaded, [fallback] draws the attachment chip.
 */
@Composable
fun RunleafMessageImage(
    attachment: RunleafAttachmentPresentation,
    modifier: Modifier = Modifier,
    onOpen: (() -> Unit)? = null,
    fallback: @Composable () -> Unit,
) {
    val image = rememberAttachmentImage(attachment, INLINE_DECODE_MAX_DIMENSION)
    var viewerOpen by remember(attachment.id) { mutableStateOf(false) }
    val bitmap = image
    if (bitmap == null) {
        fallback()
        return
    }
    BoxWithConstraints(modifier = modifier) {
        val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val height = min(RunleafMessageImageMaxHeight.value, maxWidth.value / ratio).dp
        val width = height * ratio
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.component_message_image_label, attachment.filename),
            contentScale = ContentScale.Fit,
            modifier =
                Modifier
                    .size(width = width, height = height)
                    .clip(RunleafSmallShape)
                    .openCodeFocusRing(RunleafSmallShape)
                    .clickable(onClickLabel = stringResource(R.string.component_image_view_full_screen), role = Role.Button) {
                        if (onOpen != null) onOpen() else viewerOpen = true
                    },
        )
    }
    if (viewerOpen) {
        RunleafImageViewer(attachment = attachment, onDismiss = { viewerOpen = false })
    }
}

/**
 * Full-screen viewer for one attachment: [RunleafImageGalleryViewer] with a single page, loading
 * the attachment's own image. Timeline images open the group viewer through the screen model instead.
 */
@Composable
fun RunleafImageViewer(
    attachment: RunleafAttachmentPresentation,
    onDismiss: () -> Unit,
) {
    val serverLoader = LocalRunleafAttachmentImageLoader.current
    val loader =
        remember(attachment, serverLoader) {
            object : RunleafGalleryImageLoader {
                override fun preview(id: String): ByteArray? = attachment.imageBytes

                override suspend fun load(id: String): ByteArray? = loadAttachmentBytes(attachment, serverLoader)
            }
        }
    CompositionLocalProvider(LocalRunleafGalleryImageLoader provides loader) {
        RunleafImageGalleryViewer(
            images = listOf(RunleafGalleryImage(id = attachment.id, name = attachment.filename)),
            index = 0,
            onIndexChange = {},
            onDismiss = onDismiss,
        )
    }
}

/** Full bytes of an attachment image: the server file, or the data URL decoded off the main thread. */
internal suspend fun loadAttachmentBytes(
    attachment: RunleafAttachmentPresentation,
    serverLoader: suspend (RunleafAttachmentImageSource.ServerPath) -> ByteArray?,
): ByteArray? =
    when (val source = attachment.imageSource) {
        is RunleafAttachmentImageSource.ServerPath -> serverLoader(source)
        is RunleafAttachmentImageSource.DataUrl ->
            withContext(Dispatchers.Default) { AttachmentDataUrl.decode(source.dataUrl, source.mime) }
        null -> null
    }

/**
 * The attachment's image, best source first: the decoded cache, then the server file or full data
 * URL decoded to [maxDimension], the thumbnail while that loads. Null while nothing is decodable
 * or when every source failed.
 */
@Composable
private fun rememberAttachmentImage(
    attachment: RunleafAttachmentPresentation,
    maxDimension: Int,
): Bitmap? {
    val loader = LocalRunleafAttachmentImageLoader.current
    val cached = remember(attachment.id, maxDimension) { RunleafImageBitmapCache.get(attachment.id, maxDimension) }
    val state =
        produceState(
            initialValue = cached,
            attachment.id,
            attachment.imageBytes,
            attachment.imageSource,
            maxDimension,
        ) {
            if (cached != null) return@produceState
            val thumbnail = attachment.imageBytes?.let { withContext(Dispatchers.Default) { decodeScaledBitmap(it, maxDimension) } }
            value = thumbnail
            val full = loadAttachmentBytes(attachment, loader)
            if (full != null) {
                withContext(Dispatchers.Default) { decodeScaledBitmap(full, maxDimension) }?.let { decoded ->
                    RunleafImageBitmapCache.put(attachment.id, maxDimension, decoded)
                    value = decoded
                }
            }
        }
    return state.value
}
