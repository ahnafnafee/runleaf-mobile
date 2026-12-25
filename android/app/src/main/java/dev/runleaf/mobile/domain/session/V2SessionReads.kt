package dev.runleaf.mobile.domain.session

import dev.runleaf.mobile.data.remote.dto.ApiSessionActiveDto
import dev.runleaf.mobile.domain.event.ResumeTiming
import dev.runleaf.mobile.domain.event.SyncRouteClass
import dev.runleaf.mobile.domain.live.LiveStoreScope
import dev.runleaf.mobile.domain.sessioncache.SessionCache
import dev.runleaf.mobile.domain.sync.SyncCoordinator
import dev.runleaf.mobile.network.ActiveConnectionManager
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Process-wide v2 read sharing behind [V2SessionRemote]: the cached `/api/location` answers and
 * the coalesced `/api/session/active` read. One instance, so every repository shares them.
 */
@Singleton
class V2SessionReads
    @Inject
    constructor(
        sessionCache: SessionCache,
        syncCoordinator: SyncCoordinator,
        activeConnectionManager: ActiveConnectionManager,
        liveStoreScope: LiveStoreScope,
    ) {
        val location: V2LocationCache =
            V2LocationCache(
                connectionKey = activeConnectionManager::connectionIdentity,
                seed = { directory -> sessionCache.seedListScope(directory) },
                persist = { directory, scope -> sessionCache.rememberListScope(directory, scope) },
                revalidateInBackground = { block ->
                    liveStoreScope.coroutineScope.launch { syncCoordinator.runBackground(block) }
                },
                onRequest = { ResumeTiming.countRequest(SyncRouteClass.Location) },
            )

        val activeSessions: CoalescedRead<Map<String, ApiSessionActiveDto>> = CoalescedRead(liveStoreScope.coroutineScope)
    }
