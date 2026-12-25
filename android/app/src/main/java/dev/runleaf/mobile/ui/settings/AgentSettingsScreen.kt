package dev.runleaf.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.model.ModelSelectionCatalog
import dev.runleaf.mobile.domain.model.ModelSelectionOption
import dev.runleaf.mobile.domain.model.ModelSelectionProvider
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.BottomSheetEntryDecorator
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetEntry
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeaderAction
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeight
import dev.runleaf.mobile.ui.components.RunleafBottomSheetKeyboard
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeAction
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeVariant
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSnackbarHost
import dev.runleaf.mobile.ui.components.RunleafSnackbarMessage
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafTextInput
import dev.runleaf.mobile.ui.components.RunleafTextInputKind
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.openCodeBottomSheetContentInset
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.sessionchat.SessionChatViewModel
import dev.runleaf.mobile.ui.text.resolve

object AgentSettingsTags {
    const val SCREEN = "agentSettingsScreen"
    const val SETTINGS_ROW = "settingsAgentsRow"
    const val READ_ONLY = "agentSettingsReadOnly"

    fun row(agentId: String): String = "agentSettingsRow:$agentId"
}

/** Settings › Agents (#1278) with its Screen Model. */
@Composable
fun AgentSettingsRoute(
    viewModel: AgentSettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    detailControl: RunleafSplitPaneDetailControl? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    val message = state.message?.resolve()
    var snackbar by remember { mutableStateOf<RunleafSnackbarMessage?>(null) }
    LaunchedEffect(message) {
        if (message != null) {
            snackbar = RunleafSnackbarMessage(message)
            viewModel.messageShown()
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        AgentSettingsContent(
            state = state,
            onNavigateBack = onNavigateBack,
            detailControl = detailControl,
            onRetry = viewModel::refresh,
            onSaveModel = viewModel::saveModel,
        )
        RunleafSnackbarHost(
            message = snackbar,
            onDismissed = { snackbar = null },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** Settings › Agents without its Screen Model, for previews and snapshots. */
@Composable
fun AgentSettingsContent(
    state: AgentSettingsUiState,
    onNavigateBack: () -> Unit,
    onRetry: () -> Unit,
    onSaveModel: (agentId: String, option: ModelSelectionOption?) -> Unit,
    modifier: Modifier = Modifier,
    detailControl: RunleafSplitPaneDetailControl? = null,
) {
    var pickingAgentId by remember { mutableStateOf<String?>(null) }
    Column(modifier = modifier.fillMaxSize().testTag(AgentSettingsTags.SCREEN)) {
        RunleafTopBar(
            title = stringResource(R.string.settings_agents_title),
            leading = openCodeDetailLeading(detailControl, onNavigateBack),
            showDivider = true,
        )
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (state.phase) {
                    AgentSettingsPhase.NoServer -> Notice(stringResource(R.string.settings_agents_no_server))
                    AgentSettingsPhase.Failed ->
                        RunleafInlineNotice(
                            message = stringResource(R.string.settings_agents_load_failed),
                            variant = RunleafInlineNoticeVariant.Banner,
                            action = RunleafInlineNoticeAction(stringResource(R.string.common_retry), onRetry),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    AgentSettingsPhase.Loading -> Unit
                    AgentSettingsPhase.Loaded -> {
                        if (state.canEdit) {
                            Notice(stringResource(R.string.settings_agents_intro))
                        } else {
                            RunleafInlineNotice(
                                message = stringResource(R.string.settings_agents_read_only),
                                variant = RunleafInlineNoticeVariant.Banner,
                                modifier = Modifier.padding(horizontal = 16.dp).testTag(AgentSettingsTags.READ_ONLY),
                            )
                        }
                        if (state.rows.isEmpty()) Notice(stringResource(R.string.settings_agents_empty))
                        AgentSection(R.string.settings_agents_section_primary, state.primary, state) { pickingAgentId = it }
                        AgentSection(R.string.settings_agents_section_subagents, state.subagents, state) { pickingAgentId = it }
                    }
                }
            }
        }
    }
    val picking = state.rows.firstOrNull { it.id == pickingAgentId }
    AgentModelSheet(
        row = picking,
        models = state.models,
        onDismiss = { pickingAgentId = null },
        onSelect = { option ->
            val agentId = pickingAgentId
            pickingAgentId = null
            if (agentId != null) onSaveModel(agentId, option)
        },
    )
}

@Composable
private fun Notice(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = openCodeColor("text-weak"),
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}

@Composable
private fun AgentSection(
    titleRes: Int,
    rows: List<AgentSettingsRow>,
    state: AgentSettingsUiState,
    onPick: (String) -> Unit,
) {
    if (rows.isEmpty()) return
    RunleafSectionHeader(title = stringResource(titleRes))
    rows.forEach { row ->
        val saving = state.savingAgentId == row.id
        RunleafListItem(
            title = row.agent.displayName,
            subtitle = agentModelLabel(row),
            style = RunleafListItemStyle.Card,
            enabled = !saving,
            accessory = RunleafListItemAccessory.Disclosure.takeIf { state.canEdit },
            onClick = if (state.canEdit && state.savingAgentId == null) ({ onPick(row.id) }) else null,
            modifier = Modifier.padding(horizontal = 16.dp).testTag(AgentSettingsTags.row(row.id)),
        )
    }
}

/** The agent's model as the catalog names it, the raw id when the catalog lacks it, or the session default. */
@Composable
private fun agentModelLabel(row: AgentSettingsRow): String {
    val ref = row.agent.model ?: return stringResource(R.string.settings_agents_model_none)
    val option = row.model ?: return stringResource(R.string.settings_agents_model_unavailable, "${ref.providerId}/${ref.modelId}")
    return option.displayLabel
}

/**
 * Where the agent model sheet is: the provider list, or one provider's models. The filter only
 * narrows the provider drilled into; there is no search across providers.
 */
internal data class AgentModelPickerLocation(
    val providerId: String? = null,
    val filter: String = "",
) {
    fun provider(providers: List<ModelSelectionProvider>): ModelSelectionProvider? = providerId?.let { id -> providers.firstOrNull { it.id == id } }

    /** The drilled-in provider's models that match [filter]; empty on the provider list. */
    fun models(providers: List<ModelSelectionProvider>): List<ModelSelectionOption> =
        provider(providers)
            ?.models
            ?.filter { it.matchesFilter(filter) }
            .orEmpty()

    /** The filter shows inside a provider long enough to need it, as in the composer's picker. */
    fun showsFilter(providers: List<ModelSelectionProvider>): Boolean =
        (provider(providers)?.models?.size ?: 0) > SessionChatViewModel.ModelFilterThreshold
}

/** Picks an agent's default model provider by provider, or the session default. */
@Composable
private fun AgentModelSheet(
    row: AgentSettingsRow?,
    models: List<ModelSelectionOption>,
    onDismiss: () -> Unit,
    onSelect: (ModelSelectionOption?) -> Unit,
) {
    var location by remember(row?.id) { mutableStateOf(AgentModelPickerLocation()) }
    val providers = remember(models) { ModelSelectionCatalog(models, serverDefault = null).providers }
    val provider = location.provider(providers)
    val showsFilter = location.showsFilter(providers)
    val current = row?.agent?.model
    RunleafBottomSheet(
        visible = row != null,
        title =
            provider?.label
                ?: row?.let { stringResource(R.string.settings_agents_pick_title, it.agent.displayName) }.orEmpty(),
        onDismissRequest = onDismiss,
        headerLeadingAction =
            provider?.let {
                RunleafBottomSheetHeaderAction(
                    imageVector = RunleafIcons.ArrowBack,
                    contentDescription = stringResource(R.string.session_chat_sheet_picker_back_to_providers),
                    onClick = { location = AgentModelPickerLocation() },
                )
            },
        height = if (showsFilter) RunleafBottomSheetHeight.Half else RunleafBottomSheetHeight.FitContent,
        keyboard = if (showsFilter) RunleafBottomSheetKeyboard.Keep else RunleafBottomSheetKeyboard.Dismiss,
        pinnedTop = {
            if (showsFilter) {
                RunleafTextInput(
                    value = location.filter,
                    onValueChange = { location = location.copy(filter = it) },
                    hint = stringResource(R.string.session_chat_sheet_picker_filter_models_hint),
                    kind = RunleafTextInputKind.Filter,
                    modifier = Modifier.openCodeBottomSheetContentInset().padding(bottom = 8.dp),
                )
            }
        },
    ) {
        if (provider == null) {
            RunleafBottomSheetEntry(
                title = stringResource(R.string.settings_agents_use_session_default),
                selected = current == null,
                onClick = { onSelect(null) },
            )
            providers.forEach { entry ->
                RunleafBottomSheetEntry(
                    title = entry.label,
                    selected = current?.providerId == entry.id,
                    endDecorator = BottomSheetEntryDecorator.Icon(RunleafIcons.ChevronRight),
                    onClick = { location = AgentModelPickerLocation(providerId = entry.id) },
                )
            }
        } else {
            val matching = location.models(providers)
            if (matching.isEmpty()) {
                RunleafBottomSheetEntry(
                    title = stringResource(R.string.session_chat_sheet_picker_no_models_match),
                    enabled = false,
                    onClick = {},
                )
            }
            matching.forEach { option ->
                RunleafBottomSheetEntry(
                    title = option.modelLabel,
                    selected = current != null && current.providerId == option.providerId && current.modelId == option.modelId,
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}
