package dev.runleaf.mobile.ui.components

import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.EnglishStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RunleafFloatingPillTest {
    @Test
    fun counter_spinsWhileLive() {
        assertEquals(
            RunleafFloatingPillLeading.Spinner,
            floatingPillLeading(RunleafFloatingPillLayout.Counter("3 subagents"), RunleafFloatingPillState.Live),
        )
    }

    @Test
    fun counter_waitingItemSwapsSpinnerForPulsingDot() {
        assertEquals(
            RunleafFloatingPillLeading.PulsingDot,
            floatingPillLeading(
                RunleafFloatingPillLayout.Counter("general needs input", waiting = true),
                RunleafFloatingPillState.NeedsAttention,
            ),
        )
        assertEquals(
            RunleafFloatingPillLeading.Spinner,
            floatingPillLeading(RunleafFloatingPillLayout.Counter("2 running"), RunleafFloatingPillState.NeedsAttention),
        )
    }

    @Test
    fun done_showsCheckInEveryLayout() {
        listOf(
            RunleafFloatingPillLayout.IconLabel(RunleafIcons.CallSplit, "main"),
            RunleafFloatingPillLayout.IconOnly(RunleafIcons.ArrowDownward, "Scroll to end"),
            RunleafFloatingPillLayout.Counter("3 subagents"),
            RunleafFloatingPillLayout.Closable("Request failed"),
        ).forEach { layout ->
            assertEquals(RunleafFloatingPillLeading.DoneCheck, floatingPillLeading(layout, RunleafFloatingPillState.Done))
        }
    }

    @Test
    fun iconLayouts_keepTheirIconOutsideDone() {
        assertEquals(
            RunleafFloatingPillLeading.Icon(RunleafIcons.List),
            floatingPillLeading(RunleafFloatingPillLayout.IconLabel(RunleafIcons.List, "2/5"), RunleafFloatingPillState.Ready),
        )
        assertEquals(
            RunleafFloatingPillLeading.Icon(RunleafIcons.ArrowDownward),
            floatingPillLeading(
                RunleafFloatingPillLayout.IconOnly(RunleafIcons.ArrowDownward, "Scroll"),
                RunleafFloatingPillState.Error,
            ),
        )
        assertEquals(
            RunleafFloatingPillLeading.None,
            floatingPillLeading(RunleafFloatingPillLayout.Closable("Request failed"), RunleafFloatingPillState.Error),
        )
    }

    @Test
    fun tone_andRingFollowState() {
        assertEquals(RunleafFloatingPillTone.Base, floatingPillTone(RunleafFloatingPillState.Live))
        assertEquals(RunleafFloatingPillTone.Strong, floatingPillTone(RunleafFloatingPillState.Ready))
        assertEquals(RunleafFloatingPillTone.Warning, floatingPillTone(RunleafFloatingPillState.NeedsAttention))
        assertEquals(RunleafFloatingPillTone.Error, floatingPillTone(RunleafFloatingPillState.Error))
        assertEquals(RunleafFloatingPillTone.Strong, floatingPillTone(RunleafFloatingPillState.Done))
        assertEquals(
            listOf(RunleafFloatingPillState.NeedsAttention),
            RunleafFloatingPillState.entries.filter(::floatingPillHasRing),
        )
    }

    @Test
    fun accessibility_speaksLabelAndState() {
        assertEquals(
            "3 subagents, In progress",
            floatingPillDescription(RunleafFloatingPillLayout.Counter("3 subagents"), RunleafFloatingPillState.Live, EnglishStrings),
        )
        assertEquals(
            "Scroll to end, Ready",
            floatingPillDescription(
                RunleafFloatingPillLayout.IconOnly(RunleafIcons.ArrowDownward, "Scroll to end"),
                RunleafFloatingPillState.Ready,
                EnglishStrings,
            ),
        )
        assertEquals(
            "Dismiss Request failed",
            floatingPillCloseDescription(RunleafFloatingPillLayout.Closable("Request failed"), EnglishStrings),
        )
    }

    @Test
    fun accessibilityOverride_replacesLabelAndState() {
        assertEquals(
            "Branch changes, 128 added, 14 removed",
            floatingPillDescription(
                RunleafFloatingPillLayout.IconLabel(RunleafIcons.CallSplit, "+128 −14"),
                RunleafFloatingPillState.Ready,
                EnglishStrings,
                override = "Branch changes, 128 added, 14 removed",
            ),
        )
        assertEquals(
            "Dismiss Side question failed",
            floatingPillCloseDescription(
                RunleafFloatingPillLayout.Closable("/btw failed"),
                EnglishStrings,
                override = "Side question failed",
            ),
        )
    }

    @Test
    fun compact_keepsTheRegularMark() {
        assertEquals(
            RunleafFloatingPillLeading.Spinner,
            floatingPillCompactLeading(RunleafFloatingPillLayout.Counter("3 subagents"), RunleafFloatingPillState.Live),
        )
        assertEquals(
            RunleafFloatingPillLeading.PulsingDot,
            floatingPillCompactLeading(
                RunleafFloatingPillLayout.Counter("general", waiting = true),
                RunleafFloatingPillState.NeedsAttention,
            ),
        )
        assertEquals(
            RunleafFloatingPillLeading.Icon(RunleafIcons.List),
            floatingPillCompactLeading(RunleafFloatingPillLayout.IconLabel(RunleafIcons.List, "2/5"), RunleafFloatingPillState.Ready),
        )
        assertEquals(
            RunleafFloatingPillLeading.DoneCheck,
            floatingPillCompactLeading(RunleafFloatingPillLayout.Closable("Request failed"), RunleafFloatingPillState.Done),
        )
    }

    @Test
    fun compact_hasAMarkInEveryLayoutAndState() {
        allLayouts.forEach { layout ->
            RunleafFloatingPillState.entries.forEach { state ->
                assertNotEquals(RunleafFloatingPillLeading.None, floatingPillCompactLeading(layout, state))
            }
        }
        assertEquals(
            RunleafFloatingPillLeading.StateDot,
            floatingPillCompactLeading(RunleafFloatingPillLayout.Closable("Request failed"), RunleafFloatingPillState.Error),
        )
        assertEquals(
            RunleafFloatingPillLeading.StateDot,
            floatingPillCompactLeading(RunleafFloatingPillLayout.Label("+3"), RunleafFloatingPillState.Ready),
        )
    }

    @Test
    fun compact_hidesClose() {
        val closable = RunleafFloatingPillLayout.Closable("Request failed")
        assertTrue(floatingPillShowsClose(closable, compact = false, hasCloseAction = true))
        assertFalse(floatingPillShowsClose(closable, compact = true, hasCloseAction = true))
        assertFalse(floatingPillShowsClose(closable, compact = false, hasCloseAction = false))
        assertFalse(floatingPillShowsClose(RunleafFloatingPillLayout.Label("+3"), compact = false, hasCloseAction = true))
    }

    @Test
    fun accessibility_stateWords() {
        assertEquals(
            listOf("In progress", "Ready", "Needs attention", "Error", "Done"),
            RunleafFloatingPillState.entries.map { EnglishStrings.string(it.spokenName, emptyArray()) },
        )
    }

    @Test
    fun labelLayout_isPlainText() {
        RunleafFloatingPillState.entries.filter { it != RunleafFloatingPillState.Done }.forEach { state ->
            assertEquals(RunleafFloatingPillLeading.None, floatingPillLeading(RunleafFloatingPillLayout.Label("+3"), state))
        }
        assertEquals(
            "+3, Ready",
            floatingPillDescription(RunleafFloatingPillLayout.Label("+3"), RunleafFloatingPillState.Ready, EnglishStrings),
        )
    }

    @Test
    fun onlyLiveOrWaitingCountersAnnounceUpdates() {
        allLayouts.forEach { layout ->
            RunleafFloatingPillState.entries.forEach { state ->
                val expected =
                    layout is RunleafFloatingPillLayout.Counter &&
                        (state == RunleafFloatingPillState.Live || state == RunleafFloatingPillState.NeedsAttention)
                assertEquals(expected, floatingPillAnnouncesUpdates(layout, state))
            }
        }
    }

    private val allLayouts =
        listOf(
            RunleafFloatingPillLayout.IconLabel(RunleafIcons.CallSplit, "+128 −14"),
            RunleafFloatingPillLayout.IconOnly(RunleafIcons.ArrowDownward, "Scroll to end"),
            RunleafFloatingPillLayout.Counter("3 subagents"),
            RunleafFloatingPillLayout.Counter("general needs input", waiting = true),
            RunleafFloatingPillLayout.Closable("Request failed"),
            RunleafFloatingPillLayout.Label("+3"),
        )
}
