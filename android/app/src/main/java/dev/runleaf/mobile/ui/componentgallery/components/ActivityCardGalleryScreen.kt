package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafActivityCard
import dev.runleaf.mobile.ui.components.RunleafActivityCardSamples
import dev.runleaf.mobile.ui.components.RunleafActivityCardState
import dev.runleaf.mobile.ui.components.RunleafActivitySheet
import dev.runleaf.mobile.ui.components.RunleafActivitySheetSamples
import dev.runleaf.mobile.ui.components.RunleafActivityStatus

@Composable
fun ActivityCardGalleryScreen(modifier: Modifier = Modifier) {
    val nowMs = remember { System.currentTimeMillis() }
    var sheetLive by remember { mutableStateOf<Boolean?>(null) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        GallerySample("Live, one running tool (tap the band for the sheet)") {
            RunleafActivityCard(
                state = RunleafActivityCardState.Live(elapsedStartMs = nowMs - 12_000),
                summary = "1 step · 1 command",
                agents = emptyList(),
                current = RunleafActivityCardSamples.oneTool(nowMs),
                idleText = null,
                onAgentTap = {},
                onOpen = { sheetLive = true },
            )
        }
        GallerySample("Live, two agents and +1") {
            RunleafActivityCard(
                state = RunleafActivityCardState.Live(elapsedStartMs = nowMs - 64_000),
                summary = RunleafActivityCardSamples.LIVE_SUMMARY,
                agents = RunleafActivityCardSamples.twoAgents(nowMs),
                current = RunleafActivityCardSamples.editPlusOne(nowMs),
                idleText = null,
                onAgentTap = {},
                onOpen = { sheetLive = true },
            )
        }
        GallerySample("Live, last tool just finished") {
            RunleafActivityCard(
                state = RunleafActivityCardState.Live(elapsedStartMs = nowMs - 9_000),
                summary = "3 steps · 2 reads · 1 search",
                agents = emptyList(),
                current = RunleafActivityCardSamples.justFinished,
                idleText = null,
                onAgentTap = {},
                onOpen = { sheetLive = true },
            )
        }
        GallerySample("Live, waiting for agents") {
            RunleafActivityCard(
                state = RunleafActivityCardState.Live(elapsedStartMs = nowMs - 40_000),
                summary = "4 steps · 2 reads · 2 agents",
                agents = RunleafActivityCardSamples.twoAgents(nowMs),
                current = null,
                idleText = "Waiting for agents",
                onAgentTap = {},
                onOpen = { sheetLive = true },
            )
        }
        GallerySample("Settled, completed (tap for the settled sheet)") {
            RunleafActivityCard(
                state = RunleafActivityCardState.Settled(worstStatus = RunleafActivityStatus.Completed, stepCount = 6),
                summary = RunleafActivityCardSamples.SETTLED_NAMES,
                agents = emptyList(),
                current = null,
                idleText = null,
                onAgentTap = {},
                onOpen = { sheetLive = false },
            )
        }
        GallerySample("Settled with a failure") {
            RunleafActivityCard(
                state = RunleafActivityCardState.Settled(worstStatus = RunleafActivityStatus.Failed, stepCount = 7),
                summary = RunleafActivityCardSamples.SETTLED_FAILED_NAMES,
                agents = emptyList(),
                current = null,
                idleText = null,
                onAgentTap = {},
                onOpen = { sheetLive = false },
            )
        }
        GallerySample("Settled with agents") {
            RunleafActivityCard(
                state = RunleafActivityCardState.Settled(worstStatus = RunleafActivityStatus.Completed, stepCount = 4),
                summary = RunleafActivityCardSamples.SETTLED_AGENT_NAMES,
                agents = RunleafActivityCardSamples.settledAgents,
                current = null,
                idleText = null,
                onAgentTap = {},
                onOpen = { sheetLive = false },
            )
        }
    }
    RunleafActivitySheet(
        visible = sheetLive != null,
        live = sheetLive == true,
        stepCount = 6,
        startedAtMs = nowMs - 64_000,
        agents = RunleafActivitySheetSamples.agents(nowMs),
        steps = RunleafActivitySheetSamples.steps(nowMs),
        onAgentTap = {},
        onStepTap = {},
        onDismissRequest = { sheetLive = null },
    )
}

@Composable
private fun GallerySample(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        content()
    }
}
