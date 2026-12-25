package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.markdown.MarkdownDocument
import dev.runleaf.mobile.markdown.MarkdownLinkPreview
import dev.runleaf.mobile.theme.RunleafRadius
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafSelectionContainer

private val AssistantMessageCornerRadius = RunleafRadius.small
private val AssistantMessagePaddingHorizontal = 12.dp
private val AssistantMessagePaddingVertical = 8.dp

internal const val ASSISTANT_MESSAGE_EMPTY_PLACEHOLDER = "…"

internal fun assistantMessageDisplayText(text: String): String = text.ifBlank { ASSISTANT_MESSAGE_EMPTY_PLACEHOLDER }

/**
 * How the assistant text sits in the timeline: the raised bubble, or plain
 * prose without the bubble chrome.
 */
enum class RunleafAssistantMessagePresentation {
    Bubble,
    Plain,
}

private val AssistantMessagePlainPaddingHorizontal = 4.dp

/**
 * Content wider than this share of the row fills the row, so long replies line
 * up with full-width cards instead of ending just short.
 */
internal const val ASSISTANT_MESSAGE_FILL_ROW_THRESHOLD = 0.8f

/**
 * Whether a bubble whose content measures [contentWidth] against
 * [availableWidth] fills the row. Exactly at the threshold it still hugs.
 */
internal fun assistantMessageFillsRow(
    contentWidth: Float,
    availableWidth: Float,
): Boolean {
    if (availableWidth <= 0f || availableWidth.isInfinite()) return false
    return contentWidth > availableWidth * ASSISTANT_MESSAGE_FILL_ROW_THRESHOLD
}

/**
 * Measures the content once at the available width, then reports either its
 * own width or the full row when it passes [ASSISTANT_MESSAGE_FILL_ROW_THRESHOLD].
 * The content stays at its own size on the leading edge; only modifiers before
 * this one (the bubble background) stretch.
 */
private fun Modifier.assistantMessageWidth(): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minWidth = 0))
        val fills =
            constraints.hasBoundedWidth &&
                assistantMessageFillsRow(placeable.width.toFloat(), constraints.maxWidth.toFloat())
        val width =
            if (fills) constraints.maxWidth else placeable.width.coerceIn(constraints.minWidth, constraints.maxWidth)
        layout(width, placeable.height) {
            placeable.placeRelative(0, 0)
        }
    }

@Composable
fun RunleafAssistantMessage(
    text: String,
    modifier: Modifier = Modifier,
    renderedMarkdown: MarkdownDocument? = null,
    isStreaming: Boolean = false,
    presentation: RunleafAssistantMessagePresentation = RunleafAssistantMessagePresentation.Bubble,
    onTextTap: ((RunleafMessageTapTarget) -> Unit)? = null,
    /** Link Cards under the text; none draws the message as before. */
    links: List<MarkdownLinkPreview> = emptyList(),
) {
    val shape = RoundedCornerShape(AssistantMessageCornerRadius)
    val bubbleModifier =
        when (presentation) {
            // The background sits outside the width rule so it covers the
            // full row when the content passes the fill threshold.
            RunleafAssistantMessagePresentation.Bubble ->
                modifier
                    .widthIn(max = RunleafLayout.AssistantMessageMaxWidth)
                    .background(openCodeColor("surface-raised-base"), shape)
                    .assistantMessageWidth()
                    .padding(
                        horizontal = AssistantMessagePaddingHorizontal,
                        vertical = AssistantMessagePaddingVertical,
                    )
            RunleafAssistantMessagePresentation.Plain ->
                modifier
                    .widthIn(max = RunleafLayout.AssistantMessageMaxWidth)
                    .assistantMessageWidth()
                    .padding(horizontal = AssistantMessagePlainPaddingHorizontal)
        }

    if (links.isEmpty()) {
        AssistantMessageText(text, renderedMarkdown, isStreaming, onTextTap, bubbleModifier)
    } else {
        // Link Cards end the message inside its bubble.
        Column(modifier = bubbleModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AssistantMessageText(text, renderedMarkdown, isStreaming, onTextTap, Modifier)
            RunleafLinkCards(links = links)
        }
    }
}

@Composable
private fun AssistantMessageText(
    text: String,
    renderedMarkdown: MarkdownDocument?,
    isStreaming: Boolean,
    onTextTap: ((RunleafMessageTapTarget) -> Unit)?,
    modifier: Modifier,
) {
    if (renderedMarkdown != null) {
        RunleafRenderedMarkdown(
            document = renderedMarkdown,
            variant = RunleafRenderedMarkdownVariant.AssistantMessage,
            isStreaming = isStreaming,
            modifier = modifier,
            onTextTap = onTextTap,
        )
    } else {
        RunleafSelectionContainer(modifier = Modifier.opensMessageActionsOnTextTap(onTextTap)) {
            Text(
                text = assistantMessageDisplayText(text),
                modifier = modifier,
                // A message reads in its own direction, as Rendered Markdown does.
                style = MaterialTheme.typography.bodyLarge.ownParagraphDirection(),
                color = openCodeColor("text-strong"),
            )
        }
    }
}

@Preview(showBackground = true, name = "Assistant Message Light")
@Composable
private fun RunleafAssistantMessagePreviewLight() {
    RunleafTheme(darkTheme = false) {
        AssistantMessagePreviewColumn()
    }
}

@Preview(showBackground = true, name = "Assistant Message Dark")
@Composable
private fun RunleafAssistantMessagePreviewDark() {
    RunleafTheme(darkTheme = true) {
        AssistantMessagePreviewColumn()
    }
}

@Composable
private fun AssistantMessagePreviewColumn() {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RunleafAssistantMessage(
            text = "The Alleskoenner is the right class for that parcel.",
        )
        RunleafAssistantMessage(
            text =
                "Based on the standard 2026 pricing for DHL in Germany, compare the Alleskoenner " +
                    "package to the smaller parcel options and keep the recommendation practical.",
        )
        RunleafAssistantMessage(text = "")
    }
}
