package ai.opencode.server.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A session's workers, board posts, and background processes. */
@Serializable
data class OpenCodeSwarm(
    val goal: String = "",
    val workers: List<Worker> = emptyList(),
    /** Null when nothing was posted since the read before. */
    val posts: List<Post>? = null,
    /** The current list of background processes for the whole session. */
    val processes: List<Process> = emptyList(),
) {
    @Serializable
    data class Process(
        val id: String,
        val command: String,
        val state: String,
    )

    @Serializable
    data class Worker(
        val name: String,
        /** Names one run of the worker; a retry gets another. */
        val assignment: Long,
        val state: String,
        val task: String = "",
        val result: String = "",
        /** Only the open worker's. */
        val output: String = "",
        val activity: String = "",
        val provider: String = "",
        val model: String = "",
        val verdict: String = "",
        /** Tool calls so far. */
        val tools: Int = 0,
        /** Seconds since it started, or that it took. */
        val age: Long = 0,
        @SerialName("run_id") val runID: String? = null,
    ) {
        val isLive: Boolean get() = state in liveStates

        val phase: Phase
            get() = when {
                isLive -> Phase.Active
                state in failedStates || verdict in openVerdicts -> Phase.NeedsYou
                else -> Phase.Finished
            }

        private companion object {
            val liveStates = setOf("queued", "running", "cancelling")
            val failedStates = setOf("failed", "timeout")
            val openVerdicts = setOf("needs_changes", "blocked")
        }
    }

    /** In the order the sheet lists them. */
    enum class Phase { NeedsYou, Active, Finished }

    @Serializable
    data class Post(
        val seq: Long,
        val sender: String,
        val recipient: String,
        val kind: String = "post",
        val body: String = "",
        /** Seconds since 1970. */
        val created: Long = 0,
        @SerialName("run_id") val runID: String? = null,
    )
}
