package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafListItemCaptionMark
import dev.runleaf.mobile.ui.components.RunleafListItemPath
import dev.runleaf.mobile.ui.components.RunleafListItemStatus
import dev.runleaf.mobile.ui.components.RunleafListItemStatusTone
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafListItemSubtitleSegment
import dev.runleaf.mobile.ui.components.RunleafListItemSubtitleTone
import dev.runleaf.mobile.ui.components.RunleafListItemTextFlow
import dev.runleaf.mobile.ui.components.RunleafListItemVariant
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.icons.RunleafIcons

private enum class GalleryDecoratorKind {
    None,
    Letter,
    LetterWorktree,
    Icon,
    IconCircle,
    IconCircleSuccess,
    ;

    val label: String
        get() =
            when (this) {
                None -> "None"
                Letter -> "Letter"
                LetterWorktree -> "Letter + worktree"
                Icon -> "Icon"
                IconCircle -> "Icon circle"
                IconCircleSuccess -> "Icon circle success"
            }
}

private enum class GallerySubtitleKind {
    Plain,
    Diff,
    Branch,
    Off,
}

private enum class GalleryFooterKind {
    Off,
    StatusAndCaption,
    StatusOnly,
    CaptionOnly,
}

@Composable
fun ListItemGalleryScreen(modifier: Modifier = Modifier) {
    var selected by rememberSaveable { mutableStateOf(false) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var cardStyle by rememberSaveable { mutableStateOf(false) }
    var subtitleKindName by rememberSaveable { mutableStateOf(GallerySubtitleKind.Plain.name) }
    var footerKindName by rememberSaveable { mutableStateOf(GalleryFooterKind.StatusAndCaption.name) }
    var statusToneName by rememberSaveable { mutableStateOf(RunleafListItemStatusTone.Interactive.name) }
    var decoratorKindName by rememberSaveable { mutableStateOf(GalleryDecoratorKind.None.name) }
    var letterAccentName by rememberSaveable { mutableStateOf(LetterAccent.Violet.name) }
    var toggleOn by rememberSaveable { mutableStateOf(true) }
    var showTitleTag by rememberSaveable { mutableStateOf(false) }

    val decoratorKind =
        try {
            GalleryDecoratorKind.valueOf(decoratorKindName)
        } catch (_: IllegalArgumentException) {
            GalleryDecoratorKind.None
        }
    val letterAccent =
        try {
            LetterAccent.valueOf(letterAccentName)
        } catch (_: IllegalArgumentException) {
            LetterAccent.Violet
        }
    val subtitleKind =
        try {
            GallerySubtitleKind.valueOf(subtitleKindName)
        } catch (_: IllegalArgumentException) {
            GallerySubtitleKind.Plain
        }
    val footerKind =
        try {
            GalleryFooterKind.valueOf(footerKindName)
        } catch (_: IllegalArgumentException) {
            GalleryFooterKind.StatusAndCaption
        }
    val statusTone =
        try {
            RunleafListItemStatusTone.valueOf(statusToneName)
        } catch (_: IllegalArgumentException) {
            RunleafListItemStatusTone.Interactive
        }

    val startDecorator: StartDecorator =
        when (decoratorKind) {
            GalleryDecoratorKind.None -> StartDecorator.None
            GalleryDecoratorKind.Letter -> StartDecorator.Letter('A', letterAccent)
            GalleryDecoratorKind.LetterWorktree ->
                StartDecorator.Letter('A', letterAccent, statusDot = statusTone, worktree = true)
            GalleryDecoratorKind.Icon ->
                StartDecorator.Icon(imageVector = RunleafIcons.Folder, contentDescription = "Folder")
            GalleryDecoratorKind.IconCircle ->
                StartDecorator.IconCircle(imageVector = RunleafIcons.Widgets, contentDescription = "All projects")
            GalleryDecoratorKind.IconCircleSuccess ->
                StartDecorator.IconCircle(
                    imageVector = RunleafIcons.Check,
                    contentDescription = null,
                    tone = RunleafListItemStatusTone.Success,
                )
        }

    val subtitle: String? = if (subtitleKind == GallerySubtitleKind.Plain) "http://127.0.0.1:4096/" else null
    val subtitleSegments =
        if (subtitleKind == GallerySubtitleKind.Diff) {
            listOf(
                RunleafListItemSubtitleSegment("Modified · ", RunleafListItemSubtitleTone.Secondary),
                RunleafListItemSubtitleSegment("+51", RunleafListItemSubtitleTone.Addition),
                RunleafListItemSubtitleSegment(" ", RunleafListItemSubtitleTone.Secondary),
                RunleafListItemSubtitleSegment("−7", RunleafListItemSubtitleTone.Deletion),
            )
        } else if (subtitleKind == GallerySubtitleKind.Branch) {
            listOf(
                RunleafListItemSubtitleSegment("opencode-mobile", RunleafListItemSubtitleTone.Secondary, icon = RunleafIcons.Folder),
            )
        } else {
            null
        }
    val detailSegments =
        if (subtitleKind == GallerySubtitleKind.Branch) {
            listOf(
                RunleafListItemSubtitleSegment(
                    "feature/723-iphone-duo",
                    RunleafListItemSubtitleTone.Tertiary,
                    icon = RunleafIcons.CallSplit,
                ),
                RunleafListItemSubtitleSegment(" · opencode-mobile-723", RunleafListItemSubtitleTone.Tertiary),
            )
        } else {
            null
        }

    val status =
        when (footerKind) {
            GalleryFooterKind.Off, GalleryFooterKind.CaptionOnly -> null
            GalleryFooterKind.StatusAndCaption, GalleryFooterKind.StatusOnly ->
                RunleafListItemStatus(text = "Working · 14m", tone = statusTone)
        }
    val caption =
        when (footerKind) {
            GalleryFooterKind.Off, GalleryFooterKind.StatusOnly -> null
            GalleryFooterKind.StatusAndCaption, GalleryFooterKind.CaptionOnly -> "sidebar-v2-concepts"
        }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "List item", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunleafChoiceBadge(label = "Selected", selected = selected, onClick = { selected = !selected })
                RunleafChoiceBadge(label = "Enabled", selected = enabled, onClick = { enabled = !enabled })
                RunleafChoiceBadge(label = "Title tag", selected = showTitleTag, onClick = { showTitleTag = !showTitleTag })
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Subtitle", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GallerySubtitleKind.entries.forEach { kind ->
                    RunleafChoiceBadge(
                        label = kind.name,
                        selected = subtitleKind == kind,
                        onClick = { subtitleKindName = kind.name },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Footer", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GalleryFooterKind.entries.forEach { kind ->
                    RunleafChoiceBadge(
                        label =
                            when (kind) {
                                GalleryFooterKind.Off -> "Off"
                                GalleryFooterKind.StatusAndCaption -> "Status+Caption"
                                GalleryFooterKind.StatusOnly -> "Status only"
                                GalleryFooterKind.CaptionOnly -> "Caption only"
                            },
                        selected = footerKind == kind,
                        onClick = { footerKindName = kind.name },
                    )
                }
            }
        }

        if (footerKind == GalleryFooterKind.StatusAndCaption || footerKind == GalleryFooterKind.StatusOnly) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Status tone", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RunleafListItemStatusTone.entries.forEach { tone ->
                        RunleafChoiceBadge(
                            label = tone.name,
                            selected = statusTone == tone,
                            onClick = { statusToneName = tone.name },
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Style", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunleafChoiceBadge(label = "Plain", selected = !cardStyle, onClick = { cardStyle = false })
                RunleafChoiceBadge(label = "Card", selected = cardStyle, onClick = { cardStyle = true })
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Start decorator", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GalleryDecoratorKind.entries.forEach { kind ->
                    RunleafChoiceBadge(
                        label = kind.label,
                        selected = decoratorKind == kind,
                        onClick = { decoratorKindName = kind.name },
                    )
                }
            }
        }

        if (decoratorKind == GalleryDecoratorKind.Letter || decoratorKind == GalleryDecoratorKind.LetterWorktree) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Letter accent", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LetterAccent.entries.forEach { accent ->
                        RunleafChoiceBadge(
                            label = accent.name,
                            selected = letterAccent == accent,
                            onClick = { letterAccentName = accent.name },
                        )
                    }
                }
            }
        }

        RunleafListItem(
            title = "Material Design Icons integration plan",
            subtitle = subtitle,
            subtitleSegments = subtitleSegments,
            subtitleReadsLeftToRight = true,
            detailSegments = detailSegments,
            status = status,
            caption = caption,
            titleTag = if (showTitleTag) "git" else null,
            selected = selected,
            enabled = enabled,
            style = if (cardStyle) RunleafListItemStyle.Card else RunleafListItemStyle.Plain,
            startDecorator = startDecorator,
        )

        Text(text = "Title highlight", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafListItem(
            title = "Invoice export retries",
            titleHighlight = 0 until 7,
            subtitle = "~/Projects/acme-invoices",
            subtitleReadsLeftToRight = true,
            caption = "2h ago",
            startDecorator = StartDecorator.Letter('A', LetterAccent.Cyan),
            onClick = {},
        )
        RunleafListItem(
            title = "Invoice export retries",
            titleHighlight = 15 until 22,
            variant = RunleafListItemVariant.Compact,
            path = RunleafListItemPath(project = "acme-invoices"),
            caption = "2h ago",
            startDecorator = StartDecorator.Tile('A', LetterAccent.Cyan),
            onClick = {},
        )

        Text(text = "Caption mark", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        // A muted glyph before the time, read with the row: All sessions marks a session removed from Recents.
        val removedMark = RunleafListItemCaptionMark(RunleafIcons.EyeOff, "Removed from Recents")
        RunleafListItem(
            title = "A long session title that gives way before the mark and the time do",
            subtitle = "~/Projects/acme-invoices",
            subtitleReadsLeftToRight = true,
            status = RunleafListItemStatus(text = "Running", tone = RunleafListItemStatusTone.Interactive),
            caption = "2h ago",
            captionMark = removedMark,
            startDecorator = StartDecorator.Letter('A', LetterAccent.Cyan),
            onClick = {},
        )
        RunleafListItem(
            title = "A long session title that gives way before the mark and the time do",
            variant = RunleafListItemVariant.Compact,
            path = RunleafListItemPath(project = "acme-invoices"),
            status = RunleafListItemStatus(text = "Needs input", tone = RunleafListItemStatusTone.Warning),
            caption = "2h ago",
            captionMark = removedMark,
            startDecorator = StartDecorator.Tile('A', LetterAccent.Cyan),
            onClick = {},
        )

        Text(text = "Detail line", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Column {
            RunleafListItem(
                title = "Code samples request",
                subtitleSegments =
                    listOf(
                        RunleafListItemSubtitleSegment(
                            "opencode-mobile",
                            RunleafListItemSubtitleTone.Secondary,
                            icon = RunleafIcons.Folder,
                        ),
                    ),
                detailSegments =
                    listOf(
                        RunleafListItemSubtitleSegment("main", RunleafListItemSubtitleTone.Tertiary, icon = RunleafIcons.CallSplit),
                    ),
                status = RunleafListItemStatus(text = "Done", tone = RunleafListItemStatusTone.Success),
                caption = "1h ago",
                startDecorator = StartDecorator.Letter('O', LetterAccent.Red),
                onClick = {},
            )
            RunleafListItem(
                title = "Keep split pane in step with the sidebar",
                subtitleSegments =
                    listOf(
                        RunleafListItemSubtitleSegment(
                            "opencode-mobile-enterprise-edition",
                            RunleafListItemSubtitleTone.Secondary,
                            icon = RunleafIcons.Folder,
                        ),
                    ),
                detailSegments =
                    listOf(
                        RunleafListItemSubtitleSegment(
                            "feature/ope-1042-show-worktree-and-project-on-home-rows",
                            RunleafListItemSubtitleTone.Tertiary,
                            icon = RunleafIcons.CallSplit,
                        ),
                        RunleafListItemSubtitleSegment(" · opencode-mobile-1042", RunleafListItemSubtitleTone.Tertiary),
                    ),
                status = RunleafListItemStatus(text = "Running", tone = RunleafListItemStatusTone.Interactive),
                caption = "13m ago",
                startDecorator = StartDecorator.Letter('O', LetterAccent.Red, worktree = true),
                onClick = {},
            )
        }

        Text(text = "Compact variant", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Column {
            galleryCompactRows.forEach { row ->
                RunleafListItem(
                    title = row.title,
                    variant = RunleafListItemVariant.Compact,
                    path = row.path,
                    titleEmphasized = row.emphasized,
                    status = row.status,
                    caption = row.caption,
                    startDecorator =
                        StartDecorator.Tile(
                            character = row.path.project.first(),
                            accent = row.accent,
                            statusDot = row.status?.tone,
                            pulsing = row.pulsing,
                        ),
                    onClick = {},
                )
            }
        }

        Text(text = "Title tag", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Column {
            RunleafListItem(
                title = "opencode-mobile",
                subtitle = "On Home · 12 folders",
                titleTag = "git",
                startDecorator = StartDecorator.Icon(imageVector = RunleafIcons.Folder, contentDescription = null),
                onClick = {},
            )
            RunleafListItem(
                title = "a-very-long-repository-name-that-truncates-before-the-tag",
                subtitle = "Empty",
                titleTag = "git",
                startDecorator = StartDecorator.Icon(imageVector = RunleafIcons.Folder, contentDescription = null),
                onClick = {},
            )
        }

        Text(text = "New tag", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Column {
            RunleafListItem(
                title = "What's new",
                isNew = true,
                style = RunleafListItemStyle.Card,
                startDecorator = StartDecorator.Icon(imageVector = RunleafIcons.Star, contentDescription = null),
                accessory = RunleafListItemAccessory.Disclosure,
                onClick = {},
            )
        }

        Text(text = "Plain selection", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Column {
            RunleafListItem(
                title = "Unselected session",
                subtitle = "Plain row",
                style = RunleafListItemStyle.Plain,
                onClick = {},
            )
            RunleafListItem(
                title = "Selected session",
                subtitle = "Inset highlight",
                selected = true,
                style = RunleafListItemStyle.Plain,
                onClick = {},
            )
            RunleafListItem(
                title = "Unselected session",
                subtitle = "Plain row",
                style = RunleafListItemStyle.Plain,
                onClick = {},
            )
        }

        Text(text = "Wrapped text", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafListItem(
            title = "Keep the current layout and move the settings into a separate screen",
            subtitle =
                "Every word of a long description stays readable, and the selection mark stays " +
                    "beside the first line of the title however tall the row grows.",
            style = RunleafListItemStyle.Card,
            textFlow = RunleafListItemTextFlow.Wrapped,
            startDecorator = StartDecorator.Icon(RunleafIcons.RadioButtonUnchecked, contentDescription = null),
            onClick = {},
        )

        Text(text = "Trailing", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        RunleafListItem(
            title = "Disclosure",
            subtitle = "Enabled",
            style = RunleafListItemStyle.Card,
            accessory = RunleafListItemAccessory.Disclosure,
            onClick = {},
        )
        RunleafListItem(
            title = "Disclosure",
            subtitle = "Disabled",
            enabled = false,
            style = RunleafListItemStyle.Card,
            accessory = RunleafListItemAccessory.Disclosure,
            onClick = {},
        )
        RunleafListItem(
            title = "Toggle",
            subtitle = "Enabled",
            style = RunleafListItemStyle.Card,
            accessory = RunleafListItemAccessory.Toggle(checked = toggleOn, onCheckedChange = { toggleOn = it }),
        )
        RunleafListItem(
            title = "Toggle",
            subtitle = "Disabled",
            enabled = false,
            style = RunleafListItemStyle.Card,
            accessory = RunleafListItemAccessory.Toggle(checked = false, onCheckedChange = {}),
        )
    }
}

private data class GalleryCompactRow(
    val title: String,
    val path: RunleafListItemPath,
    val accent: LetterAccent,
    val caption: String,
    val status: RunleafListItemStatus? = null,
    val pulsing: Boolean = false,
    val emphasized: Boolean = false,
)

private val galleryCompactRows =
    listOf(
        GalleryCompactRow(
            title = "Better action sheet tool results UI",
            path = RunleafListItemPath("opencode-mobile", "794-readable-tool-results"),
            accent = LetterAccent.Red,
            caption = "4m ago",
            status = RunleafListItemStatus("Running", RunleafListItemStatusTone.Interactive),
            pulsing = true,
        ),
        GalleryCompactRow(
            title = "Skill session image message duplicate prompt",
            path = RunleafListItemPath("opencode-mobile", "skill-image-duplicate-prompt"),
            accent = LetterAccent.Red,
            caption = "6m ago",
            status = RunleafListItemStatus("Done", RunleafListItemStatusTone.Success),
            emphasized = true,
        ),
        GalleryCompactRow(
            title = "Live reload for published sites",
            path = RunleafListItemPath("artifact-publisher", "live-reload"),
            accent = LetterAccent.Violet,
            caption = "35m ago",
            status = RunleafListItemStatus("Retrying · 2", RunleafListItemStatusTone.Warning),
        ),
        GalleryCompactRow(
            title = "Checking open PRs",
            path = RunleafListItemPath("opencode-mobile", "skill-image-duplicate-prompt"),
            accent = LetterAccent.Red,
            caption = "17h ago",
            status = RunleafListItemStatus("Failed", RunleafListItemStatusTone.Error),
            emphasized = true,
        ),
        GalleryCompactRow(
            title = "Fix zsh prompt slowness",
            path = RunleafListItemPath("dotfiles"),
            accent = LetterAccent.Cyan,
            caption = "2h ago",
            status = RunleafListItemStatus("Stopped", RunleafListItemStatusTone.Warning),
            emphasized = true,
        ),
        GalleryCompactRow(
            title = "Idle on the main checkout: no dot, no status",
            path = RunleafListItemPath("opencode-mobile"),
            accent = LetterAccent.Red,
            caption = "2d ago",
        ),
        GalleryCompactRow(
            title = "Long names share line 2 by the 40/60 rule",
            path =
                RunleafListItemPath(
                    "opencode-mobile-enterprise-edition",
                    "ope-1042-show-worktree-and-project-on-home-rows",
                ),
            accent = LetterAccent.Red,
            caption = "13m ago",
            status = RunleafListItemStatus("Ready", RunleafListItemStatusTone.Success),
            emphasized = true,
        ),
        GalleryCompactRow(
            title = "A short project keeps its full width",
            path = RunleafListItemPath("dotfiles", "806-clear-the-worktree-filter-when-it-is-empty"),
            accent = LetterAccent.Cyan,
            caption = "1d ago",
        ),
    )
