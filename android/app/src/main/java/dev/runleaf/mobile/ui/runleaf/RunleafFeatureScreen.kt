package dev.runleaf.mobile.ui.runleaf

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.runleaf.mobile.R
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading

@Composable
internal fun RunleafFeatureMenu(
    onOpen: (RunleafFeature) -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        RunleafTopBar(
            title = stringResource(R.string.runleaf_serve_features),
            leading = RunleafTopBarLeading.Back(onClick = onBack),
        )
        LazyColumn {
            items(RunleafFeature.entries, key = { it.name }) { feature ->
                Text(
                    text = stringResource(feature.label),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth().clickable { onOpen(feature) }.padding(horizontal = 16.dp, vertical = 18.dp),
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
internal fun RunleafFeatureScreen(
    server: RunleafServer?,
    sessionId: String,
    feature: RunleafFeature,
    onBack: () -> Unit,
    viewModel: RunleafFeatureViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val api = server?.api
    LaunchedEffect(api, sessionId, feature) {
        if (api != null && state.content == null) viewModel.load(api, sessionId, feature)
    }
    var filter by rememberSaveable { mutableStateOf("") }
    val content = state.content
    Column(Modifier.fillMaxSize().imePadding()) {
        RunleafTopBar(
            title = stringResource(feature.label),
            leading = RunleafTopBarLeading.Back(onClick = onBack),
        )
        if (api == null) {
            ServeError(R.string.runleaf_serve_reconnect)
            return@Column
        }
        TextButton(
            onClick = { viewModel.load(api, sessionId, feature) },
            enabled = !state.busy,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Text(stringResource(R.string.files_refresh))
        }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        ServeError(state.error)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (content) {
                is RunleafFeatureContent.Model -> item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        val provider = content.provider.provider
                        val model = content.provider.model.orEmpty()
                        val modelOptions = content.models.catalog(provider)?.models.orEmpty()
                        RunleafPicker(R.string.runleaf_serve_provider, provider, content.provider.options, !state.busy) {
                            viewModel.provider(api, sessionId, it)
                        }
                        RunleafPicker(R.string.runleaf_serve_model, model, modelOptions, !state.busy) {
                            viewModel.model(api, sessionId, it)
                        }
                        RunleafPicker(R.string.runleaf_serve_effort, content.effort.effort, content.effort.options, !state.busy) {
                            viewModel.effort(api, sessionId, it)
                        }
                    }
                }
                is RunleafFeatureContent.Prompt -> item {
                    RunleafEditor(content.prompt, R.string.runleaf_serve_feature_prompt, !state.busy, multiline = true) {
                        viewModel.savePrompt(api, sessionId, it)
                    }
                }
                is RunleafFeatureContent.Permissions -> item {
                    val permission = content.permissions
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        RunleafDataBlock(R.string.runleaf_serve_mode, permission.mode)
                        RunleafDataBlock(R.string.runleaf_serve_allowed, permission.allowed.joinToString("\n"))
                        RunleafDataBlock(R.string.runleaf_serve_disallowed, permission.disallowed.joinToString("\n"))
                        Text(
                            stringResource(R.string.runleaf_serve_permissions_readonly),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                is RunleafFeatureContent.Catalog -> {
                    item {
                        OutlinedTextField(
                            value = filter,
                            onValueChange = { filter = it },
                            label = { Text(stringResource(R.string.runleaf_serve_filter)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    val visible = content.entries.filter {
                        it.name.contains(filter.trim(), ignoreCase = true) ||
                            it.description.contains(filter.trim(), ignoreCase = true)
                    }
                    if (visible.isEmpty()) item { Text(stringResource(R.string.runleaf_serve_empty)) }
                    items(visible) { entry ->
                        RunleafDataBlock(entry.name, listOfNotNull(entry.description, entry.tools).filter(String::isNotBlank)
                            .joinToString("\n"))
                        HorizontalDivider(Modifier.padding(top = 12.dp))
                    }
                }
                is RunleafFeatureContent.Monitors -> {
                    if (content.entries.isEmpty()) item { Text(stringResource(R.string.runleaf_serve_empty)) }
                    items(content.entries, key = { it.id }) { monitor ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RunleafDataBlock(monitor.description.ifBlank { monitor.id }, "${monitor.id} · ${monitor.state}")
                            monitor.pid?.let { Text(stringResource(R.string.runleaf_serve_pid, it)) }
                            monitor.exitCode?.let { Text(stringResource(R.string.runleaf_serve_exit_code, it)) }
                            if (monitor.tail.isNotBlank()) SelectionContainer { Text(monitor.tail) }
                        }
                        HorizontalDivider(Modifier.padding(top = 12.dp))
                    }
                }
                is RunleafFeatureContent.Processes -> {
                    item {
                        var processId by rememberSaveable { mutableStateOf("") }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = processId,
                                onValueChange = { processId = it },
                                label = { Text(stringResource(R.string.runleaf_serve_process_id)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(onClick = { viewModel.process(api, sessionId, processId) }, enabled = !state.busy) {
                                Text(stringResource(R.string.runleaf_serve_view_output))
                            }
                        }
                    }
                    item { RunleafDataBlock(R.string.runleaf_serve_output, content.output) }
                }
                is RunleafFeatureContent.Swarm -> {
                    item { RunleafDataBlock(R.string.runleaf_serve_swarm_status, content.status) }
                    item {
                        OutlinedButton(onClick = { viewModel.readSwarm(api, sessionId) }, enabled = !state.busy) {
                            Text(stringResource(R.string.runleaf_serve_swarm_read))
                        }
                    }
                    content.messages?.let { item { RunleafDataBlock(R.string.runleaf_serve_swarm_messages, it) } }
                    item {
                        RunleafSwarmComposer(!state.busy, content.receipt) { recipient, message ->
                            viewModel.postSwarm(api, sessionId, recipient, message)
                        }
                    }
                }
                is RunleafFeatureContent.Usage -> {
                    item { RunleafDataBlock(R.string.runleaf_serve_statusline, content.statusline) }
                    item {
                        val usage = content.cost.usage.entries.joinToString("\n") { (label, value) -> "$label  $value" }
                        RunleafDataBlock(R.string.runleaf_serve_cost, usage.ifBlank { content.cost.note })
                    }
                }
                is RunleafFeatureContent.Manage -> {
                    item {
                        RunleafEditor(content.title, R.string.runleaf_serve_title_field, !state.busy, multiline = false) {
                            viewModel.rename(api, sessionId, it.trim())
                        }
                    }
                    item {
                        Button(
                            onClick = { viewModel.compact(api, sessionId) },
                            enabled = !state.busy && !content.compactRequested,
                        ) {
                            Text(stringResource(R.string.runleaf_serve_compact))
                        }
                    }
                    if (content.compactRequested) {
                        item { Text(stringResource(R.string.runleaf_serve_compact_requested)) }
                    }
                }
                null -> Unit
            }
        }
    }
}

@Composable
internal fun RunleafPicker(
    label: Int,
    selected: String,
    options: List<String>,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
        OutlinedButton(onClick = { expanded = true }, enabled = enabled && options.isNotEmpty()) {
            Text(selected.ifBlank { stringResource(R.string.runleaf_serve_choose) })
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.distinct().forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        expanded = false
                        if (option != selected) onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun RunleafEditor(
    value: String,
    label: Int,
    enabled: Boolean,
    multiline: Boolean,
    onSave: (String) -> Unit,
) {
    var draft by rememberSaveable(value) { mutableStateOf(value) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            label = { Text(stringResource(label)) },
            enabled = enabled,
            singleLine = !multiline,
            minLines = if (multiline) 6 else 1,
            maxLines = if (multiline) 16 else 1,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = { onSave(draft) }, enabled = enabled && draft != value && (multiline || draft.isNotBlank())) {
            Text(stringResource(R.string.runleaf_serve_save))
        }
    }
}

@Composable
private fun RunleafSwarmComposer(
    enabled: Boolean,
    receipt: String?,
    onPost: (String, String) -> Unit,
) {
    var recipient by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = recipient,
            onValueChange = { recipient = it },
            label = { Text(stringResource(R.string.runleaf_serve_swarm_recipient)) },
            enabled = enabled,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            label = { Text(stringResource(R.string.runleaf_serve_message)) },
            enabled = enabled,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onPost(recipient, message) },
                enabled = enabled && recipient.isNotBlank() && recipient.trim().none(Char::isWhitespace) && message.isNotBlank(),
            ) {
                Text(stringResource(R.string.runleaf_serve_swarm_post))
            }
        }
        receipt?.let { SelectionContainer { Text(it) } }
    }
}

@Composable
private fun RunleafDataBlock(label: Int, value: String) = RunleafDataBlock(stringResource(label), value)

@Composable
private fun RunleafDataBlock(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        SelectionContainer {
            Text(
                value.ifBlank { stringResource(R.string.runleaf_serve_empty) },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
