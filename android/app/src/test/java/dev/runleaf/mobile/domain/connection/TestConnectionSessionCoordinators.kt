package dev.runleaf.mobile.domain.connection

import dev.runleaf.mobile.domain.composer.ComposerDraftStore
import dev.runleaf.mobile.domain.event.FakeForegroundEventStream
import dev.runleaf.mobile.domain.event.FakeWorldSignals
import dev.runleaf.mobile.domain.event.ForegroundEventStream
import dev.runleaf.mobile.domain.event.WorldSignals
import dev.runleaf.mobile.domain.feedback.FeedbackIdentityStore
import dev.runleaf.mobile.domain.home.InMemoryRecentsRemovalStore
import dev.runleaf.mobile.domain.home.RecentsRemovalStore
import dev.runleaf.mobile.domain.live.NoOpProjectionCaches
import dev.runleaf.mobile.domain.live.ProjectionCaches
import dev.runleaf.mobile.domain.model.SessionModelSelectionStore
import dev.runleaf.mobile.domain.serverhealth.InMemoryServerHealthStore
import dev.runleaf.mobile.domain.serverhealth.ServerHealthStore
import dev.runleaf.mobile.domain.sessioncache.NoOpSessionCache
import dev.runleaf.mobile.domain.sessioncache.SessionCache
import dev.runleaf.mobile.domain.sync.NoOpSyncCoordinator
import dev.runleaf.mobile.domain.sync.SyncCoordinator
import dev.runleaf.mobile.network.ActiveConnectionManager
import dev.runleaf.mobile.network.OpencodeHttpClient
import dev.runleaf.mobile.network.OpencodeSseHttpClient
import kotlinx.coroutines.Dispatchers

fun testConnectionSessionCoordinator(
    activeConnectionManager: ActiveConnectionManager,
    connectionProfileStore: ConnectionProfileStore,
    secureCredentialStore: SecureCredentialStore,
    sessionModelSelectionStore: SessionModelSelectionStore,
    composerDraftStore: ComposerDraftStore,
    httpClient: OpencodeHttpClient,
    sessionCache: SessionCache = NoOpSessionCache,
    feedbackIdentityStore: FeedbackIdentityStore = InMemoryFeedbackIdentityStore(),
    sseHttpClient: OpencodeSseHttpClient,
    eventStream: ForegroundEventStream = FakeForegroundEventStream(),
    syncCoordinator: SyncCoordinator = NoOpSyncCoordinator,
    worldSignals: WorldSignals = FakeWorldSignals(),
    projectionCaches: ProjectionCaches = NoOpProjectionCaches,
    serverHealthStore: ServerHealthStore = InMemoryServerHealthStore(),
    recentsRemovalStore: RecentsRemovalStore = InMemoryRecentsRemovalStore(),
): ConnectionSessionCoordinator =
    ConnectionSessionCoordinator(
        activeConnectionManager = activeConnectionManager,
        connectionProfileStore = connectionProfileStore,
        secureCredentialStore = secureCredentialStore,
        sessionModelSelectionStore = sessionModelSelectionStore,
        composerDraftStore = composerDraftStore,
        sessionCache = sessionCache,
        feedbackIdentityStore = feedbackIdentityStore,
        httpClient = httpClient,
        sseHttpClient = sseHttpClient,
        eventStream = eventStream,
        syncCoordinator = syncCoordinator,
        worldSignals = worldSignals,
        projectionCaches = projectionCaches,
        serverHealthStore = serverHealthStore,
        recentsRemovalStore = recentsRemovalStore,
    ).apply { clientRebuildDispatcher = Dispatchers.Unconfined }

class InMemoryFeedbackIdentityStore : FeedbackIdentityStore {
    var token: String? = null

    override fun readRefreshToken(): String? = token

    override fun writeRefreshToken(token: String?) {
        this.token = token
    }
}
