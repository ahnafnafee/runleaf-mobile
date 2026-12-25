package dev.runleaf.mobile.ui.components

import dev.runleaf.mobile.markdown.CodeSpan
import dev.runleaf.mobile.markdown.CodeTokenRole
import org.junit.Assert.assertEquals
import org.junit.Test

class RunleafCodeLinesTest {
    @Test
    fun splitsOnNewlinesAndIgnoresSingleTrailingNewline() {
        assertEquals(listOf("a", "", "b"), RunleafCodeLines.split("a\n\nb\n").map { it.text })
        assertEquals(listOf("a", "b"), RunleafCodeLines.split("a\r\nb").map { it.text })
        assertEquals(listOf("a", ""), RunleafCodeLines.split("a\n\n").map { it.text })
    }

    @Test
    fun clipsCrossLineSpansPerLine() {
        val lines =
            RunleafCodeLines.split(
                "val x\n/* a\nb */ y",
                listOf(
                    CodeSpan(0, 3, CodeTokenRole.Keyword),
                    CodeSpan(6, 15, CodeTokenRole.Comment),
                ),
            )
        assertEquals(listOf(CodeSpan(0, 3, CodeTokenRole.Keyword)), lines[0].spans)
        assertEquals(listOf(CodeSpan(0, 4, CodeTokenRole.Comment)), lines[1].spans)
        assertEquals(listOf(CodeSpan(0, 4, CodeTokenRole.Comment)), lines[2].spans)
    }

    @Test
    fun expandsTabsAndShiftsSpans() {
        val line = RunleafCodeLines.split("\tfoo", listOf(CodeSpan(1, 4, CodeTokenRole.Function))).single()
        assertEquals("    foo", line.text)
        assertEquals(listOf(CodeSpan(4, 7, CodeTokenRole.Function)), line.spans)
    }

    @Test
    fun cutsLinesPastDisplayLimitAndClipsSpans() {
        val max = RunleafCodeLines.MAX_DISPLAY_LINE_LENGTH
        val long = "x".repeat(max + 2_000)
        val source = "short\n$long\nend"
        val lines =
            RunleafCodeLines.split(
                source,
                listOf(
                    // Starts inside the shown part and runs past the cut.
                    CodeSpan(6 + max - 10, 6 + max + 100, CodeTokenRole.String),
                    // Entirely past the cut.
                    CodeSpan(6 + max + 500, 6 + max + 600, CodeTokenRole.Keyword),
                    CodeSpan(source.length - 3, source.length, CodeTokenRole.Function),
                ),
            )

        assertEquals(3, lines.size)
        assertEquals("short", lines[0].text)
        assertEquals("x".repeat(max) + RunleafCodeLines.CUT_MARKER, lines[1].text)
        assertEquals(listOf(CodeSpan(max - 10, max, CodeTokenRole.String)), lines[1].spans)
        assertEquals("end", lines[2].text)
        assertEquals(listOf(CodeSpan(0, 3, CodeTokenRole.Function)), lines[2].spans)
    }

    @Test
    fun keepsLinesAtDisplayLimitWhole() {
        val exact = "y".repeat(RunleafCodeLines.MAX_DISPLAY_LINE_LENGTH)
        assertEquals(exact, RunleafCodeLines.split(exact).single().text)
    }

    @Test
    fun cutsAfterTabExpansionAndNeverSplitsSurrogatePairs() {
        val max = RunleafCodeLines.MAX_DISPLAY_LINE_LENGTH
        // 2,000 tabs expand to 8,000 spaces: under the raw limit, over the display limit.
        val tabbed = RunleafCodeLines.split("\t".repeat(2_000)).single()
        assertEquals(" ".repeat(max) + RunleafCodeLines.CUT_MARKER, tabbed.text)

        // A surrogate pair straddling the cut is dropped whole.
        val emoji = RunleafCodeLines.split("a".repeat(max - 1) + "\uD83D\uDE00" + "b".repeat(10)).single()
        assertEquals("a".repeat(max - 1) + RunleafCodeLines.CUT_MARKER, emoji.text)
    }

    @Test
    fun cutsAMegabyteSingleLineFile() {
        val line = RunleafCodeLines.split("z".repeat(1_048_576)).single()
        assertEquals(RunleafCodeLines.MAX_DISPLAY_LINE_LENGTH + RunleafCodeLines.CUT_MARKER.length, line.text.length)
    }
}
