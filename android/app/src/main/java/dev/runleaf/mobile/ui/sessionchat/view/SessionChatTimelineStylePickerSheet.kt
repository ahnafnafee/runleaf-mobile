package dev.runleaf.mobile.ui.sessionchat.view

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.ProductPresentedScreenViewEffect
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.preferences.SessionChatTimelineStyle
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeight
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafOptionCard
import dev.runleaf.mobile.ui.components.RunleafOptionCardPreview
import dev.runleaf.mobile.ui.components.RunleafSkeletonIllustrationTopic
import dev.runleaf.mobile.ui.components.RunleafTagTone
import dev.runleaf.mobile.ui.components.openCodeBottomSheetContentInset
import dev.runleaf.mobile.ui.sessionchat.SessionChatTimelineStyleOption

/** Skeleton illustration that previews each Timeline Style. */
internal val SessionChatTimelineStyle.illustrationTopic: RunleafSkeletonIllustrationTopic
    get() =
        when (this) {
            SessionChatTimelineStyle.Standard -> RunleafSkeletonIllustrationTopic.TimelineStandard
            SessionChatTimelineStyle.StepRail -> RunleafSkeletonIllustrationTopic.TimelineStepRail
            SessionChatTimelineStyle.ActivityCard -> RunleafSkeletonIllustrationTopic.TimelineActivityCard
        }

/** Picker name of each Timeline Style. */
@get:StringRes
internal val SessionChatTimelineStyle.pickerTitle: Int
    get() =
        when (this) {
            SessionChatTimelineStyle.Standard -> R.string.session_chat_sheet_timeline_style_picker_standard_title
            SessionChatTimelineStyle.StepRail -> R.string.session_chat_sheet_timeline_style_picker_step_rail_title
            SessionChatTimelineStyle.ActivityCard -> R.string.session_chat_sheet_timeline_style_picker_activity_card_title
        }

/** Picker description of each Timeline Style. */
@get:StringRes
internal val SessionChatTimelineStyle.pickerSubtitle: Int
    get() =
        when (this) {
            SessionChatTimelineStyle.Standard -> R.string.session_chat_sheet_timeline_style_picker_standard_subtitle
            SessionChatTimelineStyle.StepRail -> R.string.session_chat_sheet_timeline_style_picker_step_rail_subtitle
            SessionChatTimelineStyle.ActivityCard -> R.string.session_chat_sheet_timeline_style_picker_activity_card_subtitle
        }

/** Tag text for the option's [SessionChatTimelineStyleOption.tag] marker; null when untagged. */
@get:StringRes
internal val SessionChatTimelineStyleOption.tagText: Int?
    get() =
        when (tag) {
            SessionChatTimelineStyleOption.RECOMMENDED_TAG -> R.string.session_chat_sheet_timeline_style_picker_recommended
            SessionChatTimelineStyleOption.CURRENT_TAG -> R.string.session_chat_sheet_timeline_style_picker_current
            else -> null
        }

/** "Recommended" draws the eye with the accent tone; "Current" stays neutral. */
internal val SessionChatTimelineStyleOption.tagTone: RunleafTagTone
    get() = if (tag == SessionChatTimelineStyleOption.RECOMMENDED_TAG) RunleafTagTone.Accent else RunleafTagTone.Neutral

/**
 * One-time Timeline Style picker (#805). Tapping an entry only selects it; the pinned button
 * applies the selection. Swipe, scrim, back, and close call [onDismiss].
 */
@Composable
internal fun SessionChatTimelineStylePickerSheet(
    visible: Boolean,
    options: List<SessionChatTimelineStyleOption>,
    onUse: (SessionChatTimelineStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SESSION_TIMELINE_STYLE_PICKER,
        presentation = ProductAnalytics.Presentation.SHEET,
        visible = visible,
    )
    var selectedWire by rememberSaveable { mutableStateOf(SessionChatTimelineStyleOption.INITIAL_SELECTION.wireValue) }
    LaunchedEffect(visible) {
        if (visible) selectedWire = SessionChatTimelineStyleOption.INITIAL_SELECTION.wireValue
    }
    val selected = SessionChatTimelineStyle.fromWire(selectedWire) ?: SessionChatTimelineStyleOption.INITIAL_SELECTION

    RunleafBottomSheet(
        visible = visible,
        title = stringResource(R.string.session_chat_sheet_timeline_style_picker_title),
        onDismissRequest = onDismiss,
        // Every style stays on screen; only a window too short for all of them scrolls.
        height = RunleafBottomSheetHeight.FitAllContent,
        pinnedBottom = {
            RunleafButton(
                variant =
                    RunleafButtonVariant.FullWidthText(
                        stringResource(
                            R.string.session_chat_sheet_timeline_style_picker_use,
                            stringResource(selected.pickerTitle),
                        ),
                    ),
                onClick = { onUse(selected) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.session_chat_sheet_timeline_style_picker_footnote),
                style = MaterialTheme.typography.bodySmall,
                color = openCodeColor("text-weak"),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        },
    ) {
        Text(
            text = stringResource(R.string.session_chat_sheet_timeline_style_picker_explainer),
            style = MaterialTheme.typography.bodySmall,
            color = openCodeColor("text-base"),
            modifier = Modifier.openCodeBottomSheetContentInset().padding(bottom = 8.dp),
        )
        Column(
            modifier = Modifier.openCodeBottomSheetContentInset(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                RunleafOptionCard(
                    title = stringResource(option.style.pickerTitle),
                    subtitle = stringResource(option.style.pickerSubtitle),
                    tag = option.tagText?.let { stringResource(it) },
                    tagTone = option.tagTone,
                    preview = RunleafOptionCardPreview.Illustration(option.style.illustrationTopic),
                    selected = option.style == selected,
                    onClick = { selectedWire = option.style.wireValue },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SessionChatTimelineStylePickerSheetPreview() {
    RunleafTheme(darkTheme = true) {
        SessionChatTimelineStylePickerSheet(
            visible = true,
            options =
                SessionChatTimelineStyleOption.pickerOptions(
                    available = SessionChatTimelineStyle.entries,
                    current = SessionChatTimelineStyle.Standard,
                ),
            onUse = {},
            onDismiss = {},
        )
    }
}
