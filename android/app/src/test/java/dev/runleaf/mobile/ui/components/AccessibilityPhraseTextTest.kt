package dev.runleaf.mobile.ui.components

import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.ui.text.EnglishStrings
import dev.runleaf.mobile.ui.text.english
import org.junit.Assert.assertEquals
import org.junit.Test

/** Spoken phrases come from the string files with positional arguments (#886). */
class AccessibilityPhraseTextTest {
    @Test
    fun todoItemSpeaksTextThenStatus() {
        fun label(status: RunleafSessionTodoItemStatus) =
            UiText
                .resource(
                    R.string.component_todo_item_accessibility_label,
                    "Summarize README",
                    UiText.resource(status.accessibilityPhrase),
                ).english()
        assertEquals("Summarize README, pending", label(RunleafSessionTodoItemStatus.Pending))
        assertEquals("Summarize README, in progress", label(RunleafSessionTodoItemStatus.InProgress))
        assertEquals("Summarize README, completed", label(RunleafSessionTodoItemStatus.Completed))
        assertEquals("Summarize README, cancelled", label(RunleafSessionTodoItemStatus.Cancelled))
    }

    @Test
    fun todosPillSpeaksProgressAndTheActiveTodo() {
        assertEquals("Session todos, 1 of 3 completed", sessionTodosPillAccessibilityLabel(1, 3, null).english())
        assertEquals("Session todos, 1 of 3 completed", sessionTodosPillAccessibilityLabel(1, 3, " ").english())
        assertEquals(
            "Session todos, 2 of 5 completed, Write tests",
            sessionTodosPillAccessibilityLabel(2, 5, "Write tests").english(),
        )
    }

    @Test
    fun reasoningRowLabel() {
        assertEquals("Thinking", reasoningLabel(RunleafChatActivityState.Working, "4s").english())
        assertEquals("Thought", reasoningLabel(RunleafChatActivityState.Idle, "4s").english())
        assertEquals("Thought", reasoningLabel(RunleafChatActivityState.Expanded, null).english())
        assertEquals("Thought · 4s", reasoningLabel(RunleafChatActivityState.Expanded, "4s").english())
    }

    @Test
    fun unifiedDiffRowSpeaksKindLinesAndText() {
        assertEquals(
            "addition, new line 12, let x = 1",
            UnifiedDiffRow(1, UnifiedDiffRowKind.Addition, null, 12, "let x = 1").accessibilityLabel(EnglishStrings),
        )
        assertEquals(
            "context, old line 3, new line 4, }",
            UnifiedDiffRow(2, UnifiedDiffRowKind.Context, 3, 4, "}").accessibilityLabel(EnglishStrings),
        )
        assertEquals(
            "hunk, @@ -1 +1 @@",
            UnifiedDiffRow(3, UnifiedDiffRowKind.Hunk, null, null, "@@ -1 +1 @@").accessibilityLabel(EnglishStrings),
        )
    }

    @Test
    fun disclosureAndAttachmentWords() {
        assertEquals("Expanded", UiText.resource(R.string.common_expanded).english())
        assertEquals("Collapsed", UiText.resource(R.string.common_collapsed).english())
        assertEquals(
            "notes.txt, TEXT",
            UiText.resource(R.string.component_attachment_accessibility_label, "notes.txt", "TEXT").english(),
        )
    }
}
