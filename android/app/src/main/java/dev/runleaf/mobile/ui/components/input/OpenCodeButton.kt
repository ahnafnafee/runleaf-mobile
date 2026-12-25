package dev.runleaf.mobile.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.RunleafPillShape
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.icons.RunleafIcons

private val RunleafButtonCornerRadius = RunleafSmallShape
internal val RunleafButtonBorderWidth = 1.dp
internal val RunleafButtonTextHorizontalPadding = 14.dp
internal val RunleafButtonTextVerticalPadding = 10.dp
private val RunleafButtonFullMinHeight = 48.dp
internal val RunleafButtonCompactMinHeight = 40.dp
private val RunleafButtonIconSquareSize = 40.dp
private val RunleafButtonIconCircleSize = 40.dp
private val RunleafButtonIconSize = 18.dp
private val RunleafButtonPillMinWidth = 96.dp
private val RunleafButtonPillHorizontalPadding = 18.dp
private const val OPEN_CODE_BUTTON_PILL_MIN_LABEL_SCALE = 0.7f

sealed interface RunleafButtonVariant {
    data class FullWidthText(
        val title: String,
    ) : RunleafButtonVariant

    data class CompactText(
        val title: String,
    ) : RunleafButtonVariant

    /**
     * Fully rounded ends, hugging its label. The label stays on one line at any text size: it
     * shrinks first, then truncates.
     */
    data class PillText(
        val title: String,
    ) : RunleafButtonVariant

    data class Link(
        val title: String,
    ) : RunleafButtonVariant

    data class IconSquare(
        val imageVector: ImageVector,
        val contentDescription: String? = null,
    ) : RunleafButtonVariant

    data class IconCircle(
        val imageVector: ImageVector,
        val contentDescription: String? = null,
    ) : RunleafButtonVariant

    data class IconCircleText(
        val text: String,
        val contentDescription: String? = null,
    ) : RunleafButtonVariant
}

enum class RunleafButtonContrast {
    High,
    Low,
    Accent,
    Destructive,

    /**
     * Text only: no fill and no hairline, secondary ink, the same height as other buttons. The
     * quiet way out next to a primary action (Close while waiting).
     */
    Text,
}

enum class RunleafButtonSize {
    Large,
    Medium,
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RunleafButton(
    variant: RunleafButtonVariant,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contrast: RunleafButtonContrast = RunleafButtonContrast.High,
    size: RunleafButtonSize = RunleafButtonSize.Medium,
    onLongClick: (() -> Unit)? = null,
) {
    if (variant is RunleafButtonVariant.Link) {
        Text(
            text = variant.title,
            modifier =
                modifier
                    .openCodeFocusRing(RunleafButtonCornerRadius, enabled)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            style =
                MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline,
                ),
            color = if (enabled) openCodeColor("text-strong") else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val targetColors = openCodeButtonColors(contrast, enabled)
    val targetContainer = targetColors.container
    val targetBorder = targetColors.border
    val targetContent = targetColors.content
    val isAccent = contrast == RunleafButtonContrast.Accent
    val accentColorSpring =
        spring<Color>(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow,
        )
    val animatedContainer by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = accentColorSpring,
        label = "RunleafButton container",
    )
    val animatedBorder by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = accentColorSpring,
        label = "RunleafButton border",
    )
    val animatedContent by animateColorAsState(
        targetValue = targetContent,
        animationSpec = accentColorSpring,
        label = "RunleafButton content",
    )
    val containerColor = if (isAccent) animatedContainer else targetContainer
    val borderColor = if (isAccent) animatedBorder else targetBorder
    val contentColor = if (isAccent) animatedContent else targetContent
    val accentScale by animateFloatAsState(
        targetValue = if (isAccent && !enabled) 0.96f else 1f,
        animationSpec =
            spring(
                dampingRatio = 0.68f,
                stiffness = Spring.StiffnessMediumLow,
            ),
        label = "RunleafButton accent scale",
    )

    val variantMinHeight =
        when (size) {
            RunleafButtonSize.Large -> RunleafButtonFullMinHeight
            RunleafButtonSize.Medium -> RunleafButtonCompactMinHeight
        }
    val iconSize =
        when (size) {
            RunleafButtonSize.Large -> 48.dp
            RunleafButtonSize.Medium -> 40.dp
        }
    val variantModifier =
        when (variant) {
            is RunleafButtonVariant.FullWidthText -> Modifier.fillMaxWidth().defaultMinSize(minHeight = variantMinHeight)
            is RunleafButtonVariant.CompactText -> Modifier.defaultMinSize(minHeight = variantMinHeight)
            is RunleafButtonVariant.PillText ->
                Modifier.defaultMinSize(minWidth = RunleafButtonPillMinWidth, minHeight = variantMinHeight)
            is RunleafButtonVariant.IconSquare -> Modifier.size(iconSize)
            is RunleafButtonVariant.IconCircle -> Modifier.size(iconSize)
            is RunleafButtonVariant.IconCircleText -> Modifier.size(iconSize)
            is RunleafButtonVariant.Link -> Modifier
        }
    val shape =
        when (variant) {
            is RunleafButtonVariant.IconCircle -> CircleShape
            is RunleafButtonVariant.IconCircleText -> CircleShape
            is RunleafButtonVariant.PillText -> RunleafPillShape
            else -> RunleafButtonCornerRadius
        }

    val haptic = LocalHapticFeedback.current
    // Icon-only buttons carry their label on the clickable node itself, so it is
    // announced (and listed by accessibility tooling) whether or not it is enabled.
    val iconLabel =
        when (variant) {
            is RunleafButtonVariant.IconSquare -> variant.contentDescription
            is RunleafButtonVariant.IconCircle -> variant.contentDescription
            is RunleafButtonVariant.IconCircleText -> variant.contentDescription
            else -> null
        }
    val clickable =
        if (onLongClick != null) {
            Modifier.combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
        } else {
            Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        }
    val interaction =
        iconLabel?.let { label -> clickable.semantics { contentDescription = label } } ?: clickable
    Surface(
        modifier =
            modifier
                .then(variantModifier)
                .graphicsLayer {
                    scaleX = accentScale
                    scaleY = accentScale
                }.clip(shape)
                .openCodeFocusRing(shape, enabled)
                .openCodeSecondaryClick(enabled = enabled && onLongClick != null) { onLongClick?.invoke() }
                .then(interaction),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(RunleafButtonBorderWidth, borderColor),
    ) {
        when (variant) {
            is RunleafButtonVariant.FullWidthText ->
                Box(
                    modifier =
                        Modifier.padding(
                            horizontal = RunleafButtonTextHorizontalPadding,
                            vertical = RunleafButtonTextVerticalPadding,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = variant.title, style = MaterialTheme.typography.labelLarge)
                }
            is RunleafButtonVariant.CompactText ->
                Box(
                    modifier =
                        Modifier.padding(
                            horizontal = RunleafButtonTextHorizontalPadding,
                            vertical = RunleafButtonTextVerticalPadding,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = variant.title,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                }
            is RunleafButtonVariant.PillText -> PillLabel(title = variant.title, color = contentColor)
            is RunleafButtonVariant.IconSquare ->
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = variant.imageVector,
                        contentDescription = null,
                        modifier = Modifier.size(RunleafButtonIconSize),
                        tint = contentColor,
                    )
                }
            is RunleafButtonVariant.IconCircle ->
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = variant.imageVector,
                        contentDescription = null,
                        modifier = Modifier.size(RunleafButtonIconSize),
                        tint = contentColor,
                    )
                }
            is RunleafButtonVariant.IconCircleText ->
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = variant.text,
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor,
                    )
                }
            is RunleafButtonVariant.Link -> Unit
        }
    }
}

@Composable
private fun PillLabel(
    title: String,
    color: Color,
) {
    val style = MaterialTheme.typography.labelLarge
    Box(
        modifier =
            Modifier.padding(
                horizontal = RunleafButtonPillHorizontalPadding,
                vertical = RunleafButtonTextVerticalPadding,
            ),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = title,
            style = style.copy(color = color, textAlign = TextAlign.Center),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            autoSize =
                TextAutoSize.StepBased(
                    minFontSize = style.fontSize * OPEN_CODE_BUTTON_PILL_MIN_LABEL_SCALE,
                    maxFontSize = style.fontSize,
                ),
        )
    }
}

/** Fill, border and content colors of a filled [RunleafButton]; [RunleafSplitButton] shares them. */
internal data class RunleafButtonColors(
    val container: Color,
    val border: Color,
    val content: Color,
)

@Composable
internal fun openCodeButtonColors(
    contrast: RunleafButtonContrast,
    enabled: Boolean,
): RunleafButtonColors {
    if (contrast == RunleafButtonContrast.Text) {
        // No fill or hairline in any state; press feedback is the clickable's ripple, as for Low.
        return RunleafButtonColors(
            container = Color.Transparent,
            border = Color.Transparent,
            content = openCodeColor(if (enabled) "text-base" else "text-weak"),
        )
    }
    val disabledAccent = lerp(openCodeColor("surface-raised-base"), openCodeColor("interactive"), 0.10f)
    return RunleafButtonColors(
        container =
            when {
                !enabled && contrast == RunleafButtonContrast.Accent -> disabledAccent
                !enabled -> MaterialTheme.colorScheme.surfaceVariant
                contrast == RunleafButtonContrast.Low -> MaterialTheme.colorScheme.surfaceVariant
                contrast == RunleafButtonContrast.Accent -> openCodeColor("interactive")
                contrast == RunleafButtonContrast.Destructive -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurface
            },
        border =
            when {
                !enabled && contrast == RunleafButtonContrast.Accent -> disabledAccent
                !enabled -> MaterialTheme.colorScheme.outlineVariant
                contrast == RunleafButtonContrast.Low -> MaterialTheme.colorScheme.outlineVariant
                contrast == RunleafButtonContrast.Accent -> openCodeColor("interactive")
                contrast == RunleafButtonContrast.Destructive -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurface
            },
        content =
            when {
                !enabled && contrast == RunleafButtonContrast.Accent -> openCodeColor("text-weak")
                !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                contrast == RunleafButtonContrast.Low -> MaterialTheme.colorScheme.onSurface
                contrast == RunleafButtonContrast.Accent -> openCodeColor("text-on-brand-base")
                contrast == RunleafButtonContrast.Destructive -> MaterialTheme.colorScheme.onError
                else -> MaterialTheme.colorScheme.surface
            },
    )
}

@Preview(showBackground = true)
@Composable
private fun RunleafButtonFullWidthPreview() {
    RunleafTheme(darkTheme = false) {
        RunleafButton(
            variant = RunleafButtonVariant.FullWidthText("Run"),
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafButtonCompactPreview() {
    RunleafTheme(darkTheme = false) {
        RunleafButton(
            variant = RunleafButtonVariant.CompactText("Build"),
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun RunleafButtonPillPreview() {
    RunleafTheme(darkTheme = false) {
        Column(modifier = Modifier.width(180.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafButton(
                variant = RunleafButtonVariant.PillText("Insert"),
                size = RunleafButtonSize.Large,
                onClick = {},
            )
            RunleafButton(
                variant = RunleafButtonVariant.PillText("Alle Aufnahmen einfügen"),
                size = RunleafButtonSize.Large,
                onClick = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafButtonIconPreview() {
    RunleafTheme(darkTheme = true) {
        RunleafButton(
            variant = RunleafButtonVariant.IconSquare(RunleafIcons.ArrowUpward, "Send"),
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafButtonIconCirclePreview() {
    RunleafTheme(darkTheme = true) {
        RunleafButton(
            variant = RunleafButtonVariant.IconCircle(RunleafIcons.ArrowUpward, "Send"),
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafButtonIconCircleTextPreview() {
    RunleafTheme(darkTheme = true) {
        RunleafButton(
            variant = RunleafButtonVariant.IconCircleText("/", "Open commands"),
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafButtonLowContrastPreview() {
    RunleafTheme(darkTheme = true) {
        RunleafButton(
            variant = RunleafButtonVariant.IconCircle(RunleafIcons.ArrowUpward, "Attach context"),
            contrast = RunleafButtonContrast.Low,
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafButtonTextContrastPreview() {
    RunleafTheme(darkTheme = true) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafButton(
                variant = RunleafButtonVariant.FullWidthText("Close"),
                contrast = RunleafButtonContrast.Text,
                onClick = {},
            )
            RunleafButton(
                variant = RunleafButtonVariant.FullWidthText("Close"),
                contrast = RunleafButtonContrast.Text,
                enabled = false,
                onClick = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafButtonDisabledPreview() {
    RunleafTheme(darkTheme = true) {
        RunleafButton(
            variant = RunleafButtonVariant.FullWidthText("Run"),
            enabled = false,
            onClick = {},
        )
    }
}
