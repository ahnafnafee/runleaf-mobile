package dev.runleaf.mobile.data.remote

import dev.runleaf.mobile.domain.connection.ConnectionProfile
import dev.runleaf.mobile.domain.connection.ConnectionProfileIdentity
import dev.runleaf.mobile.domain.connection.ConnectionProfileStore
import dev.runleaf.mobile.network.KtorClientFactory
import dev.runleaf.mobile.network.ServerConnection
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.URI

class RunleafTunnelTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val sampleHost = "0123456789abcdef.a1b2c3d4e5f6.opentunnel.xyz"
    private val sampleUrl = "https://$sampleHost/"
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    @Test
    fun parseTunnelAddress_acceptsQrUrlBareHostAndAddressOnlyJson() {
        assertEquals(sampleUrl, RunleafDefaults.parseTunnelAddress("https://$sampleHost"))
        assertEquals(sampleUrl, RunleafDefaults.parseTunnelAddress("https://$sampleHost/"))
        assertEquals(sampleUrl, RunleafDefaults.parseTunnelAddress(sampleHost))
        assertEquals(
            sampleUrl,
            RunleafDefaults.parseTunnelAddress("""{"urls":["https://$sampleHost"]}"""),
        )
        assertTrue(RunleafDefaults.isTunnelUrl("https://$sampleHost"))
        assertTrue(RunleafDefaults.isTunnelUrl(sampleHost))
    }

    @Test
    fun parseTunnelAddress_rejectsCleartextCredentialsAndInvalidHosts() {
        assertNull(RunleafDefaults.parseTunnelAddress("http://$sampleHost"))
        assertNull(RunleafDefaults.parseTunnelAddress("https://runleaf:runleaf@$sampleHost"))
        assertNull(RunleafDefaults.parseTunnelAddress("https://$sampleHost/session"))
        assertNull(RunleafDefaults.parseTunnelAddress("https://$sampleHost?token=abc"))
        assertNull(RunleafDefaults.parseTunnelAddress("https://short.a1b2c3d4e5f6.opentunnel.xyz"))
        assertNull(RunleafDefaults.parseTunnelAddress("https://example.com"))
        assertFalse(RunleafDefaults.isTunnelUrl("https://opentunnel.xyz"))
    }

    @Test
    fun qrAndPastedTunnelUrl_connectListSessionsAndPersistAcrossRestart() =
        runTest {
            val storeFile = File(tempFolder.root, "runleaf-profiles.json")
            val requestedUrls = mutableListOf<String>()

            fun mockClientFactory(conn: ServerConnection): HttpClient =
                HttpClient(
                    MockEngine { req ->
                        requestedUrls += req.url.toString()
                        when (req.url.encodedPath) {
                            "/health" -> respond("""{"healthy":true,"version":"0.1.29"}""", HttpStatusCode.OK, jsonHeaders)
                            "/session" ->
                                respond(
                                    """[{"id":"rl-tunnel-1","title":"Tunnel session","provider":"anthropic","model":"opus","cwd":"/repo","modified_ms":1700000000000}]""",
                                    HttpStatusCode.OK,
                                    jsonHeaders,
                                )
                            else -> respond("""{"error":"not found"}""", HttpStatusCode.NotFound, jsonHeaders)
                        }
                    },
                ) {
                    defaultRequest { url(conn.apiBaseUrl) }
                    install(ContentNegotiation) { json(RunleafDefaults.json) }
                }

            // First app launch: pair via address-only QR / pasted bare hostname and list sessions.
            val firstStore = FileConnectionProfileStore(storeFile)
            val sessionsBeforeRestart =
                RunleafTunnelConnector.connectAndListSessions(
                    rawQrOrUrl = sampleHost,
                    store = firstStore,
                    clientFactory = ::mockClientFactory,
                )
            assertEquals(listOf("rl-tunnel-1"), sessionsBeforeRestart.map { it.id })
            assertTrue(requestedUrls.any { it == "${sampleUrl}session" })

            // Simulate cold app restart: fresh store reading persisted disk file, no QR or URL input.
            val restartedStore = FileConnectionProfileStore(storeFile)
            val restored = RunleafTunnelConnector.restore(restartedStore)
            assertNotNull(restored)
            assertEquals(sampleUrl, restored?.baseUrl)
            assertEquals(RunleafDefaults.USERNAME, restored?.username)
            assertEquals(RunleafDefaults.PASSWORD, restored?.password)

            val sessionsAfterRestart =
                RunleafTunnelConnector.reconnectAndListSessions(
                    store = restartedStore,
                    clientFactory = ::mockClientFactory,
                )
            assertEquals(listOf("rl-tunnel-1"), sessionsAfterRestart.map { it.id })
        }

    @Test
    fun liveRelayConnectViaQrAndPasteListsSessions() =
        runTest {
            val relayUrl = System.getenv("RUNLEAF_TEST_RELAY_URL")?.takeIf { it.isNotBlank() } ?: return@runTest
            val tunnelQr = System.getenv("RUNLEAF_TEST_TUNNEL_QR")?.takeIf { it.isNotBlank() } ?: return@runTest
            val expectedSession = System.getenv("RUNLEAF_TEST_SESSION_ID")?.takeIf { it.isNotBlank() } ?: "rl-tunnel-seed-1"
            val storeFile =
                System.getenv("RUNLEAF_TEST_STORE_FILE")?.takeIf { it.isNotBlank() }?.let(::File)
                    ?: File(tempFolder.root, "live-tunnel-store.json")

            // 1. Connect via address-only QR URL
            val qrStore = FileConnectionProfileStore(storeFile)
            val qrSessions =
                RunleafTunnelConnector.connectAndListSessions(
                    rawQrOrUrl = tunnelQr,
                    store = qrStore,
                    clientFactory = { conn -> liveRelayClient(relayUrl, conn) },
                )
            assertTrue("Expected $expectedSession in $qrSessions", qrSessions.any { it.id == expectedSession })

            // 2. Connect via pasted bare tunnel hostname (no scheme)
            val bareHost = URI(tunnelQr).host
            val pastedStore = FileConnectionProfileStore(File(tempFolder.root, "pasted-store.json"))
            val pastedSessions =
                RunleafTunnelConnector.connectAndListSessions(
                    rawQrOrUrl = bareHost,
                    store = pastedStore,
                    clientFactory = { conn -> liveRelayClient(relayUrl, conn) },
                )
            assertTrue("Expected $expectedSession in $pastedSessions", pastedSessions.any { it.id == expectedSession })
        }

    @Test
    fun liveRelayReconnectAfterAppRestartWithoutRepairing() =
        runTest {
            val relayUrl = System.getenv("RUNLEAF_TEST_RELAY_URL")?.takeIf { it.isNotBlank() } ?: return@runTest
            val expectedSession = System.getenv("RUNLEAF_TEST_SESSION_ID")?.takeIf { it.isNotBlank() } ?: "rl-tunnel-seed-1"
            val storeFilePath = System.getenv("RUNLEAF_TEST_STORE_FILE")?.takeIf { it.isNotBlank() } ?: return@runTest
            val storeFile = File(storeFilePath)
            assertTrue("Persisted store file must exist before restart check", storeFile.isFile)

            // Fresh store instance simulating cold app restart; NO QR or URL is passed.
            val restartedStore = FileConnectionProfileStore(storeFile)
            val sessions =
                RunleafTunnelConnector.reconnectAndListSessions(
                    store = restartedStore,
                    clientFactory = { conn -> liveRelayClient(relayUrl, conn) },
                )
            assertTrue("Expected $expectedSession after restart in $sessions", sessions.any { it.id == expectedSession })
        }

    private fun liveRelayClient(
        relayUrl: String,
        tunnelConnection: ServerConnection,
    ): HttpClient {
        val tunnelHost = URI(tunnelConnection.baseUrl).host
        val relayConnection =
            tunnelConnection.copy(
                baseUrl = relayUrl.trimEnd('/') + '/',
            )
        val baseClient = KtorClientFactory.create(relayConnection, RunleafDefaults.json, allowRedirects = false)
        return baseClient.config {
            defaultRequest {
                header("X-Runleaf-Tunnel-Host", tunnelHost)
            }
        }
    }
}

@Serializable
private data class PersistedProfileRecord(
    val id: String,
    val baseUrl: String,
    val username: String,
    val password: String,
    val serverUrls: List<String> = emptyList(),
)

private class FileConnectionProfileStore(
    private val file: File,
) : ConnectionProfileStore {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun activeProfile(): ConnectionProfile? {
        if (!file.isFile) return null
        val rec = json.decodeFromString<PersistedProfileRecord>(file.readText(Charsets.UTF_8))
        return ConnectionProfile(
            id = rec.id,
            baseUrl = rec.baseUrl,
            username = rec.username,
            password = rec.password,
            serverUrls = rec.serverUrls,
        )
    }

    override suspend fun saveProfile(profile: ConnectionProfile) {
        val normalized = ConnectionProfileIdentity.normalizeBaseUrl(profile.baseUrl)
        val rec =
            PersistedProfileRecord(
                id = profile.id.ifBlank { "rl-profile-1" },
                baseUrl = normalized,
                username = profile.username,
                password = profile.password,
                serverUrls = profile.serverUrls.ifEmpty { listOf(normalized) },
            )
        file.parentFile?.mkdirs()
        file.writeText(json.encodeToString(rec), Charsets.UTF_8)
    }

    override suspend fun addedWorktrees(serverBaseUrl: String): List<String> = emptyList()

    override suspend fun addWorktree(
        serverBaseUrl: String,
        worktree: String,
    ) = Unit

    override suspend fun removeWorktree(
        serverBaseUrl: String,
        worktree: String,
    ) = Unit

    override suspend fun setAddedWorktrees(
        serverBaseUrl: String,
        worktrees: List<String>,
    ) = Unit

    override suspend fun clearAll() {
        file.delete()
    }
}
