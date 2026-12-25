package dev.runleaf.mobile.ui.components

import dev.runleaf.mobile.domain.text.resolve
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.EnglishStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunleafSessionBranchSummaryTest {
    private val files =
        listOf(
            RunleafSessionBranchChangedFile("b.kt", 100, 2),
            RunleafSessionBranchChangedFile("a.kt", 20, 10),
            RunleafSessionBranchChangedFile("c.md", 8, 2),
        )

    @Test
    fun changes_showIconAndCountsWithoutBranchName() {
        val summary = RunleafSessionBranchSummary("feature-x", baseBranch = "main", files = files)

        assertTrue(summary.hasChanges)
        assertEquals("+128 −14", summary.changeLabel?.resolve(EnglishStrings))
        assertFalse(summary.changeLabel!!.resolve(EnglishStrings).contains("feature-x"))
        assertEquals(RunleafFloatingPillLayout.IconLabel(RunleafIcons.GitBranch, "+128 −14"), summary.pillLayout(EnglishStrings))
        assertEquals("Branch feature-x, 128 added, 14 removed", summary.accessibilityLabel?.resolve(EnglishStrings))
    }

    @Test
    fun noChanges_showsIconOnly() {
        val summary = RunleafSessionBranchSummary("feature-x", baseBranch = "main")

        assertFalse(summary.hasChanges)
        assertNull(summary.changeLabel?.resolve(EnglishStrings))
        assertEquals("Branch feature-x, no changes", summary.accessibilityLabel?.resolve(EnglishStrings))
        assertEquals(
            RunleafFloatingPillLayout.IconOnly(RunleafIcons.GitBranch, "Branch feature-x, no changes"),
            summary.pillLayout(EnglishStrings),
        )
        assertNull(summary.fileCountLabel?.resolve(EnglishStrings))
        assertTrue(summary.topFiles.isEmpty())
    }

    @Test
    fun worktree_usesWorktreeIcon() {
        val summary = RunleafSessionBranchSummary("feature-x", isWorktree = true, files = files)

        assertEquals(RunleafIcons.CallSplit, summary.icon)
        assertEquals(RunleafFloatingPillLayout.IconLabel(RunleafIcons.CallSplit, "+128 −14"), summary.pillLayout(EnglishStrings))
        assertEquals("Worktree branch feature-x, 128 added, 14 removed", summary.accessibilityLabel?.resolve(EnglishStrings))
        assertEquals(
            RunleafFloatingPillLayout.IconOnly(RunleafIcons.CallSplit, "Worktree branch feature-x, no changes"),
            RunleafSessionBranchSummary("feature-x", isWorktree = true).pillLayout(EnglishStrings),
        )
    }

    @Test
    fun zeroSidesAreLeftOut() {
        val added = RunleafSessionBranchSummary("x", files = listOf(RunleafSessionBranchChangedFile("a", 5, 0)))
        val removed = RunleafSessionBranchSummary("x", files = listOf(RunleafSessionBranchChangedFile("a", 0, 3)))
        val binary =
            RunleafSessionBranchSummary(
                "x",
                files = listOf(RunleafSessionBranchChangedFile("a.png", 0, 0), RunleafSessionBranchChangedFile("b.png", 0, 0)),
            )

        assertEquals("+5", added.changeLabel?.resolve(EnglishStrings))
        assertEquals("Branch x, 5 added", added.accessibilityLabel?.resolve(EnglishStrings))
        assertEquals("−3", removed.changeLabel?.resolve(EnglishStrings))
        assertEquals('−', removed.changeLabel!!.resolve(EnglishStrings).first())
        assertEquals("2 files", binary.changeLabel?.resolve(EnglishStrings))
        assertEquals("Branch x, 2 uncommitted files", binary.accessibilityLabel?.resolve(EnglishStrings))
    }

    @Test
    fun topFiles_areTheThreeMostChangedByLines() {
        val summary =
            RunleafSessionBranchSummary(
                "x",
                files =
                    files +
                        listOf(
                            RunleafSessionBranchChangedFile("small.txt", 1, 0),
                            RunleafSessionBranchChangedFile("big.kt", 0, 50),
                        ),
            )

        assertEquals(listOf("b.kt", "big.kt", "a.kt"), summary.topFiles.map { it.path })
        assertEquals("5 uncommitted files", summary.fileCountLabel?.resolve(EnglishStrings))
    }

    @Test
    fun topFiles_tiesSortByPath() {
        val summary =
            RunleafSessionBranchSummary(
                "x",
                files = listOf(RunleafSessionBranchChangedFile("z", 2, 0), RunleafSessionBranchChangedFile("y", 1, 1)),
            )

        assertEquals(listOf("y", "z"), summary.topFiles.map { it.path })
        assertEquals("2 uncommitted files", summary.fileCountLabel?.resolve(EnglishStrings))
        assertEquals(
            "1 uncommitted file",
            RunleafSessionBranchSummary("x", files = listOf(RunleafSessionBranchChangedFile("a", 1, 0))).fileCountLabel?.resolve(EnglishStrings),
        )
    }

    @Test
    fun baseBranch_showsOnlyWhenKnownAndDifferent() {
        assertEquals("main", RunleafSessionBranchSummary("feature-x", baseBranch = "main").visibleBaseBranch)
        assertNull(RunleafSessionBranchSummary("main", baseBranch = "main").visibleBaseBranch)
        assertNull(RunleafSessionBranchSummary("feature-x", baseBranch = null).visibleBaseBranch)
        assertNull(RunleafSessionBranchSummary("feature-x", baseBranch = "").visibleBaseBranch)
    }

    @Test
    fun popover_hidesZeroSidesAndNeverSpeaksZero() {
        val deletionOnly = RunleafSessionBranchChangedFile("src/old.ts", 0, 42)
        val binary = RunleafSessionBranchChangedFile("assets/logo.png", 0, 0)
        val summary = RunleafSessionBranchSummary("x", files = listOf(deletionOnly, binary))

        assertNull(deletionOnly.visibleAdditions)
        assertEquals(42, deletionOnly.visibleDeletions)
        assertEquals("src/old.ts, 42 removed", deletionOnly.accessibilityLabel?.resolve(EnglishStrings))
        assertNull(binary.visibleAdditions)
        assertNull(binary.visibleDeletions)
        assertEquals("assets/logo.png", binary.accessibilityLabel?.resolve(EnglishStrings))
        assertNull(summary.visibleAdditions)
        assertEquals(42, summary.visibleDeletions)
        assertEquals("2 uncommitted files, 42 removed", summary.fileCountAccessibilityLabel?.resolve(EnglishStrings))
        assertEquals(listOf("src/old.ts", "assets/logo.png"), summary.topFiles.map { it.path })
        listOf(deletionOnly.accessibilityLabel?.resolve(EnglishStrings), binary.accessibilityLabel?.resolve(EnglishStrings), summary.fileCountAccessibilityLabel!!.resolve(EnglishStrings), summary.accessibilityLabel?.resolve(EnglishStrings))
            .forEach {
                assertFalse(it!!.contains("0 added"))
                assertFalse(it!!.contains("0 removed"))
            }
    }

    @Test
    fun popover_totalsSpeakBothSidesWhenPresent() {
        val summary = RunleafSessionBranchSummary("x", files = files)

        assertEquals(128, summary.visibleAdditions)
        assertEquals(14, summary.visibleDeletions)
        assertEquals("3 uncommitted files, 128 added, 14 removed", summary.fileCountAccessibilityLabel?.resolve(EnglishStrings))
        assertEquals("b.kt, 100 added, 2 removed", files[0].accessibilityLabel?.resolve(EnglishStrings))
    }
}
