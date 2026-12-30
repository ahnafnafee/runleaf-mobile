package ai.opencode.feature.session

import ai.opencode.core.dependencies.Clock
import ai.opencode.core.dependencies.dependency
import ai.opencode.core.haptics.Haptic
import ai.opencode.core.haptics.HapticsClient
import ai.opencode.core.store.Effect
import ai.opencode.core.store.Reduced
import ai.opencode.core.store.Reducer
import ai.opencode.core.store.cancellable
import ai.opencode.core.strings.localized
import ai.opencode.feature.session.sheet.asClientError
import ai.opencode.feature.session.sheet.clientError
import ai.opencode.feature.session.sheet.clientResult
import ai.opencode.server.OpenCodeClient
import ai.opencode.server.OpenCodeClientError
import ai.opencode.server.OpenCodeServer
import ai.opencode.server.model.OpenCodeSwarm
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

/** A session's swarm: its workers and their board, read only while the sheet is on screen. */
class SwarmFeature : Reducer<SwarmFeature.State, SwarmFeature.Action> {
    companion object {
        val pollInterval = 2.seconds
        const val everyone = "all"
        /** The board refuses anything longer. */
        const val maximumMessage = 1500
    }

    data class State(
        val server: OpenCodeServer,
        val sessionID: String,
        val goal: String = "",
        val workers: List<OpenCodeSwarm.Worker> = emptyList(),
        val posts: List<OpenCodeSwarm.Post> = emptyList(),
        val isLoaded: Boolean = false,
        /** The computer runs a Runleaf without swarm routes. */
        val isUnavailable: Boolean = false,
        /** The open worker's assignment. */
        val openAssignment: Long? = null,
        val draft: String = "",
        val isSending: Boolean = false,
        /** The worker, or [everyone], the stop confirmation asks about. */
        val confirmingStop: String? = null,
        val errorMessage: String? = null,
        val processes: List<OpenCodeSwarm.Process> = emptyList(),
    ) {
        val openWorker: OpenCodeSwarm.Worker? get() = workers.firstOrNull { it.assignment == openAssignment }
        val hasLiveWorkers: Boolean get() = workers.any { it.isLive }
        /** Who the message field writes to. */
        val recipient: String get() = openWorker?.name ?: everyone
        val canWrite: Boolean get() = openWorker?.isLive ?: hasLiveWorkers
        val canSend: Boolean get() = canWrite && !isSending && draft.isNotBlank()
    }

    sealed interface Action {
        /** Sent by the view while it is on screen and the app is active; reading runs until [TaskEnded]. */
        data object Task : Action
        data object TaskEnded : Action
        data class Received(val swarm: OpenCodeSwarm) : Action
        data class ReadFailed(val error: OpenCodeClientError) : Action
        data class WorkerTapped(val assignment: Long) : Action
        data object WorkerClosed : Action
        data class DraftChanged(val text: String) : Action
        data object SendTapped : Action
        data class SendFinished(val error: OpenCodeClientError?) : Action
        data class StopTapped(val name: String) : Action
        data object StopDismissed : Action
        data object StopConfirmed : Action
        data class StopFinished(val error: OpenCodeClientError?) : Action
    }

    private enum class CancelID { Poll }

    override fun reduce(state: State, action: Action): Reduced<State, Action> = when (action) {
        Action.Task -> Reduced(state, poll(state))

        Action.TaskEnded -> Reduced(state, Effect.cancel(CancelID.Poll))

        is Action.Received -> Reduced(
            state.copy(
                goal = action.swarm.goal,
                workers = action.swarm.workers,
                posts = action.swarm.posts ?: state.posts,
                processes = action.swarm.processes,
                isLoaded = true,
                errorMessage = null,
            ),
        )

        is Action.ReadFailed ->
            if (action.error.statusCode == 404) Reduced(state.copy(isUnavailable = true, errorMessage = null))
            else Reduced(state.copy(errorMessage = localized(R.string.session_swarm_refresh_failed)))

        is Action.WorkerTapped -> reading(state.copy(openAssignment = action.assignment, draft = ""))

        Action.WorkerClosed -> reading(state.copy(openAssignment = null, draft = ""))

        is Action.DraftChanged -> Reduced(state.copy(draft = action.text.take(maximumMessage)))

        Action.SendTapped -> {
            if (!state.canSend) {
                Reduced(state)
            } else {
                dependency(HapticsClient).play(Haptic.tap)
                val client = dependency(OpenCodeClient)
                val (to, message) = state.recipient to state.draft.trim()
                Reduced(
                    state.copy(isSending = true, errorMessage = null),
                    Effect.run<Action> { send ->
                        send(Action.SendFinished(clientError { client.postToSwarm(state.server, state.sessionID, to, message) }))
                    },
                )
            }
        }

        is Action.SendFinished ->
            if (action.error != null) {
                dependency(HapticsClient).play(Haptic.error)
                Reduced(state.copy(isSending = false, errorMessage = localized(R.string.session_swarm_send_failed)))
            } else {
                reading(state.copy(isSending = false, draft = ""))
            }

        is Action.StopTapped -> Reduced(state.copy(confirmingStop = action.name))

        Action.StopDismissed -> Reduced(state.copy(confirmingStop = null))

        Action.StopConfirmed -> {
            val name = state.confirmingStop
            if (name == null) {
                Reduced(state)
            } else {
                dependency(HapticsClient).play(Haptic.confirm)
                val client = dependency(OpenCodeClient)
                Reduced(
                    state.copy(confirmingStop = null, errorMessage = null),
                    Effect.run<Action> { send ->
                        send(Action.StopFinished(clientError { client.stopSwarmWorker(state.server, state.sessionID, name) }))
                    },
                )
            }
        }

        is Action.StopFinished ->
            if (action.error != null) {
                dependency(HapticsClient).play(Haptic.error)
                Reduced(state.copy(errorMessage = localized(R.string.session_swarm_stop_failed)))
            } else {
                reading(state)
            }
    }

    private fun reading(state: State): Reduced<State, Action> = Reduced(state, poll(state))

    private fun poll(state: State): Effect<Action> {
        if (state.isUnavailable) return Effect.none()
        val client = dependency(OpenCodeClient)
        val clock = dependency(Clock)
        val worker = state.openAssignment
        var after = state.posts.lastOrNull()?.seq ?: 0
        return Effect.run<Action> { send ->
            var failures = 0
            while (currentCoroutineContext().isActive) {
                clientResult { client.swarm(state.server, state.sessionID, after, worker) }.fold(
                    onSuccess = { swarm ->
                        failures = 0
                        swarm.posts?.lastOrNull()?.let { after = it.seq }
                        send(Action.Received(swarm))
                    },
                    onFailure = { failure ->
                        val error = failure.asClientError()
                        send(Action.ReadFailed(error))
                        if (error.statusCode == 404) return@run
                        failures += 1
                    },
                )
                clock.sleep(if (failures == 0) pollInterval else ShellOutputFeature.retryDelay(afterFailures = failures))
            }
        }.cancellable(CancelID.Poll, cancelInFlight = true)
    }
}
