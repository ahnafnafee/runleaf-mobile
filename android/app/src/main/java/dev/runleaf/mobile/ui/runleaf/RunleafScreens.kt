package dev.runleaf.mobile.ui.runleaf

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import dev.runleaf.mobile.R
import dev.runleaf.mobile.data.remote.RunleafDefaults
import dev.runleaf.mobile.domain.connection.CleartextPolicy
import dev.runleaf.mobile.platform.rememberGuardedLauncher
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.connection.PairingQRScannerScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun RunleafServerScreen(
    viewModel: RunleafServerViewModel,
    onOpenSession: (String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val server = state.server
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var directConnection by rememberSaveable { mutableStateOf(false) }
    var showScanner by rememberSaveable { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<Int?>(null) }
    var tunnelAddress by rememberSaveable(state.tunnelAddress) { mutableStateOf(state.tunnelAddress.orEmpty()) }
    var tunnelPassword by remember { mutableStateOf("") }
    val context = LocalContext.current
    val cameraPermission = rememberGuardedLauncher(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) showScanner = true else cameraError = R.string.connection_error_camera_denied
    }
    LaunchedEffect(server, lifecycle) {
        if (server != null) {
            tunnelPassword = ""
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.watch(server) }
        }
    }
    LaunchedEffect(state.createdId) {
        state.createdId?.let { id ->
            showCreate = false
            viewModel.closeCreate()
            onOpenSession(id)
        }
    }

    if (showScanner && server == null) {
        PairingQRScannerScreen(
            onScanned = { raw ->
                showScanner = false
                viewModel.connectTunnel(raw, tunnelPassword, fromQr = true)
            },
            onDismiss = { showScanner = false },
            onCameraUnavailable = {
                showScanner = false
                cameraError = R.string.connection_error_camera_unavailable
            },
            instruction = R.string.runleaf_tunnel_scan_instruction,
        )
        return
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        RunleafTopBar(
            title = stringResource(R.string.runleaf_serve_title),
            subtitle = state.serverVersion.takeIf { it.isNotBlank() }
                ?.let { stringResource(R.string.runleaf_serve_version, it) },
            leading = RunleafTopBarLeading.Back(onClick = onBack),
        )
        if (server == null) {
            if (directConnection) {
                RunleafConnectForm(state, viewModel::connect, onUseTunnel = { directConnection = false })
            } else {
                RunleafTunnelConnectForm(
                    state = state,
                    address = tunnelAddress,
                    onAddressChange = { tunnelAddress = it },
                    password = tunnelPassword,
                    onPasswordChange = { tunnelPassword = it },
                    cameraError = cameraError,
                    onScan = {
                        cameraError = null
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            showScanner = true
                        } else {
                            cameraPermission.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onConnect = {
                        cameraError = null
                        viewModel.connectTunnel(tunnelAddress, tunnelPassword)
                    },
                    onUseDirect = { directConnection = true },
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = viewModel::refresh, enabled = !state.refreshing) {
                    Text(stringResource(R.string.files_refresh))
                }
                TextButton(onClick = viewModel::disconnect, enabled = !state.creating && !state.connecting) {
                    Text(stringResource(R.string.runleaf_serve_disconnect))
                }
            }
            if (state.refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
            ServeError(state.error)
            LazyColumn(Modifier.weight(1f)) {
                val sessions = state.sessions.orEmpty()
                if (sessions.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.runleaf_serve_no_sessions),
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(sessions, key = { it.id }) { session ->
                    ListItem(
                        headlineContent = {
                            Text(session.title.ifBlank { session.id }, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        },
                        supportingContent = {
                            Text(
                                listOf(session.provider, session.model, session.cwd).filter(String::isNotBlank).joinToString(" · "),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.clickable { onOpenSession(session.id) },
                    )
                    HorizontalDivider()
                }
            }
            Button(
                onClick = { showCreate = true },
                enabled = !state.creating && !state.connecting,
                modifier = Modifier.align(Alignment.End).padding(16.dp),
            ) {
                Text(stringResource(R.string.session_list_dock_new_session))
            }
        }
    }

    if (server != null && showCreate) {
        RunleafCreateDialog(
            state = state,
            server = server,
            onCreate = viewModel::create,
            onDismiss = {
                showCreate = false
                viewModel.closeCreate()
            },
        )
    }
}

@Composable
private fun RunleafTunnelConnectForm(
    state: RunleafServerState,
    address: String,
    onAddressChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    cameraError: Int?,
    onScan: () -> Unit,
    onConnect: () -> Unit,
    onUseDirect: () -> Unit,
) {
    RunleafReadableColumn(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.runleaf_tunnel_onboarding), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onScan, enabled = !state.connecting, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.runleaf_tunnel_scan))
            }
            OutlinedTextField(
                value = address,
                onValueChange = onAddressChange,
                label = { Text(stringResource(R.string.runleaf_tunnel_address)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !state.connecting,
            )
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = { Text(stringResource(R.string.runleaf_tunnel_password)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !state.connecting,
            )
            ServeError(cameraError ?: state.error)
            if (state.connecting) LinearProgressIndicator(Modifier.fillMaxWidth())
            Button(
                onClick = onConnect,
                enabled = !state.connecting && address.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.connection_onboarding_connect))
            }
            TextButton(onClick = onUseDirect, enabled = !state.connecting, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.runleaf_tunnel_direct))
            }
        }
    }
}

@Composable
private fun RunleafConnectForm(
    state: RunleafServerState,
    onConnect: (String, String, String) -> Unit,
    onUseTunnel: () -> Unit,
) {
    var address by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf(RunleafDefaults.USERNAME) }
    var password by remember { mutableStateOf("") }
    var cleartextAddress by remember { mutableStateOf<String?>(null) }
    RunleafReadableColumn(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.runleaf_serve_connect_hint), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(stringResource(R.string.runleaf_serve_address)) },
                placeholder = { Text(stringResource(R.string.runleaf_serve_address_example)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !state.connecting,
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text(stringResource(R.string.runleaf_serve_username)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !state.connecting,
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.connection_setup_segment_password)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !state.connecting,
            )
            ServeError(state.error)
            if (state.connecting) LinearProgressIndicator(Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val url = runleafServerUrl(address)
                    if (url != null && CleartextPolicy.verdict(url) == CleartextPolicy.Verdict.UntrustedCleartext) {
                        cleartextAddress = url
                    } else {
                        onConnect(address, username, password)
                    }
                },
                enabled = !state.connecting && address.isNotBlank() && username.isNotBlank() && password.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.connection_onboarding_connect))
            }
            TextButton(onClick = onUseTunnel, enabled = !state.connecting, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.runleaf_tunnel_title))
            }
        }
    }

    cleartextAddress?.let { url ->
        AlertDialog(
            onDismissRequest = { cleartextAddress = null },
            title = { Text(stringResource(R.string.connection_cleartext_title)) },
            text = { Text(stringResource(R.string.connection_cleartext_message_this_address)) },
            confirmButton = {
                TextButton(onClick = {
                    cleartextAddress = null
                    onConnect(url, username, password)
                }) { Text(stringResource(R.string.connection_cleartext_connect_anyway)) }
            },
            dismissButton = {
                TextButton(onClick = { cleartextAddress = null }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}

@Composable
private fun RunleafCreateDialog(
    state: RunleafServerState,
    server: RunleafServer,
    onCreate: (String, String, String?, String?, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var prompt by rememberSaveable { mutableStateOf("") }
    var cwd by rememberSaveable { mutableStateOf("") }
    var showOptions by rememberSaveable { mutableStateOf(false) }
    var provider by rememberSaveable { mutableStateOf<String?>(null) }
    var model by rememberSaveable { mutableStateOf<String?>(null) }
    var effort by rememberSaveable { mutableStateOf<String?>(null) }
    var options by remember { mutableStateOf<RunleafFeatureContent.Model?>(null) }
    var optionsError by remember { mutableStateOf(false) }
    LaunchedEffect(showOptions, server) {
        if (!showOptions || options != null) return@LaunchedEffect
        optionsError = false
        try {
            options = server.api.modelSettings()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            optionsError = true
        }
    }
    AlertDialog(
        onDismissRequest = { if (!state.creating) onDismiss() },
        title = { Text(stringResource(R.string.session_list_dock_new_session)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text(stringResource(R.string.runleaf_serve_message)) },
                    enabled = !state.creating,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = cwd,
                    onValueChange = { cwd = it },
                    label = { Text(stringResource(R.string.runleaf_serve_directory)) },
                    enabled = !state.creating,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!showOptions) {
                    TextButton(onClick = { showOptions = true }, enabled = !state.creating) {
                        Text(stringResource(R.string.runleaf_serve_feature_model))
                    }
                } else {
                    val catalog = options
                    when {
                        catalog != null -> {
                            val selectedProvider = provider ?: catalog.provider.provider
                            val selectedCatalog = catalog.models.catalog(selectedProvider)
                            RunleafPicker(R.string.runleaf_serve_provider, selectedProvider, catalog.provider.options, !state.creating) {
                                provider = it
                                val defaults = catalog.models.catalog(it)
                                model = defaults?.defaultModel ?: defaults?.models?.firstOrNull()
                            }
                            RunleafPicker(
                                R.string.runleaf_serve_model,
                                model ?: catalog.provider.model.orEmpty(),
                                selectedCatalog?.models.orEmpty(),
                                !state.creating,
                            ) { model = it }
                            RunleafPicker(R.string.runleaf_serve_effort, effort ?: catalog.effort.effort, catalog.effort.options, !state.creating) {
                                effort = it
                            }
                        }
                        optionsError -> ServeError(R.string.runleaf_serve_command_unavailable)
                        else -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
                if (state.creating) LinearProgressIndicator(Modifier.fillMaxWidth())
                ServeError(state.createError)
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(prompt, cwd, provider, model, effort) }, enabled = !state.creating && prompt.isNotBlank()) {
                Text(stringResource(R.string.component_composer_send))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.creating) { Text(stringResource(R.string.common_cancel)) }
        },
    )
}

@Composable
internal fun RunleafConversationScreen(
    server: RunleafServer?,
    sessionId: String,
    onOpenFeatures: () -> Unit,
    onBack: () -> Unit,
    viewModel: RunleafConversationViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val api = server?.api
    LaunchedEffect(api, sessionId, lifecycle) {
        if (api != null) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.watch(api, sessionId) }
    }

    val detail = state.detail
    val header = detail?.header
    val scroll = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().imePadding()) {
        RunleafTopBar(
            title = detail?.session?.title ?: stringResource(R.string.runleaf_serve_conversation),
            subtitle = header?.let { listOfNotNull(it.provider, it.model, it.effort).filter(String::isNotBlank).joinToString(" · ") },
            leading = RunleafTopBarLeading.Back(onClick = onBack),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = header?.cwd.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            TextButton(
                onClick = { if (api != null) viewModel.refresh(api, sessionId) },
                enabled = api != null && !state.refreshing && !state.sending,
            ) {
                Text(stringResource(R.string.files_refresh))
            }
            TextButton(onClick = onOpenFeatures, enabled = api != null && detail != null && !state.sending) {
                Text(stringResource(R.string.runleaf_serve_features))
            }
        }
        if (state.sending || (detail == null && state.refreshing)) LinearProgressIndicator(Modifier.fillMaxWidth())
        ServeError(if (api == null) R.string.runleaf_serve_reconnect else state.refreshError)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            reverseLayout = true,
            state = scroll,
        ) {
            state.acknowledgedTurn?.let { (prompt, reply) ->
                item("acknowledged-reply") { RunleafMessage(reply.role, reply.content) }
                item("acknowledged-prompt") { RunleafMessage("user", prompt) }
            }
            items(detail?.messages.orEmpty().asReversed(), key = { it.info.id }) { message ->
                RunleafMessage(
                    role = message.info.role.orEmpty(),
                    text = message.parts.mapNotNull { it.text }.joinToString("\n"),
                )
            }
        }
        HorizontalDivider()
        ServeError(state.sendError)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            OutlinedTextField(
                value = state.draft,
                onValueChange = viewModel::edit,
                label = { Text(stringResource(R.string.runleaf_serve_message)) },
                enabled = api != null && !state.sending,
                maxLines = 5,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    if (api != null) viewModel.send(api, sessionId)
                    if (scroll.layoutInfo.totalItemsCount > 0) scope.launch { scroll.scrollToItem(0) }
                },
                enabled =
                    api != null && detail != null && state.draft.isNotBlank() &&
                        !state.sending && state.acknowledgedTurn == null,
            ) {
                Text(stringResource(R.string.component_composer_send))
            }
        }
    }
}

@Composable
private fun RunleafMessage(role: String, text: String) {
    val user = role == "user"
    val label =
        when (role) {
            "user" -> stringResource(R.string.runleaf_serve_you)
            "assistant" -> stringResource(R.string.runleaf_serve_assistant)
            else -> role
        }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        color = if (user) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SelectionContainer { Text(text, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
internal fun ServeError(message: Int?) {
    if (message != null) {
        Text(
            text = stringResource(message),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
