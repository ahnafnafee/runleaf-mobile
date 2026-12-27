package ai.opencode.feature.settings

import ai.opencode.core.store.observe
import ai.opencode.core.ui.OpenCodeAlertDialog
import ai.opencode.server.friendlyName
import ai.opencode.server.live.RunleafChange
import ai.opencode.server.live.RunleafSetting
import ai.opencode.server.live.runleafConfig
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private fun label(name: String) = when (name) {
    "view" -> "Status bar view"
    "busy_enter" -> "Enter during reply"
    "auto_compact_percent" -> "Auto-compact at"
    "caveman" -> "Caveman mode"
    "context_mode" -> "Context window"
    "quota_auto_resume" -> "Quota auto-resume"
    "permission_mode" -> "Default permissions"
    "bypassPermissions" -> "Bypass permissions"
    "acceptEdits" -> "Accept edits"
    "pwsh" -> "PowerShell 7"
    "powershell" -> "Windows PowerShell"
    "git-bash" -> "Git Bash"
    "cmd" -> "Command Prompt"
    else -> name.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun group(key: String) = when (key) {
    "permission_mode", "show_sensitive_inputs", "windows_shell" -> "Access and tools"
    "show_tools", "show_thinking", "collapse_tools", "collapse_thinking", "activity_previews" -> "Terminal transcript"
    "view", "terminal_view", "busy_enter", "layout", "theme", "reduced_motion", "image_protocol" -> "Terminal display and input"
    else -> "Engine and context"
}

@Composable
fun RunleafConfigView(store: SettingsStore) {
    val connected by store.observe { it.server }
    val server = connected
    val title = stringResource(R.string.runleaf_config_title)
    if (server == null) {
        val message = stringResource(R.string.runleaf_config_connect)
        SettingsPageScaffold(title = title, store = store) {
            settingsSection(key = "offline") { SettingsRow(message, null, showsChevron = false) }
        }
        return
    }
    key(server) {
        val scope = rememberCoroutineScope()
        var rows by remember { mutableStateOf(emptyList<RunleafSetting>()) }
        var busy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<Int?>(null) }
        var confirmation by remember { mutableStateOf<RunleafChange?>(null) }
        fun load(change: RunleafChange? = null) {
            if (busy) return
            busy = true
            error = null
            scope.launch {
                try {
                    rows = runleafConfig(server, change)
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    error = if (change == null) R.string.runleaf_config_error else R.string.runleaf_config_save_error
                } finally {
                    busy = false
                }
            }
        }
        LaunchedEffect(server) { load() }
        val info = stringResource(R.string.runleaf_config_info)
        val message = error?.let { stringResource(it) }
        SettingsPageScaffold(title = title, store = store) {
            settingsSection(key = "server", header = server.friendlyName, description = message ?: info) {
                if (busy) {
                    SettingsRow(stringResource(if (rows.isEmpty()) R.string.runleaf_config_loading else R.string.runleaf_config_saving), null, showsChevron = false)
                } else {
                    SettingsRow(stringResource(R.string.runleaf_config_reload), null, showsChevron = false) { load() }
                }
            }
            rows.groupBy { group(it.key) }.forEach { (header, items) ->
                items.forEachIndexed { index, row ->
                    settingsSection(key = row.key, header = header.takeIf { index == 0 }, description = row.hint) {
                        val name = label(row.key)
                        fun select(value: String) {
                            if (busy || value == row.value) return
                            val change = RunleafChange(row.key, value)
                            if (value == "bypassPermissions" || row.key == "show_sensitive_inputs" && value == "on") {
                                confirmation = change
                            } else load(change)
                        }
                        when {
                            row.choices.isEmpty() -> SettingsChoiceRow(name, "${row.value}%") {
                                if (!busy) confirmation = RunleafChange(row.key, row.value)
                            }
                            row.choices == listOf("on", "off") -> SettingsToggleRow(
                                name, row.value == "on", { select(if (it) "on" else "off") }, enabled = !busy,
                            )
                            busy -> SettingsValueRow(name, label(row.value))
                            else -> SettingsMenuRow(
                                name, label(row.value), row.value,
                                listOf(null to row.choices.map { SettingsMenuOption(it, label(it)) }), ::select,
                            )
                        }
                    }
                }
            }
        }
        confirmation?.let { change ->
            var value by remember(change) { mutableStateOf(change.value) }
            val percent = change.key == "auto_compact_percent"
            OpenCodeAlertDialog(
                onDismissRequest = { confirmation = null },
                title = { Text(label(change.key)) },
                text = {
                    if (percent) {
                        OutlinedTextField(value, { if (it.length <= 3 && it.all(Char::isDigit)) value = it },
                            singleLine = true, label = { Text(stringResource(R.string.runleaf_config_percent)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    } else {
                        Text(if (change.key == "show_sensitive_inputs") stringResource(R.string.runleaf_config_sensitive)
                            else rows.first { it.key == change.key }.hint)
                    }
                },
                confirmButton = {
                    TextButton(enabled = !percent || (value.toIntOrNull() ?: 0) in 1..100, onClick = {
                        confirmation = null
                        load(change.copy(value = if (percent) value.toInt().toString() else value))
                    }) { Text(stringResource(android.R.string.ok)) }
                },
                dismissButton = { TextButton(onClick = { confirmation = null }) { Text(stringResource(android.R.string.cancel)) } },
            )
        }
    }
}
