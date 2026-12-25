package dev.runleaf.mobile.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class RunleafListItemPathSplitTest {
    @Test
    fun bothFit_keepFullWidths() {
        assertEquals(RunleafListItemPathSplit.Widths(60f, 30f), RunleafListItemPathSplit.widths(60f, 30f, available = 100f))
        assertEquals(RunleafListItemPathSplit.Widths(70f, 30f), RunleafListItemPathSplit.widths(70f, 30f, available = 100f))
    }

    @Test
    fun shortProject_keepsItsWidth() {
        // 40 fits in 40% of 100; the worktree takes the rest.
        assertEquals(RunleafListItemPathSplit.Widths(40f, 60f), RunleafListItemPathSplit.widths(40f, 200f, available = 100f))
        assertEquals(RunleafListItemPathSplit.Widths(20f, 80f), RunleafListItemPathSplit.widths(20f, 200f, available = 100f))
    }

    @Test
    fun longProjectShortWorktree_worktreeKeepsItsWidth() {
        assertEquals(RunleafListItemPathSplit.Widths(45f, 55f), RunleafListItemPathSplit.widths(200f, 55f, available = 100f))
        assertEquals(RunleafListItemPathSplit.Widths(40f, 60f), RunleafListItemPathSplit.widths(200f, 60f, available = 100f))
    }

    @Test
    fun bothLong_split40By60() {
        assertEquals(RunleafListItemPathSplit.Widths(40f, 60f), RunleafListItemPathSplit.widths(41f, 61f, available = 100f))
        assertEquals(RunleafListItemPathSplit.Widths(80f, 120f), RunleafListItemPathSplit.widths(500f, 500f, available = 200f))
    }

    @Test
    fun middleCut_keepsTicketNumberAndEnd() {
        assertEquals(
            "ope-1042-sh…n-home-rows",
            RunleafListItemPathSplit.middleCut("ope-1042-show-worktree-and-project-on-home-rows", kept = 22),
        )
        assertEquals("abc", RunleafListItemPathSplit.middleCut("abc", kept = 5))
    }

    @Test
    fun middleCutToFit_returnsLongestCutThatFits() {
        val name = "806-clear-the-worktree-filter-when-it-is-empty"
        val cut = RunleafListItemPathSplit.middleCutToFit(name) { it.length <= 20 }

        assertEquals("806-clear-…-is-empty", cut)
        assertEquals(20, cut.length)
    }

    @Test
    fun endCutToFit_keepsTheStart() {
        assertEquals("artifact-pub…", RunleafListItemPathSplit.endCutToFit("artifact-publisher-dashboard-service") { it.length <= 13 })
        assertEquals("dotfiles", RunleafListItemPathSplit.endCutToFit("dotfiles") { it.length <= 13 })
        assertEquals("a…", RunleafListItemPathSplit.endCutToFit("artifact") { false })
    }

    @Test
    fun middleCutToFit_leavesFittingNameWhole() {
        assertEquals("live-reload", RunleafListItemPathSplit.middleCutToFit("live-reload") { true })
    }

    @Test
    fun middleCutToFit_fallsBackToShortestCut() {
        assertEquals("abc…de", RunleafListItemPathSplit.middleCutToFit("abcdefghijkde") { false })
    }
}
