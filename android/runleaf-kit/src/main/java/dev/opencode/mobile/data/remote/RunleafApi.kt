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
import io.ktor.http.isSuccess
import io.ktor.utils.io.readLine
import kotlinx.serialization.json.Json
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
) {
    @Inject
    constructor(httpClient: OpencodeHttpClient, json: Json) : this(ClientProvider(httpClient::get), json)

    constructor(
        httpClient: HttpClient,
        json: Json = RunleafDefaults.json,
    ) : this(ClientProvider { httpClient }, json)

    suspend fun health(): RunleafHealthDto =
        httpClient
            .get()
            .get("health")
            .decodeJson("health")

    suspend fun listSessions(): List<SessionDto> =
        httpClient
            .get()
            .get("session")
            .decodeJson<List<RunleafSessionDto>>("session")
            .map { it.toSessionDto() }

    suspend fun createSession(
        title: String? = null,
        cwd: String? = null,
        prompt: String = "Hello",
        id: String? = null,
    ): SessionDto =
        httpClient
            .get()
            .post("session") {
                setJsonBody(json, RunleafCreateSessionRequest(title = title, cwd = cwd, prompt = prompt, id = id))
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

    /**
     * Streams SSE events (`server.connected`, `session.updated`) from `GET /event`
     * until the server closes the stream or the caller cancels the coroutine.
     */
    suspend fun streamEvents(onEvent: suspend (RunleafEventDto) -> Unit) {
        httpClient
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
        val text = runCatching { bodyAsText() }.getOrDefault("")
        throw HttpBodyResponseException(this, text.ifBlank { "$path failed with status ${status.value}" })
    }

    private fun interface ClientProvider {
        fun get(): HttpClient
    }
}
