package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.resolve

/** "Thinking" while a thought is streaming, or "Thought · Ns" once it settles. */
@Composable
fun RunleafReasoningRow(
    state: RunleafChatActivityState,
    modifier: Modifier = Modifier,
    durationLabel: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val label = reasoningLabel(state, durationLabel).resolve()
    val collapsed = state == RunleafChatActivityState.Collapsed
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (collapsed) Modifier.height(0.dp) else Modifier)
                .clipToBounds()
                .padding(
                    start = 4.dp,
                    top = if (collapsed) 0.dp else 12.dp,
                    bottom = if (collapsed) 0.dp else 8.dp,
                )
                .then(
                    when {
                        collapsed -> Modifier.semantics { hideFromAccessibility() }
                        onClick != null ->
                            Modifier
                                .openCodeFocusRing(RunleafSmallShape)
                                .clickable(role = Role.Button, onClick = onClick)
                                .semantics { contentDescription = label }
                        else -> Modifier.semantics { contentDescription = label }
                    },
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (state) {
            RunleafChatActivityState.Working -> RunleafPulsingDot()
            RunleafChatActivityState.Idle ->
                Icon(
                    imageVector = RunleafIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp),
                )
            RunleafChatActivityState.Collapsed, RunleafChatActivityState.Expanded -> Unit
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

internal fun reasoningLabel(
    state: RunleafChatActivityState,
    durationLabel: String?,
): UiText =
    when (state) {
        RunleafChatActivityState.Working -> UiText.resource(R.string.component_thinking)
        RunleafChatActivityState.Expanded ->
            if (durationLabel.isNullOrBlank()) {
                UiText.resource(R.string.tool_title_thought)
            } else {
                UiText.resource(R.string.component_reasoning_row_thought_duration, UiText.verbatim(durationLabel))
            }
        RunleafChatActivityState.Idle, RunleafChatActivityState.Collapsed -> UiText.resource(R.string.tool_title_thought)
    }
