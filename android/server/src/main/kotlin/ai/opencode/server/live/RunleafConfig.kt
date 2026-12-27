package ai.opencode.server.live

import ai.opencode.server.OpenCodeServer
import kotlinx.serialization.Serializable

@Serializable
data class RunleafSetting(val key: String, val value: String, val choices: List<String>, val hint: String)

@Serializable
data class RunleafChange(val key: String, val value: String)

suspend fun runleafConfig(server: OpenCodeServer, change: RunleafChange? = null): List<RunleafSetting> =
    request<DataPayload<List<RunleafSetting>>>(
        "/api/runleaf/config",
        method = if (change == null) "GET" else "POST",
        body = change?.let { encodedBody(it) },
        server = server,
    ).data
