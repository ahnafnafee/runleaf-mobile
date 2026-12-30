package ai.opencode.feature.session

import ai.opencode.core.dependencies.Clock
import ai.opencode.core.dependencies.TestClock
import ai.opencode.core.store.PresentationAction
import ai.opencode.core.store.TestStore
import ai.opencode.feature.session.SessionFeature.Action
import ai.opencode.feature.session.SessionTestSupport.LockIsolated
import ai.opencode.feature.session.SessionTestSupport.append
import ai.opencode.feature.session.SessionTestSupport.receive
import ai.opencode.feature.session.SessionTestSupport.sessionTest
import ai.opencode.feature.session.SessionTestSupport.testServer
import ai.opencode.feature.session.SessionTestSupport.testSession
import ai.opencode.server.OpenCodeClient
import ai.opencode.server.OpenCodeClientError
import ai.opencode.server.model.OpenCodeSwarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwarmTests {
    private val docs = OpenCodeSwarm.Worker(name = "docs", assignment = 1, state = "running")
    private val checks = OpenCodeSwarm.Worker(name = "checks", assignment = 2, state = "completed", verdict = "blocked")
    private val post = OpenCodeSwarm.Post(seq = 7, sender = "docs", recipient = "all", body = "ready")

    @Test fun workersGroupByWhatTheyNeed() {
        assertEquals(OpenCodeSwarm.Phase.Active, docs.phase)
        assertEquals(OpenCodeSwarm.Phase.NeedsYou, checks.phase)
        assertEquals(OpenCodeSwarm.Phase.NeedsYou, docs.copy(state = "failed").phase)
        assertEquals("A verdict waits for the worker to end", OpenCodeSwarm.Phase.Active, docs.copy(verdict = "blocked").phase)
        assertEquals(OpenCodeSwarm.Phase.Finished, docs.copy(state = "completed", verdict = "pass").phase)
    }

    @Test fun readsKeepThePostsTheyWereNotSentAgain() = sessionTest { h ->
        val asked = LockIsolated(listOf<Pair<Long, Long?>>())
        val clock = TestClock()
        val store = h.store(SwarmFeature.State(testServer, "ses_1"), { SwarmFeature() }) {
            this[Clock] = clock
            this[OpenCodeClient] = this[OpenCodeClient].copy(swarm = { _, _, after, worker ->
                asked.append(after to worker)
                OpenCodeSwarm(workers = listOf(docs), posts = if (after == 0L) listOf(post) else null)
            })
        }
        val first = OpenCodeSwarm(workers = listOf(docs), posts = listOf(post))
        val unchanged = first.copy(posts = null)
        store.send(SwarmFeature.Action.Task)
        store.receive(SwarmFeature.Action.Received(first)) { it.copy(workers = listOf(docs), posts = listOf(post), isLoaded = true) }
        store.send(SwarmFeature.Action.WorkerTapped(1)) { it.copy(openAssignment = 1) }
        store.receive(SwarmFeature.Action.Received(unchanged))
        store.send(SwarmFeature.Action.TaskEnded)
        store.finish()
        assertEquals(listOf(0L to null, 7L to 1L), asked.value)
    }

    @Test fun aMessageGoesToTheOpenWorkerAndAFailureKeepsIt() = sessionTest { h ->
        val sent = LockIsolated(listOf<Pair<String, String>>())
        val state = SwarmFeature.State(testServer, "ses_1", workers = listOf(docs, checks), isLoaded = true, openAssignment = 1, draft = " hi ")
        val store = h.store(state, { SwarmFeature() }) {
            this[OpenCodeClient] = this[OpenCodeClient].copy(postToSwarm = { _, _, to, message ->
                sent.append(to to message)
                throw OpenCodeClientError("offline")
            })
        }
        store.send(SwarmFeature.Action.SendTapped) { it.copy(isSending = true) }
        store.receive(SwarmFeature.Action.SendFinished::class) { it.copy(isSending = false, errorMessage = "Couldn’t send the message") }
        store.finish()
        assertEquals(listOf("docs" to "hi"), sent.value)
        assertFalse("A finished worker takes no messages", state.copy(openAssignment = 2).canSend)
        assertEquals(SwarmFeature.everyone, state.copy(openAssignment = null).recipient)
    }

    @Test fun stoppingAsksFirst() = sessionTest { h ->
        val stopped = LockIsolated(listOf<String>())
        val store = h.store(SwarmFeature.State(testServer, "ses_1", workers = listOf(docs), isLoaded = true), { SwarmFeature() }) {
            this[OpenCodeClient] = this[OpenCodeClient].copy(stopSwarmWorker = { _, _, name ->
                stopped.append(name)
                throw OpenCodeClientError("offline")
            })
        }
        store.send(SwarmFeature.Action.StopTapped("docs")) { it.copy(confirmingStop = "docs") }
        assertTrue(stopped.value.isEmpty())
        store.send(SwarmFeature.Action.StopConfirmed) { it.copy(confirmingStop = null) }
        store.receive(SwarmFeature.Action.StopFinished::class) { it.copy(errorMessage = "Couldn’t stop the worker") }
        store.finish()
        assertEquals(listOf("docs"), stopped.value)
    }

    @Test fun theSessionOpensAndClosesItsSwarm() = sessionTest { h ->
        val state = h.state { SessionFeature.State.session(server = testServer, session = testSession()) }
        val store: TestStore<SessionFeature.State, Action> = h.store(state)
        store.send(Action.SwarmTapped) { it.copy(swarm = SwarmFeature.State(testServer, "ses_1")) }
        assertTrue(store.state.presentsOverSession)
        store.send(Action.Swarm(PresentationAction.Dismiss)) { it.copy(swarm = null) }
        store.finish()
    }
}
