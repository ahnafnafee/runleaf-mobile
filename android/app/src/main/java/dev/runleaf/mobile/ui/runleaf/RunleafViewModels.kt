package dev.runleaf.mobile.ui.runleaf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.runleaf.mobile.R
import dev.runleaf.mobile.data.local.RunleafTunnelStore
import dev.runleaf.mobile.data.remote.HttpBodyResponseException
import dev.runleaf.mobile.data.remote.RunleafApi
import dev.runleaf.mobile.data.remote.RunleafDefaults
import dev.runleaf.mobile.data.remote.RunleafReplyDto
import dev.runleaf.mobile.data.remote.RunleafSessionDetail
import dev.runleaf.mobile.data.remote.RunleafSessionDto
import dev.runleaf.mobile.domain.connection.RunleafTunnelAddress
import dev.runleaf.mobile.network.KtorClientFactory
import dev.runleaf.mobile.network.ServerConnection
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URI
import javax.inject.Inject

internal fun runleafServerUrl(address: String): String? {
    val trimmed = address.trim()
    val url = if ("://" in trimmed) trimmed else "http://$trimmed"
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    if (!uri.scheme.equals("http", true) && !uri.scheme.equals("https", true)) return null
    if (uri.host.isNullOrBlank() || uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null) return null
    if (uri.port != -1 && uri.port !in 1..65535) return null
    return url.trimEnd('/') + '/'
}

internal class RunleafServer(connection: ServerConnection) : AutoCloseable {
    private val json = RunleafDefaults.json
    private val requests = KtorClientFactory.create(connection, json, allowRedirects = false)
    private val events = KtorClientFactory.create(connection, json, sse = true, allowRedirects = false)
    val api = RunleafApi(requests, json, events)

    override fun close() {
        requests.close()
        events.close()
    }
}

internal data class RunleafServerState(
    val server: RunleafServer? = null,
    val serverVersion: String = "",
    val sessions: List<RunleafSessionDto>? = null,
    val connecting: Boolean = false,
    val refreshing: Boolean = false,
    val creating: Boolean = false,
    val createdId: String? = null,
    val error: Int? = null,
    val createError: Int? = null,
    val tunnelAddress: String? = null,
)

@HiltViewModel
internal class RunleafServerViewModel @Inject constructor(
    private val tunnelStore: RunleafTunnelStore,
) : ViewModel() {
    private val mutableState = MutableStateFlow(RunleafServerState(connecting = true))
    val state = mutableState.asStateFlow()
    private var savedTunnel: RunleafTunnelStore.Saved? = null

    init {
        viewModelScope.launch {
            val saved = try {
                tunnelStore.read()
            } catch (error: Exception) {
                mutableState.value = RunleafServerState(error = error.serveError(R.string.runleaf_tunnel_store_failed))
                return@launch
            }
            savedTunnel = saved
            when {
                saved == null -> mutableState.value = RunleafServerState()
                saved.password == null -> mutableState.value = RunleafServerState(
                    tunnelAddress = saved.address,
                    error = R.string.runleaf_serve_auth_failed,
                )
                else -> {
                    mutableState.update { it.copy(tunnelAddress = saved.address) }
                    openServer(
                        RunleafDefaults.defaultConnection(saved.address, password = saved.password),
                        tunnelAddress = saved.address,
                    )
                }
            }
        }
    }

    fun connectTunnel(address: String, password: String, fromQr: Boolean = false) {
        if (state.value.connecting || state.value.server != null) return
        val url = if (fromQr) RunleafTunnelAddress.parseQr(address) else RunleafTunnelAddress.parse(address)
        if (url == null) {
            mutableState.update { it.copy(error = R.string.runleaf_tunnel_invalid_address) }
            return
        }
        val credential = password.ifEmpty {
            savedTunnel?.takeIf { it.address == url }?.password ?: RunleafDefaults.PASSWORD
        }
        mutableState.update { it.copy(connecting = true, tunnelAddress = url, error = null) }
        viewModelScope.launch {
            openServer(
                RunleafDefaults.defaultConnection(url, password = credential),
                tunnelAddress = url,
                rememberTunnel = RunleafTunnelStore.Saved(url, credential),
            )
        }
    }

    fun connect(address: String, username: String, password: String) {
        if (state.value.connecting || state.value.server != null) return
        val url = runleafServerUrl(address)
        if (url == null) {
            mutableState.update { it.copy(error = R.string.runleaf_serve_invalid_address) }
            return
        }
        mutableState.update { it.copy(connecting = true, error = null) }
        viewModelScope.launch {
            openServer(RunleafDefaults.defaultConnection(url, username.trim(), password))
        }
    }

    private suspend fun openServer(
        connection: ServerConnection,
        tunnelAddress: String? = null,
        rememberTunnel: RunleafTunnelStore.Saved? = null,
    ) {
        val candidate = RunleafServer(connection)
        var connected = false
        try {
            val health = withTimeoutOrNull(10_000) { candidate.api.health() }
            check(health?.healthy == true)
            val sessions = candidate.api.listSessionSummaries()
            if (rememberTunnel != null) {
                try {
                    tunnelStore.save(rememberTunnel.address, checkNotNull(rememberTunnel.password))
                    savedTunnel = rememberTunnel
                } catch (error: Exception) {
                    mutableState.value = RunleafServerState(
                        tunnelAddress = tunnelAddress,
                        error = error.serveError(R.string.runleaf_tunnel_store_failed),
                    )
                    return
                }
            }
            mutableState.value = RunleafServerState(candidate, health.version, sessions, tunnelAddress = tunnelAddress)
            connected = true
        } catch (error: Exception) {
            mutableState.value = RunleafServerState(
                tunnelAddress = tunnelAddress ?: savedTunnel?.address,
                error = error.serveError(R.string.runleaf_serve_connection_failed),
            )
        } finally {
            if (!connected) candidate.close()
        }
    }

    fun disconnect() {
        val server = state.value.server ?: return
        if (state.value.creating || state.value.connecting) return
        val tunnel = state.value.tunnelAddress
        mutableState.update { it.copy(connecting = true) }
        viewModelScope.launch {
            try {
                if (tunnel != null) {
                    tunnelStore.clear()
                    savedTunnel = null
                }
                mutableState.value = RunleafServerState(tunnelAddress = savedTunnel?.address)
                server.close()
            } catch (error: Exception) {
                mutableState.update { it.copy(connecting = false, error = error.serveError(R.string.runleaf_tunnel_store_failed)) }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { state.value.server?.let { refresh(it) } }
    }

    suspend fun watch(server: RunleafServer) =
        server.api.watchChanges(
            refresh = { refresh(server) },
            onChange = { refresh(server) },
        )

    fun create(prompt: String, cwd: String, provider: String?, model: String?, effort: String?) {
        val server = state.value.server ?: return
        if (state.value.creating || state.value.createdId != null || prompt.isBlank()) return
        mutableState.update { it.copy(creating = true, createError = null) }
        viewModelScope.launch {
            try {
                val session =
                    server.api.createSession(
                        prompt = prompt,
                        cwd = cwd.trim().ifEmpty { null },
                        provider = provider,
                        model = model,
                        effort = effort,
                    )
                mutableState.update { it.copy(createdId = session.id) }
            } catch (error: Exception) {
                mutableState.update { it.copy(createError = error.serveError(R.string.runleaf_serve_create_failed)) }
            } finally {
                mutableState.update { it.copy(creating = false) }
            }
        }
    }

    fun closeCreate() {
        mutableState.update { it.copy(createdId = null, createError = null) }
    }

    private suspend fun refresh(server: RunleafServer) {
        if (state.value.server !== server || state.value.refreshing) return
        mutableState.update { it.copy(refreshing = true) }
        try {
            val sessions = server.api.listSessionSummaries()
            mutableState.update { if (it.server === server) it.copy(sessions = sessions, error = null) else it }
        } catch (error: Exception) {
            mutableState.update {
                if (it.server === server) it.copy(error = error.serveError(R.string.runleaf_serve_list_failed)) else it
            }
        } finally {
            mutableState.update { if (it.server === server) it.copy(refreshing = false) else it }
        }
    }

    override fun onCleared() {
        state.value.server?.close()
    }
}

internal data class RunleafConversationState(
    val detail: RunleafSessionDetail? = null,
    val draft: String = "",
    val acknowledgedTurn: Pair<String, RunleafReplyDto>? = null,
    val sending: Boolean = false,
    val refreshing: Boolean = false,
    val refreshError: Int? = null,
    val sendError: Int? = null,
)

@HiltViewModel
internal class RunleafConversationViewModel @Inject constructor() : ViewModel() {
    private val mutableState = MutableStateFlow(RunleafConversationState())
    private val refreshMutex = Mutex()
    val state = mutableState.asStateFlow()

    fun edit(text: String) {
        mutableState.update { it.copy(draft = text, sendError = null) }
    }

    fun send(api: RunleafApi, id: String) {
        val current = state.value
        val draft = current.draft
        if (current.sending || current.detail == null || current.acknowledgedTurn != null || draft.isBlank()) return
        mutableState.update { it.copy(sending = true, sendError = null) }
        viewModelScope.launch {
            try {
                refreshMutex.withLock {
                    val reply = api.postMessage(id, draft)
                    mutableState.update { it.copy(draft = "", acknowledgedTurn = draft to reply) }
                    readSession(api, id)
                }
            } catch (error: Exception) {
                mutableState.update { it.copy(sendError = error.serveError(R.string.runleaf_serve_send_failed)) }
            } finally {
                mutableState.update { it.copy(sending = false) }
            }
        }
    }

    fun refresh(api: RunleafApi, id: String) {
        viewModelScope.launch { refreshMutex.withLock { readSession(api, id) } }
    }

    suspend fun watch(api: RunleafApi, id: String) =
        api.watchChanges(
            refresh = { refreshMutex.withLock { readSession(api, id) } },
            onChange = { changedId ->
                if (changedId == id) refreshMutex.withLock { readSession(api, id) }
            },
        )

    private suspend fun readSession(api: RunleafApi, id: String) {
        mutableState.update { it.copy(refreshing = true) }
        try {
            val detail = api.getSessionDetail(id)
            mutableState.update { it.copy(detail = detail, acknowledgedTurn = null, refreshError = null) }
        } catch (error: Exception) {
            mutableState.update { it.copy(refreshError = error.serveError(R.string.runleaf_serve_session_failed)) }
        } finally {
            mutableState.update { it.copy(refreshing = false) }
        }
    }
}

private suspend fun RunleafApi.watchChanges(
    refresh: suspend () -> Unit,
    onChange: suspend (String) -> Unit,
) {
    while (true) {
        refresh()
        try {
            streamEvents { event ->
                if (event.type == "session.updated") event.id?.let { onChange(it) }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // Refresh the snapshot and reopen the stream after a dropped connection.
        }
        delay(2_000)
    }
}

private fun Exception.serveError(fallback: Int): Int {
    if (this is CancellationException) throw this
    return when ((this as? HttpBodyResponseException)?.response?.status) {
        HttpStatusCode.Unauthorized -> R.string.runleaf_serve_auth_failed
        HttpStatusCode.NotFound -> R.string.runleaf_serve_not_found
        else -> fallback
    }
}
