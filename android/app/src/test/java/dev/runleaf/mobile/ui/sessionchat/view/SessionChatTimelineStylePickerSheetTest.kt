package dev.runleaf.mobile.ui.sessionchat.view

import dev.runleaf.mobile.domain.preferences.SessionChatTimelineStyle
import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.ui.components.RunleafSkeletonIllustrationTopic
import dev.runleaf.mobile.ui.components.RunleafTagTone
import dev.runleaf.mobile.ui.sessionchat.SessionChatTimelineStyleOption
import dev.runleaf.mobile.ui.text.english
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionChatTimelineStylePickerSheetTest {
    @Test
    fun tagTone_recommendedIsAccentCurrentAndUntaggedAreNeutral() {
        val options =
            SessionChatTimelineStyleOption.pickerOptions(
                available = SessionChatTimelineStyle.entries,
                current = SessionChatTimelineStyle.StepRail,
            )

        assertEquals(
            listOf(
                SessionChatTimelineStyle.ActivityCard to RunleafTagTone.Accent,
                SessionChatTimelineStyle.Standard to RunleafTagTone.Neutral,
                SessionChatTimelineStyle.StepRail to RunleafTagTone.Neutral,
            ),
            options.map { it.style to it.tagTone },
        )
        assertEquals(SessionChatTimelineStyleOption.CURRENT_TAG, options.last().tag)
    }

    @Test
    fun pickerText_namesEachStyleAndTag() {
        assertEquals(
            listOf("Standard", "Step Rail", "Activity Card"),
            SessionChatTimelineStyle.entries.map { UiText.resource(it.pickerTitle).english() },
        )
        assertEquals(
            "Running steps on one live card that folds into a summary",
            UiText.resource(SessionChatTimelineStyle.ActivityCard.pickerSubtitle).english(),
        )
        val options =
            SessionChatTimelineStyleOption.pickerOptions(
                available = SessionChatTimelineStyle.entries,
                current = SessionChatTimelineStyle.StepRail,
            )
        assertEquals(
            listOf("Recommended", null, "Current"),
            options.map { option -> option.tagText?.let { UiText.resource(it).english() } },
        )
    }

    @Test
    fun illustrationTopic_matchesEachStyle() {
        assertEquals(
            listOf(
                RunleafSkeletonIllustrationTopic.TimelineStandard,
                RunleafSkeletonIllustrationTopic.TimelineStepRail,
                RunleafSkeletonIllustrationTopic.TimelineActivityCard,
            ),
            SessionChatTimelineStyle.entries.map { it.illustrationTopic },
        )
    }
}
