package ai.opencode.feature.media

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiffPreviewTests {
    @Test
    fun keepsDiffMarkersAndUsesTheFileLanguage() {
        val lines = DiffPreviewLines.lines(
            "diff --git a/main.py b/main.py\nindex 123..456 100644\n--- a/main.py\n+++ b/main.py\n" +
                "@@ -1 +1 @@\n-def run(): # old\n+def run(): # 😀\n",
        )
        val tokens = DiffPreviewLines.tokens(lines, "src\\main.PY")

        assertEquals(listOf("@@ -1 +1 @@", "-def run(): # old", "+def run(): # 😀"), lines.map { it.text })
        assertFalse(tokens.containsKey(0))
        assertEquals(
            listOf(
                SyntaxHighlighter.Token(1, 4, SyntaxHighlighter.TokenKind.Keyword),
                SyntaxHighlighter.Token(12, lines[2].text.length, SyntaxHighlighter.TokenKind.Comment),
            ),
            tokens[2],
        )
        assertEquals(tokens, DiffPreviewLines.tokens(lines, null))
        assertTrue(DiffPreviewLines.tokens(lines, "notes.md").isEmpty())
        assertFalse(DiffPreviewLines.tokens(lines, "main.ts").containsKey(2))

        val palette = SyntaxHighlighter.Palette(Color.Red, Color.Green, Color.Cyan, Color.Gray, Color.Blue)
        val highlighted = SyntaxHighlighter.annotated(lines[2].text, tokens[2].orEmpty(), palette)
        assertEquals(lines[2].text, highlighted.text)
        assertEquals(listOf(palette.keyword, palette.comment), highlighted.spanStyles.map { it.item.color })
        assertTrue(highlighted.spanStyles.all { it.start > 0 })
    }

    @Test
    fun tracksOldAndNewCommentsIndependentlyAndResetsAtHunks() {
        val lines = DiffPreviewLines.lines(
            "@@ -1,4 +1,3 @@\n-/* old\n+const current = 7;\n shared\n-const removed = 0;\n-*/\n" +
                "+/* new\n@@ -18 +17 @@\n+const next = 8;",
        )
        val tokens = DiffPreviewLines.tokens(lines, "file.ts")

        assertEquals(SyntaxHighlighter.Token(1, lines[4].text.length, SyntaxHighlighter.TokenKind.Comment), tokens[4]?.single())
        assertEquals(SyntaxHighlighter.TokenKind.Keyword, tokens[2]?.first()?.kind)
        assertFalse(tokens.containsKey(3))
        assertFalse(tokens.containsKey(7))
        assertEquals(SyntaxHighlighter.TokenKind.Keyword, tokens[8]?.first()?.kind)
    }

    @Test
    fun preservesHeaderLikeCodeInsideAHunkAndRespectsPreviewLimit() {
        val patch = "--- a/file.ts\n+++ b/file.ts\n@@ -1 +1 @@\n--- previous\n+++ next\n\\ No newline at end of file"
        val lines = DiffPreviewLines.lines(patch)
        assertEquals(listOf("@@ -1 +1 @@", "--- previous", "+++ next"), lines.map { it.text })
        assertEquals(lines.take(2), DiffPreviewLines.lines(patch, limit = 2))
        assertTrue(DiffPreviewLines.lines(patch, limit = 0).isEmpty())
    }

    @Test
    fun longLinesAndRowsAfterTheBudgetStayPlain() {
        val inline = "const value = 1"
        val wide = inline + "😀".repeat(300)
        val lines = DiffPreviewLines.replacement("", listOf(wide, inline).joinToString("\n"))
        val tokens = DiffPreviewLines.tokens(lines, "file.ts")
        assertEquals("+$wide", lines.first().text)
        assertFalse(tokens.containsKey(0))
        assertTrue(tokens.containsKey(1))

        val padded = inline.padEnd(SyntaxHighlighter.maxHighlightedLineUTF8Bytes, ' ')
        val many = DiffPreviewLines.replacement("", List(140) { padded }.joinToString("\n"))
        val limited = DiffPreviewLines.tokens(many, "file.ts")
        assertEquals(140, many.size)
        assertTrue(limited.containsKey(0))
        assertFalse(limited.containsKey(many.lastIndex))
    }
}
