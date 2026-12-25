package dev.runleaf.mobile.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.RunleafRadius
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.sessionchat.SessionChatChildSessionElapsed
import kotlinx.coroutines.delay

/**
 * Whether an [RunleafActivityCard] is the live card of a working turn
 * ([Live], timed from [Live.elapsedStartMs]) or a finished segment
 * ([Settled], [Settled.stepCount] steps in [Settled.worstStatus] tone).
 */
sealed interface RunleafActivityCardState {
    data class Live(
        val elapsedStartMs: Long?,
    ) : RunleafActivityCardState

    data class Settled(
        val worstStatus: RunleafActivityStatus,
        val stepCount: Int,
    ) : RunleafActivityCardState
}

/** Leading glyph of a step, by what it did. */
enum class RunleafActivityIcon { Read, Search, Edit, Command, Fetch, Agent, Thought, Skill }

/** Status of one step; [Interrupted] is a stop the user caused and renders neutral. */
enum class RunleafActivityStatus {
    Pending,
    Running,
    Completed,
    Failed,
    Interrupted,
    ;

    val isInFlight: Boolean
        get() = this == Pending || this == Running
}

/** One running child session on a live [RunleafActivityCard]. [id] is what `onAgentTap` gets. */
data class RunleafActivityAgentRow(
    val id: String,
    val agentName: String,
    val action: String,
    val startedAtMs: Long?,
)

/**
 * The tool in a live card's footer band. Running: its running title, with
 * [extraRunning] more beside it and elapsed from [startedAtMs]. Not [running]:
 * a tool that just finished, in its settled form (settled title only, no `+N`,
 * no elapsed). [stepId] keys the band's crossfade; null falls back to the title.
 */
data class RunleafActivityCurrentRow(
    val icon: RunleafActivityIcon,
    val title: String,
    val extraRunning: Int,
    val startedAtMs: Long?,
    val running: Boolean = true,
    val stepId: String? = null,
)

private val ActivityCardRadius = RunleafRadius.small
private val ActivityCardPaddingHorizontal = 12.dp
private val ActivitySpacing = 8.dp
private val ActivityDotSize = 8.dp
private val ActivityIconSize = 16.dp
private val ActivityChevronSize = 16.dp
private val ActivityAgentTileSize = 20.dp

/** Agent rows are tap targets; keep them at least this tall. */
private val ActivityAgentRowMinHeight = 44.dp

/** Footer band and settled line are tap targets too; Material's 48dp minimum. */
private val ActivityTapRowMinHeight = 48.dp

/** How far an agent row's press surface extends beyond its content on each side. */
private val ActivityAgentRowBleed = 8.dp
private val ActivityAgentTileRadius = 6.dp
private const val ACTIVITY_AGENT_TILE_ALPHA = 0.08f
private const val ACTIVITY_AGENT_BORDER_ALPHA = 0.4f

/**
 * Activity card timeline (#779): one compact card per run of steps.
 *
 * Live, top to bottom: a shimmering `Working` header with the run's elapsed
 * time, the [summary] line (`6 steps · 3 reads · 1 agent`), an Agent section
 * with one row per running child session in [agents] (tap: [onAgentTap]), and
 * a raised footer band with the [current] running tool, or [idleText] when
 * none runs. The band opens the live sheet ([onOpen]).
 *
 * Settled it is one line: a dot in the worst status tone, `N steps` and
 * [summary] (the deduplicated tool names); a tap opens the sheet. When the
 * segment used child sessions, an Agent section follows with one row per
 * child in [agents] (its result or description, no elapsed; tap: [onAgentTap]).
 *
 * Only the header shimmers; nothing spins or pulses. With animations off the
 * header is a static `Working`. Agent rows are keyed by id so they join and
 * leave in place.
 */
@Composable
fun RunleafActivityCard(
    state: RunleafActivityCardState,
    summary: String,
    agents: List<RunleafActivityAgentRow>,
    current: RunleafActivityCurrentRow?,
    idleText: String?,
    onAgentTap: (id: String) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(ActivityCardRadius)
    val cardModifier =
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(openCodeColor("surface-raised-base"))
            .border(1.dp, openCodeColor("icon-weak-base"), shape)
    when (state) {
        is RunleafActivityCardState.Settled ->
            if (agents.isEmpty()) {
                SettledLine(state = state, names = summary, onTap = onOpen, modifier = cardModifier)
            } else {
                Column(modifier = cardModifier) {
                    SettledLine(state = state, names = summary, onTap = onOpen, modifier = Modifier.fillMaxWidth())
                    AgentSection(agents = agents, nowMs = 0L, onAgentTap = onAgentTap)
                    Box(modifier = Modifier.height(4.dp))
                }
            }
        is RunleafActivityCardState.Live -> {
            val animationsOn = rememberActivityAnimationsOn()
            val now by rememberActivityClock(ticking = true)
            Column(modifier = cardModifier) {
                Header(
                    elapsed = SessionChatChildSessionElapsed.format(state.elapsedStartMs, now),
                    shimmer = animationsOn,
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall.ownDirectionLabel(),
                    color = openCodeColor("text-base"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = ActivityCardPaddingHorizontal, end = ActivityCardPaddingHorizontal, bottom = 8.dp),
                )
                if (agents.isNotEmpty()) {
                    AgentSection(agents = agents, nowMs = now, onAgentTap = onAgentTap)
                }
                FooterBand(current = current, idleText = idleText, nowMs = now, animate = animationsOn, onTap = onOpen)
            }
        }
    }
}

/** Settled step count: `1 step`, `3 steps`. */
@Composable
fun openCodeActivityStepCount(count: Int): String = pluralStringResource(R.plurals.component_activity_card_step_count, count, count)

/** Section label: `Agent`, or `N agents` past one. */
@Composable
fun openCodeActivityAgentSectionLabel(count: Int): String =
    if (count == 1) {
        stringResource(R.string.component_activity_card_agent)
    } else {
        pluralStringResource(R.plurals.component_activity_card_agent_count, count, count)
    }

@Composable
private fun Header(
    elapsed: String?,
    shimmer: Boolean,
) {
    val working = stringResource(R.string.component_activity_card_working)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription = listOfNotNull(working, elapsed).joinToString(", ")
                }.padding(start = ActivityCardPaddingHorizontal, end = ActivityCardPaddingHorizontal, top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RunleafActivityWorkingLabel(
            text = working,
            shimmer = shimmer,
            style = MaterialTheme.typography.bodyMedium,
            emphasis = RunleafActivityEmphasis.Card,
        )
        Box(modifier = Modifier.weight(1f))
        if (elapsed != null) {
            Text(text = elapsed, style = activityMonoCaption(), color = openCodeColor("text-base"), maxLines = 1)
        }
    }
}

@Composable
private fun AgentSection(
    agents: List<RunleafActivityAgentRow>,
    nowMs: Long,
    onAgentTap: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = ActivityCardPaddingHorizontal)) {
        ActivityHairline()
        RunleafActivitySectionLabel(
            text = openCodeActivityAgentSectionLabel(agents.size),
            emphasis = RunleafActivityEmphasis.Card,
            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
        )
        agents.forEachIndexed { index, agent ->
            key(agent.id) {
                if (index > 0) ActivityHairline()
                AgentRow(agent = agent, nowMs = nowMs, onTap = { onAgentTap(agent.id) })
            }
        }
    }
}

@Composable
private fun AgentRow(
    agent: RunleafActivityAgentRow,
    nowMs: Long,
    onTap: () -> Unit,
) {
    val elapsed = SessionChatChildSessionElapsed.format(agent.startedAtMs, nowMs)
    val tint = openCodeColor("info")
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                // The press surface bleeds past the content on both sides so the rounded
                // ripple has breathing room around the tile and chevron, while the content
                // itself stays aligned with the header text.
                .bleedHorizontally(ActivityAgentRowBleed)
                .clip(RoundedCornerShape(RunleafRadius.small))
                .openCodeFocusRing(RoundedCornerShape(RunleafRadius.small))
                .clickable(onClick = onTap)
                .semantics(mergeDescendants = true) {
                    contentDescription = listOfNotNull(agent.agentName, agent.action, elapsed).joinToString(", ")
                    role = Role.Button
                }.heightIn(min = ActivityAgentRowMinHeight)
                .padding(horizontal = ActivityAgentRowBleed, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(ActivitySpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RunleafActivityAgentTile(agentName = agent.agentName)
        Text(
            text = agent.agentName,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            maxLines = 1,
        )
        Text(
            text = agent.action,
            style = MaterialTheme.typography.bodyMedium.ownDirectionLabel(),
            color = openCodeColor("text-base"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (elapsed != null) {
            Text(text = elapsed, style = activityMonoCaption(), color = openCodeColor("text-base"), maxLines = 1)
        }
        ActivityChevron(placement = ActivityChevronPlacement.Card)
    }
}

@Composable
private fun FooterBand(
    current: RunleafActivityCurrentRow?,
    idleText: String?,
    nowMs: Long,
    animate: Boolean,
    onTap: () -> Unit,
) {
    val running = current?.takeIf { it.running }
    val elapsed = running?.let { SessionChatChildSessionElapsed.format(it.startedAtMs, nowMs) }
    val label =
        if (current != null) {
            listOfNotNull(
                current.title,
                running?.extraRunning?.takeIf { it > 0 }?.let {
                    pluralStringResource(R.plurals.component_activity_card_more_running, it, it)
                },
                elapsed,
            ).joinToString(", ")
        } else {
            idleText.orEmpty()
        }
    val opensActivity = stringResource(R.string.component_activity_card_opens_activity, label)
    val divider = openCodeColor("border-weak-base")
    Box(
        modifier =
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .background(openCodeColor("surface-base-hover"))
                // Drawn inside the band's height, so the divider adds no layout.
                .drawBehind {
                    drawRect(color = divider, size = Size(size.width, 1.dp.toPx()))
                }.openCodeFocusRing()
                .clickable(onClick = onTap)
                .semantics(mergeDescendants = true) {
                    contentDescription = opensActivity
                    role = Role.Button
                },
    ) {
        val content = FooterContent(current = current, idleText = idleText)
        if (animate) {
            // A new tool, a tool turning settled, or new idle text crossfades; `+N` and elapsed change in place.
            AnimatedContent(
                targetState = content,
                contentKey = { it.key },
                transitionSpec = { fadeIn(tween(FOOTER_FADE_MS)) togetherWith fadeOut(tween(FOOTER_FADE_MS)) },
                label = "activity footer",
            ) { shown -> FooterRow(shown, nowMs) }
        } else {
            FooterRow(content, nowMs)
        }
    }
}

private const val FOOTER_FADE_MS = 200

private data class FooterContent(
    val current: RunleafActivityCurrentRow?,
    val idleText: String?,
) {
    val key: String
        get() =
            if (current != null) {
                "tool:${current.stepId ?: current.title}:${current.running}"
            } else {
                "idle:${idleText.orEmpty()}"
            }
}

@Composable
private fun FooterRow(
    content: FooterContent,
    nowMs: Long,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = ActivityTapRowMinHeight)
                .padding(start = ActivityCardPaddingHorizontal, end = ActivityCardPaddingHorizontal, top = 12.dp, bottom = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(ActivitySpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val current = content.current
        if (current != null) {
            CurrentTool(current, nowMs)
        } else {
            Text(
                text = content.idleText.orEmpty(),
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = openCodeColor("text-base"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        ActivityChevron(placement = ActivityChevronPlacement.CardFooter)
    }
}

/** Running: icon, running title, `+N`, elapsed. Settled: icon and settled title only. */
@Composable
private fun RowScope.CurrentTool(
    current: RunleafActivityCurrentRow,
    nowMs: Long,
) {
    Icon(
        imageVector = current.icon.vector(),
        contentDescription = null,
        modifier = Modifier.size(ActivityIconSize),
        tint = openCodeColor("text-base"),
    )
    // Tool text quotes server content (`Searching "branchPill"`), so it takes its own direction.
    Text(
        text = current.title,
        style = MaterialTheme.typography.bodyMedium.ownDirectionLabel(),
        color = openCodeColor("text-strong"),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
    if (!current.running) return
    if (current.extraRunning > 0) {
        Text(
            text = "+${current.extraRunning}",
            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
            color = openCodeColor("text-base"),
            maxLines = 1,
        )
    }
    val elapsed = SessionChatChildSessionElapsed.format(current.startedAtMs, nowMs)
    if (elapsed != null) {
        Text(text = elapsed, style = activityMonoCaption(), color = openCodeColor("text-base"), maxLines = 1)
    }
}

@Composable
private fun SettledLine(
    state: RunleafActivityCardState.Settled,
    names: String,
    onTap: () -> Unit,
    modifier: Modifier,
) {
    val stepCount = openCodeActivityStepCount(state.stepCount)
    val label = listOf(stepCount, names).filter { it.isNotEmpty() }.joinToString(" · ")
    val description =
        stringResource(R.string.component_activity_card_opens_activity, "$label, ${state.worstStatus.spoken()}")
    val countNumber = state.stepCount.toString()
    val countStart = stepCount.indexOf(countNumber).takeIf { it >= 0 }
    Row(
        modifier =
            modifier
                .openCodeFocusRing(RoundedCornerShape(RunleafRadius.small))
                .clickable(onClick = onTap)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    role = Role.Button
                }.heightIn(min = ActivityTapRowMinHeight)
                .padding(horizontal = ActivityCardPaddingHorizontal, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(ActivitySpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RunleafActivityStatusDot(status = state.worstStatus, pulses = false, emphasis = RunleafActivityEmphasis.Card)
        Text(
            text =
                buildAnnotatedString {
                    // The count is bold inside the localised "N steps".
                    withStyle(SpanStyle(color = openCodeColor("text-strong"))) {
                        if (countStart == null) {
                            append(stepCount)
                        } else {
                            append(stepCount.substring(0, countStart))
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(countNumber) }
                            append(stepCount.substring(countStart + countNumber.length))
                        }
                    }
                    if (names.isNotEmpty()) {
                        withStyle(SpanStyle(color = openCodeColor("text-base"))) { append(" · $names") }
                    }
                },
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ActivityChevron(placement = ActivityChevronPlacement.Card)
    }
}

// Pieces shared with RunleafActivitySheet.

/**
 * How strongly a piece shared by the card and the activity sheet reads. The Activity Card sits
 * among message text and uses the stronger tones; the sheet keeps the quieter ones.
 */
internal enum class RunleafActivityEmphasis { Standard, Card }

internal enum class ActivityChevronPlacement { Sheet, Card, CardFooter }

/** `Working` with the running text shimmer; static text-base with animations off. */
@Composable
internal fun RunleafActivityWorkingLabel(
    text: String,
    shimmer: Boolean,
    style: TextStyle,
    emphasis: RunleafActivityEmphasis = RunleafActivityEmphasis.Standard,
) {
    val semiBold = style.copy(fontWeight = FontWeight.SemiBold)
    if (shimmer) {
        val phase = rememberRunningPhase()
        val highlight = if (emphasis == RunleafActivityEmphasis.Card) "text-strong" else "warning"
        Text(text = text, style = semiBold.copy(brush = runningShimmerBrush(phase.value, highlight)), maxLines = 1)
    } else {
        Text(text = text, style = semiBold, color = openCodeColor("text-base"), maxLines = 1)
    }
}

/** Uppercase, tracked, weakest tone: `AGENT`, `STEPS`. */
@Composable
internal fun RunleafActivitySectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    emphasis: RunleafActivityEmphasis = RunleafActivityEmphasis.Standard,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, letterSpacing = 0.08.em),
        color = openCodeColor(if (emphasis == RunleafActivityEmphasis.Card) "text-base" else "text-weak"),
        maxLines = 1,
        modifier = modifier,
    )
}

/** 20pt rounded tile with the agent's first letter, in the agent tint. */
@Composable
internal fun RunleafActivityAgentTile(agentName: String) {
    val tint = openCodeColor("info")
    val shape = RoundedCornerShape(ActivityAgentTileRadius)
    Box(
        modifier =
            Modifier
                .size(ActivityAgentTileSize)
                .clip(shape)
                .background(tint.copy(alpha = ACTIVITY_AGENT_TILE_ALPHA))
                .border(1.dp, tint.copy(alpha = ACTIVITY_AGENT_BORDER_ALPHA), shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = SessionChatChildSessionElapsed.letter(agentName),
            color = tint,
            maxLines = 1,
            textAlign = TextAlign.Center,
            // Material body styles carry a tall line height and font padding that push a
            // single glyph below the tile's centre; pin both so the letter sits centred.
            style =
                TextStyle(
                    fontSize = 11.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle =
                        LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both,
                        ),
                ),
        )
    }
}

/** 8pt dot: success, error, neutral for interrupted, warning in flight (pulsing when [pulses]). */
@Composable
internal fun RunleafActivityStatusDot(
    status: RunleafActivityStatus,
    pulses: Boolean,
    size: Dp = ActivityDotSize,
    emphasis: RunleafActivityEmphasis = RunleafActivityEmphasis.Standard,
) {
    when (status) {
        RunleafActivityStatus.Pending, RunleafActivityStatus.Running ->
            RunleafPulsingDot(color = openCodeColor("warning"), size = size, animated = pulses)
        else -> {
            val color =
                when (status) {
                    RunleafActivityStatus.Failed -> openCodeColor("error")
                    RunleafActivityStatus.Interrupted ->
                        openCodeColor(if (emphasis == RunleafActivityEmphasis.Card) "text-weak" else "text-weaker")
                    else -> openCodeColor("success")
                }
            Box(modifier = Modifier.size(size).background(color, CircleShape))
        }
    }
}

@Composable
internal fun ActivityHairline(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(1.dp).background(openCodeColor("border-weak-base")))
}

@Composable
internal fun ActivityChevron(placement: ActivityChevronPlacement = ActivityChevronPlacement.Sheet) {
    Icon(
        imageVector = RunleafIcons.ChevronRight,
        contentDescription = null,
        modifier = Modifier.size(ActivityChevronSize),
        tint =
            openCodeColor(
                when (placement) {
                    ActivityChevronPlacement.Sheet -> "text-weaker"
                    ActivityChevronPlacement.Card -> "icon-base"
                    ActivityChevronPlacement.CardFooter -> "text-base"
                },
            ),
    )
}

@Composable
internal fun activityMonoCaption() = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp)

/** False with the system animator scale at 0 (Remove animations). */
@Composable
internal fun rememberActivityAnimationsOn(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
}

/** One clock per card or sheet, so every elapsed label on it ticks together. */
@Composable
internal fun rememberActivityClock(ticking: Boolean): State<Long> =
    produceState(initialValue = System.currentTimeMillis(), ticking) {
        value = System.currentTimeMillis()
        if (!ticking) return@produceState
        while (true) {
            delay(1_000)
            value = System.currentTimeMillis()
        }
    }

internal fun RunleafActivityIcon.vector(): ImageVector =
    when (this) {
        RunleafActivityIcon.Read -> RunleafIcons.Description
        RunleafActivityIcon.Search -> RunleafIcons.Search
        RunleafActivityIcon.Edit -> RunleafIcons.Edit
        RunleafActivityIcon.Command -> RunleafIcons.Terminal
        RunleafActivityIcon.Fetch -> RunleafIcons.Cloud
        RunleafActivityIcon.Agent -> RunleafIcons.Agent
        RunleafActivityIcon.Thought -> RunleafIcons.Architecture
        RunleafActivityIcon.Skill -> RunleafIcons.List
    }

@Composable
internal fun RunleafActivityStatus.spoken(): String =
    stringResource(
        when (this) {
            RunleafActivityStatus.Pending -> R.string.component_activity_status_pending
            RunleafActivityStatus.Running -> R.string.component_activity_status_running
            RunleafActivityStatus.Completed -> R.string.component_activity_status_completed
            RunleafActivityStatus.Failed -> R.string.component_activity_status_failed
            RunleafActivityStatus.Interrupted -> R.string.component_activity_status_stopped
        },
    )


/** Gallery and preview samples for the states the contract lists. */
object RunleafActivityCardSamples {
    const val LIVE_SUMMARY = "6 steps · 3 reads · 1 search · 1 agent · 1 edit"

    fun twoAgents(nowMs: Long): List<RunleafActivityAgentRow> =
        listOf(
            RunleafActivityAgentRow(id = "c1", agentName = "Explore", action = "Searching \"branchPill\"", startedAtMs = nowMs - 64_000),
            RunleafActivityAgentRow(id = "c2", agentName = "Review", action = "Reading SessionHeader.kt", startedAtMs = nowMs - 21_000),
        )

    fun oneTool(nowMs: Long): RunleafActivityCurrentRow =
        RunleafActivityCurrentRow(
            icon = RunleafActivityIcon.Command,
            title = "Running ./gradlew :app:testDebugUnitTest",
            extraRunning = 0,
            startedAtMs = nowMs - 12_000,
        )

    fun editPlusOne(nowMs: Long): RunleafActivityCurrentRow =
        RunleafActivityCurrentRow(
            icon = RunleafActivityIcon.Edit,
            title = "Editing SessionChatRepoStrip.kt",
            extraRunning = 1,
            startedAtMs = nowMs - 3_000,
        )

    /** A tool that just finished, held in the band in its settled form. */
    val justFinished: RunleafActivityCurrentRow =
        RunleafActivityCurrentRow(
            icon = RunleafActivityIcon.Search,
            title = "Searched \"branchPill\"",
            extraRunning = 0,
            startedAtMs = null,
            running = false,
        )

    const val SETTLED_NAMES = "Read, Grep, Edit, Agent"
    const val SETTLED_AGENT_NAMES = "Agent, Read, Thought"

    /** Settled children: the first shows its result line, the second only its description. */
    val settledAgents: List<RunleafActivityAgentRow> =
        listOf(
            RunleafActivityAgentRow(id = "c1", agentName = "Explore", action = "Found 3 call sites of branchPill", startedAtMs = null),
            RunleafActivityAgentRow(id = "c2", agentName = "Review", action = "Review the session header", startedAtMs = null),
        )
    const val SETTLED_FAILED_NAMES = "Read, Grep, Edit, Shell, Agent"
}

@Preview(showBackground = true, name = "Activity Card Light")
@Composable
private fun RunleafActivityCardPreviewLight() {
    RunleafTheme(darkTheme = false) { ActivityCardPreviewColumn() }
}

@Preview(showBackground = true, name = "Activity Card Dark")
@Composable
private fun RunleafActivityCardPreviewDark() {
    RunleafTheme(darkTheme = true) { ActivityCardPreviewColumn() }
}

@Composable
private fun ActivityCardPreviewColumn() {
    val now = System.currentTimeMillis()
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RunleafActivityCard(
            state = RunleafActivityCardState.Live(elapsedStartMs = now - 64_000),
            summary = RunleafActivityCardSamples.LIVE_SUMMARY,
            agents = RunleafActivityCardSamples.twoAgents(now),
            current = RunleafActivityCardSamples.editPlusOne(now),
            idleText = null,
            onAgentTap = {},
            onOpen = {},
        )
        RunleafActivityCard(
            state = RunleafActivityCardState.Settled(worstStatus = RunleafActivityStatus.Failed, stepCount = 7),
            summary = RunleafActivityCardSamples.SETTLED_FAILED_NAMES,
            agents = emptyList(),
            current = null,
            idleText = null,
            onAgentTap = {},
            onOpen = {},
        )
        RunleafActivityCard(
            state = RunleafActivityCardState.Settled(worstStatus = RunleafActivityStatus.Completed, stepCount = 4),
            summary = RunleafActivityCardSamples.SETTLED_AGENT_NAMES,
            agents = RunleafActivityCardSamples.settledAgents,
            current = null,
            idleText = null,
            onAgentTap = {},
            onOpen = {},
        )
    }
}
