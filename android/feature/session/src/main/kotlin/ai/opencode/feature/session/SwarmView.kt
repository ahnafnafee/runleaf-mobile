package ai.opencode.feature.session

import ai.opencode.core.R as CoreR
import ai.opencode.core.motion.MotionRole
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
import ai.opencode.core.ui.OpenCodeSurfaces
import ai.opencode.core.ui.OpenCodeTextStyles
import ai.opencode.core.ui.OpenCodeTheme
import ai.opencode.core.ui.SFSymbol
import ai.opencode.core.ui.openCodeHairline
import ai.opencode.feature.composer.OpenCodeBottomSheet
import ai.opencode.feature.media.SyntaxHighlighter
import ai.opencode.feature.media.TranscriptMetrics
import ai.opencode.server.model.OpenCodeSwarm
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private enum class SwarmTab(@StringRes val title: Int) {
    Hive(R.string.session_swarm_hive),
    Board(R.string.session_swarm_board),
    Processes(R.string.session_swarm_processes),
}

private data class SwarmRun(val id: String?) {
    val key: String get() = if (id == null) "ungrouped" else "run:$id"

    @Composable
    fun label(): String = if (id == null) {
        stringResource(R.string.session_swarm_ungrouped_run)
    } else {
        stringResource(R.string.session_swarm_run, id)
    }
}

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
    var tab by rememberSaveable(state.sessionID) { mutableStateOf(SwarmTab.Hive) }
    var runKey by rememberSaveable(state.sessionID) { mutableStateOf<String?>(null) }
    val pageState = key(state.sessionID) { rememberSaveableStateHolder() }
    val runs = remember(state.workers, state.posts) {
        (state.workers.map { SwarmRun(it.runID) } + state.posts.map { SwarmRun(it.runID) }).distinct()
    }
    val run = runKey?.let { selected -> runs.firstOrNull { it.key == selected } }
    val pageKey = if (tab == SwarmTab.Processes) tab.name else "${tab.name}:${run?.key ?: "all"}"
    OpenCodeBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.testTag("swarm"),
    ) {
        BackHandler(enabled = worker != null) { store.send(SwarmFeature.Action.WorkerClosed) }
        Column(
            Modifier.widthIn(max = TranscriptMetrics.readableColumnWidth).fillMaxWidth().fillMaxHeight(0.92f).imePadding(),
        ) {
            Toolbar(state, worker, onClose, store::send)
            state.errorMessage?.let { OpenCodeErrorText(it, Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
            if (state.isLoaded && !state.isUnavailable && worker == null) {
                DashboardTabs(tab, onSelect = { tab = it })
                if (tab != SwarmTab.Processes && runs.any { it.id != null }) {
                    RunPicker(runs, run) { runKey = it?.key }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isUnavailable -> OpenCodeContentUnavailable(
                        SFSymbol.CircleHexagongrid, stringResource(R.string.session_swarm_unavailable_title), Modifier.fillMaxSize(),
                        description = stringResource(R.string.session_swarm_unavailable_message),
                    )
                    !state.isLoaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    worker != null -> key(worker.assignment) { WorkerPage(worker, state.posts) }
                    else -> pageState.SaveableStateProvider(pageKey) {
                        when (tab) {
                            SwarmTab.Hive -> HivePage(state, run, isActive, store::send)
                            SwarmTab.Board -> BoardPage(state, run)
                            SwarmTab.Processes -> ProcessesPage(state.processes)
                        }
                    }
                }
            }
            if (state.canWrite && (worker != null || tab == SwarmTab.Board && run == null)) {
                MessageBar(state, store::send)
            }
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
private fun DashboardTabs(current: SwarmTab, onSelect: (SwarmTab) -> Unit) {
    val colors = OpenCodeTheme.colors
    Column {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup().testTag("swarm-tabs")) {
            for (tab in SwarmTab.entries) {
                val selected = current == tab
                Column(
                    modifier = Modifier.weight(1f)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(tab) })
                        .heightIn(min = 48.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(tab.title),
                            style = OpenCodeTextStyles.footnote.copy(fontWeight = FontWeight.SemiBold),
                            textAlign = TextAlign.Center,
                            color = if (selected) colors.text else colors.secondaryText,
                        )
                    }
                    HorizontalDivider(thickness = 2.dp, color = if (selected) colors.signal else Color.Transparent)
                }
            }
        }
        HorizontalDivider(thickness = OpenCodeSurfaces.hairline, color = colors.border)
    }
}

@Composable
private fun RunPicker(runs: List<SwarmRun>, current: SwarmRun?, select: (SwarmRun?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val allRuns = stringResource(R.string.session_swarm_all_runs)
    Box(Modifier.padding(horizontal = 16.dp)) {
        TextButton(onClick = { expanded = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("swarm-run-picker")) {
            Text(current?.label() ?: allRuns, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            OpenCodeIcon(SFSymbol.ChevronDown, contentDescription = null, size = 14.dp)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(allRuns) }, onClick = {
                select(null)
                expanded = false
            })
            for (run in runs) {
                DropdownMenuItem(text = { Text(run.label()) }, onClick = {
                    select(run)
                    expanded = false
                })
            }
        }
    }
}

@Composable
private fun HivePage(state: SwarmFeature.State, run: SwarmRun?, isActive: Boolean, send: (SwarmFeature.Action) -> Unit) {
    val groups = remember(state.workers, run) {
        state.workers.filter { run == null || it.runID == run.id }.groupBy { it.phase }
    }
    if (groups.isEmpty()) {
        OpenCodeContentUnavailable(
            SFSymbol.CircleHexagongrid,
            stringResource(R.string.session_swarm_empty_title),
            Modifier.fillMaxSize(),
            description = if (run == null) stringResource(R.string.session_swarm_empty_message) else null,
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        modifier = Modifier.fillMaxSize().testTag("swarm-overview"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "hive", span = { GridItemSpan(maxLineSpan) }) {
            HiveHeader(
                goal = state.goal.takeIf { run == null },
                animate = isActive && groups[OpenCodeSwarm.Phase.Active].orEmpty().isNotEmpty(),
            )
        }
        for (phase in OpenCodeSwarm.Phase.entries) {
            val workers = groups[phase] ?: continue
            item(key = "phase-${phase.name}", span = { GridItemSpan(maxLineSpan) }) {
                SectionTitle(stringResource(phase.title), workers.size, Modifier.padding(top = 8.dp))
            }
            items(workers, key = { it.assignment }) { worker ->
                WorkerCell(worker, showRun = run == null && worker.runID != null) {
                    send(SwarmFeature.Action.WorkerTapped(worker.assignment))
                }
            }
        }
    }
}

@Composable
private fun BoardPage(state: SwarmFeature.State, run: SwarmRun?) {
    val posts = remember(state.posts, run) { state.posts.filter { run == null || it.runID == run.id } }
    if (posts.isEmpty()) {
        OpenCodeContentUnavailable(SFSymbol.TextBubble, stringResource(R.string.session_swarm_board_empty), Modifier.fillMaxSize())
        return
    }
    SelectionContainer {
        LazyColumn(Modifier.fillMaxSize().testTag("swarm-board"), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(posts.asReversed(), key = { it.seq }) { post -> PostRow(post, showRun = run == null && post.runID != null) }
        }
    }
}

@Composable
private fun ProcessesPage(processes: List<OpenCodeSwarm.Process>) {
    if (processes.isEmpty()) {
        OpenCodeContentUnavailable(SFSymbol.Terminal, stringResource(R.string.session_swarm_processes_empty), Modifier.fillMaxSize())
        return
    }
    SelectionContainer {
        LazyColumn(Modifier.fillMaxSize().testTag("swarm-processes"), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(processes, key = { it.id }) { process ->
                val colors = OpenCodeTheme.colors
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OpenCodeIcon(SFSymbol.Terminal, contentDescription = null, size = 16.dp, tint = colors.secondaryText)
                        Text(process.id, style = OpenCodeTextStyles.footnote.copy(fontFamily = OpenCodeFonts.monospace), color = colors.secondaryText, modifier = Modifier.weight(1f))
                        Text(
                            process.state.statusTitle?.let { stringResource(it) } ?: process.state,
                            style = OpenCodeTextStyles.footnote,
                            color = when (process.state) {
                                "running", "starting" -> colors.signal
                                "stopping" -> colors.warning
                                "failed" -> colors.danger
                                else -> colors.secondaryText
                            },
                        )
                    }
                    if (process.command.isNotEmpty()) LiteralOutput(process.command, language = "sh")
                }
                HorizontalDivider(thickness = OpenCodeSurfaces.hairline, color = OpenCodeTheme.colors.rowDivider)
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, count: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.session_swarm_section, title, count),
        style = OpenCodeTextStyles.footnote.copy(fontWeight = FontWeight.SemiBold),
        color = OpenCodeTheme.colors.secondaryText,
        modifier = modifier.semantics { heading() },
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
private fun HiveHeader(goal: String?, animate: Boolean) {
    val colors = OpenCodeTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp)
            .background(colors.groupedCard, OpenCodeShape.control)
            .openCodeHairline(OpenCodeShape.control)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Bee(animate)
        if (!goal.isNullOrBlank()) {
            Text(goal, style = OpenCodeTextStyles.subheadline, color = colors.text, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun Bee(animate: Boolean) {
    val moving = animate && !rememberReduceMotion()
    val lift = remember(moving) { Animatable(0f) }
    if (moving) {
        LaunchedEffect(lift) {
            while (isActive) {
                delay(900)
                lift.animateTo(1f, MotionRole.Swap.animation())
                lift.animateTo(0f, MotionRole.Layout.animation())
            }
        }
    }
    val colors = OpenCodeTheme.colors
    Canvas(Modifier.size(width = 56.dp, height = 36.dp)) {
        fun point(x: Float, y: Float) = Offset(x.dp.toPx(), y.dp.toPx())
        for (index in 0..2) {
            val left = 24f + index * 10f
            val top = if (index == 1) 19f else 24f
            drawPath(
                path = Path().apply {
                    moveTo(left.dp.toPx(), (top + 5).dp.toPx())
                    lineTo((left + 3).dp.toPx(), top.dp.toPx())
                    lineTo((left + 9).dp.toPx(), top.dp.toPx())
                    lineTo((left + 12).dp.toPx(), (top + 5).dp.toPx())
                    lineTo((left + 9).dp.toPx(), (top + 10).dp.toPx())
                    lineTo((left + 3).dp.toPx(), (top + 10).dp.toPx())
                    close()
                },
                color = colors.warning.copy(alpha = 0.45f),
                style = Stroke(1.dp.toPx()),
            )
        }
        val x = 4f + 7f * lift.value
        val y = 17f - 6f * lift.value
        drawOval(colors.signal, point(x + 3, y - 6), Size(6.dp.toPx(), 8.dp.toPx()))
        drawOval(colors.signal, point(x + 9, y - 7), Size(6.dp.toPx(), 8.dp.toPx()))
        drawOval(colors.warning, point(x, y), Size(20.dp.toPx(), 11.dp.toPx()))
        for (stripe in listOf(6f, 11f)) {
            drawLine(colors.canvas, point(x + stripe, y + 1), point(x + stripe + 1, y + 10), 2.dp.toPx())
        }
        drawCircle(colors.canvas, 1.dp.toPx(), point(x + 16, y + 4))
        drawLine(colors.secondaryText, point(x + 16, y + 1), point(x + 20, y - 3), 1.dp.toPx())
    }
}

@Composable
private fun WorkerCell(worker: OpenCodeSwarm.Worker, showRun: Boolean, onClick: () -> Unit) {
    val colors = OpenCodeTheme.colors
    val tint = workerColor(worker.name)
    Column(
        Modifier.fillMaxWidth()
            .clip(OpenCodeShape.control)
            .background(colors.groupedCard)
            .openCodeHairline(OpenCodeShape.control)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 120.dp)
            .testTag("swarm-worker-${worker.name}"),
    ) {
        HorizontalDivider(thickness = 2.dp, color = tint)
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OpenCodeIcon(worker.phase.symbol, contentDescription = null, size = 16.dp, tint = worker.phase.color())
                Text(
                    worker.name, style = OpenCodeTextStyles.subheadline.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                OpenCodeIcon(SFSymbol.ChevronRight, contentDescription = null, size = 12.dp, tint = colors.secondaryText)
            }
            Text(worker.status(), style = OpenCodeTextStyles.caption1, color = worker.phase.color())
            if (showRun) {
                Text(SwarmRun(worker.runID).label(), style = OpenCodeTextStyles.caption1, color = colors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val detail = if (worker.isLive) worker.activity.ifBlank { worker.task } else worker.result.ifBlank { worker.task }
            if (detail.isNotBlank()) {
                Text(detail, style = OpenCodeTextStyles.footnote, color = colors.secondaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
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
            if (worker.result.isNotBlank() && worker.result != worker.output) {
                section("result", R.string.session_swarm_result) { Body(worker.result) }
            }
            if (worker.output.isNotEmpty()) section("output", R.string.session_swarm_output) { LiteralOutput(worker.output) }
            val workerPosts = posts.filter {
                it.runID == worker.runID && (it.sender == worker.name || it.recipient == worker.name)
            }
            if (workerPosts.isNotEmpty()) {
                item(key = "board") {
                    SectionTitle(stringResource(R.string.session_swarm_board), workerPosts.size, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
                items(workerPosts.asReversed(), key = { it.seq }) { PostRow(it) }
            }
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
private fun Body(text: String) {
    Text(text, style = OpenCodeTextStyles.subheadline, color = OpenCodeTheme.colors.text)
}

@Composable
private fun LiteralOutput(text: String, language: String? = null) {
    val colors = OpenCodeTheme.colors
    val palette = SyntaxHighlighter.Palette.current
    val highlighted = remember(text, language, palette) { SyntaxHighlighter.highlight(text, language, palette) }
    Text(
        highlighted,
        style = OpenCodeTextStyles.footnote.copy(fontFamily = OpenCodeFonts.monospace),
        color = colors.text,
        modifier = Modifier.fillMaxWidth().background(colors.codeBand, OpenCodeShape.control).padding(8.dp),
    )
}

@Composable
private fun PostRow(post: OpenCodeSwarm.Post, showRun: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (showRun) {
            Text(SwarmRun(post.runID).label(), style = OpenCodeTextStyles.caption1, color = OpenCodeTheme.colors.secondaryText)
        }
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
    return listOfNotNull(status(), DateUtils.formatElapsedTime(age), model.ifBlank { provider }.ifBlank { null }).joinToString(" · ")
}

@Composable
private fun OpenCodeSwarm.Worker.status(): String {
    val title = verdictTitle?.takeIf { !isLive } ?: state.statusTitle
    return title?.let { stringResource(it) } ?: state
}

private val String.statusTitle: Int?
    get() = when (this) {
        "queued" -> R.string.session_swarm_state_queued
        "starting" -> R.string.session_swarm_state_starting
        "running" -> R.string.session_swarm_state_running
        "cancelling", "stopping" -> R.string.session_swarm_state_stopping
        "completed", "done" -> R.string.session_swarm_state_completed
        "failed" -> R.string.session_swarm_state_failed
        "timeout" -> R.string.session_swarm_state_timed_out
        "cancelled", "interrupted", "stopped" -> R.string.session_swarm_state_stopped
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
