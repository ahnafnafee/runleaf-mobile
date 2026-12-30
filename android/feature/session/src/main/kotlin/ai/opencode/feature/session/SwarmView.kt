package ai.opencode.feature.session

import ai.opencode.core.R as CoreR
import ai.opencode.core.motion.rememberReduceMotion
import ai.opencode.core.store.StoreOf
import ai.opencode.core.store.collectState
import ai.opencode.core.ui.OpenCodeAlertDialog
import ai.opencode.core.ui.OpenCodeContentUnavailable
import ai.opencode.core.ui.OpenCodeErrorText
import ai.opencode.core.ui.OpenCodeFonts
import ai.opencode.core.ui.OpenCodeIcon
import ai.opencode.core.ui.OpenCodeIconButton
import ai.opencode.core.ui.OpenCodeIconButtonStyle
import ai.opencode.core.ui.OpenCodeShape
import ai.opencode.core.ui.OpenCodeTextStyles
import ai.opencode.core.ui.OpenCodeTheme
import ai.opencode.core.ui.SFSymbol
import ai.opencode.feature.composer.OpenCodeBottomSheet
import ai.opencode.server.model.OpenCodeSwarm
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

/** The session's swarm in a sheet: workers by what they need, then the board. A worker opens in place. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwarmView(store: StoreOf<SwarmFeature.State, SwarmFeature.Action>, onClose: () -> Unit) {
    val state by store.collectState()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isActive = lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    DisposableEffect(isActive) {
        if (isActive) store.send(SwarmFeature.Action.Task)
        onDispose { if (isActive) store.send(SwarmFeature.Action.TaskEnded) }
    }
    val worker = state.openWorker
    OpenCodeBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.testTag("swarm"),
    ) {
        BackHandler(enabled = worker != null) { store.send(SwarmFeature.Action.WorkerClosed) }
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.92f).imePadding()) {
            Toolbar(state, worker, onClose, store::send)
            state.errorMessage?.let { OpenCodeErrorText(it, Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isUnavailable -> OpenCodeContentUnavailable(
                        SFSymbol.CircleHexagongrid, stringResource(R.string.session_swarm_unavailable_title), Modifier.fillMaxSize(),
                        description = stringResource(R.string.session_swarm_unavailable_message),
                    )
                    !state.isLoaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    worker != null -> key(worker.assignment) { WorkerPage(worker, state.posts) }
                    state.workers.isEmpty() && state.posts.isEmpty() -> OpenCodeContentUnavailable(
                        SFSymbol.CircleHexagongrid, stringResource(R.string.session_swarm_empty_title), Modifier.fillMaxSize(),
                        description = stringResource(R.string.session_swarm_empty_message),
                    )
                    else -> Overview(state, store::send)
                }
            }
            if (state.canWrite) MessageBar(state, store::send)
        }
    }
    state.confirmingStop?.let { name -> StopDialog(name, store::send) }
}

@Composable
private fun Toolbar(state: SwarmFeature.State, worker: OpenCodeSwarm.Worker?, onClose: () -> Unit, send: (SwarmFeature.Action) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        OpenCodeIconButton(
            if (worker == null) SFSymbol.Xmark else SFSymbol.ChevronLeft,
            contentDescription = stringResource(if (worker == null) CoreR.string.common_close else CoreR.string.common_back),
            onClick = { if (worker == null) onClose() else send(SwarmFeature.Action.WorkerClosed) },
            style = OpenCodeIconButtonStyle.Standard,
            modifier = Modifier.testTag("swarm-close"),
        )
        Text(
            worker?.name ?: stringResource(R.string.session_swarm_title),
            style = OpenCodeTextStyles.headline,
            color = worker?.let { workerColor(it.name) } ?: OpenCodeTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (worker?.isLive ?: state.hasLiveWorkers) {
            OpenCodeIconButton(
                SFSymbol.StopFill,
                contentDescription = if (worker == null) stringResource(R.string.session_swarm_stop_all) else stringResource(R.string.session_swarm_stop_worker, worker.name),
                onClick = { send(SwarmFeature.Action.StopTapped(worker?.name ?: SwarmFeature.everyone)) },
                style = OpenCodeIconButtonStyle.Standard,
                modifier = Modifier.testTag("swarm-stop"),
            )
        } else {
            Spacer(Modifier.width(48.dp))
        }
    }
}

@Composable
private fun Overview(state: SwarmFeature.State, send: (SwarmFeature.Action) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().testTag("swarm-overview"), contentPadding = PaddingValues(bottom = 24.dp)) {
        if (state.goal.isNotBlank()) {
            item(key = "goal") {
                Text(state.goal, style = OpenCodeTextStyles.subheadline, color = OpenCodeTheme.colors.secondaryText, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }
        val groups = state.workers.groupBy { it.phase }
        val active = groups[OpenCodeSwarm.Phase.Active].orEmpty()
        if (active.isNotEmpty()) item(key = "hive") { Hive(active) }
        for (phase in OpenCodeSwarm.Phase.entries) {
            val workers = groups[phase] ?: continue
            item(key = phase) { SectionTitle(stringResource(phase.title), workers.size) }
            items(workers, key = { it.assignment }) { worker ->
                WorkerRow(worker) { send(SwarmFeature.Action.WorkerTapped(worker.assignment)) }
            }
        }
        board(state.posts)
    }
}

/** Newest first. */
private fun LazyListScope.board(posts: List<OpenCodeSwarm.Post>) {
    if (posts.isEmpty()) return
    item(key = "board") { SectionTitle(stringResource(R.string.session_swarm_board), posts.size) }
    items(posts.asReversed(), key = { "post-${it.seq}" }) { PostRow(it) }
}

@Composable
private fun SectionTitle(title: String, count: Int) {
    Text(
        stringResource(R.string.session_swarm_section, title, count),
        style = OpenCodeTextStyles.footnote.copy(fontWeight = FontWeight.SemiBold),
        color = OpenCodeTheme.colors.secondaryText,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
private fun workerColor(name: String): Color {
    val colors = OpenCodeTheme.colors
    val palette = listOf(colors.accent, colors.signal, colors.warning, colors.danger, colors.diffAddedText,
        lerp(colors.signal, colors.danger, 0.5f), lerp(colors.warning, colors.diffAddedText, 0.5f))
    val hash = name.encodeToByteArray().fold(0u) { result, byte -> result * 31u + byte.toUByte().toUInt() }
    return palette[(hash % palette.size.toUInt()).toInt()]
}

@Composable
private fun Hive(workers: List<OpenCodeSwarm.Worker>) {
    val visible = workers.take(8)
    val visit = if (rememberReduceMotion()) -1 else {
        val transition = rememberInfiniteTransition(label = "swarm-hive")
        val position by transition.animateFloat(
            0f, visible.size.toFloat(),
            infiniteRepeatable(tween(visible.size * 900, easing = LinearEasing)), label = "visit",
        )
        position.toInt().coerceAtMost(visible.lastIndex)
    }
    Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        visible.forEachIndexed { index, worker ->
            OpenCodeIcon(
                if (index == visit) SFSymbol.CircleHexagongridFill else SFSymbol.CircleHexagongrid,
                contentDescription = null,
                size = 16.dp,
                tint = workerColor(worker.name),
            )
        }
    }
}

@Composable
private fun WorkerRow(worker: OpenCodeSwarm.Worker, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("swarm-worker-${worker.name}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OpenCodeIcon(worker.phase.symbol, contentDescription = null, size = 18.dp, tint = worker.phase.color())
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(worker.name, style = OpenCodeTextStyles.subheadline.copy(fontWeight = FontWeight.Medium), color = workerColor(worker.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
            val detail = if (worker.isLive) worker.activity.ifBlank { worker.task } else worker.result.ifBlank { worker.task }
            if (detail.isNotBlank()) {
                Text(detail, style = OpenCodeTextStyles.footnote, color = OpenCodeTheme.colors.secondaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(worker.summary(), style = OpenCodeTextStyles.caption1, color = OpenCodeTheme.colors.tertiaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OpenCodeIcon(SFSymbol.ChevronRight, contentDescription = null, size = 14.dp, tint = OpenCodeTheme.colors.tertiaryText)
    }
}

@Composable
private fun WorkerPage(worker: OpenCodeSwarm.Worker, posts: List<OpenCodeSwarm.Post>) {
    SelectionContainer {
        LazyColumn(Modifier.fillMaxSize().testTag("swarm-worker"), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "status") {
                Text(worker.summary(), style = OpenCodeTextStyles.footnote, color = worker.phase.color(), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
            section("task", R.string.session_swarm_task) { Body(worker.task) }
            if (worker.isLive && worker.activity.isNotBlank()) section("activity", R.string.session_swarm_activity) { Body(worker.activity) }
            if (worker.result.isNotBlank()) section("result", R.string.session_swarm_result) { Body(worker.result) }
            if (worker.output.isNotBlank() && worker.output != worker.result) {
                section("output", R.string.session_swarm_output) { Body(worker.output, isCode = true) }
            }
            board(posts.filter { it.sender == worker.name || it.recipient == worker.name })
        }
    }
}

private fun LazyListScope.section(key: String, @StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    item(key = key) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(title), style = OpenCodeTextStyles.footnote.copy(fontWeight = FontWeight.SemiBold),
                color = OpenCodeTheme.colors.secondaryText, modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

@Composable
private fun Body(text: String, isCode: Boolean = false) {
    val style = OpenCodeTextStyles.subheadline
    Text(text.trim(), style = if (isCode) OpenCodeTextStyles.footnote.copy(fontFamily = OpenCodeFonts.monospace) else style, color = OpenCodeTheme.colors.text)
}

@Composable
private fun PostRow(post: OpenCodeSwarm.Post) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            stringResource(R.string.session_swarm_post_header, post.sender, post.recipient, post.seq.toString()),
            style = OpenCodeTextStyles.caption1.copy(fontWeight = FontWeight.Medium),
            color = OpenCodeTheme.colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(post.body, style = OpenCodeTextStyles.footnote, color = OpenCodeTheme.colors.text)
    }
}

@Composable
private fun MessageBar(state: SwarmFeature.State, send: (SwarmFeature.Action) -> Unit) {
    HorizontalDivider(color = OpenCodeTheme.colors.rowDivider)
    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        val worker = state.openWorker
        OutlinedTextField(
            value = state.draft,
            onValueChange = { send(SwarmFeature.Action.DraftChanged(it)) },
            placeholder = {
                Text(if (worker == null) stringResource(R.string.session_swarm_message_all) else stringResource(R.string.session_swarm_message_worker, worker.name))
            },
            textStyle = OpenCodeTextStyles.subheadline,
            shape = OpenCodeShape.control,
            maxLines = 4,
            modifier = Modifier.weight(1f).testTag("swarm-message"),
        )
        OpenCodeIconButton(
            SFSymbol.ArrowUp,
            contentDescription = stringResource(CoreR.string.common_send),
            onClick = { send(SwarmFeature.Action.SendTapped) },
            style = OpenCodeIconButtonStyle.Standard,
            enabled = state.canSend,
            modifier = Modifier.testTag("swarm-send"),
        )
    }
}

@Composable
private fun StopDialog(name: String, send: (SwarmFeature.Action) -> Unit) {
    val everyone = name == SwarmFeature.everyone
    val label = if (everyone) stringResource(R.string.session_swarm_stop_all) else stringResource(R.string.session_swarm_stop_worker, name)
    OpenCodeAlertDialog(
        onDismissRequest = { send(SwarmFeature.Action.StopDismissed) },
        title = { Text(label) },
        text = { Text(stringResource(R.string.session_swarm_stop_message)) },
        confirmButton = {
            TextButton(onClick = { send(SwarmFeature.Action.StopConfirmed) }, modifier = Modifier.testTag("swarm-stop-confirm")) {
                Text(stringResource(R.string.session_swarm_stop), color = OpenCodeTheme.colors.destructive)
            }
        },
        dismissButton = {
            TextButton(onClick = { send(SwarmFeature.Action.StopDismissed) }) { Text(stringResource(CoreR.string.common_cancel)) }
        },
    )
}

/** “Running · 2:14 · gpt-5”. */
@Composable
private fun OpenCodeSwarm.Worker.summary(): String {
    val status = verdictTitle?.takeIf { !isLive } ?: stateTitle
    return listOfNotNull(status?.let { stringResource(it) } ?: state, DateUtils.formatElapsedTime(age), model.ifBlank { provider }.ifBlank { null }).joinToString(" · ")
}

private val OpenCodeSwarm.Worker.stateTitle: Int?
    get() = when (state) {
        "queued" -> R.string.session_swarm_state_queued
        "running" -> R.string.session_swarm_state_running
        "cancelling" -> R.string.session_swarm_state_stopping
        "completed" -> R.string.session_swarm_state_completed
        "failed" -> R.string.session_swarm_state_failed
        "timeout" -> R.string.session_swarm_state_timed_out
        "cancelled", "interrupted" -> R.string.session_swarm_state_stopped
        else -> null
    }

private val OpenCodeSwarm.Worker.verdictTitle: Int?
    get() = when (verdict) {
        "pass" -> R.string.session_swarm_verdict_passed
        "needs_changes" -> R.string.session_swarm_verdict_needs_changes
        "blocked" -> R.string.session_swarm_verdict_blocked
        else -> null
    }

private val OpenCodeSwarm.Phase.title: Int
    get() = when (this) {
        OpenCodeSwarm.Phase.NeedsYou -> R.string.session_swarm_phase_needs_you
        OpenCodeSwarm.Phase.Active -> R.string.session_swarm_phase_active
        OpenCodeSwarm.Phase.Finished -> R.string.session_swarm_phase_finished
    }

private val OpenCodeSwarm.Phase.symbol: SFSymbol
    get() = when (this) {
        OpenCodeSwarm.Phase.NeedsYou -> SFSymbol.ExclamationmarkCircle
        OpenCodeSwarm.Phase.Active -> SFSymbol.EllipsisCircle
        OpenCodeSwarm.Phase.Finished -> SFSymbol.CheckmarkCircle
    }

@Composable
private fun OpenCodeSwarm.Phase.color(): Color = when (this) {
    OpenCodeSwarm.Phase.NeedsYou -> OpenCodeTheme.colors.warning
    OpenCodeSwarm.Phase.Active -> OpenCodeTheme.colors.signal
    OpenCodeSwarm.Phase.Finished -> OpenCodeTheme.colors.secondaryText
}
