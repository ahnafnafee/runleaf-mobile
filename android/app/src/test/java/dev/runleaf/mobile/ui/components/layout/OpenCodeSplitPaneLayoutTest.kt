package dev.runleaf.mobile.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunleafSplitPaneLayoutTest {
    @Test
    fun usesSplitLayout_startsAtTabletPortraitWidth() {
        val tablet = 800.dp
        assertFalse(RunleafSplitPaneLayout.usesSplitLayout(600.dp, smallestScreenWidth = tablet))
        assertFalse(RunleafSplitPaneLayout.usesSplitLayout(719.dp, smallestScreenWidth = tablet))
        assertTrue(RunleafSplitPaneLayout.usesSplitLayout(720.dp, smallestScreenWidth = tablet))
        assertTrue(RunleafSplitPaneLayout.usesSplitLayout(1280.dp, smallestScreenWidth = tablet))
    }

    @Test
    fun usesSplitLayout_phoneStaysStackedInWideLandscape() {
        assertFalse(RunleafSplitPaneLayout.usesSplitLayout(780.dp, smallestScreenWidth = 360.dp))
        assertFalse(RunleafSplitPaneLayout.usesSplitLayout(932.dp, smallestScreenWidth = 430.dp))
        assertFalse(RunleafSplitPaneLayout.usesSplitLayout(1280.dp, smallestScreenWidth = 599.dp))
    }

    @Test
    fun usesSplitLayout_tabletClassStartsAtSmallestWidth600() {
        assertTrue(RunleafSplitPaneLayout.usesSplitLayout(720.dp, smallestScreenWidth = 600.dp))
        // Unfolded foldable inner display.
        assertTrue(RunleafSplitPaneLayout.usesSplitLayout(841.dp, smallestScreenWidth = 673.dp))
        // Tablet window narrowed by multi-window stays stacked.
        assertFalse(RunleafSplitPaneLayout.usesSplitLayout(600.dp, smallestScreenWidth = 600.dp))
    }

    @Test
    fun clamp_keepsWidthInsideBounds() {
        assertEquals(280.dp, RunleafSplitPaneLayout.clamp(100.dp))
        assertEquals(360.dp, RunleafSplitPaneLayout.clamp(360.dp))
        assertEquals(480.dp, RunleafSplitPaneLayout.clamp(900.dp))
    }

    @Test
    fun resolveDragEnd_openStartBelowCollapseThresholdSnapsClosedKeepingRememberedWidth() {
        val state =
            RunleafSplitPaneLayout.resolveDragEnd(
                startedCollapsed = false,
                rememberedWidth = 400.dp,
                proposedWidth = 219.dp,
            )
        assertEquals(RunleafSplitPaneState(leadingWidth = 400.dp, isCollapsed = true), state)
    }

    @Test
    fun resolveDragEnd_openStartBetweenThresholdAndMinimumClampsToMinimum() {
        val state =
            RunleafSplitPaneLayout.resolveDragEnd(
                startedCollapsed = false,
                rememberedWidth = 400.dp,
                proposedWidth = 240.dp,
            )
        assertEquals(RunleafSplitPaneState(leadingWidth = 280.dp, isCollapsed = false), state)
    }

    @Test
    fun resolveDragEnd_openStartAboveMaximumClampsToMaximum() {
        val state =
            RunleafSplitPaneLayout.resolveDragEnd(
                startedCollapsed = false,
                rememberedWidth = 360.dp,
                proposedWidth = 700.dp,
            )
        assertEquals(RunleafSplitPaneState(leadingWidth = 480.dp, isCollapsed = false), state)
    }

    @Test
    fun resolveDragEnd_collapsedStartPastReopenThresholdOpensAtRememberedWidth() {
        val state =
            RunleafSplitPaneLayout.resolveDragEnd(
                startedCollapsed = true,
                rememberedWidth = 420.dp,
                proposedWidth = 121.dp,
            )
        assertEquals(RunleafSplitPaneState(leadingWidth = 420.dp, isCollapsed = false), state)
    }

    @Test
    fun resolveDragEnd_collapsedStartBelowReopenThresholdStaysCollapsed() {
        val state =
            RunleafSplitPaneLayout.resolveDragEnd(
                startedCollapsed = true,
                rememberedWidth = 420.dp,
                proposedWidth = 120.dp,
            )
        assertEquals(RunleafSplitPaneState(leadingWidth = 420.dp, isCollapsed = true), state)
    }

    @Test
    fun toggled_flipsCollapsedAndKeepsWidth() {
        val open = RunleafSplitPaneState(leadingWidth = 300.dp, isCollapsed = false)
        val collapsed = RunleafSplitPaneLayout.toggled(open)
        assertEquals(RunleafSplitPaneState(leadingWidth = 300.dp, isCollapsed = true), collapsed)
        assertEquals(open, RunleafSplitPaneLayout.toggled(collapsed))
    }

    @Test
    fun everyScreen_usesTheHomeSidebarRange() {
        val bounds = RunleafSplitPaneLayout.sidebarBounds
        assertEquals(280.dp, bounds.minLeading)
        assertEquals(480.dp, bounds.maxLeading)
        assertEquals(220.dp, bounds.collapseThreshold)
        assertFalse(RunleafSplitPaneScreen.Home.collapsesAncestorSidebar)
        assertFalse(RunleafSplitPaneScreen.Settings.collapsesAncestorSidebar)
        assertTrue(RunleafSplitPaneScreen.Changes.collapsesAncestorSidebar)
        assertTrue(RunleafSplitPaneScreen.Terminals.collapsesAncestorSidebar)
        assertTrue(RunleafSplitPaneScreen.Files.collapsesAncestorSidebar)
        val resized =
            RunleafSplitPaneLayout.resolveDragEnd(
                startedCollapsed = false,
                rememberedWidth = 360.dp,
                proposedWidth = 300.dp,
                bounds = bounds,
            )
        assertEquals(RunleafSplitPaneState(leadingWidth = 300.dp, isCollapsed = false), resized)
    }

    @Test
    fun displayedCollapsed_overlaysNestedSplitWithoutReplacingPersistedFlag() {
        assertTrue(RunleafSplitPaneLayout.displayedCollapsed(persisted = false, nestedContentSplitVisible = true))
        assertTrue(RunleafSplitPaneLayout.displayedCollapsed(persisted = true, nestedContentSplitVisible = false))
        assertFalse(RunleafSplitPaneLayout.displayedCollapsed(persisted = false, nestedContentSplitVisible = false))
    }
}
