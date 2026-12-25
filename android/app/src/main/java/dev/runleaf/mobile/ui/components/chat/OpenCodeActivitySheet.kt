package dev.runleaf.mobile.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.sessionchat.SessionChatChildSessionElapsed

/** A child session in an [RunleafActivitySheet]; [recent] are its latest steps, oldest first. */
data class RunleafActivitySheetAgent(
    val id: String,
    val agentName: String,
    val description: String?,
    /** `N tools so far` while running, the finished summary once done. */
    val caption: String?,
    val status: RunleafActivityStatus,
    val startedAtMs: Long?,
    val recent: List<RunleafActivitySheetSubStep> = emptyList(),
    val tappable: Boolean = true,
)

data class RunleafActivitySheetSubStep(
    val id: String,
    val title: String,
    val status: RunleafActivityStatus,
)

/** One non-child step in an [RunleafActivitySheet]. */
data class RunleafActivitySheetStep(
    val id: String,
    val icon: RunleafActivityIcon,
    val title: String,
    val detail: String? = null,
    val status: RunleafActivityStatus,
    val additions: Int? = null,
    val deletions: Int? = null,
    val startedAtMs: Long? = null,
    val tappable: Boolean = true,
)

/** A step's detail an [RunleafActivitySheet] shows in place of its list. */
data class RunleafActivitySheetDetail(
    val stepId: String,
    val title: String,
)

private class SheetPaneMemory {
    var switches = 0
    var lastDetailStepId: String? = null
}

/** Which pane of the sheet a scroll reset targets, and the how-manyth switch it was. */
private data class SheetPaneScrollKey(
    val pane: String,
    val switch: Int,
)

private val SheetRowHorizontal = 16.dp
private val SheetRowVertical = 14.dp

/** Comfortable tap target for a sheet row (Material minimum is 48dp). */
private val SheetRowMinHeight = 48.dp
private val SheetSpacing = 10.dp
private val SheetIconSize = 16.dp
private val SheetSubStepInset = 44.dp

/**
 * Activity sheet (#779): everything one activity card segment did, kept live
 * while open. The header reads `Working N` (shimmer and elapsed) while [live],
 * `N steps` once settled. An Agent section lists every child session in
 * [agents] with up to three recent steps under a running one; a Steps section
 * lists the other [steps] in order. Rows are keyed by id, so the list grows in
 * place. Composes [RunleafBottomSheet] at half height.
 *
 * With a [detail], the same sheet shows that step's [detailContent] instead:
 * a back arrow and the detail title lead the header, and back (arrow or
 * system back) calls [onDetailBack]. Close still dismisses the whole sheet.
 * The detail opens at its top; back scrolls the list to the step it came from.
 *
 * Steps stay oldest first. A [live] list opens at its newest step and keeps new
 * steps in view while it is parked at the bottom (#879); a settled one opens at
 * its top. Settling while open leaves the list where it is.
 */
@Composable
fun RunleafActivitySheet(
    visible: Boolean,
    live: Boolean,
    stepCount: Int,
    startedAtMs: Long?,
    agents: List<RunleafActivitySheetAgent>,
    steps: List<RunleafActivitySheetStep>,
    onAgentTap: (id: String) -> Unit,
    onStepTap: (id: String) -> Unit,
    onDismissRequest: () -> Unit,
    detail: RunleafActivitySheetDetail? = null,
    onDetailBack: () -> Unit = {},
    detailContent: @Composable ColumnScope.() -> Unit = {},
) {
    val animationsOn = rememberActivityAnimationsOn()
    val now by rememberActivityClock(ticking = visible && live)
    val working = stringResource(R.string.component_activity_card_working)
    val title =
        if (live) stringResource(R.string.component_activity_sheet_working_count, stepCount) else openCodeActivityStepCount(stepCount)
    val elapsed = if (live) SessionChatChildSessionElapsed.format(startedAtMs, now) else null
    // Each list/detail switch gets a fresh key, so the body scrolls once per switch.
    val panes = remember { SheetPaneMemory() }
    val paneKey =
        remember(visible, detail?.stepId) {
            panes.switches += 1
            // A sheet opened again starts fresh, not on the step it last showed.
            if (!visible) panes.lastDetailStepId = null
            if (detail != null) panes.lastDetailStepId = detail.stepId
            SheetPaneScrollKey(if (detail == null) "list" else "detail", panes.switches)
        }
    val lastDetailStepId = panes.lastDetailStepId
    val listTitle: @Composable () -> Unit = {
        Row(
            modifier =
                Modifier.semantics(mergeDescendants = true) {
                    contentDescription = listOfNotNull(title, elapsed).joinToString(", ")
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val style = MaterialTheme.typography.titleMedium
            if (live) {
                RunleafActivityWorkingLabel(text = working, shimmer = animationsOn, style = style)
                Text(text = stepCount.toString(), style = style, color = openCodeColor("text-strong"), maxLines = 1)
            } else {
                Text(text = title, style = style, color = openCodeColor("text-strong"), maxLines = 1)
            }
            Box(modifier = Modifier.weight(1f))
            if (elapsed != null) {
                Text(text = elapsed, style = activityMonoCaption(), color = openCodeColor("text-weak"), maxLines = 1)
            }
        }
    }
    RunleafBottomSheet(
        visible = visible,
        title = detail?.title ?: title,
        onDismissRequest = onDismissRequest,
        height = RunleafBottomSheetHeight.Half,
        scrollTargetKey = paneKey,
        followsBottom = live && detail == null,
        headerLeadingAction =
            detail?.let {
                RunleafBottomSheetHeaderAction(
                    imageVector = RunleafIcons.ArrowBack,
                    contentDescription = stringResource(R.string.component_activity_sheet_back),
                    onClick = onDetailBack,
                )
            },
        titleContent = listTitle.takeIf { detail == null },
    ) {
        if (detail != null) {
            // Zero height at the top: scrolling it to center lands the detail at its start.
            Spacer(modifier = Modifier.openCodeBottomSheetScrollTarget(paneKey))
            detailContent()
            return@RunleafBottomSheet
        }
        if (agents.isNotEmpty()) {
            RunleafActivitySectionLabel(
                text = openCodeActivityAgentSectionLabel(agents.size),
                modifier = Modifier.padding(start = SheetRowHorizontal, end = SheetRowHorizontal, top = 10.dp, bottom = 4.dp),
            )
            agents.forEach { agent ->
                key(agent.id) {
                    AgentRow(agent = agent, nowMs = now, pulses = animationsOn, onTap = { onAgentTap(agent.id) })
                }
            }
            if (steps.isNotEmpty()) {
                RunleafActivitySectionLabel(
                    text = stringResource(R.string.component_activity_sheet_steps),
                    modifier = Modifier.padding(start = SheetRowHorizontal, end = SheetRowHorizontal, top = 10.dp, bottom = 4.dp),
                )
            }
        }
        steps.forEachIndexed { index, step ->
            key(step.id) {
                if (index > 0) ActivityHairline()
                StepRow(
                    step = step,
                    nowMs = now,
                    pulses = animationsOn,
                    onTap = { onStepTap(step.id) },
                    // Back from a detail centers the step it came from.
                    modifier = if (step.id == lastDetailStepId) Modifier.openCodeBottomSheetScrollTarget(paneKey) else Modifier,
                )
            }
        }
    }
    // Composed only while a detail shows, so it is registered after the sheet's own back handler and wins.
    if (visible && detail != null) BackHandler(onBack = onDetailBack)
}

@Composable
private fun AgentRow(
    agent: RunleafActivitySheetAgent,
    nowMs: Long,
    pulses: Boolean,
    onTap: () -> Unit,
) {
    val running = agent.status.isInFlight
    val elapsed = if (running) SessionChatChildSessionElapsed.format(agent.startedAtMs, nowMs) else null
    val tint = openCodeColor("info")
    val spokenStatus = agent.status.spoken()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(if (agent.tappable) Modifier.openCodeFocusRing(RunleafSmallShape).clickable(onClick = onTap) else Modifier)
                    .semantics(mergeDescendants = true) {
                        contentDescription =
                            listOfNotNull(agent.agentName, agent.description, spokenStatus, agent.caption, elapsed)
                                .joinToString(", ")
                        if (agent.tappable) role = Role.Button
                    }.heightIn(min = SheetRowMinHeight)
                    .padding(horizontal = SheetRowHorizontal, vertical = SheetRowVertical),
            horizontalArrangement = Arrangement.spacedBy(SheetSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RunleafActivityStatusDot(status = agent.status, pulses = pulses && running)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = tint, fontWeight = FontWeight.SemiBold)) { append(agent.agentName) }
                            if (!agent.description.isNullOrEmpty()) {
                                withStyle(SpanStyle(color = openCodeColor("text-weak"))) { append(" ${agent.description}") }
                            }
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!agent.caption.isNullOrEmpty()) {
                    Text(
                        text = agent.caption,
                        style = activityMonoCaption(),
                        color = openCodeColor("text-weak"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (elapsed != null) {
                Text(text = elapsed, style = activityMonoCaption(), color = openCodeColor("text-weaker"), maxLines = 1)
            }
            if (agent.tappable) ActivityChevron()
        }
        if (running && agent.recent.isNotEmpty()) {
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                agent.recent.forEach { sub ->
                    key(sub.id) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = SheetSubStepInset, end = SheetRowHorizontal, top = 3.dp, bottom = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RunleafActivityStatusDot(status = sub.status, pulses = pulses, size = 6.dp)
                            Text(
                                text = sub.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = openCodeColor("text-weak"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        ActivityHairline()
    }
}

@Composable
private fun StepRow(
    step: RunleafActivitySheetStep,
    nowMs: Long,
    pulses: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val running = step.status.isInFlight
    val elapsed = if (running) SessionChatChildSessionElapsed.format(step.startedAtMs, nowMs) else null
    val spokenStatus = step.status.spoken()
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (step.tappable) Modifier.openCodeFocusRing(RunleafSmallShape).clickable(onClick = onTap) else Modifier)
                .semantics(mergeDescendants = true) {
                    contentDescription = listOfNotNull(step.title, step.detail, spokenStatus, elapsed).joinToString(", ")
                    if (step.tappable) role = Role.Button
                }.heightIn(min = SheetRowMinHeight)
                    .padding(horizontal = SheetRowHorizontal, vertical = SheetRowVertical),
        horizontalArrangement = Arrangement.spacedBy(SheetSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RunleafActivityStatusDot(status = step.status, pulses = pulses && running)
        Icon(
            imageVector = step.icon.vector(),
            contentDescription = null,
            modifier = Modifier.size(SheetIconSize),
            tint = openCodeColor("icon-base"),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = step.title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (running) openCodeColor("text-strong") else openCodeColor("text-base"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!step.detail.isNullOrEmpty()) {
                Text(
                    text = step.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (step.status == RunleafActivityStatus.Failed) openCodeColor("error") else openCodeColor("text-weak"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val additions = step.additions?.takeIf { it > 0 }
        val deletions = step.deletions?.takeIf { it > 0 }
        if (additions != null || deletions != null) {
            RunleafLeftToRightCounts {
                Row(horizontalArrangement = Arrangement.spacedBy(SheetSpacing), verticalAlignment = Alignment.CenterVertically) {
                    additions?.let {
                        Text(text = "+$it", style = activityMonoCaption(), color = openCodeColor("diff-add"), maxLines = 1)
                    }
                    deletions?.let {
                        Text(text = "−$it", style = activityMonoCaption(), color = openCodeColor("diff-delete"), maxLines = 1)
                    }
                }
            }
        }
        if (elapsed != null) {
            Text(text = elapsed, style = activityMonoCaption(), color = openCodeColor("text-weaker"), maxLines = 1)
        }
    }
}

/** Gallery and preview samples. */
object RunleafActivitySheetSamples {
    fun agents(nowMs: Long): List<RunleafActivitySheetAgent> =
        listOf(
            RunleafActivitySheetAgent(
                id = "c1",
                agentName = "Explore",
                description = "Find where the branch pill is rendered",
                caption = "2 tools so far",
                status = RunleafActivityStatus.Running,
                startedAtMs = nowMs - 64_000,
                recent =
                    listOf(
                        RunleafActivitySheetSubStep("s1", "GitStatusRepository.kt", RunleafActivityStatus.Completed),
                        RunleafActivitySheetSubStep("s2", "Searching \"branch\"", RunleafActivityStatus.Running),
                    ),
            ),
        )

    fun steps(nowMs: Long): List<RunleafActivitySheetStep> =
        listOf(
            RunleafActivitySheetStep("d1", RunleafActivityIcon.Read, "SessionChatRepoStrip.kt", status = RunleafActivityStatus.Completed),
            RunleafActivitySheetStep(
                "d2",
                RunleafActivityIcon.Search,
                "repoStrip",
                detail = "7 matches",
                status = RunleafActivityStatus.Completed,
            ),
            RunleafActivitySheetStep(
                "d3",
                RunleafActivityIcon.Command,
                "Ran ./gradlew :app:assembleDebug",
                detail = "Build failed",
                status = RunleafActivityStatus.Failed,
            ),
            RunleafActivitySheetStep(
                "r1",
                RunleafActivityIcon.Edit,
                "Editing SessionChatRepoStrip.kt",
                status = RunleafActivityStatus.Running,
                additions = 18,
                deletions = 4,
                startedAtMs = nowMs - 2_000,
            ),
        )
}

@Preview(showBackground = true, name = "Activity Sheet Dark")
@Composable
private fun RunleafActivitySheetPreviewDark() {
    val now = System.currentTimeMillis()
    RunleafTheme(darkTheme = true) {
        RunleafActivitySheet(
            visible = true,
            live = true,
            stepCount = 6,
            startedAtMs = now - 64_000,
            agents = RunleafActivitySheetSamples.agents(now),
            steps = RunleafActivitySheetSamples.steps(now),
            onAgentTap = {},
            onStepTap = {},
            onDismissRequest = {},
        )
    }
}
