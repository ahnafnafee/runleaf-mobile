package dev.runleaf.mobile.ui.componentgallery.capture

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.componentgallery.components.ChartsGalleryBandCard
import dev.runleaf.mobile.ui.componentgallery.components.ChartsGalleryBarCard
import dev.runleaf.mobile.ui.componentgallery.components.ChartsGalleryFooterSparkline
import dev.runleaf.mobile.ui.componentgallery.components.ChartsGalleryListItemFooter
import dev.runleaf.mobile.ui.componentgallery.components.ChartsGalleryProportionCard
import dev.runleaf.mobile.ui.componentgallery.components.ChartsGallerySparkline
import dev.runleaf.mobile.ui.componentgallery.components.ChartsGalleryStatTiles
import dev.runleaf.mobile.ui.componentgallery.components.ChartsGalleryStripCard
import dev.runleaf.mobile.ui.componentgallery.components.PickerCardGalleryLocal
import dev.runleaf.mobile.ui.componentgallery.components.PickerCardGalleryNewWorktree
import dev.runleaf.mobile.ui.componentgallery.components.PickerCardGalleryNotGit
import dev.runleaf.mobile.ui.componentgallery.components.SelectableCardGalleryPreview
import dev.runleaf.mobile.ui.componentgallery.components.listGroupGalleryFiles
import dev.runleaf.mobile.ui.componentgallery.components.reorderableGalleryProjects
import dev.runleaf.mobile.ui.components.BadgeGlyph
import dev.runleaf.mobile.ui.components.RunleafChartTone
import dev.runleaf.mobile.ui.components.RunleafFeatureItem
import dev.runleaf.mobile.ui.components.RunleafFeatureItemTone
import dev.runleaf.mobile.ui.components.RunleafKeyValueRow
import dev.runleaf.mobile.ui.components.RunleafKeyValueStyle
import dev.runleaf.mobile.ui.components.RunleafListGroup
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafListItemCaptionMark
import dev.runleaf.mobile.ui.components.RunleafListItemPath
import dev.runleaf.mobile.ui.components.RunleafListItemStatus
import dev.runleaf.mobile.ui.components.RunleafListItemStatusTone
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafListItemTextFlow
import dev.runleaf.mobile.ui.components.RunleafListItemVariant
import dev.runleaf.mobile.ui.components.RunleafOptionCard
import dev.runleaf.mobile.ui.components.RunleafOptionCardPreview
import dev.runleaf.mobile.ui.components.RunleafReorderableList
import dev.runleaf.mobile.ui.components.RunleafReorderableListMenuAction
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderInset
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderTrailing
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderVariant
import dev.runleaf.mobile.ui.components.RunleafSelectableCard
import dev.runleaf.mobile.ui.components.RunleafSkeletonIllustrationTopic
import dev.runleaf.mobile.ui.components.RunleafTagTone
import dev.runleaf.mobile.ui.components.RunleafTreeRow
import dev.runleaf.mobile.ui.components.RunleafTreeRowDisclosure
import dev.runleaf.mobile.ui.components.RunleafTreeRowIcon
import dev.runleaf.mobile.ui.components.RunleafTreeRowState
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.icons.RunleafIcons

internal fun listsCaptures(): List<ComponentCaptureComponent> =
    listOf(
        keyValueRowCaptures(),
        chartsCaptures(),
        listGroupCaptures(),
        listItemCaptures(),
        treeRowCaptures(),
        selectableCardCaptures(),
        optionCardCaptures(),
        pickerCardCaptures(),
        featureItemCaptures(),
        sectionHeaderCaptures(),
        reorderableListCaptures(),
    )

private fun keyValueRowCaptures() =
    ComponentCaptureComponent(
        id = "key-value-row",
        states =
            listOf(
                ComponentCaptureState("inline") { RunleafKeyValueRow(label = "Outcome", value = "Highlighted") },
                ComponentCaptureState("inline-short") { RunleafKeyValueRow(label = "Backend", value = "native") },
                ComponentCaptureState("stacked") {
                    RunleafKeyValueRow(label = "Tokens", value = "12.4k", style = RunleafKeyValueStyle.Stacked)
                },
                ComponentCaptureState("stacked-cost") {
                    RunleafKeyValueRow(label = "Cost", value = "$0.02", style = RunleafKeyValueStyle.Stacked)
                },
            ),
    )

private fun chartsCaptures() =
    ComponentCaptureComponent(
        id = "charts",
        states =
            listOf(
                ComponentCaptureState("band-chart") { ChartsGalleryBandCard() },
                ComponentCaptureState("status-strip") { ChartsGalleryStripCard() },
                ComponentCaptureState("bar-chart") { ChartsGalleryBarCard() },
                ComponentCaptureState("sparkline") { ChartsGallerySparkline(tone = RunleafChartTone.Success, height = 40.dp) },
                ComponentCaptureState("sparkline-gaps-hidden") {
                    ChartsGallerySparkline(tone = RunleafChartTone.Warning, height = 40.dp, showsGaps = false)
                },
                ComponentCaptureState("stat-tiles") { ChartsGalleryStatTiles() },
                ComponentCaptureState("proportion-rows") { ChartsGalleryProportionCard() },
                ComponentCaptureState("list-item-footer") { ChartsGalleryListItemFooter() },
            ),
    )

private fun listGroupCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        rows: Int,
    ) = ComponentCaptureState(id) {
        val files = listGroupGalleryFiles.take(rows)
        RunleafListGroup(itemCount = files.size) { index ->
            RunleafListItem(title = files[index], accessory = RunleafListItemAccessory.Disclosure)
        }
    }
    return ComponentCaptureComponent(
        id = "list-group",
        states = listOf(state("three-rows", 3), state("two-rows", 2), state("one-row", 1), state("empty", 0)),
    )
}

private const val LIST_ITEM_TITLE = "opencode-mobile"
private const val LIST_ITEM_SUBTITLE = "Fix composer outline fade"
private val ReadyStatus = RunleafListItemStatus("Ready", RunleafListItemStatusTone.Success)
private const val LONG_LIST_ITEM_TITLE = "A long session title that gives way before the mark and the time do"
private val RemovedMark = RunleafListItemCaptionMark(RunleafIcons.EyeOff, "Removed from Recents")
private val ListItemLetter = StartDecorator.Letter('O', LetterAccent.Violet)

@Composable
private fun listItemFooter() {
    RunleafListItem(
        title = "Workstation",
        subtitle = "192.168.1.2:4096",
        status = RunleafListItemStatus("Active", RunleafListItemStatusTone.Interactive),
        style = RunleafListItemStyle.Card,
        startDecorator = StartDecorator.Letter('W', LetterAccent.Blue),
        onClick = {},
        footer = { ChartsGalleryFooterSparkline() },
    )
}

private fun listItemCaptures(): ComponentCaptureComponent {
    fun standard(
        id: String,
        title: String = LIST_ITEM_TITLE,
        subtitle: String? = LIST_ITEM_SUBTITLE,
        caption: String? = "2m",
        captionMark: RunleafListItemCaptionMark? = null,
        status: RunleafListItemStatus? = ReadyStatus,
        style: RunleafListItemStyle = RunleafListItemStyle.Plain,
        decorator: StartDecorator = ListItemLetter,
        accessory: RunleafListItemAccessory? = null,
        selected: Boolean = false,
        enabled: Boolean = true,
        pressed: Boolean = false,
        textFlow: RunleafListItemTextFlow = RunleafListItemTextFlow.SingleLine,
        onClick: (() -> Unit)? = {},
    ) = ComponentCaptureState(id, press = if (pressed) CapturePress() else null) {
        RunleafListItem(
            title = title,
            subtitle = subtitle,
            status = status,
            caption = caption,
            captionMark = captionMark,
            selected = selected,
            enabled = enabled,
            style = style,
            startDecorator = decorator,
            accessory = accessory,
            onClick = onClick,
            textFlow = textFlow,
        )
    }

    fun compact(
        id: String,
        title: String,
        caption: String,
        path: RunleafListItemPath,
        status: RunleafListItemStatus,
        captionMark: RunleafListItemCaptionMark? = null,
        decorator: StartDecorator = StartDecorator.Tile('O', LetterAccent.Red, statusDot = status.tone),
        emphasized: Boolean = false,
    ) = ComponentCaptureState(id) {
        RunleafListItem(
            title = title,
            variant = RunleafListItemVariant.Compact,
            path = path,
            titleEmphasized = emphasized,
            status = status,
            caption = caption,
            captionMark = captionMark,
            startDecorator = decorator,
            onClick = {},
        )
    }
    val interactiveDot = StartDecorator.Letter('O', LetterAccent.Violet, statusDot = RunleafListItemStatusTone.Interactive)
    return ComponentCaptureComponent(
        id = "list-item",
        states =
            listOf(
                standard("plain"),
                standard("card", style = RunleafListItemStyle.Card),
                standard("selected", selected = true),
                standard("pressed", pressed = true),
                standard("disabled", enabled = false),
                standard("status-dot", status = null, decorator = interactiveDot),
                standard(
                    "worktree",
                    decorator = StartDecorator.Letter('O', LetterAccent.Violet, RunleafListItemStatusTone.Interactive, worktree = true),
                ),
                standard("emoji-badge", decorator = StartDecorator.Letter(BadgeGlyph.Emoji("🚀"), LetterAccent.Blue)),
                standard(
                    "editable-badge",
                    caption = null,
                    status = null,
                    decorator = StartDecorator.Letter(BadgeGlyph.letter('O'), LetterAccent.Violet, editable = true),
                ),
                standard(
                    "icon-chevron",
                    caption = null,
                    status = null,
                    decorator = StartDecorator.Icon(RunleafIcons.Folder, contentDescription = null),
                    accessory = RunleafListItemAccessory.Disclosure,
                ),
                standard(
                    "icon-circle",
                    title = "All projects",
                    subtitle = "8 projects",
                    caption = null,
                    status = null,
                    decorator = StartDecorator.IconCircle(RunleafIcons.Widgets, contentDescription = null),
                ),
                standard(
                    "icon-circle-success",
                    title = "Connected",
                    subtitle = "192.168.1.2:4096",
                    caption = null,
                    status = null,
                    decorator =
                        StartDecorator.IconCircle(
                            RunleafIcons.Check,
                            contentDescription = null,
                            tone = RunleafListItemStatusTone.Success,
                        ),
                ),
                standard(
                    "toggle",
                    caption = null,
                    status = null,
                    style = RunleafListItemStyle.Card,
                    decorator = StartDecorator.None,
                    accessory = RunleafListItemAccessory.Toggle(checked = true, onCheckedChange = {}),
                    onClick = null,
                ),
                compact(
                    "compact",
                    title = "Keep split pane in step with the sidebar",
                    caption = "now",
                    path = RunleafListItemPath("opencode-mobile", "803-compact-home-rows"),
                    status = RunleafListItemStatus("Running", RunleafListItemStatusTone.Interactive),
                    decorator =
                        StartDecorator.Tile(
                            'O',
                            LetterAccent.Red,
                            statusDot = RunleafListItemStatusTone.Interactive,
                            pulsing = true,
                        ),
                ),
                compact(
                    "compact-emphasized",
                    title = "Bump Android to 1.2.0 and iOS to 1.1.0",
                    caption = "3m ago",
                    path = RunleafListItemPath("opencode-mobile"),
                    status = RunleafListItemStatus("Done", RunleafListItemStatusTone.Success),
                    emphasized = true,
                ),
                standard(
                    "caption-mark",
                    title = LONG_LIST_ITEM_TITLE,
                    subtitle = "~/Projects/acme-invoices",
                    caption = "2h ago",
                    captionMark = RemovedMark,
                    status = RunleafListItemStatus("Running", RunleafListItemStatusTone.Interactive),
                    decorator = StartDecorator.Letter('A', LetterAccent.Cyan),
                ),
                compact(
                    "compact-caption-mark",
                    title = LONG_LIST_ITEM_TITLE,
                    caption = "2h ago",
                    path = RunleafListItemPath("acme-invoices"),
                    status = RunleafListItemStatus("Needs input", RunleafListItemStatusTone.Warning),
                    captionMark = RemovedMark,
                    decorator = StartDecorator.Tile('A', LetterAccent.Cyan),
                ),
                standard(
                    "wrapped",
                    title = "Keep the current layout and move the settings into a separate screen",
                    subtitle =
                        "Every word of a long description stays readable, and the selection mark stays " +
                            "beside the first line of the title however tall the row grows.",
                    caption = null,
                    status = null,
                    style = RunleafListItemStyle.Card,
                    decorator = StartDecorator.Icon(RunleafIcons.RadioButtonUnchecked, contentDescription = null),
                    textFlow = RunleafListItemTextFlow.Wrapped,
                ),
                ComponentCaptureState("footer") { listItemFooter() },
            ),
    )
}

private fun treeRowCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        title: String,
        folder: Boolean = false,
        disclosure: RunleafTreeRowDisclosure = RunleafTreeRowDisclosure.None,
        rowState: RunleafTreeRowState = RunleafTreeRowState.Normal,
        subtitle: String? = null,
        tag: String? = null,
        depth: Int = 0,
        fileTypeIcon: Boolean = false,
    ) = ComponentCaptureState(id) {
        if (fileTypeIcon) {
            RunleafTreeRow(title = title, icon = RunleafTreeRowIcon.FileType(title), depth = depth, onClick = {})
        } else {
            RunleafTreeRow(
                title = title,
                icon = if (folder) RunleafIcons.Folder else RunleafIcons.Description,
                depth = depth,
                subtitle = subtitle,
                disclosure = disclosure,
                state = rowState,
                tag = tag,
                onClick = {},
            )
        }
    }
    return ComponentCaptureComponent(
        id = "tree-row",
        states =
            listOf(
                state("normal", "ContentView.swift"),
                state("selected", "ContentView.swift", rowState = RunleafTreeRowState.Selected),
                state(
                    "loading",
                    "Sources",
                    folder = true,
                    disclosure = RunleafTreeRowDisclosure.Expanded,
                    rowState = RunleafTreeRowState.Loading,
                ),
                state(
                    "dimmed-tag",
                    "node_modules",
                    folder = true,
                    disclosure = RunleafTreeRowDisclosure.Collapsed,
                    rowState = RunleafTreeRowState.Dimmed,
                    tag = "ignored",
                ),
                state("with-subtitle", "FilesView.swift", subtitle = "ios/Runleaf Mobile/UI/Files"),
                state("file-type-icon", "package.json", fileTypeIcon = true),
                state("depth-2", "ContentView.swift", depth = 2),
            ),
    )
}

private fun selectableCardCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        selected: Boolean,
    ) = ComponentCaptureState(id) {
        RunleafSelectableCard(
            title = "Porcelain",
            blurb = "Warm paper and ink.",
            selected = selected,
            onClick = {},
            preview = { SelectableCardGalleryPreview() },
        )
    }
    return ComponentCaptureComponent(id = "selectable-card", states = listOf(state("unselected", false), state("selected", true)))
}

private fun optionCardCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        title: String,
        subtitle: String? = null,
        tag: String? = null,
        tagTone: RunleafTagTone = RunleafTagTone.Accent,
        preview: RunleafSkeletonIllustrationTopic? = null,
        selected: Boolean = false,
        enabled: Boolean = true,
    ) = ComponentCaptureState(id) {
        RunleafOptionCard(
            title = title,
            onClick = {},
            subtitle = subtitle,
            tag = tag,
            tagTone = tagTone,
            preview = preview?.let { RunleafOptionCardPreview.Illustration(it) } ?: RunleafOptionCardPreview.None,
            selected = selected,
            enabled = enabled,
        )
    }
    val activity = RunleafSkeletonIllustrationTopic.TimelineActivityCard
    return ComponentCaptureComponent(
        id = "option-card",
        states =
            listOf(
                state(
                    "selected",
                    "Activity Card",
                    "Running steps on one live card that folds into a summary",
                    "Recommended",
                    preview = activity,
                    selected = true,
                ),
                state(
                    "unselected",
                    "Standard",
                    "Tool cards and groups between the agent's messages",
                    "Current",
                    RunleafTagTone.Neutral,
                    RunleafSkeletonIllustrationTopic.TimelineStandard,
                ),
                state(
                    "long-title",
                    "Activity Card with a longer title",
                    "Running steps on one live card that folds into a summary when the turn ends",
                    "Recommended",
                    preview = activity,
                ),
                state("no-preview", "No preview", "Text-only option"),
                state(
                    "disabled",
                    "Step Rail",
                    "One line per step on a rail, live while the agent works",
                    preview = RunleafSkeletonIllustrationTopic.TimelineStepRail,
                    enabled = false,
                ),
                state("selected-disabled", "Selected and disabled", selected = true, enabled = false),
            ),
    )
}

private fun pickerCardCaptures() =
    ComponentCaptureComponent(
        id = "picker-card",
        alignment = Alignment.TopCenter,
        states =
            listOf(
                ComponentCaptureState("local") { PickerCardGalleryLocal() },
                ComponentCaptureState("new-worktree-compact") { PickerCardGalleryNewWorktree() },
                ComponentCaptureState("disabled-row") { PickerCardGalleryNotGit() },
            ),
    )

private fun featureItemCaptures() =
    ComponentCaptureComponent(
        id = "feature-item",
        states =
            listOf(
                ComponentCaptureState("neutral") {
                    RunleafFeatureItem(
                        title = "Start a session as a draft",
                        body = "Write first, then pick the project and worktree. The session is created when you send.",
                        icon = RunleafIcons.Edit,
                    )
                },
                ComponentCaptureState("title-only") { RunleafFeatureItem(title = "Title only", icon = RunleafIcons.Star) },
                ComponentCaptureState("success") {
                    RunleafFeatureItem(
                        title = "Steadier reconnects",
                        body = "Session Chat picks up where it left off after the network drops.",
                        icon = RunleafIcons.Check,
                        tone = RunleafFeatureItemTone.Success,
                    )
                },
            ),
    )

private fun sectionHeaderCaptures() =
    ComponentCaptureComponent(
        id = "section-header",
        states =
            listOf(
                ComponentCaptureState("label") { RunleafSectionHeader(title = "Server") },
                ComponentCaptureState("plain-with-count") {
                    RunleafSectionHeader(
                        title = "Sources/App/Features/SessionChat",
                        variant = RunleafSectionHeaderVariant.Plain,
                        trailing = RunleafSectionHeaderTrailing.Count(3),
                    )
                },
                ComponentCaptureState("plain-with-action") {
                    RunleafSectionHeader(
                        title = "3 waiting",
                        variant = RunleafSectionHeaderVariant.Plain,
                        trailing = RunleafSectionHeaderTrailing.Action("Clear all") {},
                    )
                },
                ComponentCaptureState("label-with-detail") {
                    RunleafSectionHeader(title = "Globex", trailing = RunleafSectionHeaderTrailing.Detail("3 of 5"))
                },
                ComponentCaptureState("label-with-value") {
                    RunleafSectionHeader(
                        title = "Recent",
                        trailing = RunleafSectionHeaderTrailing.Action("All sessions") {},
                        value = "24h",
                        valueDescription = "Recent window: 24 hours",
                        onClick = {},
                    )
                },
                ComponentCaptureState("flush") {
                    // As in the gallery: the flush header sits on content its container already insets.
                    Column {
                        RunleafSectionHeader(title = "Context breakdown", inset = RunleafSectionHeaderInset.Flush)
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .background(openCodeColor("border-weak-base"), RoundedCornerShape(4.dp)),
                        )
                    }
                },
            ),
    )

private fun reorderableListCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        reorder: Boolean = true,
        contextAction: Boolean = true,
        handles: Boolean = false,
        editAction: Boolean = false,
        press: CapturePress? = null,
    ) = ComponentCaptureState(id, press = press) {
        val items = reorderableGalleryProjects
        RunleafReorderableList(
            items = items,
            key = { it.id },
            onSelect = {},
            canMove = { !it.isAll },
            onMove = if (reorder) ({ _, _ -> }) else null,
            onContextAction = if (contextAction) ({}) else null,
            supportsContextAction = { !it.isAll },
            menuActions = { item ->
                if (editAction && !item.isAll) listOf(RunleafReorderableListMenuAction("Edit icon") {}) else emptyList()
            },
            swipeMenuActions = editAction,
        ) { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (handles && !item.isAll) DragHandle(Modifier.padding(start = 4.dp))
                RunleafListItem(
                    title = item.title,
                    subtitle = item.path,
                    startDecorator =
                        if (item.isAll) {
                            StartDecorator.IconCircle(RunleafIcons.Widgets, null)
                        } else {
                            StartDecorator.Letter(item.title.first(), item.accent)
                        },
                    // Row 2 is the one the contract's row states act on.
                    modifier = if (item == items[1]) Modifier.testTag(CAPTURE_PRESS_TAG) else Modifier,
                )
            }
        }
    }
    return ComponentCaptureComponent(
        id = "reorderable-list",
        states =
            listOf(
                state("long-press-to-lift"),
                state("drag-handles", handles = true),
                state("pressed-row", press = CapturePress()),
                state("lifted-row", press = CapturePress(gesture = CaptureGesture.LongPressHold)),
                state("swiped-open", press = CapturePress(fromEnd = 24.dp, gesture = CaptureGesture.SwipeOpen)),
                state(
                    "swiped-open-two-actions",
                    editAction = true,
                    press = CapturePress(fromEnd = 24.dp, gesture = CaptureGesture.SwipeOpen),
                ),
                state("reorder-off", reorder = false),
                state("context-action-off", contextAction = false),
            ),
    )
}
