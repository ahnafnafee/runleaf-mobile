package dev.runleaf.mobile.ui.componentgallery.capture

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.preferences.AppearanceMode
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.theme.LocalRunleafDarkTheme
import dev.runleaf.mobile.theme.ThemeManager
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.componentgallery.components.chipRowsGalleryProjects
import dev.runleaf.mobile.ui.componentgallery.components.composerSuggestionGalleryCommands
import dev.runleaf.mobile.ui.componentgallery.components.composerSuggestionGalleryMentions
import dev.runleaf.mobile.ui.componentgallery.components.fieldHint
import dev.runleaf.mobile.ui.componentgallery.components.floatingPillGalleryLayouts
import dev.runleaf.mobile.ui.componentgallery.components.sampleValue
import dev.runleaf.mobile.ui.components.BadgeGlyph
import dev.runleaf.mobile.ui.components.CodeColors
import dev.runleaf.mobile.ui.components.RunleafActionPill
import dev.runleaf.mobile.ui.components.RunleafActionPillVariant
import dev.runleaf.mobile.ui.components.RunleafActionTile
import dev.runleaf.mobile.ui.components.RunleafActionTileBadge
import dev.runleaf.mobile.ui.components.RunleafActionTileBadgeTone
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonGroup
import dev.runleaf.mobile.ui.components.RunleafButtonGroupItem
import dev.runleaf.mobile.ui.components.RunleafButtonGroupItemState
import dev.runleaf.mobile.ui.components.RunleafButtonSize
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafChipRows
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafChoiceBadgeVariant
import dev.runleaf.mobile.ui.components.RunleafCodeSnippet
import dev.runleaf.mobile.ui.components.RunleafCodeSnippetSurface
import dev.runleaf.mobile.ui.components.RunleafComposerSuggestionOverlay
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafEmptyStateAction
import dev.runleaf.mobile.ui.components.RunleafFloatingPill
import dev.runleaf.mobile.ui.components.RunleafFloatingPillLayout
import dev.runleaf.mobile.ui.components.RunleafFloatingPillState
import dev.runleaf.mobile.ui.components.RunleafIconEditor
import dev.runleaf.mobile.ui.components.RunleafIconEditorKind
import dev.runleaf.mobile.ui.components.RunleafIconEditorState
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeAction
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeTone
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeVariant
import dev.runleaf.mobile.ui.components.RunleafKeyboardHint
import dev.runleaf.mobile.ui.components.RunleafKeyboardHintTone
import dev.runleaf.mobile.ui.components.RunleafMenuChip
import dev.runleaf.mobile.ui.components.RunleafMenuChipLeading
import dev.runleaf.mobile.ui.components.RunleafMenuChipVariant
import dev.runleaf.mobile.ui.components.RunleafSegmentedControl
import dev.runleaf.mobile.ui.components.RunleafSegmentedControlOption
import dev.runleaf.mobile.ui.components.RunleafServerAddressInput
import dev.runleaf.mobile.ui.components.RunleafSplitButton
import dev.runleaf.mobile.ui.components.RunleafStatusStack
import dev.runleaf.mobile.ui.components.RunleafStatusStackReveal
import dev.runleaf.mobile.ui.components.RunleafStatusStackStyle
import dev.runleaf.mobile.ui.components.RunleafTag
import dev.runleaf.mobile.ui.components.RunleafTagSize
import dev.runleaf.mobile.ui.components.RunleafTagTone
import dev.runleaf.mobile.ui.components.RunleafTextInput
import dev.runleaf.mobile.ui.components.RunleafTextInputKind
import dev.runleaf.mobile.ui.components.RunleafTextSizeSlider
import dev.runleaf.mobile.ui.components.RunleafTurnStatusPill
import dev.runleaf.mobile.ui.components.RunleafTurnStatusPillPhase
import dev.runleaf.mobile.ui.components.bleedHorizontally
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.settings.syntaxSnippet

internal fun controlsCaptures(): List<ComponentCaptureComponent> =
    listOf(
        tagCaptures(),
        menuChipCaptures(),
        actionPillCaptures(),
        actionTileCaptures(),
        floatingPillCaptures(),
        composerSuggestionOverlayCaptures(),
        buttonCaptures(),
        splitButtonCaptures(),
        choiceBadgeCaptures(),
        buttonGroupCaptures(),
        segmentedControlCaptures(),
        chipRowsCaptures(),
        iconEditorCaptures(),
        textSizeSliderCaptures(),
        textInputCaptures(),
        serverAddressInputCaptures(),
        emptyStateCaptures(),
        statusStackCaptures(),
        inlineNoticeCaptures(),
        keyboardHintCaptures(),
        codeSnippetCaptures(),
    )

private const val ANDROID_HAS_TWO_TAG_TONES = "Android tags have Neutral and Accent tones only; Warning and Success are iOS only"

private fun tagCaptures() =
    ComponentCaptureComponent(
        id = "tag",
        states =
            listOf(
                ComponentCaptureState("regular") { RunleafTag(title = "Unofficial") },
                ComponentCaptureState("small") { RunleafTag(title = "git", size = RunleafTagSize.Small) },
                ComponentCaptureState("accent") { RunleafTag(title = "Recommended", tone = RunleafTagTone.Accent) },
                ComponentCaptureState("small-accent") {
                    RunleafTag(title = "Recommended", size = RunleafTagSize.Small, tone = RunleafTagTone.Accent)
                },
            ),
        skipped = listOf(ComponentCaptureSkip("paused", ANDROID_HAS_TWO_TAG_TONES), ComponentCaptureSkip("met", ANDROID_HAS_TWO_TAG_TONES)),
    )

private fun menuChipCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        title: String,
        leading: RunleafMenuChipLeading?,
        selected: Boolean = false,
        enabled: Boolean = true,
        variant: RunleafMenuChipVariant = RunleafMenuChipVariant.Menu,
    ) = ComponentCaptureState(id) {
        RunleafMenuChip(title = title, onClick = {}, leading = leading, selected = selected, enabled = enabled, variant = variant)
    }
    val widgets = RunleafMenuChipLeading.Icon(RunleafIcons.Widgets)
    val archive = RunleafMenuChipLeading.Icon(RunleafIcons.Archive)
    return ComponentCaptureComponent(
        id = "menu-chip",
        states =
            listOf(
                state("default", "All projects", widgets),
                state("selected-choice", "acme-invoices", RunleafMenuChipLeading.Letter('A', LetterAccent.Cyan), selected = true),
                state("emoji-badge", "acme-invoices", RunleafMenuChipLeading.Letter(BadgeGlyph.Emoji("🚀"), LetterAccent.Amber)),
                state("no-leading", "No leading", null),
                state("disabled", "Disabled", widgets, enabled = false),
                state("toggle-off", "Include archived · 3", archive, variant = RunleafMenuChipVariant.Toggle),
                state("toggle-on", "Include archived · 3", archive, selected = true, variant = RunleafMenuChipVariant.Toggle),
                state(
                    "choice",
                    "acme-invoices",
                    RunleafMenuChipLeading.Letter('A', LetterAccent.Cyan),
                    variant = RunleafMenuChipVariant.Choice,
                ),
                state("choice-chosen", "All", widgets, selected = true, variant = RunleafMenuChipVariant.Choice),
            ),
    )
}

private const val EXPAND_PILL_IS_IOS = "Expand Pill exists only on iOS"

private fun actionPillCaptures() =
    ComponentCaptureComponent(
        id = "action-pill",
        alignment = Alignment.Center,
        states =
            listOf(
                ComponentCaptureState("enabled") { RunleafActionPill(variant = RunleafActionPillVariant.ScrollToEnd, onClick = {}) },
                ComponentCaptureState("pressed", press = CapturePress()) {
                    RunleafActionPill(variant = RunleafActionPillVariant.ScrollToEnd, onClick = {})
                },
                ComponentCaptureState("disabled") {
                    RunleafActionPill(variant = RunleafActionPillVariant.ScrollToEnd, onClick = {}, enabled = false)
                },
            ),
        skipped =
            listOf("expand-collapsed", "expand-open", "expand-disabled").map { ComponentCaptureSkip(it, EXPAND_PILL_IS_IOS) },
    )

private fun actionTileCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        badge: RunleafActionTileBadge? = null,
        enabled: Boolean = true,
        pressed: Boolean = false,
    ) = ComponentCaptureState(id, press = if (pressed) CapturePress() else null) {
        // One tile of the two-column palette the tile is built for.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val plug = badge != null
            RunleafActionTile(
                icon = if (plug) RunleafIcons.Plug else RunleafIcons.Add,
                label = if (plug) "MCP servers" else "New",
                onClick = {},
                enabled = enabled,
                badge = badge,
                modifier = Modifier.weight(1f).testTag(CAPTURE_PRESS_TAG),
            )
            Spacer(Modifier.weight(1f))
        }
    }
    return ComponentCaptureComponent(
        id = "action-tile",
        states =
            listOf(
                state("enabled"),
                state("pressed", pressed = true),
                state("disabled", enabled = false),
                state("success-dot", RunleafActionTileBadge(RunleafActionTileBadgeTone.Success)),
                state("warning-dot", RunleafActionTileBadge(RunleafActionTileBadgeTone.Warning)),
                state("error-count", RunleafActionTileBadge(RunleafActionTileBadgeTone.Error, count = 2)),
                state("neutral-count-capped", RunleafActionTileBadge(RunleafActionTileBadgeTone.Neutral, count = 120)),
            ),
    )
}

private fun floatingPillCaptures(): ComponentCaptureComponent {
    val iconLabel = floatingPillGalleryLayouts.first { it.second is RunleafFloatingPillLayout.IconLabel }.second
    val progress = floatingPillGalleryLayouts.first { it.second is RunleafFloatingPillLayout.Progress }.second
    val closable = floatingPillGalleryLayouts.first { it.second is RunleafFloatingPillLayout.Closable }.second

    fun state(
        id: String,
        pillState: RunleafFloatingPillState,
        layout: RunleafFloatingPillLayout = iconLabel,
        compact: Boolean = false,
    ) = ComponentCaptureState(id) {
        RunleafFloatingPill(
            layout = layout,
            state = pillState,
            compact = compact,
            onClick = {},
            onClose = if (layout is RunleafFloatingPillLayout.Closable) ({}) else null,
        )
    }
    return ComponentCaptureComponent(
        id = "floating-pill",
        alignment = Alignment.Center,
        states =
            listOf(
                state("live", RunleafFloatingPillState.Live),
                state("ready", RunleafFloatingPillState.Ready),
                state("attention", RunleafFloatingPillState.NeedsAttention),
                state("error", RunleafFloatingPillState.Error),
                state("done", RunleafFloatingPillState.Done),
                state("compact", RunleafFloatingPillState.Live, compact = true),
                state("closable", RunleafFloatingPillState.Error, layout = closable),
                state("progress", RunleafFloatingPillState.Live, layout = progress),
                ComponentCaptureState("turn-working") { RunleafTurnStatusPill(phase = RunleafTurnStatusPillPhase.Working("Working")) },
                ComponentCaptureState("turn-done") { RunleafTurnStatusPill(phase = RunleafTurnStatusPillPhase.Done) },
            ),
        skipped =
            listOf(
                ComponentCaptureSkip("summary", "The summary layout exists only on iOS"),
                ComponentCaptureSkip("progress-no-known-end", "Android's progress ring always has a fraction"),
            ),
    )
}

private fun composerSuggestionOverlayCaptures() =
    ComponentCaptureComponent(
        id = "composer-suggestion-overlay",
        states =
            listOf(
                ComponentCaptureState("populated-scrolls") {
                    RunleafComposerSuggestionOverlay(items = composerSuggestionGalleryCommands, onSelect = {})
                },
                ComponentCaptureState("two-rows") {
                    RunleafComposerSuggestionOverlay(items = composerSuggestionGalleryCommands.take(2), onSelect = {})
                },
                ComponentCaptureState("mentions") {
                    RunleafComposerSuggestionOverlay(items = composerSuggestionGalleryMentions, onSelect = {})
                },
                ComponentCaptureState("empty") {
                    RunleafComposerSuggestionOverlay(items = emptyList(), onSelect = {}, emptyMessage = "No commands")
                },
            ),
    )

private fun buttonCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        variant: RunleafButtonVariant = RunleafButtonVariant.CompactText("Build"),
        contrast: RunleafButtonContrast = RunleafButtonContrast.High,
        size: RunleafButtonSize = RunleafButtonSize.Medium,
        enabled: Boolean = true,
        pressed: Boolean = false,
        focused: Boolean = false,
        modifier: Modifier = Modifier,
    ) = ComponentCaptureState(id = id, press = if (pressed) CapturePress() else null) {
        RunleafButton(
            variant = variant,
            onClick = {},
            enabled = enabled,
            contrast = contrast,
            size = size,
            modifier = if (focused) rememberKeyboardFocus() else modifier,
        )
    }
    return ComponentCaptureComponent(
        id = "button",
        alignment = Alignment.Center,
        states =
            listOf(
                state("high"),
                state("low", contrast = RunleafButtonContrast.Low),
                state("text", variant = RunleafButtonVariant.CompactText("Close"), contrast = RunleafButtonContrast.Text),
                state("accent", contrast = RunleafButtonContrast.Accent),
                state("destructive", variant = RunleafButtonVariant.CompactText("Delete"), contrast = RunleafButtonContrast.Destructive),
                state("pressed", pressed = true),
                state("focused", focused = true),
                state("disabled", enabled = false),
                state("accent-disabled", contrast = RunleafButtonContrast.Accent, enabled = false),
                state(
                    "text-disabled",
                    variant = RunleafButtonVariant.CompactText("Close"),
                    contrast = RunleafButtonContrast.Text,
                    enabled = false,
                ),
                state("full-width", variant = RunleafButtonVariant.FullWidthText("Run")),
                state("pill", variant = RunleafButtonVariant.PillText("Insert")),
                state(
                    "pill-long-label",
                    variant = RunleafButtonVariant.PillText("Insert every recording into the message"),
                    modifier = Modifier.width(200.dp),
                ),
                state("large", size = RunleafButtonSize.Large),
                state("link", variant = RunleafButtonVariant.Link("Need the server first?")),
                state(
                    "icon-circle",
                    variant = RunleafButtonVariant.IconCircle(RunleafIcons.ArrowUpward, "Send"),
                    contrast = RunleafButtonContrast.Accent,
                ),
                state(
                    "icon-square",
                    variant = RunleafButtonVariant.IconSquare(RunleafIcons.ArrowUpward, "Send"),
                    contrast = RunleafButtonContrast.Low,
                ),
                state(
                    "glyph",
                    variant = RunleafButtonVariant.IconCircleText("/", "Open commands"),
                    contrast = RunleafButtonContrast.Low,
                ),
            ),
        skipped = listOf(ComponentCaptureSkip("subtle", "Android has no Subtle contrast; iOS only")),
    )
}

private fun splitButtonCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        contrast: RunleafButtonContrast,
        title: String,
        enabled: Boolean = true,
        press: CapturePress? = null,
    ) = ComponentCaptureState(id, press = press) {
        Box(Modifier.testTag(CAPTURE_PRESS_TAG)) {
            RunleafSplitButton(
                title = title,
                menuContentDescription = "More options",
                onClick = {},
                onMenu = {},
                enabled = enabled,
                contrast = contrast,
            )
        }
    }
    return ComponentCaptureComponent(
        id = "split-button",
        alignment = Alignment.Center,
        states =
            listOf(
                state("low", RunleafButtonContrast.Low, "Deny"),
                state("high", RunleafButtonContrast.High, "Run"),
                state("disabled", RunleafButtonContrast.Low, "Deny", enabled = false),
                state("high-disabled", RunleafButtonContrast.High, "Run", enabled = false),
                state("label-pressed", RunleafButtonContrast.Low, "Deny", press = CapturePress(fromStart = 16.dp)),
                state("menu-pressed", RunleafButtonContrast.Low, "Deny", press = CapturePress(fromEnd = 12.dp)),
            ),
    )
}

private fun choiceBadgeCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        variant: RunleafChoiceBadgeVariant,
        selected: Boolean = false,
        enabled: Boolean = true,
        pressed: Boolean = false,
    ) = ComponentCaptureState(id, press = if (pressed) CapturePress() else null) {
        RunleafChoiceBadge(label = "Build", selected = selected, enabled = enabled, onClick = {}, variant = variant)
    }
    val standard = RunleafChoiceBadgeVariant.Standard
    val glass = RunleafChoiceBadgeVariant.Glass
    return ComponentCaptureComponent(
        id = "choice-badge",
        alignment = Alignment.Center,
        states =
            listOf(
                state("standard", standard),
                state("standard-selected", standard, selected = true),
                state("standard-disabled", standard, enabled = false),
                state("glass", glass),
                state("glass-selected", glass, selected = true),
                state("glass-pressed", glass, pressed = true),
                state("glass-disabled", glass, enabled = false),
            ),
    )
}

private fun buttonGroupCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        vararg items: RunleafButtonGroupItem,
    ) = ComponentCaptureState(id) { RunleafButtonGroup(items = items.toList()) }
    val close = RunleafButtonGroupItem.Icon(RunleafIcons.Close, "Close", onClick = {})
    return ComponentCaptureComponent(
        id = "button-group",
        alignment = Alignment.Center,
        states =
            listOf(
                state("normal", RunleafButtonGroupItem.Text("Edit", onClick = {}), close),
                state("active", RunleafButtonGroupItem.Text("Done", onClick = {}, state = RunleafButtonGroupItemState.Active), close),
                state("disabled", RunleafButtonGroupItem.Text("Edit", onClick = {}, state = RunleafButtonGroupItemState.Disabled), close),
                state(
                    "icons",
                    RunleafButtonGroupItem.Icon(RunleafIcons.ChevronLeft, "Previous", onClick = {}),
                    RunleafButtonGroupItem.Icon(RunleafIcons.ChevronRight, "Next", onClick = {}),
                ),
            ),
    )
}

/** The Appearance control; [note] adds the caption its settings card draws under it. */
@Composable
private fun AppearanceModeSample(
    selected: AppearanceMode,
    note: Int? = null,
    enabled: Boolean = true,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RunleafSegmentedControl(
            options =
                listOf(
                    RunleafSegmentedControlOption(AppearanceMode.System, stringResource(R.string.appearance_mode_system)),
                    RunleafSegmentedControlOption(AppearanceMode.Light, stringResource(R.string.appearance_mode_light)),
                    RunleafSegmentedControlOption(AppearanceMode.Dark, stringResource(R.string.appearance_mode_dark)),
                ),
            selection = selected,
            onSelect = {},
            enabled = enabled,
        )
        if (note != null) {
            Text(text = stringResource(note), style = MaterialTheme.typography.bodySmall, color = openCodeColor("text-weak"))
        }
    }
}

private fun segmentedControlCaptures(): ComponentCaptureComponent {
    fun counted(
        id: String,
        done: Boolean,
        unseen: Boolean,
    ) = ComponentCaptureState(id) {
        RunleafSegmentedControl(
            options =
                listOf(
                    RunleafSegmentedControlOption(false, "Running", count = 2),
                    RunleafSegmentedControlOption(true, "Done", count = 12, unseen = unseen),
                ),
            selection = done,
            onSelect = {},
        )
    }
    return ComponentCaptureComponent(
        id = "segmented-control",
        states =
            listOf(
                ComponentCaptureState("system") { AppearanceModeSample(AppearanceMode.System, R.string.appearance_mode_note_system) },
                ComponentCaptureState("light") { AppearanceModeSample(AppearanceMode.Light, R.string.appearance_mode_note_light) },
                ComponentCaptureState("dark") { AppearanceModeSample(AppearanceMode.Dark, R.string.appearance_mode_note_dark) },
                counted("with-counts", done = false, unseen = true),
                counted("counts-second-selected", done = true, unseen = false),
                ComponentCaptureState("disabled") { AppearanceModeSample(AppearanceMode.System, enabled = false) },
            ),
    )
}

private fun chipRowsCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        projects: List<Pair<String, LetterAccent>>,
        selected: Int = 0,
    ) = ComponentCaptureState(id) {
        // The rows bring their own 16 dp edge, so they reach the tile's edges.
        RunleafChipRows(selectedIndex = selected, modifier = Modifier.fillMaxWidth().bleedHorizontally(16.dp)) {
            RunleafMenuChip(
                title = "All",
                onClick = {},
                leading = RunleafMenuChipLeading.Icon(RunleafIcons.Widgets),
                selected = selected == 0,
                variant = RunleafMenuChipVariant.Choice,
            )
            projects.forEachIndexed { index, (title, accent) ->
                RunleafMenuChip(
                    title = title,
                    onClick = {},
                    leading = RunleafMenuChipLeading.Letter(title.first(), accent),
                    selected = selected == index + 1,
                    variant = RunleafMenuChipVariant.Choice,
                )
            }
        }
    }
    val projects = chipRowsGalleryProjects
    return ComponentCaptureComponent(
        id = "chip-rows",
        states =
            listOf(
                state("two-rows", projects),
                state("selected-chip-centered", projects, selected = 8),
                state("four-chips", projects.take(3)),
                state("one-row", projects.filter { it.first == "docs" || it.first == "infra" }),
            ),
    )
}

private fun iconEditorCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        emoji: String? = null,
        color: LetterAccent? = null,
    ) = ComponentCaptureState(id) {
        RunleafIconEditor(
            state =
                RunleafIconEditorState(
                    kind = RunleafIconEditorKind.Project,
                    name = "web-app",
                    subtitle = "~/Projects/web-app",
                    emoji = emoji,
                    pickedColor = color,
                    resolvedColor = color ?: LetterAccent.Rose,
                    othersUsing = mapOf(LetterAccent.Cyan to 1, LetterAccent.Blue to 2, LetterAccent.Violet to 1),
                    serverName = "Studio",
                ),
            onEmojiChange = {},
            onColorChange = {},
            onReset = {},
        )
    }
    return ComponentCaptureComponent(
        id = "icon-editor",
        states = listOf(state("automatic"), state("picked-color", color = LetterAccent.Green), state("emoji", emoji = "🚀")),
    )
}

private val TextSizeSteps = listOf("Smallest", "Extra small", "Small", "Default", "Large", "Extra large")

private fun textSizeSliderCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        step: String,
        enabled: Boolean = true,
    ) = ComponentCaptureState(id) {
        RunleafTextSizeSlider(
            title = "Size",
            stepNames = TextSizeSteps,
            selectedIndex = TextSizeSteps.indexOf(step),
            defaultIndex = TextSizeSteps.indexOf("Default"),
            onSelectedIndexChange = {},
            enabled = enabled,
        )
    }
    return ComponentCaptureComponent(
        id = "text-size-slider",
        states =
            listOf(
                state("smallest", "Smallest"),
                state("extra-small", "Extra small"),
                state("small", "Small"),
                state("default", "Default"),
                state("large", "Large"),
                state("extra-large", "Extra large"),
                state("disabled", "Extra large", enabled = false),
            ),
    )
}

/**
 * Real keyboard focus, as Tab gives it with a hardware keyboard: switches the window to keyboard
 * input mode so the control is focusable, then focuses it. Touch mode comes back with the tile.
 */
@Composable
private fun rememberKeyboardFocus(): Modifier {
    val focus = remember { FocusRequester() }
    val inputModeManager = LocalInputModeManager.current
    DisposableEffect(Unit) {
        inputModeManager.requestInputMode(InputMode.Keyboard)
        focus.requestFocus()
        onDispose { inputModeManager.requestInputMode(InputMode.Touch) }
    }
    return Modifier.focusRequester(focus)
}

/** Focuses the field on first composition, as a tap would. */
@Composable
private fun rememberCaptureFocus(): Modifier {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    return Modifier.focusRequester(focus)
}

private fun textInputCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        kind: RunleafTextInputKind = RunleafTextInputKind.Url,
        value: String = kind.sampleValue,
        errorMessage: String? = null,
        focused: Boolean = false,
        enabled: Boolean = true,
        busy: Boolean = false,
        multiline: Boolean = false,
        maxLength: Int? = null,
    ) = ComponentCaptureState(id) {
        RunleafTextInput(
            value = value,
            onValueChange = {},
            hint = kind.fieldHint,
            kind = kind,
            enabled = enabled,
            errorMessage = errorMessage,
            minLines = if (multiline) 4 else 1,
            maxLines = if (multiline) 8 else 1,
            maxLength = maxLength,
            busy = busy,
            modifier = if (focused) rememberCaptureFocus() else Modifier,
        )
    }
    return ComponentCaptureComponent(
        id = "text-input",
        states =
            listOf(
                state("empty", value = ""),
                state("populated"),
                state("focused", value = "", focused = true),
                state("error", errorMessage = "Enter a valid server url"),
                state("disabled", enabled = false),
                state("search-typed", kind = RunleafTextInputKind.Search),
                state("search-busy", kind = RunleafTextInputKind.Search, busy = true),
                state("multi-line", kind = RunleafTextInputKind.Text, multiline = true),
                state(
                    "near-limit",
                    kind = RunleafTextInputKind.Text,
                    value = "Summarize the release notes for this ",
                    multiline = true,
                    maxLength = 40,
                ),
            ),
    )
}

private fun serverAddressInputCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        value: String = "http://127.0.0.1:4096/",
        errorMessage: String? = null,
        focused: Boolean = false,
        enabled: Boolean = true,
    ) = ComponentCaptureState(id) {
        RunleafServerAddressInput(
            value = value,
            onValueChange = {},
            enabled = enabled,
            errorMessage = errorMessage,
            modifier = if (focused) rememberCaptureFocus() else Modifier,
        )
    }
    return ComponentCaptureComponent(
        id = "server-address-input",
        states =
            listOf(
                state("http"),
                state("https-hostname", value = "https://example.com:8080/"),
                state("empty", value = "http://"),
                state("focused", focused = true),
                state("error", errorMessage = "Enter a valid host and port"),
                state("disabled", enabled = false),
            ),
    )
}

private fun emptyStateCaptures(): ComponentCaptureComponent {
    val noProjects = "No projects yet"
    val noProjectsMessage = "Tap the Add project icon below to choose a folder on your server."
    val retry = RunleafEmptyStateAction(title = "Retry", onClick = {})
    return ComponentCaptureComponent(
        id = "empty-state",
        height = 270.dp,
        states =
            listOf(
                ComponentCaptureState("with-icon") {
                    RunleafEmptyState(noProjects, noProjectsMessage, Modifier.fillMaxSize(), icon = RunleafIcons.CreateNewFolder)
                },
                ComponentCaptureState("no-icon") { RunleafEmptyState(noProjects, noProjectsMessage, Modifier.fillMaxSize()) },
                ComponentCaptureState("two-actions") {
                    RunleafEmptyState(
                        "Unable to connect",
                        "The server did not answer.",
                        Modifier.fillMaxSize(),
                        primaryAction = retry,
                        secondaryAction = RunleafEmptyStateAction(title = "Edit connection", onClick = {}),
                    )
                },
                ComponentCaptureState("one-action") {
                    RunleafEmptyState("Unable to connect", "The server did not answer.", Modifier.fillMaxSize(), primaryAction = retry)
                },
                ComponentCaptureState("hugs-content-sheet") {
                    RunleafEmptyState(noProjects, noProjectsMessage, icon = RunleafIcons.CreateNewFolder)
                },
            ),
    )
}

private fun statusStackCaptures() =
    ComponentCaptureComponent(
        id = "status-stack",
        height = 170.dp,
        states =
            listOf(
                ComponentCaptureState("home-copy") {
                    RunleafStatusStack(title = "Loading sessions", subtitle = "Checking server…", modifier = Modifier.fillMaxSize())
                },
                ComponentCaptureState("session-copy") {
                    RunleafStatusStack(title = "Loading messages", subtitle = "Fetching timeline…", modifier = Modifier.fillMaxSize())
                },
                ComponentCaptureState("spinner") {
                    RunleafStatusStack(title = "Loading", style = RunleafStatusStackStyle.Spinner, modifier = Modifier.fillMaxSize())
                },
                ComponentCaptureState("after-300ms-grace", note = "Captured after the 300 ms grace, once the stack has appeared") {
                    RunleafStatusStack(
                        title = "Loading sessions",
                        subtitle = "Checking server…",
                        reveal = RunleafStatusStackReveal.AfterGrace,
                        modifier = Modifier.fillMaxSize(),
                    )
                },
            ),
    )

private fun inlineNoticeCaptures(): ComponentCaptureComponent {
    fun state(
        id: String,
        message: String,
        tone: RunleafInlineNoticeTone,
        variant: RunleafInlineNoticeVariant,
        action: Boolean = false,
    ) = ComponentCaptureState(id) {
        RunleafInlineNotice(
            message = message,
            tone = tone,
            variant = variant,
            action = if (action) RunleafInlineNoticeAction(title = "Retry", onClick = {}) else null,
        )
    }
    val neutral = RunleafInlineNoticeTone.Neutral
    val error = RunleafInlineNoticeTone.Error
    val plain = RunleafInlineNoticeVariant.Plain
    val banner = RunleafInlineNoticeVariant.Banner
    return ComponentCaptureComponent(
        id = "inline-notice",
        states =
            listOf(
                state("plain", "Selected model is unavailable.", neutral, plain),
                state("plain-error", "Couldn't prepare diagnostic log for sharing.", error, plain),
                state("banner", "Sessions stay in Recent while Running or Ready.", neutral, banner),
                state("banner-error", "12 entries dropped under writer pressure.", error, banner),
                state("plain-with-action", "Refresh failed: offline", neutral, plain, action = true),
                state("plain-error-with-action", "Refresh failed: offline", error, plain, action = true),
                state("banner-with-action", "Refresh failed: offline", neutral, banner, action = true),
                state("banner-error-with-action", "Storage error: disk full.", error, banner, action = true),
            ),
    )
}

private fun keyboardHintCaptures() =
    ComponentCaptureComponent(
        id = "keyboard-hint",
        states =
            listOf(
                ComponentCaptureState("neutral") { RunleafKeyboardHint(text = "Press Tab to answer with the keyboard") },
                ComponentCaptureState("warning") {
                    RunleafKeyboardHint(text = "Esc again to interrupt", tone = RunleafKeyboardHintTone.Warning)
                },
                ComponentCaptureState("long-text") {
                    RunleafKeyboardHint(text = "Press Tab to answer with the keyboard, or Esc to leave this question open")
                },
            ),
    )

private fun codeSnippetCaptures() =
    ComponentCaptureComponent(
        id = "code-snippet",
        states =
            listOf(
                ComponentCaptureState("raised") { RunleafCodeSnippet(code = "opencode serve") },
                ComponentCaptureState("base") { RunleafCodeSnippet(code = "opencode2 pair", surface = RunleafCodeSnippetSurface.Base) },
                ComponentCaptureState("syntax-colored", note = "The Appearance syntax preview sample in the active theme's syntax colors") {
                    val tokens = if (LocalRunleafDarkTheme.current) ThemeManager.resolvedDark else ThemeManager.resolvedLight
                    val colors = remember(tokens) { CodeColors.from(tokens.tokens) }
                    RunleafCodeSnippet(code = remember(colors) { syntaxSnippet(colors) }, colors = colors)
                },
                ComponentCaptureState("long-wraps") { RunleafCodeSnippet(code = "OPENCODE_SERVER_PASSWORD=secret opencode serve") },
            ),
    )
