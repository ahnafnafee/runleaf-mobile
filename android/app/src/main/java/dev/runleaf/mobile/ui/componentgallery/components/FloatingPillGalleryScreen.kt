package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafFloatingPill
import dev.runleaf.mobile.ui.components.RunleafFloatingPillLayout
import dev.runleaf.mobile.ui.components.RunleafFloatingPillState
import dev.runleaf.mobile.ui.components.RunleafTurnStatusAttentionMark
import dev.runleaf.mobile.ui.components.RunleafTurnStatusPill
import dev.runleaf.mobile.ui.components.RunleafTurnStatusPillPhase
import dev.runleaf.mobile.ui.icons.RunleafIcons

internal val floatingPillGalleryLayouts =
    listOf(
        "Icon + label" to RunleafFloatingPillLayout.IconLabel(RunleafIcons.CallSplit, "+128 −14"),
        "Icon only" to RunleafFloatingPillLayout.IconOnly(RunleafIcons.ArrowDownward, "Scroll to end"),
        "Live counter" to RunleafFloatingPillLayout.Counter("1 subagent · 2 shells"),
        "Live counter, waiting item" to RunleafFloatingPillLayout.Counter("general needs input · 2 running", waiting = true),
        "Label + close" to RunleafFloatingPillLayout.Closable("Request failed"),
        "Icon + label + close" to RunleafFloatingPillLayout.Closable("Try dictation", RunleafIcons.Mic),
        "Label only" to RunleafFloatingPillLayout.Label("+3"),
        "Progress ring" to RunleafFloatingPillLayout.Progress("Speech model 42%", 0.42f),
    )

@Composable
fun FloatingPillGalleryScreen(modifier: Modifier = Modifier) {
    var log by remember { mutableStateOf("Tap a pill") }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(
            text =
                "Every layout in every state, then compact. Needs attention adds an amber ring; a waiting counter swaps its " +
                    "working dots for a pulsing dot; done shows a check.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        floatingPillGalleryLayouts.forEach { (title, layout) ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                RunleafFloatingPillState.entries.forEach { state ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(state.spokenName),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(104.dp),
                        )
                        RunleafFloatingPill(
                            layout = layout,
                            state = state,
                            onClick = { log = "Tapped ${layout.label}, ${state.name}" },
                            onClose = { log = "Dismissed ${layout.label}" },
                        )
                    }
                }
            }
        }
        var turnDone by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "Turn status", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "One pill: the working dots fade into the check, full and round.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val turnPhase = if (turnDone) RunleafTurnStatusPillPhase.Done else RunleafTurnStatusPillPhase.Working("Working")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunleafTurnStatusPill(phase = turnPhase)
                RunleafTurnStatusPill(phase = turnPhase, compact = true)
            }
            RunleafChoiceBadge(label = "Done", selected = turnDone, onClick = { turnDone = !turnDone })
            RunleafTurnStatusPill(phase = RunleafTurnStatusPillPhase.Working("Compacting…"))
            RunleafTurnStatusPill(phase = RunleafTurnStatusPillPhase.Working("Sending 40%"))
            RunleafTurnStatusPill(
                phase = RunleafTurnStatusPillPhase.Attention("Waiting for you", RunleafTurnStatusAttentionMark.PulsingDot),
            )
            RunleafTurnStatusPill(
                phase = RunleafTurnStatusPillPhase.Attention("general needs input", RunleafTurnStatusAttentionMark.PulsingDot),
                onClick = { log = "Tapped general needs input" },
            )
            RunleafTurnStatusPill(
                phase = RunleafTurnStatusPillPhase.Attention("Review permission", RunleafTurnStatusAttentionMark.Reopen),
                onClick = { log = "Tapped Review permission" },
            )
            RunleafTurnStatusPill(
                phase = RunleafTurnStatusPillPhase.Attention("Answer question", RunleafTurnStatusAttentionMark.Reopen),
                onClick = { log = "Tapped Answer question" },
            )
            RunleafTurnStatusPill(
                phase = RunleafTurnStatusPillPhase.Failed("Request failed"),
                onClick = { log = "Tapped Request failed" },
                onClose = { log = "Dismissed Request failed" },
            )
        }
        var folded by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "Fold to compact", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "One pill folds its width to the round mark and back; the label and ✕ fold away, nothing cross-fades.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            RunleafChoiceBadge(label = "Compact", selected = folded, onClick = { folded = !folded })
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunleafFloatingPill(
                    layout = RunleafFloatingPillLayout.Closable("Request failed"),
                    state = RunleafFloatingPillState.Error,
                    compact = folded,
                    badgeCount = if (folded) 3 else 0,
                    onClick = { log = "Tapped Request failed" },
                    onClose = { log = "Dismissed Request failed" },
                )
                RunleafFloatingPill(
                    layout = RunleafFloatingPillLayout.Counter("Syncing"),
                    state = RunleafFloatingPillState.Live,
                    compact = folded,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "Compact (keyboard up)", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Each layout above, left to right, shrunk to its mark. Layouts without one show a dot in the state's colour.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            RunleafFloatingPillState.entries.forEach { state ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(state.spokenName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(96.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        floatingPillGalleryLayouts.forEach { (_, layout) ->
                            RunleafFloatingPill(
                                layout = layout,
                                state = state,
                                compact = true,
                                onClick = { log = "Tapped compact ${layout.label}, ${state.name}" },
                            )
                        }
                    }
                }
            }
        }
        Text(text = log, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
