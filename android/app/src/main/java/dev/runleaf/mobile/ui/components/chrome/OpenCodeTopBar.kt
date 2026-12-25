package dev.runleaf.mobile.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.theme.LocalRunleafDarkTheme
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.badgeColors
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.icons.RunleafIcons

private val TopBarMinHeight = 56.dp
private val TopBarHorizontalPadding = 12.dp
private val TopBarVerticalPadding = 12.dp
private val TopBarItemSpacing = 8.dp
private val TopBarTitleSpacing = 12.dp

/** Screen-edge inset for the title when leading is None. */
private val TopBarTitleEdgeInsetWhenNoLeading = 18.dp
private val TopBarSubtitleSpacing = 0.dp

/** A minimum: with a large system font the two lines need more, and the bar grows with them. */
private val TopBarTitleBlockMinHeight = 48.dp
private val TopBarSubtitleMetaSpacing = 6.dp
private val TopBarLetterBadgeSize = 16.dp
private val TopBarLetterBadgeRadius = 4.dp
private val TopBarLetterGlyphSize = 9.sp

sealed interface RunleafTopBarSubtitleAccessory {
    data class StatusDot(
        val status: RunleafSessionConnectionStatus,
    ) : RunleafTopBarSubtitleAccessory
}

sealed interface RunleafTopBarSubtitleLeading {
    data class Letter(
        val glyph: BadgeGlyph,
        val accent: LetterAccent,
    ) : RunleafTopBarSubtitleLeading {
        constructor(character: Char, accent: LetterAccent) : this(BadgeGlyph.letter(character), accent)
    }

    /** Worktree checkout. The icon is CallSplit; the subtitle is the checkout name. */
    data object Worktree : RunleafTopBarSubtitleLeading
}

sealed interface RunleafTopBarLeading {
    data object None : RunleafTopBarLeading

    /** [contentDescription] defaults to the localised "Back" (`R.string.top_bar_back`). */
    class Back(
        val onClick: () -> Unit,
        val contentDescription: String? = null,
    ) : RunleafTopBarLeading

    /** [contentDescription] defaults to the localised "Close" (`R.string.component_close`). */
    class Close(
        val onClick: () -> Unit,
        val contentDescription: String? = null,
    ) : RunleafTopBarLeading

    class CustomIcon(
        val imageVector: androidx.compose.ui.graphics.vector.ImageVector,
        val contentDescription: String,
        val onClick: () -> Unit,
    ) : RunleafTopBarLeading
}

sealed interface RunleafTopBarAction {
    class Icon(
        val imageVector: androidx.compose.ui.graphics.vector.ImageVector,
        val contentDescription: String,
        val enabled: Boolean = true,
        val onClick: () -> Unit,
    ) : RunleafTopBarAction

    class Label(
        val title: String,
        val enabled: Boolean = true,
        val onClick: () -> Unit,
    ) : RunleafTopBarAction

    /**
     * Pastes the clipboard's text: a tap reads it and hands it to [onPaste], and does nothing
     * while the clipboard holds no text. iOS draws the system paste control for the same action.
     */
    class Paste(
        val contentDescription: String,
        val enabled: Boolean = true,
        val onPaste: (String) -> Unit,
    ) : RunleafTopBarAction
}

@Composable
fun RunleafTopBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    subtitleLeading: RunleafTopBarSubtitleLeading? = null,
    subtitleAccessory: RunleafTopBarSubtitleAccessory? = null,
    leading: RunleafTopBarLeading = RunleafTopBarLeading.None,
    actions: List<RunleafTopBarAction> = emptyList(),
    showDivider: Boolean = false,
    onTitleClick: (() -> Unit)? = null,
    titleMenuExpanded: Boolean = false,
) {
    require(actions.size <= 3) { "RunleafTopBar supports up to 3 trailing actions." }
    require(actions.count { it is RunleafTopBarAction.Label } <= 1) {
        "RunleafTopBar supports at most 1 labeled trailing action."
    }

    val resolvedTitle = title?.takeIf { it.isNotBlank() }
    val resolvedSubtitle = subtitle?.takeIf { it.isNotBlank() }
    val resolvedLeading =
        if (resolvedSubtitle != null || subtitleAccessory != null) subtitleLeading else null

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = TopBarMinHeight)
                    .padding(horizontal = TopBarHorizontalPadding, vertical = TopBarVerticalPadding),
            horizontalArrangement = Arrangement.spacedBy(TopBarItemSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LeadingControl(leading = leading)

            if (resolvedTitle != null) {
                val titleStartPadding =
                    if (leading == RunleafTopBarLeading.None) {
                        (TopBarTitleEdgeInsetWhenNoLeading - TopBarHorizontalPadding).coerceAtLeast(0.dp)
                    } else {
                        TopBarTitleSpacing
                    }
                TopBarTitleBlock(
                    title = resolvedTitle,
                    subtitle = resolvedSubtitle,
                    subtitleLeading = resolvedLeading,
                    subtitleAccessory = subtitleAccessory,
                    onTitleClick = onTitleClick,
                    titleMenuExpanded = titleMenuExpanded,
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(start = titleStartPadding),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            TrailingActions(actions = actions)
        }

        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun TopBarTitleBlock(
    title: String,
    subtitle: String?,
    subtitleLeading: RunleafTopBarSubtitleLeading?,
    subtitleAccessory: RunleafTopBarSubtitleAccessory?,
    onTitleClick: (() -> Unit)?,
    titleMenuExpanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val titleBlockDescription = titleBlockAccessibilityLabel(title, subtitle, subtitleLeading, subtitleAccessory)
    Box(
        modifier =
            modifier
                .heightIn(min = TopBarTitleBlockMinHeight)
                .semantics {
                    contentDescription = titleBlockDescription
                },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (subtitle != null || subtitleAccessory != null) {
            Column(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalArrangement = Arrangement.spacedBy(TopBarSubtitleSpacing),
            ) {
                TopBarTitleRow(
                    title = title,
                    onTitleClick = onTitleClick,
                    titleMenuExpanded = titleMenuExpanded,
                )
                TopBarSubtitleLine(
                    subtitle = subtitle,
                    subtitleLeading = subtitleLeading,
                    subtitleAccessory = subtitleAccessory,
                )
            }
        } else {
            TopBarTitleRow(
                title = title,
                onTitleClick = onTitleClick,
                titleMenuExpanded = titleMenuExpanded,
                modifier = Modifier.align(Alignment.CenterStart),
            )
        }
    }
}

@Composable
private fun TopBarTitleRow(
    title: String,
    onTitleClick: (() -> Unit)?,
    titleMenuExpanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val titleText = @Composable {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = openCodeColor("text-strong"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (onTitleClick == null) {
        Box(modifier = modifier) { titleText() }
        return
    }
    Row(
        modifier =
            modifier
                .clip(RunleafSmallShape)
                .openCodeFocusRing(RunleafSmallShape)
                .clickable(role = Role.Button, onClick = onTitleClick)
                .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(modifier = Modifier.weight(1f, fill = false)) { titleText() }
        Icon(
            imageVector = RunleafIcons.KeyboardArrowDown,
            contentDescription = null,
            tint = openCodeColor("text-base"),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun TopBarSubtitleLine(
    subtitle: String?,
    subtitleLeading: RunleafTopBarSubtitleLeading?,
    subtitleAccessory: RunleafTopBarSubtitleAccessory?,
) {
    val hasSubtitle = subtitle != null
    val status =
        when (subtitleAccessory) {
            is RunleafTopBarSubtitleAccessory.StatusDot -> subtitleAccessory.status
            null -> null
        }
    val letter = subtitleLeading as? RunleafTopBarSubtitleLeading.Letter
    val worktree = subtitleLeading is RunleafTopBarSubtitleLeading.Worktree

    if (!hasSubtitle && status != null) {
        RunleafConnectionStatusLabel(status = status)
        return
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TopBarSubtitleMetaSpacing),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (letter != null && hasSubtitle) {
            TopBarLetterBadge(glyph = letter.glyph, accent = letter.accent)
        }
        if (worktree && hasSubtitle) {
            Icon(
                imageVector = RunleafIcons.CallSplit,
                contentDescription = stringResource(R.string.component_worktree),
                modifier = Modifier.size(12.dp),
                tint = openCodeColor("icon-strong-base"),
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                // The cap keeps a following status close to a long project name; a lone
                // subtitle (counts, labels) takes the full width so longer translations fit.
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .then(if (status != null) Modifier.widthIn(max = 220.dp) else Modifier),
                style = MaterialTheme.typography.bodySmall,
                color = openCodeColor("text-base"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (hasSubtitle && status != null) {
            Text(
                text = "·",
                style = MaterialTheme.typography.bodySmall,
                color = openCodeColor("text-weaker"),
            )
        }
        if (status != null) {
            RunleafConnectionStatusLabel(status = status)
        }
    }
}

@Composable
private fun TopBarLetterBadge(
    glyph: BadgeGlyph,
    accent: LetterAccent,
) {
    val dark = LocalRunleafDarkTheme.current
    val (fill, tint) = accent.badgeColors(dark)
    val letter = glyph.text
    val isEmoji = glyph is BadgeGlyph.Emoji
    val textMeasurer = rememberTextMeasurer()
    val textStyle =
        TextStyle(
            color = tint,
            fontSize = if (isEmoji) BadgeGlyphScale.TopBar.emoji else TopBarLetterGlyphSize,
            fontWeight = if (isEmoji) FontWeight.Normal else FontWeight.Bold,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle =
                LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both,
                ),
        )
    Canvas(
        modifier =
            Modifier
                .size(TopBarLetterBadgeSize)
                .clip(RoundedCornerShape(TopBarLetterBadgeRadius))
                .background(fill)
                .semantics { hideFromAccessibility() },
    ) {
        val layout = textMeasurer.measure(text = AnnotatedString(letter), style = textStyle)
        if (isEmoji) {
            // An emoji is one picture across several chars: center its whole line box.
            drawText(
                textLayoutResult = layout,
                topLeft = Offset((size.width - layout.size.width) / 2f, (size.height - layout.size.height) / 2f),
            )
            return@Canvas
        }
        // Center on glyph ink bounds; layout width/side bearings leave O/etc. visually left-biased.
        val ink = layout.getBoundingBox(0)
        drawText(
            textLayoutResult = layout,
            topLeft =
                Offset(
                    x = (size.width - ink.width) / 2f - ink.left,
                    y = (size.height - ink.height) / 2f - ink.top,
                ),
        )
    }
}

@Composable
private fun titleBlockAccessibilityLabel(
    title: String,
    subtitle: String?,
    subtitleLeading: RunleafTopBarSubtitleLeading?,
    subtitleAccessory: RunleafTopBarSubtitleAccessory?,
): String {
    val parts = mutableListOf<String>()
    if (subtitle != null) {
        val letter =
            (subtitleLeading as? RunleafTopBarSubtitleLeading.Letter)
                ?.glyph
                ?.text
        parts +=
            when {
                letter != null -> stringResource(R.string.component_top_bar_project_subtitle, letter, subtitle)
                subtitleLeading is RunleafTopBarSubtitleLeading.Worktree ->
                    stringResource(R.string.component_top_bar_worktree_subtitle, subtitle)
                else -> subtitle
            }
    }
    when (subtitleAccessory) {
        is RunleafTopBarSubtitleAccessory.StatusDot ->
            parts += subtitleAccessory.status.accessibilityLabel()
        null -> Unit
    }
    return if (parts.isEmpty()) title else parts.joinToString(prefix = "$title, ", separator = ", ")
}

@Composable
private fun LeadingControl(leading: RunleafTopBarLeading) {
    when (leading) {
        RunleafTopBarLeading.None -> Unit
        is RunleafTopBarLeading.Back -> {
            // ArrowBack auto-mirrors (icons/manifest.yaml), so it points to the leading edge in RTL.
            RunleafButton(
                variant =
                    RunleafButtonVariant.IconCircle(
                        RunleafIcons.ArrowBack,
                        leading.contentDescription ?: stringResource(R.string.top_bar_back),
                    ),
                contrast = RunleafButtonContrast.Low,
                onClick = leading.onClick,
            )
        }
        is RunleafTopBarLeading.Close ->
            RunleafButton(
                variant =
                    RunleafButtonVariant.IconCircle(
                        RunleafIcons.Close,
                        leading.contentDescription ?: stringResource(R.string.component_close),
                    ),
                contrast = RunleafButtonContrast.Low,
                onClick = leading.onClick,
            )
        is RunleafTopBarLeading.CustomIcon ->
            RunleafButton(
                variant = RunleafButtonVariant.IconCircle(leading.imageVector, leading.contentDescription),
                contrast = RunleafButtonContrast.Low,
                onClick = leading.onClick,
            )
    }
}

@Composable
private fun TrailingActions(actions: List<RunleafTopBarAction>) {
    if (actions.isEmpty()) return

    Row(
        horizontalArrangement = Arrangement.spacedBy(TopBarItemSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEach { action ->
            when (action) {
                is RunleafTopBarAction.Icon ->
                    RunleafButton(
                        variant = RunleafButtonVariant.IconCircle(action.imageVector, action.contentDescription),
                        enabled = action.enabled,
                        contrast = RunleafButtonContrast.Low,
                        onClick = action.onClick,
                    )
                is RunleafTopBarAction.Label ->
                    RunleafButton(
                        variant = RunleafButtonVariant.CompactText(action.title),
                        enabled = action.enabled,
                        contrast = RunleafButtonContrast.Low,
                        onClick = action.onClick,
                    )
                is RunleafTopBarAction.Paste -> {
                    val context = LocalContext.current
                    RunleafButton(
                        variant = RunleafButtonVariant.IconCircle(RunleafIcons.ContentPaste, action.contentDescription),
                        enabled = action.enabled,
                        contrast = RunleafButtonContrast.Low,
                        onClick = { context.clipboardText()?.let(action.onPaste) },
                    )
                }
            }
        }
    }
}

/** The clipboard's first item as text, or null when it is empty or holds no text. */
private fun Context.clipboardText(): String? {
    val clipboard = getSystemService(ClipboardManager::class.java) ?: return null
    val item = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0) ?: return null
    return item.coerceToText(this)?.toString()?.takeIf { it.isNotEmpty() }
}

@Composable
private fun RunleafTopBarPreviewContent() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(text = "Title only", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafTopBar(title = "Component Gallery")

        Text(text = "Back + divider", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafTopBar(
            title = "Session",
            leading = RunleafTopBarLeading.Back(onClick = {}),
            showDivider = true,
        )

        Text(text = "Close + icon actions", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafTopBar(
            title = "Session actions",
            leading = RunleafTopBarLeading.Close(onClick = {}),
            actions =
                listOf(
                    RunleafTopBarAction.Icon(RunleafIcons.Search, "Search", onClick = {}),
                    RunleafTopBarAction.Icon(RunleafIcons.MoreVert, "More actions", onClick = {}),
                ),
        )

        Text(text = "Labeled action", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafTopBar(
            title = "Project settings",
            actions = listOf(RunleafTopBarAction.Label("Done", onClick = {})),
        )

        Text(text = "Disabled action", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafTopBar(
            title = "Rename session",
            leading = RunleafTopBarLeading.CustomIcon(RunleafIcons.Edit, "Edit", onClick = {}),
            actions = listOf(RunleafTopBarAction.Label("Save", enabled = false, onClick = {})),
            showDivider = true,
        )

        Text(text = "Two-line title", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafTopBar(
            title = "Session",
            subtitle = "Importing icons explanation",
            leading = RunleafTopBarLeading.Back(onClick = {}),
            actions = listOf(RunleafTopBarAction.Icon(RunleafIcons.MoreVert, "More actions", onClick = {})),
            showDivider = true,
        )

        Text(text = "Status subtitle", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafTopBar(
            title = "Importing icons explanation",
            subtitleAccessory = RunleafTopBarSubtitleAccessory.StatusDot(RunleafSessionConnectionStatus.Live),
            leading = RunleafTopBarLeading.Back(onClick = {}),
            actions = listOf(RunleafTopBarAction.Icon(RunleafIcons.MoreVert, "More actions", onClick = {})),
            showDivider = true,
        )

        Text(text = "Project + status", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafTopBar(
            title = "Wire session project chrome",
            subtitle = "opencode-mobile",
            subtitleLeading = RunleafTopBarSubtitleLeading.Letter('O', LetterAccent.Blue),
            subtitleAccessory = RunleafTopBarSubtitleAccessory.StatusDot(RunleafSessionConnectionStatus.Live),
            leading = RunleafTopBarLeading.Back(onClick = {}),
            actions = listOf(RunleafTopBarAction.Icon(RunleafIcons.MoreVert, "More actions", onClick = {})),
            showDivider = true,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafTopBarLightPreview() {
    RunleafTheme(darkTheme = false) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RunleafTopBarPreviewContent()
        }
    }
}

@Preview(showBackground = true, fontScale = 2f)
@Composable
private fun RunleafTopBarLargeTextPreview() {
    RunleafTheme(darkTheme = false) {
        RunleafTopBarPreviewContent()
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafTopBarDarkPreview() {
    RunleafTheme(darkTheme = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RunleafTopBarPreviewContent()
        }
    }
}
