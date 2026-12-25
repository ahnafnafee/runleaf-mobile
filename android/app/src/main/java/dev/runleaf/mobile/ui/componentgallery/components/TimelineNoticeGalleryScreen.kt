package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafTimelineNotice
import dev.runleaf.mobile.ui.components.RunleafTimelineNoticeState
import dev.runleaf.mobile.ui.components.RunleafTimelineNoticeVariant

private const val GALLERY_MOVE_PATH = "/Users/dev/Projects/opencode-mobile/.claude/worktrees/feature-702-v2-timeline-notices"

@Composable
fun TimelineNoticeGalleryScreen(modifier: Modifier = Modifier) {
    var moveExpanded by rememberSaveable { mutableStateOf(false) }
    var instructionsExpanded by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Variants", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Quiet line where a session change happened. Tap a row with a value to expand it in place.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RunleafTimelineNotice(
            label = "Moved to",
            value = GALLERY_MOVE_PATH,
            variant = RunleafTimelineNoticeVariant.Move,
            state = if (moveExpanded) RunleafTimelineNoticeState.Expanded else RunleafTimelineNoticeState.Collapsed,
            onToggle = { moveExpanded = !moveExpanded },
        )
        RunleafTimelineNotice(label = "Agent changed", value = "Build → Plan", onToggle = {})
        RunleafTimelineNotice(label = "Switched to", value = "Claude Opus 5.5", onToggle = {})
        RunleafTimelineNotice(label = "Switched variant to", value = "high", onToggle = {})
        RunleafTimelineNotice(label = "Switched variant to Default")
        RunleafTimelineNotice(
            label = "Instructions updated",
            value = "AGENTS.md, CLAUDE.md, packages/app/AGENTS.md, docs/STYLE.md",
            state = if (instructionsExpanded) RunleafTimelineNoticeState.Expanded else RunleafTimelineNoticeState.Collapsed,
            onToggle = { instructionsExpanded = !instructionsExpanded },
        )
        RunleafTimelineNotice(label = "Continuing after restart")
        Text(text = "Expanded", style = MaterialTheme.typography.titleMedium)
        RunleafTimelineNotice(
            label = "Moved to",
            value = GALLERY_MOVE_PATH,
            variant = RunleafTimelineNoticeVariant.Move,
            state = RunleafTimelineNoticeState.Expanded,
            onToggle = {},
        )
    }
}
