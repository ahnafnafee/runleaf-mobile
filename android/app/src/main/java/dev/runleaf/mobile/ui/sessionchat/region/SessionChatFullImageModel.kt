package dev.runleaf.mobile.ui.sessionchat.region

import dev.runleaf.mobile.ui.components.RunleafImageViewerPageStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where each viewer image's full picture is, by image id; unknown ids are still on their thumbnail. */
data class SessionChatFullImageState(
    val statuses: Map<String, RunleafImageViewerPageStatus> = emptyMap(),
) {
    fun status(imageId: String): RunleafImageViewerPageStatus = statuses[imageId] ?: RunleafImageViewerPageStatus.Thumbnail
}

/**
 * Screen Model for the full-screen image viewer's full pictures. The viewer opens on the
 * enlarged thumbnail ([RunleafImageViewerPageStatus.Thumbnail]); [show] starts loading
 * ([RunleafImageViewerPageStatus.Loading]), which ends in
 * [RunleafImageViewerPageStatus.Full] or [RunleafImageViewerPageStatus.Failed]. A failure
 * stays until [retry]. [load] returns the full picture or throws.
 */
class SessionChatFullImageModel(
    private val scope: CoroutineScope,
    private val load: suspend (imageId: String) -> ByteArray,
) {
    private val mutableState = MutableStateFlow(SessionChatFullImageState())
    val state: StateFlow<SessionChatFullImageState> = mutableState.asStateFlow()

    private val jobs = mutableMapOf<String, Job>()

    /** The viewer settled on [imageId]: load its full picture unless it is loaded, loading, or failed. */
    fun show(imageId: String) {
        if (state.value.status(imageId) != RunleafImageViewerPageStatus.Thumbnail) return
        start(imageId)
    }

    /** Tries a failed full picture again. */
    fun retry(imageId: String) {
        if (state.value.status(imageId) != RunleafImageViewerPageStatus.Failed) return
        start(imageId)
    }

    private fun start(imageId: String) {
        set(imageId, RunleafImageViewerPageStatus.Loading)
        jobs[imageId]?.cancel()
        jobs[imageId] =
            scope.launch {
                val outcome =
                    try {
                        load(imageId)
                        RunleafImageViewerPageStatus.Full
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Throwable) {
                        RunleafImageViewerPageStatus.Failed
                    }
                set(imageId, outcome)
            }
    }

    private fun set(
        imageId: String,
        status: RunleafImageViewerPageStatus,
    ) {
        mutableState.update { it.copy(statuses = it.statuses + (imageId to status)) }
    }
}
