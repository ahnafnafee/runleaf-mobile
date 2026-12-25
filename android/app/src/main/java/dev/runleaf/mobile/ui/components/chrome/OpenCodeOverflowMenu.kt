package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.runleaf.mobile.theme.RunleafRadius
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.icons.RunleafIcons
import kotlin.math.roundToInt

private val OverflowMenuCornerRadius = RunleafRadius.small
private val OverflowMenuMinWidth = 200.dp
private val OverflowMenuPaddingVertical = 4.dp
private val OverflowMenuEntryMinHeight = 48.dp
private val OverflowMenuEntryPaddingHorizontal = 12.dp
private val OverflowMenuEntryIconSize = 20.dp
private val OverflowMenuEntryIconSpacing = 12.dp
private val OverflowMenuDividerPaddingVertical = 4.dp
private val OverflowMenuAnchorEndInset = 4.dp
private val OverflowMenuAnchorTopOffset = 8.dp
/** Space kept between a constrained menu and the window's safe bottom edge. */
private val OverflowMenuWindowMargin = 8.dp
private val OverflowMenuEntryTextMaxWidth = 240.dp
private val OverflowMenuEntryTrailingSpacing = 16.dp
private val OverflowMenuHeadingTopPaddingFirst = 8.dp
private val OverflowMenuHeadingTopPadding = 12.dp
private val OverflowMenuHeadingBottomPadding = 4.dp
private val OverflowMenuHeadingTracking = 0.5.sp

/** Quiet content on the trailing edge of an overflow menu entry. */
sealed interface RunleafOverflowMenuEntryTrailing {
    /** The typed command that does the same, such as `/new`; visual only, kept as written. */
    data class Shortcut(
        val text: String,
    ) : RunleafOverflowMenuEntryTrailing

    /** A count for what the entry opens, read after the title as [accessibilityLabel]. */
    data class Count(
        val value: Int,
        val accessibilityLabel: String,
    ) : RunleafOverflowMenuEntryTrailing
}

data class RunleafOverflowMenuEntry(
    val title: String,
    val icon: ImageVector?,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
    val contentDescription: String? = null,
    val accessibilityLabel: String? = null,
    /** Secondary line under the title, such as why the entry is disabled. */
    val subtitle: String? = null,
    val testTag: String? = null,
    /** Draws a divider above the entry, starting a new group. */
    val dividerAbove: Boolean = false,
    /** Short label above the entry, naming the group it starts (drawn after [dividerAbove]). */
    val heading: String? = null,
    val trailing: RunleafOverflowMenuEntryTrailing? = null,
)

@Composable
fun RunleafTopBarOverflowHost(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    entries: List<RunleafOverflowMenuEntry>,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val endInsetPx = with(density) { OverflowMenuAnchorEndInset.roundToPx() }
    val topOffsetPx = with(density) { OverflowMenuAnchorTopOffset.roundToPx() }
    var topBarBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    val safeBottomPx = WindowInsets.safeDrawing.getBottom(density)
    val maxHeight =
        with(density) {
            topBarOverflowMenuMaxHeight(
                barBottom = topBarBounds.bottom.roundToInt(),
                topOffset = topOffsetPx,
                windowHeight = windowHeightPx,
                safeBottomInset = safeBottomPx,
                margin = OverflowMenuWindowMargin.roundToPx(),
                minHeight = OverflowMenuEntryMinHeight.roundToPx(),
            ).toDp()
        }

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier =
                Modifier.onGloballyPositioned { coordinates ->
                    topBarBounds = coordinates.boundsInWindow()
                },
        ) {
            topBar()
        }

        if (expanded) {
            val positionProvider =
                remember(topBarBounds, endInsetPx, topOffsetPx) {
                    OverflowMenuPopupPositionProvider(
                        topBarBounds = topBarBounds,
                        endInsetPx = endInsetPx,
                        topOffsetPx = topOffsetPx,
                    )
                }
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = onDismissRequest,
                properties =
                    PopupProperties(
                        focusable = true,
                        dismissOnBackPress = true,
                        dismissOnClickOutside = true,
                        usePlatformDefaultWidth = false,
                    ),
            ) {
                RunleafOverflowMenuPanel(
                    entries = entries,
                    onDismissRequest = onDismissRequest,
                    modifier = Modifier.heightIn(max = maxHeight),
                )
            }
        }
    }
}

/** Where an anchored overflow menu opens relative to its anchor. */
enum class RunleafAnchoredOverflowPlacement {
    /** Above the anchor, start-aligned, or below it when there is no room above (a + button low on screen). */
    Above,

    /** Below the anchor, start-aligned, or above it when there is no room below (a chip under a search field). */
    Below,

    /** Below the anchor with the end edges aligned, for a More button at the end of a header; flips like [Below]. */
    BelowEnd,
}

/**
 * The overflow menu opened from a control inside the content, such as a + button: the panel
 * sits above [anchor], start-aligned, or below it when there is no room above. [placement]
 * opens it on another side.
 */
@Composable
fun RunleafAnchoredOverflowHost(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    entries: List<RunleafOverflowMenuEntry>,
    modifier: Modifier = Modifier,
    placement: RunleafAnchoredOverflowPlacement = RunleafAnchoredOverflowPlacement.Above,
    anchor: @Composable () -> Unit,
) {
    val gapPx = with(LocalDensity.current) { OverflowMenuAnchorTopOffset.roundToPx() }
    Box(modifier = modifier) {
        anchor()
        if (expanded) {
            Popup(
                popupPositionProvider = remember(gapPx, placement) { AnchoredOverflowMenuPositionProvider(gapPx, placement) },
                onDismissRequest = onDismissRequest,
                properties =
                    PopupProperties(
                        focusable = true,
                        dismissOnBackPress = true,
                        dismissOnClickOutside = true,
                        usePlatformDefaultWidth = false,
                    ),
            ) {
                RunleafOverflowMenuPanel(
                    entries = entries,
                    onDismissRequest = onDismissRequest,
                )
            }
        }
    }
}

/**
 * The overflow menu at a pointer position, for a secondary click: the panel's top-start corner
 * sits at [position], the physical pointer position in the parent's coordinates (not mirrored in
 * a right-to-left layout). Shows while [position] is not null.
 */
@Composable
fun RunleafContextMenu(
    position: IntOffset?,
    entries: List<RunleafOverflowMenuEntry>,
    onDismissRequest: () -> Unit,
) {
    if (position == null) return
    Popup(
        popupPositionProvider = remember(position) { ContextMenuPositionProvider(position) },
        onDismissRequest = onDismissRequest,
        properties =
            PopupProperties(
                focusable = true,
                dismissOnBackPress = true,
                dismissOnClickOutside = true,
                usePlatformDefaultWidth = false,
            ),
    ) {
        RunleafOverflowMenuPanel(
            entries = entries,
            onDismissRequest = onDismissRequest,
        )
    }
}

private class AnchoredOverflowMenuPositionProvider(
    private val gapPx: Int,
    private val placement: RunleafAnchoredOverflowPlacement,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = anchoredOverflowMenuPosition(anchorBounds, popupContentSize, windowSize, layoutDirection, gapPx, placement)
}

/**
 * Places the context menu at a physical pointer position. `Popup(alignment, offset)` would
 * mirror the offset in a right-to-left layout and open the menu across from the pointer.
 */
private class ContextMenuPositionProvider(
    private val pointer: IntOffset,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = contextMenuPosition(anchorBounds, pointer, popupContentSize, windowSize, layoutDirection)
}

private class OverflowMenuPopupPositionProvider(
    private val topBarBounds: androidx.compose.ui.geometry.Rect,
    private val endInsetPx: Int,
    private val topOffsetPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): androidx.compose.ui.unit.IntOffset =
        androidx.compose.ui.unit.IntOffset(
            x =
                topBarOverflowMenuX(
                    barLeft = topBarBounds.left.roundToInt(),
                    barRight = topBarBounds.right.roundToInt(),
                    popupWidth = popupContentSize.width,
                    endInset = endInsetPx,
                    windowWidth = windowSize.width,
                    layoutDirection = layoutDirection,
                ),
            y = topBarBounds.bottom.roundToInt() + topOffsetPx,
        )
}

@Composable
private fun RunleafOverflowMenuPanel(
    entries: List<RunleafOverflowMenuEntry>,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reservesIconColumn = entries.any { it.icon != null }
    Surface(
        modifier =
            modifier
                .wrapContentWidth(Alignment.End)
                .widthIn(min = OverflowMenuMinWidth),
        shape = RoundedCornerShape(OverflowMenuCornerRadius),
        color = openCodeColor("surface-raised-base"),
        contentColor = openCodeColor("text-strong"),
        border = BorderStroke(1.dp, openCodeColor("border-weak-base")),
        shadowElevation = 0.dp,
    ) {
        // As wide as the widest row: dividers and rows fill that width, not the popup window's.
        // Scrolls when the window is too short for every row (landscape, large text).
        Column(
            modifier =
                Modifier
                    .width(IntrinsicSize.Max)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = OverflowMenuPaddingVertical),
        ) {
            entries.forEachIndexed { index, entry ->
                if (entry.dividerAbove) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = OverflowMenuDividerPaddingVertical),
                        thickness = 1.dp,
                        color = openCodeColor("border-weak-base"),
                    )
                }
                entry.heading?.let { heading ->
                    OverflowMenuHeading(text = heading, first = index == 0 || entry.dividerAbove)
                }
                OverflowMenuEntryRow(
                    entry = entry,
                    reservesIconColumn = reservesIconColumn,
                    onDismissRequest = onDismissRequest,
                )
            }
        }
    }
}

/** A group label inside the menu, styled like an `RunleafSectionHeader` label. */
@Composable
private fun OverflowMenuHeading(
    text: String,
    first: Boolean,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = OverflowMenuHeadingTracking,
        color = openCodeColor("text-base"),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = OverflowMenuEntryPaddingHorizontal,
                    end = OverflowMenuEntryPaddingHorizontal,
                    top = if (first) OverflowMenuHeadingTopPaddingFirst else OverflowMenuHeadingTopPadding,
                    bottom = OverflowMenuHeadingBottomPadding,
                ).semantics {
                    contentDescription = text
                    heading()
                },
    )
}

@Composable
private fun OverflowMenuEntryTrailingContent(
    trailing: RunleafOverflowMenuEntryTrailing,
    enabled: Boolean,
) {
    when (trailing) {
        is RunleafOverflowMenuEntryTrailing.Shortcut ->
            Text(
                text = trailing.text,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = openCodeColor("text-weak"),
                maxLines = 1,
                // A typing hint; the title already says what the entry does.
                modifier = Modifier.clearAndSetSemantics {},
            )
        is RunleafOverflowMenuEntryTrailing.Count ->
            Text(
                text = trailing.value.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = openCodeColor(if (enabled) "text-base" else "text-weak"),
                maxLines = 1,
                modifier = Modifier.clearAndSetSemantics { contentDescription = trailing.accessibilityLabel },
            )
    }
}

@Composable
private fun OverflowMenuEntryRow(
    entry: RunleafOverflowMenuEntry,
    reservesIconColumn: Boolean,
    onDismissRequest: () -> Unit,
) {
    val contentColor =
        when {
            !entry.enabled -> openCodeColor("text-weak")
            entry.destructive -> openCodeColor("error")
            else -> openCodeColor("text-strong")
        }
    val iconColor =
        when {
            !entry.enabled -> openCodeColor("icon-base")
            entry.destructive -> openCodeColor("error")
            else -> openCodeColor("icon-strong-base")
        }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .widthIn(min = OverflowMenuMinWidth)
                .defaultMinSize(minHeight = OverflowMenuEntryMinHeight)
                .openCodeFocusRing(RunleafSmallShape, entry.enabled)
                .openCodeHoverLayer(interactionSource, RunleafSmallShape)
                .clickable(
                    enabled = entry.enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        onDismissRequest()
                        entry.onClick()
                    },
                ).padding(
                    horizontal = OverflowMenuEntryPaddingHorizontal,
                    vertical = 12.dp,
                ).then(
                    entry.accessibilityLabel?.let { label ->
                        Modifier.semantics(mergeDescendants = true) { contentDescription = label }
                    } ?: Modifier,
                ).then(if (entry.enabled) Modifier else Modifier.alpha(0.7f))
                .then(entry.testTag?.let { Modifier.testTag(it) } ?: Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement =
            Arrangement.spacedBy(
                if (reservesIconColumn) OverflowMenuEntryIconSpacing else 0.dp,
            ),
    ) {
        if (reservesIconColumn) {
            Box(
                modifier = Modifier.size(OverflowMenuEntryIconSize),
                contentAlignment = Alignment.Center,
            ) {
                entry.icon?.let { icon ->
                    Icon(
                        imageVector = icon,
                        contentDescription = entry.contentDescription,
                        modifier = Modifier.size(OverflowMenuEntryIconSize),
                        tint = iconColor,
                    )
                }
            }
        }
        Column(modifier = Modifier.widthIn(max = OverflowMenuEntryTextMaxWidth)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            entry.subtitle?.let { subtitle ->
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = openCodeColor("text-weak"),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        entry.trailing?.let { trailing ->
            Spacer(modifier = Modifier.weight(1f))
            Box(modifier = Modifier.padding(start = OverflowMenuEntryTrailingSpacing)) {
                OverflowMenuEntryTrailingContent(trailing = trailing, enabled = entry.enabled)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafOverflowMenuLightPreview() {
    RunleafTheme(darkTheme = false) {
        RunleafTopBarOverflowHost(
            expanded = true,
            onDismissRequest = {},
            entries = previewOverflowMenuEntries(),
        ) {
            RunleafTopBar(
                title = "Session",
                leading = RunleafTopBarLeading.Back(onClick = {}),
                actions =
                    listOf(
                        RunleafTopBarAction.Icon(
                            imageVector = RunleafIcons.MoreVert,
                            contentDescription = "More options",
                            onClick = {},
                        ),
                    ),
                showDivider = true,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafOverflowMenuDarkPreview() {
    RunleafTheme(darkTheme = true) {
        RunleafTopBarOverflowHost(
            expanded = true,
            onDismissRequest = {},
            entries = previewOverflowMenuEntries(),
        ) {
            RunleafTopBar(
                title = "Session",
                leading = RunleafTopBarLeading.Back(onClick = {}),
                showDivider = true,
            )
        }
    }
}

/** Grouped entries with subtitles: the panel keeps its content width with a divider. */
@Preview(showBackground = true, widthDp = 411)
@Composable
private fun RunleafOverflowMenuGroupedPreview() {
    RunleafTheme(darkTheme = false) {
        RunleafTopBarOverflowHost(
            expanded = true,
            onDismissRequest = {},
            entries = previewGroupedOverflowMenuEntries(),
        ) {
            RunleafTopBar(title = "Sessions", showDivider = true)
        }
    }
}

/** Headed groups with a typed-command hint and a count on the trailing edge. */
@Preview(showBackground = true, widthDp = 411)
@Composable
private fun RunleafOverflowMenuHeadedPreview() {
    RunleafTheme(darkTheme = false) {
        RunleafTopBarOverflowHost(
            expanded = true,
            onDismissRequest = {},
            entries =
                listOf(
                    RunleafOverflowMenuEntry(
                        title = "Start a new session",
                        icon = RunleafIcons.Add,
                        heading = "Session",
                        trailing = RunleafOverflowMenuEntryTrailing.Shortcut("/new"),
                        onClick = {},
                    ),
                    RunleafOverflowMenuEntry(title = "Rename session", icon = RunleafIcons.Edit, onClick = {}),
                    RunleafOverflowMenuEntry(
                        title = "Review changes",
                        icon = RunleafIcons.Description,
                        heading = "Inspect",
                        trailing = RunleafOverflowMenuEntryTrailing.Count(3, "3 uncommitted files"),
                        onClick = {},
                    ),
                    RunleafOverflowMenuEntry(
                        title = "Delete",
                        icon = RunleafIcons.Close,
                        destructive = true,
                        dividerAbove = true,
                        onClick = {},
                    ),
                ),
        ) {
            RunleafTopBar(title = "Session", showDivider = true)
        }
    }
}

private fun previewGroupedOverflowMenuEntries(): List<RunleafOverflowMenuEntry> =
    listOf(
        RunleafOverflowMenuEntry(title = "Search sessions", icon = RunleafIcons.Search, onClick = {}),
        RunleafOverflowMenuEntry(
            title = "Archived sessions",
            icon = RunleafIcons.Archive,
            subtitle = "4 in All projects",
            onClick = {},
        ),
        RunleafOverflowMenuEntry(
            title = "Worktrees",
            icon = RunleafIcons.CallSplit,
            subtitle = "3 across 2 projects",
            onClick = {},
        ),
        RunleafOverflowMenuEntry(
            title = "Settings",
            icon = RunleafIcons.Settings,
            dividerAbove = true,
            onClick = {},
        ),
    )

private fun previewOverflowMenuEntries(): List<RunleafOverflowMenuEntry> =
    listOf(
        RunleafOverflowMenuEntry(
            title = "Working tree",
            icon = RunleafIcons.Check,
            accessibilityLabel = "Working tree, selected",
            onClick = {},
        ),
        RunleafOverflowMenuEntry(
            title = "Main branch",
            icon = null,
            onClick = {},
        ),
        RunleafOverflowMenuEntry(
            title = "Disabled action",
            icon = RunleafIcons.Settings,
            enabled = false,
            subtitle = "Needs an opencode v2 server",
            onClick = {},
        ),
        RunleafOverflowMenuEntry(
            title = "Delete",
            icon = RunleafIcons.Close,
            destructive = true,
            dividerAbove = true,
            onClick = {},
        ),
    )
