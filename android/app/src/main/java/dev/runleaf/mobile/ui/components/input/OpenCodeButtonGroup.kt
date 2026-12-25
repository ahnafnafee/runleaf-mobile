package dev.runleaf.mobile.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.icons.RunleafIcons

internal val RunleafButtonGroupHeight = 40.dp
private val RunleafButtonGroupIconSegmentWidth = 40.dp
private val RunleafButtonGroupTextHorizontalPadding = 14.dp
private val RunleafButtonGroupDividerInset = 10.dp
private val RunleafButtonGroupIconSize = 18.dp
private val RunleafButtonGroupSegmentFocusShape = RoundedCornerShape(RunleafButtonGroupHeight / 2)

/** One segment of an [RunleafButtonGroup]. */
sealed interface RunleafButtonGroupItem {
    val onClick: () -> Unit
    val state: RunleafButtonGroupItemState
    val testTag: String?

    /** A short word, such as Edit or Done. */
    data class Text(
        val title: String,
        override val onClick: () -> Unit,
        override val state: RunleafButtonGroupItemState = RunleafButtonGroupItemState.Normal,
        override val testTag: String? = null,
    ) : RunleafButtonGroupItem

    /** A catalog icon, such as Close. */
    data class Icon(
        val imageVector: ImageVector,
        val contentDescription: String,
        override val onClick: () -> Unit,
        override val state: RunleafButtonGroupItemState = RunleafButtonGroupItemState.Normal,
        override val testTag: String? = null,
    ) : RunleafButtonGroupItem
}

enum class RunleafButtonGroupItemState {
    Normal,

    /** The mode this item toggles is on (Done while editing): accent label. */
    Active,

    /** Stays visible at reduced emphasis and ignores taps. */
    Disabled,
}

/**
 * Two or more related low-contrast actions joined in one capsule, separated by hairlines, such
 * as a sheet header's Edit | Close. Each segment is its own button for taps, keyboard focus and
 * screen readers. 40 dp tall, matching a medium [RunleafButton].
 */
@Composable
fun RunleafButtonGroup(
    items: List<RunleafButtonGroupItem>,
    modifier: Modifier = Modifier,
) {
    val divider = MaterialTheme.colorScheme.outlineVariant
    Surface(
        modifier = modifier.height(RunleafButtonGroupHeight),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(RunleafButtonBorderWidth, divider),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    Box(
                        Modifier
                            .width(RunleafButtonBorderWidth)
                            .fillMaxHeight()
                            .padding(vertical = RunleafButtonGroupDividerInset)
                            .background(divider),
                    )
                }
                RunleafButtonGroupSegment(item)
            }
        }
    }
}

@Composable
private fun RunleafButtonGroupSegment(item: RunleafButtonGroupItem) {
    val enabled = item.state != RunleafButtonGroupItemState.Disabled
    val targetContent =
        when (item.state) {
            RunleafButtonGroupItemState.Normal -> MaterialTheme.colorScheme.onSurface
            RunleafButtonGroupItemState.Active -> openCodeColor("text-interactive-base")
            RunleafButtonGroupItemState.Disabled -> openCodeColor("text-weak")
        }
    val content by animateColorAsState(targetContent, label = "RunleafButtonGroup segment content")
    val active = item.state == RunleafButtonGroupItemState.Active
    val label =
        when (item) {
            is RunleafButtonGroupItem.Icon -> item.contentDescription
            is RunleafButtonGroupItem.Text -> null
        }
    Box(
        modifier =
            Modifier
                .fillMaxHeight()
                .let { if (item is RunleafButtonGroupItem.Icon) it.width(RunleafButtonGroupIconSegmentWidth) else it }
                .openCodeFocusRing(RunleafButtonGroupSegmentFocusShape, enabled)
                .clickable(enabled = enabled, role = Role.Button, onClick = item.onClick)
                .semantics {
                    selected = active
                    label?.let { contentDescription = it }
                }.let { modifier -> item.testTag?.let { modifier.testTag(it) } ?: modifier },
        contentAlignment = Alignment.Center,
    ) {
        when (item) {
            is RunleafButtonGroupItem.Text ->
                Text(
                    text = item.title,
                    modifier = Modifier.padding(horizontal = RunleafButtonGroupTextHorizontalPadding),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (active) FontWeight.SemiBold else null,
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            is RunleafButtonGroupItem.Icon ->
                Icon(
                    imageVector = item.imageVector,
                    contentDescription = null,
                    modifier = Modifier.size(RunleafButtonGroupIconSize),
                    tint = content,
                )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafButtonGroupPreview() {
    RunleafTheme(darkTheme = false) {
        RunleafButtonGroup(
            items =
                listOf(
                    RunleafButtonGroupItem.Text(title = "Edit", onClick = {}),
                    RunleafButtonGroupItem.Icon(RunleafIcons.Close, "Close", onClick = {}),
                ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafButtonGroupActiveDarkPreview() {
    RunleafTheme(darkTheme = true) {
        RunleafButtonGroup(
            items =
                listOf(
                    RunleafButtonGroupItem.Text(title = "Done", onClick = {}, state = RunleafButtonGroupItemState.Active),
                    RunleafButtonGroupItem.Icon(RunleafIcons.Close, "Close", onClick = {}),
                ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafButtonGroupDisabledPreview() {
    RunleafTheme(darkTheme = false) {
        RunleafButtonGroup(
            items =
                listOf(
                    RunleafButtonGroupItem.Text(title = "Edit", onClick = {}, state = RunleafButtonGroupItemState.Disabled),
                    RunleafButtonGroupItem.Icon(RunleafIcons.Close, "Close", onClick = {}),
                ),
        )
    }
}
