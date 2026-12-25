package dev.runleaf.mobile.data.remote

import dev.runleaf.mobile.data.remote.RunleafMapping.toMessageDto
import dev.runleaf.mobile.data.remote.RunleafMapping.toMessageDtos
import dev.runleaf.mobile.data.remote.RunleafMapping.toSessionDetail
import dev.runleaf.mobile.data.remote.RunleafMapping.toSessionDto
import dev.runleaf.mobile.data.remote.dto.MessageDto
import dev.runleaf.mobile.data.remote.dto.SessionDto
import dev.runleaf.mobile.network.OpencodeHttpClient
import dev.runleaf.mobile.network.ServerConnection
import dev.runleaf.mobile.network.setJsonBody
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.utils.io.readLine
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import javax.inject.Inject

/**
 * Runleaf `serve` client (default http://127.0.0.1:4097, Basic auth user `runleaf`).
 *
 * Translates the runleaf JSONL session wire format into the existing
 * [SessionDto] / [MessageDto] domain DTOs, so downstream UI, cache and event
 * consumers work unchanged. See runleaf/serve.py.
 */
object RunleafDefaults {
    const val USERNAME = "runleaf"
    const val PASSWORD = "runleaf"
    const val PORT = 4097
    const val BASE_URL = "http://127.0.0.1:$PORT/"

    val json: Json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    fun defaultConnection(
        baseUrl: String = BASE_URL,
        username: String = USERNAME,
        password: String? = PASSWORD,
    ): ServerConnection =
        ServerConnection(
            baseUrl = baseUrl,
            username = username,
            password = password,
        )
}

class RunleafApi private constructor(
    private val httpClient: ClientProvider,
    private val json: Json,
    private val eventClient: ClientProvider = httpClient,
) {
    @Inject
    constructor(httpClient: OpencodeHttpClient, json: Json) : this(ClientProvider(httpClient::get), json)

    constructor(
        httpClient: HttpClient,
        json: Json = RunleafDefaults.json,
        eventClient: HttpClient = httpClient,
    ) : this(ClientProvider { httpClient }, json, ClientProvider { eventClient })

    suspend fun health(): RunleafHealthDto =
        httpClient
            .get()
            .prepareGet("health")
            .execute { response -> response.decodeJson("health") }

    suspend fun listSessions(): List<SessionDto> =
        listSessionSummaries().map { it.toSessionDto() }

    suspend fun listSessionSummaries(): List<RunleafSessionDto> =
        httpClient
            .get()
            .get("session")
            .decodeJson("session")

    suspend fun createSession(
        title: String? = null,
        cwd: String? = null,
        prompt: String = "Hello",
        id: String? = null,
        provider: String? = null,
        model: String? = null,
        effort: String? = null,
        system: String? = null,
    ): SessionDto =
        httpClient
            .get()
            .post("session") {
                timeout {
                    requestTimeoutMillis = TURN_TIMEOUT_MILLIS
                    socketTimeoutMillis = TURN_TIMEOUT_MILLIS
                }
                setJsonBody(
                    json,
                    RunleafCreateSessionRequest(
                        title = title,
                        cwd = cwd,
                        prompt = prompt,
                        id = id,
                        provider = provider,
                        model = model,
                        effort = effort,
                        system = system,
                    ),
                )
            }.decodeJson<RunleafSessionDto>("session")
            .toSessionDto()

    suspend fun getSession(id: String): List<MessageDto> =
        httpClient
            .get()
            .get("session/$id")
            .decodeJson<RunleafSessionPayloadDto>("session/$id")
            .toMessageDtos(fallbackSessionId = id)

    suspend fun getSessionDetail(id: String): RunleafSessionDetail =
        httpClient
            .get()
            .get("session/$id")
            .decodeJson<RunleafSessionPayloadDto>("session/$id")
            .toSessionDetail(fallbackId = id)

    suspend fun postMessage(
        id: String,
        text: String,
    ): RunleafReplyDto =
        httpClient
            .get()
            .post("session/$id/message") {
                timeout {
                    requestTimeoutMillis = TURN_TIMEOUT_MILLIS
                    socketTimeoutMillis = TURN_TIMEOUT_MILLIS
                }
                setJsonBody(json, RunleafPostMessageRequest(text = text))
            }.decodeJson("session/$id/message")

    suspend fun sendMessage(
        id: String,
        text: String,
    ): MessageDto = postMessage(id = id, text = text).toMessageDto()

    suspend fun getFile(path: String): RunleafFileDto =
        httpClient
            .get()
            .get("file") {
                parameter("path", path)
            }.decodeJson("file")

    suspend fun providers(id: String? = null): RunleafProviderOptions = getCommand("provider", id)

    suspend fun models(id: String? = null): RunleafModelOptions = getCommand("model", id)

    suspend fun effort(id: String? = null): RunleafEffortOptions = getCommand("effort", id)

    suspend fun permissions(id: String): RunleafPermissionOptions = getCommand("permissions", id)

    suspend fun tools(id: String): RunleafTools = getCommand("tools", id)

    suspend fun skills(id: String): RunleafSkills = getCommand("skills", id)

    suspend fun agents(id: String): RunleafAgents = getCommand("agents", id)

    suspend fun mcp(id: String): RunleafMcp = getCommand("mcp", id)

    suspend fun swarmStatus(id: String): RunleafSwarm = getCommand("swarm", id)

    suspend fun swarmRead(id: String, after: Long? = null): RunleafSwarm =
        postCommand("swarm", id, "arg" to (after?.let { "read $it" } ?: "read"))

    suspend fun swarmPost(id: String, recipient: String, message: String): RunleafSwarm {
        require(recipient.isNotBlank() && recipient.none(Char::isWhitespace))
        require(message.isNotBlank())
        return postCommand("swarm", id, "arg" to "post $recipient $message")
    }

    suspend fun monitors(id: String): RunleafMonitors = getCommand("monitor", id)

    suspend fun processes(id: String, processId: String? = null): RunleafProcesses =
        getCommand("ps", id, processId?.let { "process_id" to it })

    suspend fun prompt(id: String): RunleafPrompt = getCommand("prompt", id)

    suspend fun statusline(id: String): RunleafStatusline = getCommand("statusline", id)

    suspend fun cost(id: String): RunleafCost = getCommand("cost", id)

    suspend fun setProvider(id: String, provider: String, model: String? = null): RunleafProviderOptions =
        postCommand("provider", id, "provider" to provider, "model" to model)

    suspend fun setModel(id: String, model: String, provider: String): RunleafProviderOptions =
        postCommand("model", id, "model" to model, "provider" to provider)

    suspend fun setEffort(id: String, effort: String): RunleafEffortOptions = postCommand("effort", id, "effort" to effort)

    suspend fun savePrompt(id: String, prompt: String): RunleafPrompt = postCommand("prompt", id, "prompt" to prompt)

    suspend fun compact(id: String): RunleafCompact = postCommand("compact", id)

    suspend fun rename(id: String, title: String): RunleafRename = postCommand("rename", id, "title" to title)

    private suspend inline fun <reified T> getCommand(
        path: String,
        id: String?,
        query: Pair<String, String>? = null,
    ): T =
        httpClient
            .get()
            .get(path) {
                if (id != null) parameter("session", id)
                query?.let { (key, value) -> parameter(key, value) }
            }.decodeCommand(path)

    private suspend inline fun <reified T> postCommand(
        path: String,
        id: String,
        vararg fields: Pair<String, String?>,
    ): T =
        httpClient
            .get()
            .post(path) {
                setJsonBody(
                    json,
                    buildJsonObject {
                        put("session", id)
                        for ((key, value) in fields) {
                            if (value != null) put(key, value)
                        }
                    },
                )
            }.decodeCommand(path)

    private suspend inline fun <reified T> HttpResponse.decodeCommand(path: String): T {
        val payload = decodeJson<JsonObject>(path)
        payload.commandError()?.let { throw HttpBodyResponseException(this, it) }
        return json.decodeFromJsonElement(payload)
    }

    /**
     * Streams SSE events (`server.connected`, `session.updated`) from `GET /event`
     * until the server closes the stream or the caller cancels the coroutine.
     */
    suspend fun streamEvents(onEvent: suspend (RunleafEventDto) -> Unit) {
        eventClient
            .get()
            .prepareGet("event") {
                accept(ContentType.Text.EventStream)
                header(HttpHeaders.CacheControl, "no-cache")
                header(HttpHeaders.AcceptEncoding, "identity")
            }.execute { response ->
                if (!response.status.isSuccess()) {
                    response.fail("event")
                }
                val channel = response.bodyAsChannel()
                val parser = SseDataLineParser()
                while (!channel.isClosedForRead) {
                    val line = channel.readLine() ?: break
                    for (payload in parser.ingest(line)) {
                        runCatching { json.decodeFromString<RunleafEventDto>(payload) }
                            .getOrNull()
                            ?.let { onEvent(it) }
                    }
                }
                for (payload in parser.finish()) {
                    runCatching { json.decodeFromString<RunleafEventDto>(payload) }
                        .getOrNull()
                        ?.let { onEvent(it) }
                }
            }
    }

    private suspend inline fun <reified T> HttpResponse.decodeJson(path: String): T {
        if (!status.isSuccess()) fail(path)
        return json.decodeFromString(bodyAsText())
    }

    private suspend fun HttpResponse.fail(path: String): Nothing {
        // serve's 401 has no Content-Length and may keep the connection open.
        val text =
            if (status == HttpStatusCode.Unauthorized) {
                ""
            } else {
                try {
                    bodyAsText()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    ""
                }
            }
        throw HttpBodyResponseException(this, text.ifBlank { "$path failed with status ${status.value}" })
    }

    private companion object {
        // The server allows its engine subprocess up to 120 seconds.
        const val TURN_TIMEOUT_MILLIS = 130_000L
    }

    private fun interface ClientProvider {
        fun get(): HttpClient
    }
}
