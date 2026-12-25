package dev.runleaf.mobile.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Screens that render as a leading list plus trailing detail on wide windows. */
enum class RunleafSplitPaneScreen {
    Home,
    Settings,
    Changes,
    Terminals,
    Files,
    ;

    /**
     * Changes, Terminals, and Files are content splits: opening one inside Home collapses that sidebar
     * for the visit. Leading-pane resize matches Home on every screen.
     */
    val collapsesAncestorSidebar: Boolean
        get() =
            when (this) {
                Home, Settings -> false
                Changes, Terminals, Files -> true
            }
}

/** Persisted leading-pane geometry for one [RunleafSplitPaneScreen]. */
data class RunleafSplitPaneState(
    val leadingWidth: Dp = RunleafSplitPaneLayout.DefaultLeadingWidth,
    val isCollapsed: Boolean = false,
)

/** Width range and snap thresholds for one split-pane role. */
data class RunleafSplitPaneBounds(
    val minLeading: Dp,
    val maxLeading: Dp,
    val defaultLeading: Dp,
    val collapseThreshold: Dp,
    val reopenThreshold: Dp,
)

/** Pure sizing and gesture rules for [RunleafSplitPane]. */
object RunleafSplitPaneLayout {
    val MinLeadingWidth = 280.dp
    val MaxLeadingWidth = 480.dp
    val DefaultLeadingWidth = 360.dp

    /** Releasing a drag on an open pane below this width snaps it closed. */
    val CollapseThreshold = 220.dp

    /** Dragging a collapsed pane past this width reopens it at the remembered width. */
    val ReopenThreshold = 120.dp

    /** Window container width at which a tablet switches to the split layout. */
    val SplitMinWindowWidth = 720.dp

    /**
     * Smallest screen width that marks a tablet-class display. Phones stay stacked even when a
     * landscape window is wider than [SplitMinWindowWidth]; unfolded foldables qualify.
     */
    val SplitMinSmallestScreenWidth = 600.dp

    val DividerWidth = 1.dp
    val HandleGripWidth = 6.dp
    val HandleGripHeight = 40.dp
    val HandleTouchWidth = 28.dp
    val HandleTouchHeight = 72.dp

    /** Drags shorter than this count as a tap on the handle. */
    val HandleTapSlop = 4.dp

    const val ANIMATION_DURATION_MILLIS = 300

    val sidebarBounds =
        RunleafSplitPaneBounds(
            minLeading = MinLeadingWidth,
            maxLeading = MaxLeadingWidth,
            defaultLeading = DefaultLeadingWidth,
            collapseThreshold = CollapseThreshold,
            reopenThreshold = ReopenThreshold,
        )

    /**
     * Split only on tablet-class displays ([smallestScreenWidth], from
     * `Configuration.smallestScreenWidthDp`) whose window is at least [SplitMinWindowWidth] wide.
     */
    fun usesSplitLayout(
        windowWidth: Dp,
        smallestScreenWidth: Dp,
    ): Boolean = smallestScreenWidth >= SplitMinSmallestScreenWidth && windowWidth >= SplitMinWindowWidth

    /**
     * Home's persisted collapsed flag, overlaid while a nested content split is showing.
     * The overlay is not written back to preferences.
     */
    fun displayedCollapsed(
        persisted: Boolean,
        nestedContentSplitVisible: Boolean,
    ): Boolean = persisted || nestedContentSplitVisible

    fun clamp(width: Dp): Dp = clamp(width, sidebarBounds)

    fun clamp(
        width: Dp,
        bounds: RunleafSplitPaneBounds,
    ): Dp = width.coerceIn(bounds.minLeading, bounds.maxLeading)

    fun resolveDragEnd(
        startedCollapsed: Boolean,
        rememberedWidth: Dp,
        proposedWidth: Dp,
    ): RunleafSplitPaneState = resolveDragEnd(startedCollapsed, rememberedWidth, proposedWidth, sidebarBounds)

    fun resolveDragEnd(
        startedCollapsed: Boolean,
        rememberedWidth: Dp,
        proposedWidth: Dp,
        bounds: RunleafSplitPaneBounds,
    ): RunleafSplitPaneState {
        val remembered = clamp(rememberedWidth, bounds)
        return if (startedCollapsed) {
            RunleafSplitPaneState(
                leadingWidth = remembered,
                isCollapsed = proposedWidth <= bounds.reopenThreshold,
            )
        } else if (proposedWidth < bounds.collapseThreshold) {
            RunleafSplitPaneState(leadingWidth = remembered, isCollapsed = true)
        } else {
            RunleafSplitPaneState(leadingWidth = clamp(proposedWidth, bounds), isCollapsed = false)
        }
    }

    fun toggled(state: RunleafSplitPaneState): RunleafSplitPaneState = toggled(state, sidebarBounds)

    fun toggled(
        state: RunleafSplitPaneState,
        bounds: RunleafSplitPaneBounds,
    ): RunleafSplitPaneState = state.copy(leadingWidth = clamp(state.leadingWidth, bounds), isCollapsed = !state.isCollapsed)
}

@Composable
fun currentRunleafWindowWidth(): Dp {
    val containerSize = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { containerSize.width.toDp() }
}

@Composable
fun currentRunleafUsesSplitLayout(): Boolean =
    RunleafSplitPaneLayout.usesSplitLayout(
        windowWidth = currentRunleafWindowWidth(),
        smallestScreenWidth = LocalConfiguration.current.smallestScreenWidthDp.dp,
    )
