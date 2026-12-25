package dev.runleaf.mobile.ui.viewoptions

import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.ui.text.english
import org.junit.Assert.assertEquals
import org.junit.Test

class ViewOptionsRowsTest {
    @Test
    fun homeRows_inSheetOrder() {
        assertEquals(
            listOf(
                HomeViewOptionsRow.HomeStyle,
                HomeViewOptionsRow.RecentWindow,
                HomeViewOptionsRow.SessionRows,
                HomeViewOptionsRow.Worktrees,
                HomeViewOptionsRow.ShortPaths,
                HomeViewOptionsRow.TextSize,
            ),
            HomeViewOptionsRow.ordered,
        )
    }

    @Test
    fun sessionChatRows_endWithSendWhileWorking_whenTheServerSupportsIt() {
        assertEquals(
            listOf(
                SessionChatViewOptionsRow.Timeline,
                SessionChatViewOptionsRow.GroupTools,
                SessionChatViewOptionsRow.LinkCards,
                SessionChatViewOptionsRow.TextSize,
                SessionChatViewOptionsRow.SendWhileWorking,
            ),
            SessionChatViewOptionsRow.ordered(supportsFollowUpDelivery = true),
        )
    }

    @Test
    fun sessionChatRows_hideSendWhileWorking_onV1() {
        assertEquals(
            listOf(
                SessionChatViewOptionsRow.Timeline,
                SessionChatViewOptionsRow.GroupTools,
                SessionChatViewOptionsRow.LinkCards,
                SessionChatViewOptionsRow.TextSize,
            ),
            SessionChatViewOptionsRow.ordered(supportsFollowUpDelivery = false),
        )
    }

    @Test
    fun joinedSummary_skipsEmptyParts() {
        assertEquals("By date · Compact", joinedSummary("By date", "Compact"))
        assertEquals("Steer", joinedSummary("Steer", ""))
    }

    @Test
    fun renamedRows_readAsTheIssueNamesThem() {
        assertEquals("View options", UiText.resource(R.string.view_options_title).english())
        assertEquals("Short paths", UiText.resource(R.string.settings_hide_user_directory_title).english())
        assertEquals("Group back-to-back tools", UiText.resource(R.string.settings_collapse_tool_calls_title).english())
        assertEquals("Send while working", UiText.resource(R.string.settings_follow_up_title).english())
        assertEquals(
            "Long-press Send to switch for one message",
            UiText.resource(R.string.settings_follow_up_long_press_hint).english(),
        )
    }
}
