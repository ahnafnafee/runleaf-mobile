package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.command.commandTokenHighlightRanges
import dev.runleaf.mobile.markdown.MarkdownDocument
import dev.runleaf.mobile.markdown.MarkdownLinkPreview
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor

private const val OUTGOING_MESSAGE_MAX_WIDTH_FRACTION = 0.80f
private val OutgoingMessageShape = RunleafSmallShape
private val OutgoingMessagePaddingHorizontal = 12.dp
private val OutgoingMessagePaddingVertical = 8.dp
private val OutgoingMessageCornerRadius = dev.runleaf.mobile.theme.RunleafRadius.small
private const val PENDING_STEER_ALPHA = 0.6f

/**
 * A prompt steered into a running turn. Pending: dimmed with a dashed outline and a
 * caption until the next step delivers it. Either way the first of a run of steers
 * carries the "Steering" label.
 */
sealed interface RunleafOutgoingMessageSteering {
    val showsLabel: Boolean

    data class Pending(
        override val showsLabel: Boolean,
    ) : RunleafOutgoingMessageSteering

    data class Delivered(
        override val showsLabel: Boolean,
    ) : RunleafOutgoingMessageSteering

    companion object {
        const val LABEL = "↱ Steering"
    }
}

/** A caption above the bubble that says what kind of prompt it is, e.g. a `/goal` kickoff. */
data class RunleafOutgoingMessageLabel(
    val text: String,
    val icon: ImageVector? = null,
)

private const val OutgoingTruncationRowLayoutId = "truncation-row"

/**
 * A cut text and its truncation row at one width: the wider of the text and the row's natural
 * width, never more than offered, both at the trailing edge, like an uncut bubble hugs its text
 * (the row alone would fill the full width). The text is measured once and never asked for an
 * intrinsic size, which rendered markdown (a table) cannot give. Uncut content goes straight into
 * the bubble's column.
 */
@Composable
private fun OutgoingLimitedTextLayout(
    isLimited: Boolean,
    content: @Composable () -> Unit,
) {
    if (!isLimited) {
        content()
        return
    }
    Layout(content = content) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val rowMeasurable = measurables.firstOrNull { it.layoutId == OutgoingTruncationRowLayoutId }
        val texts = measurables.filter { it !== rowMeasurable }.map { it.measure(loose) }
        val textWidth = texts.maxOfOrNull { it.width } ?: 0
        val rowNaturalWidth = rowMeasurable?.maxIntrinsicWidth(Constraints.Infinity) ?: 0
        val width = maxOf(textWidth, minOf(rowNaturalWidth, constraints.maxWidth)).coerceIn(constraints.minWidth, constraints.maxWidth)
        val row = rowMeasurable?.measure(Constraints.fixedWidth(width))
        val height = texts.sumOf { it.height } + (row?.height ?: 0)
        layout(width, height) {
            var y = 0
            // The text reads from the start edge when the row is wider (#1198).
            texts.forEach { text ->
                text.placeRelative(0, y)
                y += text.height
            }
            row?.placeRelative(0, y)
        }
    }
}

/** A text cut to the part the timeline shows; the bubble ends with a row that opens the rest. */
data class RunleafOutgoingMessageLimit(
    val shownCharacters: Int,
    val totalCharacters: Int,
    /** Opens the whole text. Null: the row is not drawn. */
    val onShowFull: (() -> Unit)?,
)

sealed interface RunleafOutgoingMessageContent {
    /** [limit]: [text] is the shown part of a longer message. */
    data class Text(
        val text: String,
        val renderedMarkdown: MarkdownDocument? = null,
        val limit: RunleafOutgoingMessageLimit? = null,
    ) : RunleafOutgoingMessageContent

    /** [id] names this attachment to [RunleafOutgoingMessage]'s `onImageClick`. */
    data class Attachment(
        val presentation: RunleafAttachmentPresentation,
        val id: String = presentation.id,
    ) : RunleafOutgoingMessageContent

    /** Two or more images sent together, drawn as an [RunleafImageGallery]. */
    data class ImageGallery(
        val id: String,
        val images: List<RunleafGalleryImage>,
    ) : RunleafOutgoingMessageContent
}

/**
 * A user message, trailing-aligned. [metadataLabel] (agent, model) and [sentAtEpochMs] are
 * read by TalkBack but not drawn; dragging the message left reveals [sentAtEpochMs].
 */
@Composable
fun RunleafOutgoingMessage(
    text: String,
    metadataLabel: String,
    modifier: Modifier = Modifier,
    sentAtEpochMs: Long? = null,
    renderedMarkdown: MarkdownDocument? = null,
    attachments: List<RunleafAttachmentPresentation> = emptyList(),
    content: List<RunleafOutgoingMessageContent>? = null,
    steering: RunleafOutgoingMessageSteering? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    /**
     * Opens the viewer on image [index] of content [contentId] (an [RunleafOutgoingMessageContent.ImageGallery]
     * or an image [RunleafOutgoingMessageContent.Attachment]). Null: single images open their own viewer.
     */
    onImageClick: ((contentId: String, index: Int) -> Unit)? = null,
    /** Drawn above the bubble in the caption style, like the Steering label. */
    label: RunleafOutgoingMessageLabel? = null,
    /** Link Cards at the end of the last text bubble; none draws the message as before. */
    links: List<MarkdownLinkPreview> = emptyList(),
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd,
    ) {
        val maxBubbleWidth = maxWidth * OUTGOING_MESSAGE_MAX_WIDTH_FRACTION
        val resolvedContent =
            content ?: buildList {
                if (text.isNotBlank()) add(RunleafOutgoingMessageContent.Text(text, renderedMarkdown))
                attachments.forEach { add(RunleafOutgoingMessageContent.Attachment(it)) }
            }
        val bubbleColor = openCodeColor("surface-interactive-weak")
        val bubbleTextColor = openCodeColor("text-strong")
        val time = rememberRunleafMessageTime(sentAtEpochMs)
        val accessibilityValue = outgoingMessageAccessibilityValue(metadataLabel, time)
        val isPending = steering is RunleafOutgoingMessageSteering.Pending
        val captionColor = openCodeColor("text-weak")
        val dashColor = openCodeColor("text-weaker")
        val linkCardsPart = resolvedContent.lastOrNull { it is RunleafOutgoingMessageContent.Text }

        RunleafTimeReveal(time = time) {
            Column(
                modifier = Modifier.widthIn(max = maxBubbleWidth),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (label != null) {
                    Row(
                        modifier = Modifier.semantics(mergeDescendants = true) { heading() },
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        label.icon?.let { icon ->
                            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = captionColor)
                        }
                        Text(text = label.text, style = MaterialTheme.typography.labelMedium, color = captionColor)
                    }
                }
                if (steering?.showsLabel == true) {
                    Text(
                        text = RunleafOutgoingMessageSteering.LABEL,
                        style = MaterialTheme.typography.labelMedium,
                        color = captionColor,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                resolvedContent.forEach { part ->
                    when (part) {
                        is RunleafOutgoingMessageContent.Text ->
                            Surface(
                                modifier =
                                    Modifier
                                        .widthIn(max = maxBubbleWidth)
                                        .then(if (isPending) Modifier.pendingSteerOutline(dashColor) else Modifier)
                                        // Dims the whole bubble (fill, plain text and markdown); the outline stays full.
                                        .alpha(if (isPending) PENDING_STEER_ALPHA else 1f)
                                        .clip(OutgoingMessageShape)
                                        .openCodeFocusRing(OutgoingMessageShape)
                                        .openCodeSecondaryClick(enabled = onLongClick != null) { onLongClick?.invoke() }
                                        .then(
                                            outgoingMessageInteractionModifier(
                                                onClick = onClick,
                                                onLongClick = onLongClick,
                                                accessibilityValue = accessibilityValue,
                                            ),
                                        ),
                                shape = OutgoingMessageShape,
                                color = bubbleColor,
                                contentColor = bubbleTextColor,
                            ) {
                                Column(
                                    modifier =
                                        Modifier.padding(
                                            horizontal = OutgoingMessagePaddingHorizontal,
                                            vertical = OutgoingMessagePaddingVertical,
                                        ),
                                    horizontalAlignment = Alignment.End,
                                ) {
                                    OutgoingLimitedTextLayout(isLimited = part.limit != null) {
                                        if (part.limit != null && part.text.isEmpty()) {
                                            // Nothing shown before the cut: the bubble holds the row only.
                                        } else if (part.renderedMarkdown != null) {
                                            RunleafRenderedMarkdown(
                                                document = part.renderedMarkdown,
                                                variant = RunleafRenderedMarkdownVariant.OutgoingMessage,
                                                modifier = Modifier.widthIn(max = maxBubbleWidth - OutgoingMessagePaddingHorizontal * 2),
                                            )
                                        } else {
                                            val highlights = commandTokenHighlightRanges(part.text)
                                            val highlightColor = openCodeColor("syntax-type")
                                            Text(
                                                text =
                                                    if (highlights.isEmpty()) {
                                                        AnnotatedString(part.text)
                                                    } else {
                                                        buildAnnotatedString {
                                                            append(part.text)
                                                            highlights.forEach { highlight ->
                                                                addStyle(
                                                                    SpanStyle(color = highlightColor),
                                                                    highlight.first,
                                                                    highlight.last + 1,
                                                                )
                                                            }
                                                        }
                                                    },
                                                // A message reads in its own direction, as Rendered Markdown does.
                                                style = MaterialTheme.typography.bodyLarge.ownParagraphDirection(),
                                                color = bubbleTextColor,
                                                overflow = TextOverflow.Clip,
                                                modifier = Modifier.widthIn(max = maxBubbleWidth - OutgoingMessagePaddingHorizontal * 2),
                                            )
                                        }
                                        val onShowFull = part.limit?.onShowFull
                                        if (part.limit != null && onShowFull != null) {
                                            RunleafTruncationRow(
                                                variant =
                                                    RunleafTruncationRowVariant.FullMessage(
                                                        shownCharacters = part.limit.shownCharacters,
                                                        totalCharacters = part.limit.totalCharacters,
                                                    ),
                                                onClick = onShowFull,
                                                modifier =
                                                    Modifier
                                                        .layoutId(OutgoingTruncationRowLayoutId)
                                                        .widthIn(max = maxBubbleWidth - OutgoingMessagePaddingHorizontal * 2)
                                                        .padding(top = if (part.text.isEmpty()) 0.dp else 8.dp),
                                            )
                                        }
                                    }
                                    if (part === linkCardsPart && links.isNotEmpty()) {
                                        RunleafLinkCards(
                                            links = links,
                                            modifier =
                                                Modifier
                                                    .widthIn(max = maxBubbleWidth - OutgoingMessagePaddingHorizontal * 2)
                                                    .padding(top = 10.dp),
                                        )
                                    }
                                }
                            }

                        is RunleafOutgoingMessageContent.Attachment ->
                            RunleafMessageAttachment(
                                attachment = part.presentation,
                                modifier =
                                    Modifier
                                        .widthIn(max = maxBubbleWidth)
                                        .alpha(if (isPending) PENDING_STEER_ALPHA else 1f),
                                onOpenImage = onImageClick?.let { open -> { open(part.id, 0) } },
                            )

                        is RunleafOutgoingMessageContent.ImageGallery ->
                            RunleafImageGallery(
                                images = part.images,
                                onImageClick = { index -> onImageClick?.invoke(part.id, index) },
                                modifier =
                                    Modifier
                                        .widthIn(max = maxBubbleWidth)
                                        .alpha(if (isPending) PENDING_STEER_ALPHA else 1f),
                            )
                    }
                }
                if (isPending) {
                    Text(
                        text = stringResource(R.string.component_outgoing_message_pending_caption),
                        style = MaterialTheme.typography.labelMedium,
                        color = captionColor,
                    )
                }
            }
        }
    }
}

/** Dashed outline drawn over the bubble edge. */
private fun Modifier.pendingSteerOutline(color: Color): Modifier =
    drawWithContent {
        drawContent()
        val strokeWidth = 1.dp.toPx()
        val inset = strokeWidth / 2
        drawRoundRect(
            color = color,
            topLeft = Offset(inset, inset),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = CornerRadius(OutgoingMessageCornerRadius.toPx()),
            style =
                Stroke(
                    width = strokeWidth,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                ),
        )
    }

/**
 * The agent and model ([metadataLabel]) and the time the drag reveal hides from TalkBack,
 * plus the day when the message is not from today. [time] is already in the reader's locale.
 */
fun outgoingMessageAccessibilityValue(
    metadataLabel: String,
    time: RunleafMessageTime?,
): String {
    val details = listOfNotNull(metadataLabel.ifEmpty { null }, time?.time).joinToString(" · ")
    return listOfNotNull(time?.day, details.ifEmpty { null }).joinToString(", ")
}

@Composable
private fun outgoingMessageInteractionModifier(
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
    accessibilityValue: String,
): Modifier {
    val showActions = stringResource(R.string.component_outgoing_message_show_actions)
    val label = stringResource(R.string.component_outgoing_message_label)
    val labelWithActions = stringResource(R.string.component_outgoing_message_label_with_actions)
    return when {
        onLongClick != null ->
            Modifier
                .combinedClickable(
                    onClick = onClick ?: {},
                    onLongClick = onLongClick,
                    onLongClickLabel = showActions,
                    role = Role.Button,
                ).semantics {
                    contentDescription = label
                    if (accessibilityValue.isNotEmpty()) stateDescription = accessibilityValue
                }

        onClick != null ->
            Modifier
                .clickable(onClick = onClick)
                .semantics {
                    role = Role.Button
                    contentDescription = labelWithActions
                    if (accessibilityValue.isNotEmpty()) stateDescription = accessibilityValue
                }

        accessibilityValue.isNotEmpty() -> Modifier.semantics { stateDescription = accessibilityValue }

        else -> Modifier
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafOutgoingMessageShortPreview() {
    RunleafTheme(darkTheme = false) {
        RunleafOutgoingMessage(
            text = "Based on the standard 2026 pricing for DHL in Germany, confirm the package class.",
            metadataLabel = "Build · DeepSeek V4 Flash",
            sentAtEpochMs = System.currentTimeMillis(),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafOutgoingMessageLongPreview() {
    RunleafTheme(darkTheme = true) {
        RunleafOutgoingMessage(
            text = OutgoingMessageLongPreviewText,
            metadataLabel = "Build · DeepSeek V4 Flash",
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafOutgoingMessageSteeringPreview() {
    RunleafTheme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RunleafOutgoingMessage(
                text = "Use the staging bucket instead.",
                metadataLabel = "Build · DeepSeek V4 Flash",
                steering = RunleafOutgoingMessageSteering.Delivered(showsLabel = true),
            )
            RunleafOutgoingMessage(
                text = "And skip the migration step.",
                metadataLabel = "Build · DeepSeek V4 Flash",
                steering = RunleafOutgoingMessageSteering.Pending(showsLabel = false),
            )
        }
    }
}

private val OutgoingMessageLongPreviewText =
    """
    Based on the standard 2026 pricing for DHL in Germany, compare the Alleskoenner package to the smaller parcel options.
    Include the likely dimensions, weight limits, and the tradeoffs a customer should consider before choosing it.
    Keep the answer practical and note where pricing depends on the booking channel or destination.
    Then summarize the recommendation in one concise sentence for a mobile chat user.
    """.trimIndent()
