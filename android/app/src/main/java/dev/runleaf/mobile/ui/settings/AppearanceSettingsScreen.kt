package dev.runleaf.mobile.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.preferences.AppearanceMode
import dev.runleaf.mobile.domain.preferences.AppearanceTextRegion
import dev.runleaf.mobile.domain.preferences.AppearanceTextSize
import dev.runleaf.mobile.domain.session.FileDiff
import dev.runleaf.mobile.domain.session.FileDiffStatus
import dev.runleaf.mobile.markdown.CodeTokenRole
import dev.runleaf.mobile.theme.LocalRunleafDarkTheme
import dev.runleaf.mobile.theme.RunleafTextRegion
import dev.runleaf.mobile.theme.ResolvedTokens
import dev.runleaf.mobile.theme.SyntaxHighlightPreset
import dev.runleaf.mobile.theme.ThemeManager
import dev.runleaf.mobile.theme.ThemePreset
import dev.runleaf.mobile.theme.ThemeResolver
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.CodeColors
import dev.runleaf.mobile.ui.components.RunleafCodeSnippet
import dev.runleaf.mobile.ui.components.RunleafCodeSnippetSurface
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeTone
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntry
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSegmentedControl
import dev.runleaf.mobile.ui.components.RunleafSegmentedControlOption
import dev.runleaf.mobile.ui.components.RunleafSelectableCard
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafTextSizeSlider
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarAction
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.components.RunleafTopBarOverflowHost
import dev.runleaf.mobile.ui.components.RunleafUnifiedDiff
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.components.UnifiedDiffParser
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.resolve
import dev.runleaf.mobile.ui.viewoptions.labelRes

@Composable
fun AppearanceSettingsScreen(
    state: AppearanceSettingsUiState,
    onNavigateBack: () -> Unit,
    onThemeClick: () -> Unit,
    onSyntaxClick: () -> Unit,
    onModeSelect: (AppearanceMode) -> Unit,
    onTextSizeSelect: (AppearanceTextRegion, AppearanceTextSize) -> Unit,
    onResetTextSizes: () -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier,
    detailControl: RunleafSplitPaneDetailControl? = null,
) {
    val theme = ThemeManager.currentTheme
    val syntax = ThemeManager.currentSyntaxPreset
    var menuExpanded by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxSize()) {
        RunleafTopBarOverflowHost(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            entries =
                listOf(
                    RunleafOverflowMenuEntry(
                        title = stringResource(R.string.appearance_reset_text_sizes),
                        icon = RunleafIcons.Restart,
                        enabled = state.canResetTextSizes,
                        onClick = onResetTextSizes,
                        testTag = "appearanceResetTextSizes",
                    ),
                    RunleafOverflowMenuEntry(
                        title = stringResource(R.string.appearance_reset_all),
                        icon = RunleafIcons.Undo,
                        enabled = state.canResetAll,
                        destructive = true,
                        onClick = onResetAll,
                        testTag = "appearanceResetAll",
                    ),
                ),
        ) {
            RunleafTopBar(
                title = stringResource(R.string.appearance_title),
                leading = openCodeDetailLeading(detailControl, onNavigateBack),
                actions =
                    listOf(
                        RunleafTopBarAction.Icon(
                            imageVector = RunleafIcons.MoreVert,
                            contentDescription = stringResource(R.string.appearance_more_options),
                            onClick = { menuExpanded = true },
                        ),
                    ),
                showDivider = true,
            )
        }
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeManager.loadError?.let { error ->
                    RunleafInlineNotice(
                        message = error.resolve(),
                        tone = RunleafInlineNoticeTone.Error,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                AppearanceSectionHeader(stringResource(R.string.appearance_mode_title))
                RunleafSegmentedControl(
                    options =
                        listOf(
                            RunleafSegmentedControlOption(AppearanceMode.System, stringResource(R.string.appearance_mode_system)),
                            RunleafSegmentedControlOption(AppearanceMode.Light, stringResource(R.string.appearance_mode_light)),
                            RunleafSegmentedControlOption(AppearanceMode.Dark, stringResource(R.string.appearance_mode_dark)),
                        ),
                    selection = state.mode,
                    onSelect = onModeSelect,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                AppearanceNote(
                    stringResource(
                        when (state.mode) {
                            AppearanceMode.System -> R.string.appearance_mode_note_system
                            AppearanceMode.Light -> R.string.appearance_mode_note_light
                            AppearanceMode.Dark -> R.string.appearance_mode_note_dark
                        },
                    ),
                )

                AppearanceSectionHeader(stringResource(R.string.appearance_theme_title))
                val themeTitle = stringResource(R.string.appearance_theme_title)
                RunleafListItem(
                    title = themeTitle,
                    // The preset name is theme data, shown as is.
                    subtitle = stringResource(R.string.appearance_theme_subtitle, theme.name, themeBlurb(theme.id)),
                    style = RunleafListItemStyle.Card,
                    startDecorator = StartDecorator.Icon(RunleafIcons.Widgets, themeTitle),
                    accessory = RunleafListItemAccessory.Disclosure,
                    onClick = {
                        ProductAnalytics.logUserAction(
                            screenId = ProductAnalytics.Screen.SETTINGS_APPEARANCE,
                            actionId = ProductAnalytics.Action.SETTINGS_OPEN_THEME_PICKER,
                        )
                        onThemeClick()
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                val codeHighlightTitle = stringResource(R.string.appearance_code_highlight_title)
                RunleafListItem(
                    title = codeHighlightTitle,
                    subtitle = stringResource(R.string.appearance_theme_subtitle, syntax.displayName(), syntax.displayBlurb()),
                    style = RunleafListItemStyle.Card,
                    startDecorator = StartDecorator.Icon(RunleafIcons.Description, codeHighlightTitle),
                    accessory = RunleafListItemAccessory.Disclosure,
                    onClick = {
                        ProductAnalytics.logUserAction(
                            screenId = ProductAnalytics.Screen.SETTINGS_APPEARANCE,
                            actionId = ProductAnalytics.Action.SETTINGS_OPEN_SYNTAX_PICKER,
                        )
                        onSyntaxClick()
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                AppearanceTextSizeSection(
                    title = stringResource(R.string.appearance_text_code_title),
                    region = AppearanceTextRegion.Code,
                    state = state,
                    onTextSizeSelect = onTextSizeSelect,
                ) { AppearanceCodeSample() }
                AppearanceNote(stringResource(R.string.appearance_text_code_note))
            }
        }
    }
}

@Composable
private fun AppearanceSectionHeader(title: String) {
    RunleafSectionHeader(title = title, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun AppearanceNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = openCodeColor("text-weak"),
        modifier = modifier.padding(horizontal = 20.dp),
    )
}

/** A text-size section: header, the slider card, then a flat live sample at that size (#1044). */
@Composable
private fun AppearanceTextSizeSection(
    title: String,
    region: AppearanceTextRegion,
    state: AppearanceSettingsUiState,
    onTextSizeSelect: (AppearanceTextRegion, AppearanceTextSize) -> Unit,
    sample: @Composable () -> Unit,
) {
    val stepNames = AppearanceTextSize.entries.map { stringResource(it.labelRes()) }
    AppearanceSectionHeader(title)
    RunleafTextSizeSlider(
        title = stringResource(R.string.appearance_text_size_label),
        stepNames = stepNames,
        selectedIndex = state.textSizes[region].ordinal,
        defaultIndex = AppearanceTextSize.DEFAULT.ordinal,
        onSelectedIndexChange = { index -> onTextSizeSelect(region, AppearanceTextSize.atIndex(index)) },
        accessibilityLabel = stringResource(R.string.appearance_text_size_accessibility, title),
        modifier = Modifier.padding(horizontal = 16.dp),
    )
    RunleafTextRegion(region) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) { sample() }
    }
}

/** A short diff hunk with line numbers, as Changes draws it. */
@Composable
private fun AppearanceCodeSample() {
    val document = remember { UnifiedDiffParser.parse(AppearanceSampleDiff.patch.orEmpty()) }
    RunleafUnifiedDiff(
        file = AppearanceSampleDiff,
        document = document,
        selectedHunkId = null,
        revealSelectedHunk = false,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

private val AppearanceSampleDiff =
    FileDiff(
        path = "src/auth/redirect.ts",
        patch =
            "@@ -18,3 +18,4 @@ export async function signIn(form: Credentials) {\n" +
                "   const session = await login(form)\n" +
                "-  return redirect(\"/home\")\n" +
                "+  await session.persist()\n" +
                "+  return redirect(\"/home\")\n" +
                " }",
        additions = 2,
        deletions = 1,
        status = FileDiffStatus.Modified,
    )

@Composable
fun ThemePickerScreen(
    onNavigateBack: () -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedId = ThemeManager.currentTheme.id
    val presets =
        ThemeManager.availablePresets().ifEmpty {
            listOf(ThemePreset(id = "porcelain", name = "Porcelain"))
        }
    Column(modifier = modifier.fillMaxSize()) {
        RunleafTopBar(
            title = stringResource(R.string.appearance_theme_title),
            leading = RunleafTopBarLeading.Back(onClick = onNavigateBack),
            showDivider = true,
        )
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                presets.forEach { preset ->
                    val preview = ThemeManager.resolvedPreview(preset.id)
                    ThemePreviewCard(
                        name = preset.name,
                        blurb = preset.displayBlurb(),
                        selected = preset.id == selectedId,
                        light = preview?.first,
                        dark = preview?.second,
                        onClick = {
                            ProductAnalytics.logUserAction(
                                screenId = ProductAnalytics.Screen.SETTINGS_THEME_PICKER,
                                actionId = ProductAnalytics.Action.THEME_PICKER_SELECT_PRESET,
                                parameters =
                                    mapOf(ProductAnalytics.Param.THEME_PRESET to preset.id),
                            )
                            onSelect(preset.id)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SyntaxHighlightPickerScreen(
    onNavigateBack: () -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedId = ThemeManager.currentSyntaxPreset.id
    val presets = ThemeManager.availableSyntaxPresets()
    val isDark = LocalRunleafDarkTheme.current
    Column(modifier = modifier.fillMaxSize()) {
        RunleafTopBar(
            title = stringResource(R.string.appearance_code_highlight_title),
            leading = RunleafTopBarLeading.Back(onClick = onNavigateBack),
            showDivider = true,
        )
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                presets.forEach { preset ->
                    SyntaxPreviewCard(
                        preset = preset,
                        selected = preset.id == selectedId,
                        tokens = ThemeManager.syntaxTokensForPreview(preset, isDark = isDark),
                        onClick = {
                            ProductAnalytics.logUserAction(
                                screenId = ProductAnalytics.Screen.SETTINGS_SYNTAX_PICKER,
                                actionId = ProductAnalytics.Action.SYNTAX_PICKER_SELECT_PRESET,
                                parameters =
                                    mapOf(ProductAnalytics.Param.SYNTAX_PRESET to preset.id),
                            )
                            onSelect(preset.id)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    name: String,
    blurb: String,
    selected: Boolean,
    light: ResolvedTokens?,
    dark: ResolvedTokens?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RunleafSelectableCard(
        title = name,
        blurb = blurb,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniThemePane(label = stringResource(R.string.appearance_preview_light), tokens = light, modifier = Modifier.weight(1f))
            MiniThemePane(label = stringResource(R.string.appearance_preview_dark), tokens = dark, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun MiniThemePane(
    label: String,
    tokens: ResolvedTokens?,
    modifier: Modifier = Modifier,
) {
    val background = tokenColor(tokens, "background-base")
    val raised = tokenColor(tokens, "surface-raised-base")
    val wash = tokenColor(tokens, "surface-interactive-weak")
    val ink = tokenColor(tokens, "text-strong")
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(10.dp))
                .background(background)
                .padding(8.dp),
    ) {
        Text(label, color = ink, style = MaterialTheme.typography.labelSmall)
        Box(
            modifier =
                Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth(0.72f)
                    .align(Alignment.End)
                    .clip(RoundedCornerShape(6.dp))
                    .background(wash)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
        ) {
            Text(
                stringResource(R.string.appearance_preview_sample_message),
                color = ink,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
        Box(
            modifier =
                Modifier
                    .padding(top = 5.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(raised)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
        ) {
            Text(
                stringResource(R.string.appearance_preview_sample_reply),
                color = ink,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun SyntaxPreviewCard(
    preset: SyntaxHighlightPreset,
    selected: Boolean,
    tokens: Map<String, String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RunleafSelectableCard(
        title = preset.displayName(),
        blurb = preset.displayBlurb(),
        selected = selected,
        onClick = onClick,
        modifier = modifier,
    ) {
        val base = if (LocalRunleafDarkTheme.current) ThemeManager.resolvedDark else ThemeManager.resolvedLight
        // The preset's syntax tokens over the UI theme's other tokens, as the preset would resolve.
        val colors =
            remember(base, tokens) {
                CodeColors.from(base.tokens.filterKeys { !it.startsWith("syntax-") } + tokens)
            }
        RunleafCodeSnippet(
            code = remember(colors) { syntaxSnippet(colors) },
            colors = colors,
            surface = RunleafCodeSnippetSurface.Base,
        )
    }
}

private fun tokenColor(
    tokens: ResolvedTokens?,
    key: String,
) = ThemeResolver.parseHexColor(tokens?.get(key) ?: "#888888")

private val SyntaxSnippetRuns =
    listOf(
        "// refresh before the request" to CodeTokenRole.Comment,
        "\n" to CodeTokenRole.Plain,
        "async function" to CodeTokenRole.Keyword,
        " " to CodeTokenRole.Plain,
        "readToken" to CodeTokenRole.Function,
        "(" to CodeTokenRole.Punctuation,
        "store" to CodeTokenRole.Variable,
        ": " to CodeTokenRole.Punctuation,
        "TokenStore" to CodeTokenRole.Type,
        ") {\n  " to CodeTokenRole.Punctuation,
        "if" to CodeTokenRole.Keyword,
        " (" to CodeTokenRole.Punctuation,
        "store" to CodeTokenRole.Variable,
        "." to CodeTokenRole.Punctuation,
        "expired" to CodeTokenRole.Function,
        "(" to CodeTokenRole.Punctuation,
        "60" to CodeTokenRole.Number,
        ")) {\n    " to CodeTokenRole.Punctuation,
        "await" to CodeTokenRole.Keyword,
        " " to CodeTokenRole.Plain,
        "refreshAccessToken" to CodeTokenRole.Function,
        "(" to CodeTokenRole.Punctuation,
        "\"api\"" to CodeTokenRole.String,
        ");\n  }\n  " to CodeTokenRole.Punctuation,
        "return" to CodeTokenRole.Keyword,
        " " to CodeTokenRole.Plain,
        "store" to CodeTokenRole.Variable,
        "." to CodeTokenRole.Punctuation,
        "access" to CodeTokenRole.Property,
        ";\n}" to CodeTokenRole.Punctuation,
    )

internal fun syntaxSnippet(colors: CodeColors) =
    buildAnnotatedString {
        SyntaxSnippetRuns.forEach { (text, role) ->
            withStyle(SpanStyle(color = colors.colorFor(role))) { append(text) }
        }
    }
