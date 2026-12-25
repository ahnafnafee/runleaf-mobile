package dev.runleaf.mobile.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement

@Serializable
data class RunleafProviderOptions(val provider: String, val model: String?, val options: List<String> = emptyList())

@Serializable
data class RunleafModelOptions(val provider: String, val model: String, val models: JsonObject) {
    fun catalog(provider: String): RunleafProviderModels? {
        val section =
            when (provider) {
                "anthropic" -> "claude"
                else -> provider
            }
        val payload = models[section] as? JsonObject ?: return null
        return RunleafDefaults.json.decodeFromJsonElement<RunleafProviderModels>(payload)
    }
}

@Serializable
data class RunleafProviderModels(
    val models: List<String>,
    @SerialName("default_model") val defaultModel: String? = null,
)

@Serializable
data class RunleafEffortOptions(val effort: String, val options: List<String> = emptyList())

@Serializable
data class RunleafPermissionOptions(
    @SerialName("permission_mode") val mode: String,
    val allowed: List<String>,
    val disallowed: List<String>,
)

@Serializable
data class RunleafCatalogEntry(val name: String, val description: String = "", val tools: String? = null)

@Serializable
data class RunleafTools(val tools: List<RunleafCatalogEntry>)

@Serializable
data class RunleafSkills(val skills: List<RunleafCatalogEntry>)

@Serializable
data class RunleafAgents(val agents: List<RunleafCatalogEntry>)

@Serializable
data class RunleafMcp(val mcp: List<RunleafCatalogEntry>)

@Serializable
data class RunleafSwarm(val swarm: String)

@Serializable
data class RunleafMonitors(val monitors: List<RunleafMonitor>)

@Serializable
data class RunleafMonitor(
    val id: String,
    val description: String,
    val state: String,
    val pid: Int? = null,
    @SerialName("exit_code") val exitCode: Int? = null,
    val tail: String = "",
)

@Serializable
data class RunleafProcesses(val processes: String)

@Serializable
data class RunleafPrompt(val prompt: String)

@Serializable
data class RunleafStatusline(val statusline: String)

@Serializable
data class RunleafCost(val usage: JsonObject, val note: String = "")

@Serializable
data class RunleafCompact(@SerialName("compact_next") val compactNext: Boolean)

@Serializable
data class RunleafRename(val title: String)

internal fun JsonObject.commandError(): String? =
    (get("error") as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank)
