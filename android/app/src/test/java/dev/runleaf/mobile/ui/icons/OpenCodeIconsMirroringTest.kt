package dev.runleaf.mobile.ui.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RunleafIconsMirroringTest {
    @Test
    fun directionalIcons_autoMirrorInRightToLeft() {
        val mirrored =
            listOf(
                RunleafIcons.ArrowBack,
                RunleafIcons.ArrowForward,
                RunleafIcons.ChevronLeft,
                RunleafIcons.ChevronRight,
                RunleafIcons.Sidebar,
                RunleafIcons.SubdirectoryArrowRight,
                RunleafIcons.Undo,
                RunleafIcons.Redo,
                // Text lines, speech-bubble tails, and the forward "send" arrow follow reading order.
                RunleafIcons.List,
                RunleafIcons.TextSelect,
                RunleafIcons.Description,
                RunleafIcons.MessageSquare,
                RunleafIcons.RateReview,
                RunleafIcons.ArrowWarmUp,
            )
        assertEquals(List(mirrored.size) { true }, mirrored.map { it.autoMirror })
    }

    @Test
    fun verticalMediaAndSymmetricIcons_doNotMirror() {
        listOf(
            RunleafIcons.KeyboardArrowDown,
            RunleafIcons.ArrowUpward,
            RunleafIcons.ArrowDownward,
            RunleafIcons.Play,
            RunleafIcons.SkipNext,
            RunleafIcons.Restart,
            RunleafIcons.Close,
        ).forEach { assertFalse(it.name, it.autoMirror) }
    }
}
