package dev.runleaf.mobile.data.remote

import dev.runleaf.mobile.data.remote.RunleafMapping.toHealthDto
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunleafApiTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    @Test
    fun healthDecodesServePayloadAndMapsToHealthDto() =
        runTest {
            val captured = mutableListOf<HttpRequestData>()
            val api =
                api { request ->
                    captured += request
                    respond("""{"healthy":true,"version":"0.1.24"}""", HttpStatusCode.OK, jsonHeaders)
                }

            val health = api.health()

            assertEquals(HttpMethod.Get, captured.single().method)
            assertTrue(captured.single().url.encodedPath.endsWith("/health"))
            assertTrue(health.healthy)
            assertEquals("0.1.24", health.version)
            val domainHealth = health.toHealthDto()
            assertEquals(true, domainHealth.healthy)
            assertEquals("0.1.24", domainHealth.version)
        }

    @Test
    fun healthReportsUnauthorizedWithoutRequiringAnErrorBody() =
        runTest {
            val api = api { respond("", HttpStatusCode.Unauthorized) }

            val error = runCatching { api.health() }.exceptionOrNull() as HttpBodyResponseException

            assertEquals(HttpStatusCode.Unauthorized, error.response.status)
        }

    @Test
    fun listSessionsMapsServeRowsIntoSessionDtos() =
        runTest {
            val captured = mutableListOf<HttpRequestData>()
            val api =
                api { request ->
                    captured += request
                    respond(
                        """[
                            {"id":"rl-1","title":"Fix mobile client","provider":"anthropic","model":"opus","cwd":"/repo","modified_ms":1700000000000},
                            {"id":"rl-2","title":"","provider":"openai","model":"gpt-5","cwd":"","modified_ms":0},
                            {"id":"rl-3","title":[{"type":"text","text":"Native prompt"}]}
                        ]""",
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                }

            val sessions = api.listSessions()

            assertEquals(HttpMethod.Get, captured.single().method)
            assertTrue(captured.single().url.encodedPath.endsWith("/session"))
            assertEquals(3, sessions.size)

            assertEquals("rl-1", sessions[0].id)
            assertEquals("Fix mobile client", sessions[0].title)
            assertEquals("/repo", sessions[0].directory)
            assertEquals("runleaf-opus", sessions[0].version)
            assertEquals(1700000000000L, sessions[0].time?.created)
            assertEquals(1700000000000L, sessions[0].time?.updated)

            assertEquals("rl-2", sessions[1].id)
            assertEquals("rl-2", sessions[1].title)
            assertNull(sessions[1].directory)
            assertEquals("runleaf-gpt-5", sessions[1].version)
            assertNull(sessions[1].time)
            assertEquals("Native prompt", sessions[2].title)
        }

    @Test
    fun createSessionPostsJsonBodyAndMaps201Response() =
        runTest {
            val captured = mutableListOf<HttpRequestData>()
            val api =
                api { request ->
                    captured += request
                    respond(
                        """{"id":"rl-abc12345","title":"Phone session","provider":"anthropic","model":"opus","cwd":"/work"}""",
                        HttpStatusCode.Created,
                        jsonHeaders,
                    )
                }

            val created =
                api.createSession(
                    title = "Phone session",
                    cwd = "/work",
                    prompt = "Start work",
                    provider = "anthropic",
                    model = "opus",
                    effort = "high",
                )

            val request = captured.single()
            assertEquals(HttpMethod.Post, request.method)
            assertTrue(request.url.encodedPath.endsWith("/session"))
            val sent = Json.parseToJsonElement(request.body.asText()).jsonObject
            assertEquals("Phone session", sent["title"]?.jsonPrimitive?.content)
            assertEquals("/work", sent["cwd"]?.jsonPrimitive?.content)
            assertEquals("Start work", sent["prompt"]?.jsonPrimitive?.content)
            assertEquals("anthropic", sent["provider"]?.jsonPrimitive?.content)
            assertEquals("opus", sent["model"]?.jsonPrimitive?.content)
            assertEquals("high", sent["effort"]?.jsonPrimitive?.content)

            assertEquals("rl-abc12345", created.id)
            assertEquals("Phone session", created.title)
            assertEquals("/work", created.directory)
            assertEquals("runleaf-opus", created.version)
            assertNull(created.time)
        }

    @Test
    fun getSessionDecodesStringAndNativeBlockContentsIntoMessageDtos() =
        runTest {
            val captured = mutableListOf<HttpRequestData>()
            val api =
                api { request ->
                    captured += request
                    respond(
                        """{
                            "header": {
                                "type": "session",
                                "schema": 2,
                                "id": "rl-mobile-1",
                                "cwd": "/repo",
                                "provider": "anthropic",
                                "model": "opus",
                                "models": {"anthropic": "opus"},
                                "updated_ms": 1700000001234
                            },
                            "messages": [
                                {
                                    "type": "message",
                                    "provider": "anthropic",
                                    "model": "opus",
                                    "message": {"role": "user", "content": "hello"}
                                },
                                {
                                    "type": "message",
                                    "provider": "anthropic",
                                    "model": "opus",
                                    "message": {
                                        "role": "assistant",
                                        "content": [
                                            {"type": "text", "text": "line 1"},
                                            {"type": "tool_use", "name": "read"},
                                            {"type": "text", "text": "line 2"}
                                        ]
                                    }
                                }
                            ]
                        }""",
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                }

            val detail = api.getSessionDetail("rl-mobile-1")

            assertEquals(HttpMethod.Get, captured.single().method)
            assertTrue(captured.single().url.encodedPath.endsWith("/session/rl-mobile-1"))

            assertEquals("rl-mobile-1", detail.session.id)
            assertEquals("hello", detail.session.title)
            assertEquals("/repo", detail.session.directory)
            assertEquals(1700000001234L, detail.session.time?.updated)
            assertEquals("anthropic", detail.header.provider)
            assertEquals("opus", detail.header.model)

            assertEquals(2, detail.messages.size)
            assertEquals("rl-0", detail.messages[0].info.id)
            assertEquals("rl-mobile-1", detail.messages[0].info.sessionId)
            assertEquals("user", detail.messages[0].info.role)
            assertEquals("anthropic", detail.messages[0].info.providerId)
            assertEquals("opus", detail.messages[0].info.modelId)
            assertEquals("hello", detail.messages[0].parts.single().text)

            assertEquals("rl-1", detail.messages[1].info.id)
            assertEquals("assistant", detail.messages[1].info.role)
            assertEquals("line 1\nline 2", detail.messages[1].parts.single().text)
        }

    @Test
    fun postAndSendMessagePostsTextAndMapsAssistantReply() =
        runTest {
            val captured = mutableListOf<HttpRequestData>()
            val api =
                api { request ->
                    captured += request
                    respond(
                        """{"id":"rl-mobile-1","role":"assistant","content":"Runleaf (serve): ping"}""",
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                }

            val message = api.sendMessage("rl-mobile-1", "ping")

            val request = captured.single()
            assertEquals(HttpMethod.Post, request.method)
            assertTrue(request.url.encodedPath.endsWith("/session/rl-mobile-1/message"))
            val sent = Json.parseToJsonElement(request.body.asText()).jsonObject
            assertEquals("ping", sent["text"]?.jsonPrimitive?.content)

            assertEquals("rl-mobile-1", message.info.sessionId)
            assertEquals("assistant", message.info.role)
            assertEquals("Runleaf (serve): ping", message.parts.single().text)
        }

    @Test
    fun streamEventsParsesSseDataLinesAndSkipsHeartbeats() =
        runTest {
            val sseHeaders = headersOf(HttpHeaders.ContentType, ContentType.Text.EventStream.toString())
            val body =
                buildString {
                    append("data: {\"type\":\"server.connected\",\"version\":\"0.1.24\"}\n\n")
                    append(": ping\n\n")
                    append("data: {\"type\":\"session.updated\",\"id\":\"rl-mobile-1\"}\n\n")
                }
            val api = api { respond(body, HttpStatusCode.OK, sseHeaders) }

            val received = mutableListOf<RunleafEventDto>()
            api.streamEvents { received += it }

            assertEquals(2, received.size)
            assertEquals(RunleafEventDto(type = "server.connected", version = "0.1.24"), received[0])
            assertEquals(RunleafEventDto(type = "session.updated", id = "rl-mobile-1"), received[1])
        }

    @Test
    fun non2xxResponseThrowsHttpBodyResponseExceptionWithServerBody() =
        runTest {
            val api =
                api {
                    respond(
                        """{"error":"session not found"}""",
                        HttpStatusCode.NotFound,
                        jsonHeaders,
                    )
                }

            val error = runCatching { api.getSession("missing") }.exceptionOrNull()

            assertTrue(error is HttpBodyResponseException)
            val httpError = error as HttpBodyResponseException
            assertEquals(404, httpError.response.status.value)
            assertTrue(httpError.bodyText.contains("session not found"))
        }

    @Test
    fun sessionCommandReadsUseServePathsAndCatalogShapes() =
        runTest {
            val api = api { request ->
                assertEquals(HttpMethod.Get, request.method)
                assertEquals("rl-1", request.url.parameters["session"])
                val payload =
                    when (request.url.encodedPath) {
                        "/provider" -> """{"provider":"anthropic","model":"opus","options":["anthropic","codex","agy"]}"""
                        "/model" -> """{"provider":"anthropic","model":"opus","models":{"claude":{"models":["opus"],"default_model":"opus"},"schema":1}}"""
                        "/effort" -> """{"effort":"medium","options":["low","medium"]}"""
                        "/permissions" -> """{"permission_mode":"plan","allowed":["Read"],"disallowed":["Write"]}"""
                        "/tools" -> """{"tools":[{"name":"Read","description":"Read a file"}]}"""
                        "/skills" -> """{"skills":[{"name":"example","description":"Example skill","path":"/skills/example"}]}"""
                        "/agents" -> """{"agents":[{"name":"reviewer","tools":"Read"}],"catalog":"reviewer"}"""
                        "/mcp" -> """{"mcp":[{"name":"mcp__project__list","description":"List items"}]}"""
                        "/swarm" -> """{"swarm":"Ready"}"""
                        "/monitor" -> """{"monitors":[{"id":"m-1","description":"Build","state":"done","exit_code":0}]}"""
                        "/ps" -> {
                            assertEquals("p-1", request.url.parameters["process_id"])
                            """{"processes":"Build finished"}"""
                        }
                        "/prompt" -> """{"prompt":"Use short replies."}"""
                        "/statusline" -> """{"statusline":"opus · medium"}"""
                        "/cost" -> """{"usage":{},"note":"No pooled usage"}"""
                        else -> error("Unexpected path ${request.url.encodedPath}")
                    }
                respond(payload, HttpStatusCode.OK, jsonHeaders)
            }

            assertEquals("codex", api.providers("rl-1").options[1])
            assertEquals(listOf("opus"), api.models("rl-1").catalog("anthropic")?.models)
            assertEquals("medium", api.effort("rl-1").effort)
            assertEquals("plan", api.permissions("rl-1").mode)
            assertEquals("Read", api.tools("rl-1").tools.single().name)
            assertEquals("example", api.skills("rl-1").skills.single().name)
            assertEquals("Read", api.agents("rl-1").agents.single().tools)
            assertEquals("mcp__project__list", api.mcp("rl-1").mcp.single().name)
            assertEquals("Ready", api.swarmStatus("rl-1").swarm)
            assertEquals(0, api.monitors("rl-1").monitors.single().exitCode)
            assertEquals("Build finished", api.processes("rl-1", "p-1").processes)
            assertEquals("Use short replies.", api.prompt("rl-1").prompt)
            assertEquals("opus · medium", api.statusline("rl-1").statusline)
            assertEquals("No pooled usage", api.cost("rl-1").note)
        }

    @Test
    fun sessionCommandWritesCarryTheSessionAndUseServeFieldNames() =
        runTest {
            val requests = mutableListOf<Pair<String, Map<String, String>>>()
            val api = api { request ->
                assertEquals(HttpMethod.Post, request.method)
                val body = Json.parseToJsonElement(request.body.asText()).jsonObject
                assertEquals("rl-1", body.getValue("session").jsonPrimitive.content)
                val path = request.url.encodedPath
                requests += path to body.filterKeys { it != "session" }.mapValues { it.value.jsonPrimitive.content }
                val payload =
                    when (path) {
                        "/provider", "/model" -> """{"provider":"codex","model":"gpt"}"""
                        "/effort" -> """{"effort":"high","id":"rl-1"}"""
                        "/prompt" -> """{"prompt":"","id":"rl-1"}"""
                        "/compact" -> """{"compact_next":true,"id":"rl-1"}"""
                        "/rename" -> """{"title":"Phone","id":"rl-1"}"""
                        "/swarm" -> """{"swarm":"OK"}"""
                        else -> error("Unexpected path $path")
                    }
                respond(payload, HttpStatusCode.OK, jsonHeaders)
            }

            api.setProvider("rl-1", "codex", "gpt")
            api.setModel("rl-1", "gpt", "codex")
            api.setEffort("rl-1", "high")
            api.savePrompt("rl-1", "")
            assertTrue(api.compact("rl-1").compactNext)
            assertEquals("Phone", api.rename("rl-1", "Phone").title)
            api.swarmRead("rl-1", 12)
            api.swarmPost("rl-1", "reviewer", "Review complete")

            assertEquals(
                listOf(
                    "/provider" to mapOf("provider" to "codex", "model" to "gpt"),
                    "/model" to mapOf("model" to "gpt", "provider" to "codex"),
                    "/effort" to mapOf("effort" to "high"),
                    "/prompt" to mapOf("prompt" to ""),
                    "/compact" to emptyMap(),
                    "/rename" to mapOf("title" to "Phone"),
                    "/swarm" to mapOf("arg" to "read 12"),
                    "/swarm" to mapOf("arg" to "post reviewer Review complete"),
                ),
                requests,
            )
        }

    @Test
    fun commandSurfacesErrorsFromSuccessfulHttpResponses() =
        runTest {
            val api = api {
                respond("""{"tools":[],"error":"Catalog unavailable"}""", HttpStatusCode.OK, jsonHeaders)
            }

            val error = runCatching { api.tools("rl-1") }.exceptionOrNull() as HttpBodyResponseException

            assertEquals("Catalog unavailable", error.bodyText)
        }

    private fun api(handler: MockRequestHandler): RunleafApi {
        val json = RunleafDefaults.json
        val client =
            HttpClient(MockEngine(handler)) {
                defaultRequest { url(RunleafDefaults.BASE_URL) }
                install(ContentNegotiation) { json(json) }
            }
        return RunleafApi(client, json)
    }
}

private fun OutgoingContent.asText(): String =
    when (this) {
        is TextContent -> text
        is OutgoingContent.ByteArrayContent -> String(bytes())
        else -> ""
    }
