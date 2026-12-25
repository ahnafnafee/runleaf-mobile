package dev.runleaf.mobile.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.RunleafRadius
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.layout.physicalX
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.scroll.MessageListTimelineMotion
import dev.runleaf.mobile.ui.sessionchat.SessionChatChildSessionElapsed
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Status of one step on an [RunleafStepRail]; drives the dot tone. */
enum class RunleafStepRailStatus { Pending, Running, Completed, Failed }

/**
 * One row of an [RunleafStepRail], already folded by the caller. [id] is
 * the stable key the row is composed under and the value tap callbacks get.
 */
sealed class RunleafStepRailItem {
    abstract val id: String

    /**
     * A tool or thought step. [isBranch] indents a running step that runs in
     * parallel with the one above it. [interrupted] renders a failure the user
     * caused (stopped, declined) in a neutral tone.
     */
    data class Step(
        override val id: String,
        val title: String,
        val detail: String? = null,
        val status: RunleafStepRailStatus,
        val additions: Int? = null,
        val deletions: Int? = null,
        val startedAtMs: Long? = null,
        val endedAtMs: Long? = null,
        val isBranch: Boolean = false,
        val interrupted: Boolean = false,
        val tappable: Boolean = true,
    ) : RunleafStepRailItem()

    /** A child session the agent started, as a nested card on the rail. */
    data class ChildSession(
        override val id: String,
        val agent: String,
        val description: String? = null,
        val status: RunleafStepRailStatus,
        val startedAtMs: Long? = null,
        val endedAtMs: Long? = null,
        val detail: String? = null,
        val tappable: Boolean = true,
    ) : RunleafStepRailItem()

    /** Leading `N earlier steps` row; [status] is the worst folded status. */
    data class Fold(
        val count: Int,
        val status: RunleafStepRailStatus = RunleafStepRailStatus.Completed,
        override val id: String = "fold",
    ) : RunleafStepRailItem()

    /** Trailing `Thinking…` row while the agent works with nothing running. */
    data object Thinking : RunleafStepRailItem() {
        override val id: String = "thinking"
    }
}

private val StepRailDotSize = 8.dp
private val StepRailLineWidth = 1.5.dp
private val StepRailTextInset = 16.dp
private val StepRailBranchInset = 30.dp
private val StepRailBranchDotX = 18.dp
private val StepRailRowMinHeight = 36.dp
private val StepRailRowVerticalPadding = 4.dp
private val StepRailContentSpacing = 8.dp
private val StepRailChildCardPaddingHorizontal = 10.dp
private val StepRailChildCardPaddingVertical = 6.dp
private val StepRailChevronSize = 14.dp
private val StepRailDetailMaxWidth = 140.dp

/** How far a tappable row's highlight extends past its text, clear of the rail line and dot. */
private val StepRailPressBleed = 8.dp
private const val STEP_RAIL_CHILD_TINT_ALPHA = 0.08f
private const val STEP_RAIL_CHILD_BORDER_ALPHA = 0.4f

/**
 * Step rail timeline (#779): one short line per step on a vertical rail with
 * a status dot. Running steps pulse and tick an elapsed `m:ss`; a running
 * step after another running step is an indented branch; a child session is
 * a nested card. [steps] arrive folded; [thinking] appends a `Thinking…` row.
 * [isLive] lets running dots pulse (static with system animations off).
 */
@Composable
fun RunleafStepRail(
    steps: List<RunleafStepRailItem>,
    isLive: Boolean,
    thinking: Boolean,
    onStepTap: (stepId: String) -> Unit,
    onFoldTap: () -> Unit,
    onChildSessionTap: (stepId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows =
        remember(steps, thinking) {
            if (thinking && steps.none { it is RunleafStepRailItem.Thinking }) steps + RunleafStepRailItem.Thinking else steps
        }
    val context = LocalContext.current
    val animationsOn =
        remember(context) {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        }
    val pulses = isLive && animationsOn
    val tracker = remember { StepRailRowTracker() }
    val version = tracker.version
    val slots = remember(rows, animationsOn, version) { tracker.update(rows, animate = animationsOn) }
    // Drop a row once its exit has finished, so the rail's first and last rows are right again.
    LaunchedEffect(slots) {
        snapshotFlow { slots.any { it.isGone } }.first { it }
        tracker.prune()
    }
    Column(modifier = modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp)) {
        slots.forEachIndexed { index, slot ->
            val item = slot.item
            androidx.compose.runtime.key(item.id) {
                // Rows that join, leave (fold away) or branch glide instead of swapping in one frame.
                AnimatedVisibility(
                    visibleState = slot.visibility,
                    enter = fadeIn(stepRailTween()) + expandVertically(stepRailTween(), expandFrom = Alignment.Top),
                    exit = fadeOut(stepRailTween()) + shrinkVertically(stepRailTween(), shrinkTowards = Alignment.Top),
                ) {
                    val railModifier =
                        Modifier.railLine(
                            isFirst = index == 0,
                            isLast = index == slots.lastIndex,
                            branch = (item as? RunleafStepRailItem.Step)?.isBranch == true,
                            animate = animationsOn,
                        )
                    when (item) {
                        is RunleafStepRailItem.Step ->
                            StepRow(
                                item = item,
                                pulses = pulses,
                                animate = animationsOn,
                                onTap = { onStepTap(item.id) },
                                modifier = railModifier,
                            )
                        is RunleafStepRailItem.ChildSession ->
                            ChildSessionRow(item = item, pulses = pulses, onTap = { onChildSessionTap(item.id) }, modifier = railModifier)
                        is RunleafStepRailItem.Fold ->
                            FoldRow(item = item, animate = animationsOn, onTap = onFoldTap, modifier = railModifier)
                        RunleafStepRailItem.Thinking -> ThinkingRow(pulses = animationsOn, modifier = railModifier)
                    }
                }
            }
        }
    }
}

/**
 * One curve for every rail change, so a step folding away and the next arriving read as one
 * movement. Timing follows the Session Chat timeline arrival ([MessageListTimelineMotion]).
 */
private fun <T> stepRailTween() = tween<T>(MessageListTimelineMotion.ARRIVAL_DURATION_MS, easing = FastOutSlowInEasing)

private fun <T> stepRailSpec(animate: Boolean): FiniteAnimationSpec<T> = if (animate) stepRailTween() else snap()

/** A rail row on screen: shown, entering, or leaving until its exit finishes. */
private class StepRailRowSlot(
    val item: RunleafStepRailItem,
    val visibility: MutableTransitionState<Boolean>,
) {
    val isGone: Boolean get() = visibility.isIdle && !visibility.currentState
}

/**
 * Keeps rows that left the rail (a step folding away, Thinking giving way to a
 * step) where they were until their exit animation finishes, and starts rows
 * that joined hidden so they animate in. The first rows show at once, so a
 * rail scrolled back into view does not replay its entrance.
 */
private class StepRailRowTracker {
    private val states = HashMap<String, MutableTransitionState<Boolean>>()
    private var slots: List<StepRailRowSlot> = emptyList()
    private var primed = false

    /** Bumped when finished exits should be dropped. */
    var version by mutableIntStateOf(0)
        private set

    fun prune() {
        version++
    }

    fun update(
        rows: List<RunleafStepRailItem>,
        animate: Boolean,
    ): List<StepRailRowSlot> {
        val enters = animate && primed
        primed = true
        val ids = rows.mapTo(HashSet()) { it.id }
        val emitted = HashSet<String>()
        val merged = ArrayList<StepRailRowSlot>(rows.size + 2)
        var next = 0

        fun emitThrough(id: String?) {
            while (next < rows.size) {
                val row = rows[next++]
                if (emitted.add(row.id)) {
                    val state = states.getOrPut(row.id) { MutableTransitionState(!enters) }
                    state.targetState = true
                    merged += StepRailRowSlot(row, state)
                }
                if (row.id == id) return
            }
        }
        for (slot in slots) {
            val id = slot.item.id
            when {
                id in emitted -> Unit
                id in ids -> emitThrough(id)
                // Left the rail: keep it in place while it animates out.
                animate && !slot.isGone -> {
                    slot.visibility.targetState = false
                    merged += slot
                }
                else -> states.remove(id)
            }
        }
        emitThrough(null)
        slots = merged
        return merged
    }
}

/**
 * The rail segment behind one row; it starts and ends at the dot for the first
 * and last row. Its ends and the branch connector move rather than snap.
 */
@Composable
private fun Modifier.railLine(
    isFirst: Boolean,
    isLast: Boolean,
    branch: Boolean,
    animate: Boolean,
): Modifier {
    val color = openCodeColor("border-weak-base")
    val top by animateFloatAsState(if (isFirst) 0.5f else 0f, stepRailSpec(animate), label = "railTop")
    val bottom by animateFloatAsState(if (isLast) 0.5f else 1f, stepRailSpec(animate), label = "railBottom")
    val reach by animateFloatAsState(if (branch) 1f else 0f, stepRailSpec(animate), label = "railBranch")
    return drawBehind {
        // The dots sit at the start edge (mirrored by layout); drawBehind is physical.
        val x = layoutDirection.physicalX(StepRailDotSize.toPx() / 2, size.width)
        val branchX = layoutDirection.physicalX(StepRailBranchDotX.toPx(), size.width)
        val stroke = StepRailLineWidth.toPx()
        val center = size.height / 2
        val topY = size.height * top
        val bottomY = size.height * bottom
        if (bottomY > topY) drawLine(color, Offset(x, topY), Offset(x, bottomY), strokeWidth = stroke)
        if (reach > 0.01f) {
            val end = x + (branchX - x) * reach
            drawLine(color, Offset(x, center), Offset(end, center), strokeWidth = stroke)
        }
    }
}

@Composable
private fun StepRowContainer(
    label: String,
    onTap: (() -> Unit)?,
    modifier: Modifier,
    textInset: Dp = StepRailTextInset,
    dot: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = StepRailRowMinHeight)
                .semantics(mergeDescendants = true) {
                    contentDescription = label
                    if (onTap != null) role = Role.Button
                },
        contentAlignment = Alignment.CenterStart,
    ) {
        dot()
        // The press highlight is a rounded, bounded ripple that starts just before the
        // text and bleeds past it, so it never covers the rail line and dot.
        Box(
            modifier =
                Modifier
                    .padding(start = textInset)
                    .fillMaxWidth()
                    .heightIn(min = StepRailRowMinHeight)
                    .bleedHorizontally(StepRailPressBleed)
                    .clip(RoundedCornerShape(RunleafRadius.small))
                    .then(
                        if (onTap != null) {
                            Modifier.openCodeFocusRing(RoundedCornerShape(RunleafRadius.small)).clickable(onClick = onTap)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = StepRailPressBleed),
            contentAlignment = Alignment.CenterStart,
        ) {
            content()
        }
    }
}

@Composable
private fun StepRow(
    item: RunleafStepRailItem.Step,
    pulses: Boolean,
    animate: Boolean,
    onTap: () -> Unit,
    modifier: Modifier,
) {
    val running = item.status.isInFlight
    val elapsed = rememberStepRailElapsed(item.startedAtMs, item.endedAtMs, ticking = running)?.takeIf { running }
    // A branch slides out to its indent and back onto the rail when the step before it settles.
    val textInset by animateDpAsState(
        if (item.isBranch) StepRailBranchInset else StepRailTextInset,
        stepRailSpec(animate),
        label = "railTextInset",
    )
    val dotOffset by animateDpAsState(if (item.isBranch) StepRailBranchDotX else 0.dp, stepRailSpec(animate), label = "railDotOffset")
    StepRowContainer(
        label = stepRailAccessibilityLabel(item.title, item.status, item.interrupted, elapsed),
        onTap = onTap.takeIf { item.tappable },
        modifier = modifier,
        textInset = textInset,
        dot = {
            Crossfade(
                targetState = item.status to item.interrupted,
                animationSpec = stepRailSpec(animate),
                modifier = Modifier.offset(x = dotOffset),
                label = "railDot",
            ) { (status, interrupted) ->
                StepRailDot(status = status, interrupted = interrupted, pulses = pulses)
            }
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = StepRailRowVerticalPadding),
            horizontalArrangement = Arrangement.spacedBy(StepRailContentSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (running) openCodeColor("text-strong") else openCodeColor("text-weak"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!item.detail.isNullOrEmpty()) {
                    Text(
                        text = item.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = openCodeColor("text-weaker"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = StepRailDetailMaxWidth),
                    )
                }
            }
            StepTrailing(item = item, elapsed = elapsed)
        }
    }
}

@Composable
private fun StepTrailing(
    item: RunleafStepRailItem.Step,
    elapsed: String?,
) {
    val mono = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    when {
        elapsed != null -> Text(text = elapsed, style = mono, color = openCodeColor("text-weaker"), maxLines = 1)
        item.status == RunleafStepRailStatus.Failed ->
            Text(
                text =
                    stringResource(
                        if (item.interrupted) R.string.component_activity_status_stopped else R.string.component_activity_status_failed,
                    ),
                style = MaterialTheme.typography.labelSmall,
                color = if (item.interrupted) openCodeColor("text-weak") else openCodeColor("error"),
                maxLines = 1,
            )
        (item.additions ?: 0) > 0 || (item.deletions ?: 0) > 0 ->
            RunleafLeftToRightCounts {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    item.additions?.takeIf { it > 0 }?.let {
                        Text(text = "+$it", style = mono, color = openCodeColor("diff-add"), maxLines = 1)
                    }
                    item.deletions?.takeIf { it > 0 }?.let {
                        Text(text = "−$it", style = mono, color = openCodeColor("diff-delete"), maxLines = 1)
                    }
                }
            }
    }
}

@Composable
private fun ChildSessionRow(
    item: RunleafStepRailItem.ChildSession,
    pulses: Boolean,
    onTap: () -> Unit,
    modifier: Modifier,
) {
    val running = item.status.isInFlight
    val elapsed = rememberStepRailElapsed(item.startedAtMs, item.endedAtMs, ticking = running)
    val tint = openCodeColor("info")
    val shape = RoundedCornerShape(RunleafRadius.small)
    val secondLine = item.detail ?: item.description
    val agentLabel = stepRailAccessibilityLabel(item.agent, item.status, interrupted = false, elapsed = elapsed)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = StepRailRowMinHeight)
                .semantics(mergeDescendants = true) {
                    contentDescription =
                        listOfNotNull(agentLabel, secondLine).joinToString(", ")
                    if (item.tappable) role = Role.Button
                },
        contentAlignment = Alignment.CenterStart,
    ) {
        StepRailDot(status = item.status, interrupted = false, pulses = pulses)
        Column(
            modifier =
                Modifier
                    .padding(start = StepRailTextInset, top = StepRailRowVerticalPadding, bottom = StepRailRowVerticalPadding)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(tint.copy(alpha = STEP_RAIL_CHILD_TINT_ALPHA))
                    .border(BorderStroke(1.dp, tint.copy(alpha = STEP_RAIL_CHILD_BORDER_ALPHA)), shape)
                    .then(if (item.tappable) Modifier.openCodeFocusRing(shape).clickable(onClick = onTap) else Modifier)
                    .padding(horizontal = StepRailChildCardPaddingHorizontal, vertical = StepRailChildCardPaddingVertical),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(StepRailContentSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.agent.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (item.status == RunleafStepRailStatus.Failed) openCodeColor("error") else tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (elapsed != null) {
                    Text(
                        text = elapsed,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                        color = openCodeColor("text-weaker"),
                        maxLines = 1,
                    )
                }
                if (item.tappable) {
                    Icon(
                        imageVector = RunleafIcons.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(StepRailChevronSize),
                        tint = openCodeColor("icon-base"),
                    )
                }
            }
            if (!secondLine.isNullOrEmpty()) {
                Text(
                    text = secondLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = openCodeColor("text-weak"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FoldRow(
    item: RunleafStepRailItem.Fold,
    animate: Boolean,
    onTap: () -> Unit,
    modifier: Modifier,
) {
    val label = pluralStringResource(R.plurals.component_step_rail_earlier_steps, item.count, item.count)
    StepRowContainer(
        label = stringResource(R.string.component_step_rail_expands, label),
        onTap = onTap,
        modifier = modifier,
        dot = {
            Box(
                modifier =
                    Modifier
                        .size(StepRailDotSize)
                        .background(
                            if (item.status == RunleafStepRailStatus.Failed) {
                                openCodeColor("error")
                            } else {
                                openCodeColor("text-weaker")
                            },
                            CircleShape,
                        ),
            )
        },
    ) {
        Row(
            modifier = Modifier.padding(vertical = StepRailRowVerticalPadding),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The count rolls as a step folds in.
            AnimatedContent(
                targetState = label,
                transitionSpec = {
                    if (animate) {
                        (fadeIn(stepRailTween()) + slideInVertically(stepRailTween()) { it / 2 })
                            .togetherWith(fadeOut(stepRailTween()) + slideOutVertically(stepRailTween()) { -it / 2 })
                    } else {
                        EnterTransition.None togetherWith ExitTransition.None
                    }
                },
                label = "railFoldCount",
            ) { text ->
                Text(text = text, style = MaterialTheme.typography.bodyMedium, color = openCodeColor("text-weaker"), maxLines = 1)
            }
            Icon(
                imageVector = RunleafIcons.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(StepRailChevronSize),
                tint = openCodeColor("text-weaker"),
            )
        }
    }
}

@Composable
private fun ThinkingRow(
    pulses: Boolean,
    modifier: Modifier,
) {
    StepRowContainer(
        label = stringResource(R.string.component_thinking),
        onTap = null,
        modifier = modifier,
        dot = { RunleafPulsingDot(color = openCodeColor("warning"), size = StepRailDotSize, animated = pulses) },
    ) {
        Text(
            text = stringResource(R.string.component_thinking_ellipsis),
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
            color = openCodeColor("text-weak"),
            maxLines = 1,
            modifier = Modifier.padding(vertical = StepRailRowVerticalPadding),
        )
    }
}

@Composable
private fun StepRailDot(
    status: RunleafStepRailStatus,
    interrupted: Boolean,
    pulses: Boolean,
    modifier: Modifier = Modifier,
) {
    when (status) {
        RunleafStepRailStatus.Running ->
            RunleafPulsingDot(modifier = modifier, color = openCodeColor("warning"), size = StepRailDotSize, animated = pulses)
        RunleafStepRailStatus.Pending -> {
            val color = openCodeColor("text-weaker")
            Canvas(modifier = modifier.size(StepRailDotSize)) {
                val stroke = 1.dp.toPx()
                drawCircle(
                    color = color,
                    radius = (size.minDimension - stroke) / 2,
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 1.5.dp.toPx()))),
                )
            }
        }
        RunleafStepRailStatus.Completed, RunleafStepRailStatus.Failed -> {
            val color: Color =
                when {
                    status == RunleafStepRailStatus.Completed -> openCodeColor("success")
                    interrupted -> openCodeColor("text-weak")
                    else -> openCodeColor("error")
                }
            Box(modifier = modifier.size(StepRailDotSize).background(color, CircleShape))
        }
    }
}

private val RunleafStepRailStatus.isInFlight: Boolean
    get() = this == RunleafStepRailStatus.Pending || this == RunleafStepRailStatus.Running

/** `m:ss` that ticks each second while [ticking]; a settled span when both ends are known. */
@Composable
private fun rememberStepRailElapsed(
    startedAtMs: Long?,
    endedAtMs: Long?,
    ticking: Boolean,
): String? {
    val now by produceState(initialValue = System.currentTimeMillis(), startedAtMs, ticking) {
        if (startedAtMs == null || !ticking) return@produceState
        while (true) {
            value = System.currentTimeMillis()
            delay(1_000)
        }
    }
    return when {
        startedAtMs == null -> null
        ticking -> SessionChatChildSessionElapsed.format(startedAtMs, now)
        endedAtMs != null -> SessionChatChildSessionElapsed.format(startedAtMs, endedAtMs)
        else -> null
    }
}

@Composable
internal fun stepRailAccessibilityLabel(
    title: String,
    status: RunleafStepRailStatus,
    interrupted: Boolean,
    elapsed: String?,
): String {
    val state =
        stringResource(
            when {
                status == RunleafStepRailStatus.Failed && interrupted -> R.string.component_activity_status_stopped
                status == RunleafStepRailStatus.Failed -> R.string.component_activity_status_failed
                status == RunleafStepRailStatus.Completed -> R.string.component_activity_status_completed
                status == RunleafStepRailStatus.Pending -> R.string.component_activity_status_pending
                else -> R.string.component_activity_status_running
            },
        )
    return listOfNotNull(title, state, elapsed).joinToString(", ")
}

/** Gallery and preview samples: the four states the contract lists. */
object RunleafStepRailSamples {
    private const val NOW_OFFSET_MS = 12_000L

    fun liveOneRunning(nowMs: Long): List<RunleafStepRailItem> =
        listOf(
            RunleafStepRailItem.Step(id = "a", title = "SessionChatScreen.kt", status = RunleafStepRailStatus.Completed),
            RunleafStepRailItem.Step(id = "b", title = "branchPill", detail = "4 matches", status = RunleafStepRailStatus.Completed),
            RunleafStepRailItem.Step(
                id = "c",
                title = "Running ./gradlew :app:testDebugUnitTest",
                status = RunleafStepRailStatus.Running,
                startedAtMs = nowMs - NOW_OFFSET_MS,
            ),
        )

    fun liveParallelWithChild(nowMs: Long): List<RunleafStepRailItem> =
        listOf(
            RunleafStepRailItem.Step(id = "a", title = "Thought · 3.2s", status = RunleafStepRailStatus.Completed),
            RunleafStepRailItem.Step(
                id = "b",
                title = "Reading RunleafStepRail.kt",
                status = RunleafStepRailStatus.Running,
                startedAtMs = nowMs - 3_000,
            ),
            RunleafStepRailItem.Step(
                id = "c",
                title = "Searching statusDot",
                status = RunleafStepRailStatus.Running,
                startedAtMs = nowMs - 2_000,
                isBranch = true,
            ),
            RunleafStepRailItem.ChildSession(
                id = "d",
                agent = "explore",
                description = "Find where the branch pill is rendered",
                status = RunleafStepRailStatus.Running,
                startedAtMs = nowMs - 64_000,
                detail = "Find where the branch pill is rendered · 6 tools so far",
            ),
        )

    val foldedWithFailure: List<RunleafStepRailItem> =
        listOf(
            RunleafStepRailItem.Fold(count = 6, status = RunleafStepRailStatus.Failed),
            RunleafStepRailItem.Step(
                id = "a",
                title = "RunleafStepRail.kt",
                status = RunleafStepRailStatus.Completed,
                additions = 18,
                deletions = 4,
            ),
            RunleafStepRailItem.Step(
                id = "b",
                title = "Ran ./gradlew :app:assembleDebug",
                detail = "Exited with code 1",
                status = RunleafStepRailStatus.Failed,
            ),
            RunleafStepRailItem.Step(id = "c", title = "build.gradle.kts", status = RunleafStepRailStatus.Completed, additions = 2),
        )

    val finished: List<RunleafStepRailItem> =
        listOf(
            RunleafStepRailItem.Step(id = "a", title = "README.md", status = RunleafStepRailStatus.Completed),
            RunleafStepRailItem.Step(id = "b", title = "Ran npm test", detail = "12 passed", status = RunleafStepRailStatus.Completed),
            RunleafStepRailItem.ChildSession(
                id = "c",
                agent = "review",
                description = "Standards review of the diff",
                status = RunleafStepRailStatus.Completed,
                startedAtMs = 0L,
                endedAtMs = 84_000L,
            ),
            RunleafStepRailItem.Step(id = "d", title = "Thought · 1.4s", status = RunleafStepRailStatus.Completed),
        )
}

@Preview(showBackground = true, name = "Step Rail Light")
@Composable
private fun RunleafStepRailPreviewLight() {
    RunleafTheme(darkTheme = false) { StepRailPreviewColumn() }
}

@Preview(showBackground = true, name = "Step Rail Dark")
@Composable
private fun RunleafStepRailPreviewDark() {
    RunleafTheme(darkTheme = true) { StepRailPreviewColumn() }
}

@Composable
private fun StepRailPreviewColumn() {
    val now = System.currentTimeMillis()
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RunleafStepRail(RunleafStepRailSamples.liveOneRunning(now), isLive = true, thinking = false, {}, {}, {})
        RunleafStepRail(RunleafStepRailSamples.liveParallelWithChild(now), isLive = true, thinking = false, {}, {}, {})
        RunleafStepRail(RunleafStepRailSamples.foldedWithFailure, isLive = true, thinking = true, {}, {}, {})
        RunleafStepRail(RunleafStepRailSamples.finished, isLive = false, thinking = false, {}, {}, {})
    }
}
