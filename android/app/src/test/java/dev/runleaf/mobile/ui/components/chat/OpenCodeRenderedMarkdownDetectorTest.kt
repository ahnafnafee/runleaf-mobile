package dev.runleaf.mobile.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunleafRenderedMarkdownDetectorTest {
    @Test
    fun shouldRender_complexBlockMarkdown() {
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("# Heading"))
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("- Item"))
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("1. Item"))
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("> quoted"))
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("| A | B |\n|---|---|"))
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("```kotlin\nval answer = 42\n```"))
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("```diff\n+added\n-deleted\n```"))
    }

    @Test
    fun shouldRender_simpleInlineMarkdownWithNativeRenderer() {
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("Use `inline code` here."))
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("Read [the docs](https://example.com)."))
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("This is **important**."))
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("See https://example.com/docs for details."))
        assertTrue(RunleafRenderedMarkdownDetector.shouldRender("Open <https://example.com>."))
        assertFalse(RunleafRenderedMarkdownDetector.shouldRender("First paragraph.\n\nSecond paragraph."))
        assertFalse(RunleafRenderedMarkdownDetector.shouldRender("Plain text stays native."))
    }
}
