package dev.runleaf.mobile.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class RunleafToolCallCardTest {
    @Test
    fun accessibilityLabelIncludesStatusTitleSubtitleCountsAndError() {
        val label =
            buildToolCallCardAccessibilityLabel(
                status = RunleafToolCallCardStatus.Completed,
                title = "Called edit",
                subtitle = "RunleafListItem.kt",
                additions = 12,
                deletions = 3,
                errorText = null,
            )

        assertEquals("completed, Called edit, RunleafListItem.kt, +12, −3", label)
    }

    @Test
    fun accessibilityLabelOmitsZeroCountsAndEmptyOptionalFields() {
        val label =
            buildToolCallCardAccessibilityLabel(
                status = RunleafToolCallCardStatus.Error,
                title = "Called webfetch",
                subtitle = null,
                additions = 0,
                deletions = null,
                errorText = "Request failed with status 403",
            )

        assertEquals("error, Called webfetch, Request failed with status 403", label)
    }

    @Test
    fun accessibilityLabelUsesTitleOnlyWhenNoOptionalContent() {
        val label =
            buildToolCallCardAccessibilityLabel(
                status = RunleafToolCallCardStatus.Pending,
                title = "Called skill",
                subtitle = "",
                additions = null,
                deletions = null,
                errorText = "",
            )

        assertEquals("pending, Called skill", label)
    }
}
