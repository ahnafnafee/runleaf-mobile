package dev.runleaf.mobile.ui.runleaf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.runleaf.mobile.R
import dev.runleaf.mobile.data.remote.HttpBodyResponseException
import dev.runleaf.mobile.data.remote.RunleafApi
import dev.runleaf.mobile.data.remote.RunleafCatalogEntry
import dev.runleaf.mobile.data.remote.RunleafCost
import dev.runleaf.mobile.data.remote.RunleafEffortOptions
import dev.runleaf.mobile.data.remote.RunleafModelOptions
import dev.runleaf.mobile.data.remote.RunleafMonitor
import dev.runleaf.mobile.data.remote.RunleafPermissionOptions
import dev.runleaf.mobile.data.remote.RunleafProviderOptions
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
internal enum class RunleafFeature(val label: Int) {
    Model(R.string.runleaf_serve_feature_model),
    Prompt(R.string.runleaf_serve_feature_prompt),
    Permissions(R.string.runleaf_serve_feature_permissions),
    Tools(R.string.runleaf_serve_feature_tools),
    Skills(R.string.runleaf_serve_feature_skills),
    Agents(R.string.runleaf_serve_feature_agents),
    Mcp(R.string.runleaf_serve_feature_mcp),
    Swarm(R.string.runleaf_serve_feature_swarm),
    Monitors(R.string.runleaf_serve_feature_monitors),
    Processes(R.string.runleaf_serve_feature_processes),
    Usage(R.string.runleaf_serve_feature_usage),
    Manage(R.string.runleaf_serve_feature_manage),
}

internal sealed interface RunleafFeatureContent {
    data class Model(
        val provider: RunleafProviderOptions,
        val models: RunleafModelOptions,
        val effort: RunleafEffortOptions,
    ) : RunleafFeatureContent

    data class Prompt(val prompt: String) : RunleafFeatureContent

    data class Permissions(val permissions: RunleafPermissionOptions) : RunleafFeatureContent

    data class Catalog(val entries: List<RunleafCatalogEntry>) : RunleafFeatureContent

    data class Monitors(val entries: List<RunleafMonitor>) : RunleafFeatureContent

    data class Swarm(val status: String, val messages: String? = null, val receipt: String? = null) : RunleafFeatureContent

    data class Processes(val output: String) : RunleafFeatureContent

    data class Usage(val statusline: String, val cost: RunleafCost) : RunleafFeatureContent

    data class Manage(val title: String, val compactRequested: Boolean) : RunleafFeatureContent
}

internal data class RunleafFeatureState(
    val content: RunleafFeatureContent? = null,
    val busy: Boolean = false,
    val error: Int? = null,
)

internal suspend fun RunleafApi.modelSettings(id: String? = null): RunleafFeatureContent.Model =
    RunleafFeatureContent.Model(providers(id), models(id), effort(id))

@HiltViewModel
internal class RunleafFeatureViewModel @Inject constructor() : ViewModel() {
    private val mutableState = MutableStateFlow(RunleafFeatureState())
    val state = mutableState.asStateFlow()

    fun load(api: RunleafApi, id: String, feature: RunleafFeature) =
        update {
            when (feature) {
                RunleafFeature.Model -> api.modelSettings(id)
                RunleafFeature.Prompt -> RunleafFeatureContent.Prompt(api.prompt(id).prompt)
                RunleafFeature.Permissions -> RunleafFeatureContent.Permissions(api.permissions(id))
                RunleafFeature.Tools -> RunleafFeatureContent.Catalog(api.tools(id).tools)
                RunleafFeature.Skills -> RunleafFeatureContent.Catalog(api.skills(id).skills)
                RunleafFeature.Agents -> RunleafFeatureContent.Catalog(api.agents(id).agents)
                RunleafFeature.Mcp -> RunleafFeatureContent.Catalog(api.mcp(id).mcp)
                RunleafFeature.Swarm -> RunleafFeatureContent.Swarm(api.swarmStatus(id).swarm)
                RunleafFeature.Monitors -> RunleafFeatureContent.Monitors(api.monitors(id).monitors)
                RunleafFeature.Processes -> RunleafFeatureContent.Processes(api.processes(id).processes)
                RunleafFeature.Usage -> RunleafFeatureContent.Usage(api.statusline(id).statusline, api.cost(id))
                RunleafFeature.Manage -> api.getSessionDetail(id).let {
                    RunleafFeatureContent.Manage(it.session.title, it.header.compactNext)
                }
            }
        }

    fun provider(api: RunleafApi, id: String, provider: String) = withContent<RunleafFeatureContent.Model> { content ->
        val catalog = content.models.catalog(provider)
        val model = catalog?.defaultModel ?: catalog?.models?.firstOrNull()
        val result = api.setProvider(id, provider, model)
        content.copy(provider = result.copy(options = content.provider.options))
    }

    fun model(api: RunleafApi, id: String, model: String) = withContent<RunleafFeatureContent.Model> { content ->
        val result = api.setModel(id, model, content.provider.provider)
        content.copy(provider = result.copy(options = content.provider.options))
    }

    fun effort(api: RunleafApi, id: String, effort: String) = withContent<RunleafFeatureContent.Model> { content ->
        content.copy(effort = api.setEffort(id, effort).copy(options = content.effort.options))
    }

    fun savePrompt(api: RunleafApi, id: String, prompt: String) =
        update { RunleafFeatureContent.Prompt(api.savePrompt(id, prompt).prompt) }

    fun rename(api: RunleafApi, id: String, title: String) = withContent<RunleafFeatureContent.Manage> { content ->
        content.copy(title = api.rename(id, title).title)
    }

    fun compact(api: RunleafApi, id: String) = withContent<RunleafFeatureContent.Manage> { content ->
        content.copy(compactRequested = api.compact(id).compactNext)
    }

    fun process(api: RunleafApi, id: String, processId: String) =
        update { RunleafFeatureContent.Processes(api.processes(id, processId.trim().ifBlank { null }).processes) }

    fun readSwarm(api: RunleafApi, id: String) = withContent<RunleafFeatureContent.Swarm> { content ->
        content.copy(messages = api.swarmRead(id).swarm)
    }

    fun postSwarm(api: RunleafApi, id: String, recipient: String, message: String) =
        withContent<RunleafFeatureContent.Swarm> { content ->
            content.copy(receipt = api.swarmPost(id, recipient.trim(), message).swarm)
        }

    private inline fun <reified T : RunleafFeatureContent> withContent(crossinline block: suspend (T) -> T) {
        val content = state.value.content as? T ?: return
        update { block(content) }
    }

    private fun update(operation: suspend () -> RunleafFeatureContent) {
        if (state.value.busy) return
        mutableState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val content = operation()
                mutableState.update { it.copy(content = content) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val status = (error as? HttpBodyResponseException)?.response?.status
                val message =
                    when (status) {
                        HttpStatusCode.Unauthorized -> R.string.runleaf_serve_auth_failed
                        HttpStatusCode.NotFound -> R.string.runleaf_serve_command_unavailable
                        else -> R.string.runleaf_serve_command_failed
                    }
                mutableState.update { it.copy(error = message) }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }
}
