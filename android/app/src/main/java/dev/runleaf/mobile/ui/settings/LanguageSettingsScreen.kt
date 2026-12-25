package dev.runleaf.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafTextInput
import dev.runleaf.mobile.ui.components.RunleafTextInputKind
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.resolve

/**
 * Settings › Language (#1162): one choice among "Use device language" and the shipped languages.
 * The rows keep one order in every app language, so the app switching language after a pick
 * leaves the picked row where it was. A search field above the list filters it.
 */
@Composable
fun LanguageSettingsScreen(
    state: LanguageSettingsUiState,
    onNavigateBack: () -> Unit,
    onUseDeviceLanguage: () -> Unit,
    onSelect: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    detailControl: RunleafSplitPaneDetailControl? = null,
) {
    Column(modifier = modifier.fillMaxSize()) {
        RunleafTopBar(
            title = stringResource(R.string.language_title),
            leading = openCodeDetailLeading(detailControl, onNavigateBack),
            showDivider = true,
        )
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.fillMaxSize()) {
                RunleafTextInput(
                    value = state.query,
                    onValueChange = onQueryChange,
                    hint = stringResource(R.string.language_search_hint),
                    kind = RunleafTextInputKind.Search,
                    modifier =
                        Modifier
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                            .testTag("languageSearch"),
                )
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!state.searching) {
                        val useDeviceTitle = stringResource(R.string.language_use_device_title)
                        RunleafListItem(
                            title = useDeviceTitle,
                            subtitle = state.deviceSubtitle.resolve(),
                            style = RunleafListItemStyle.Card,
                            startDecorator = StartDecorator.Icon(RunleafIcons.Smartphone, useDeviceTitle),
                            onClick = onUseDeviceLanguage,
                            choiceSelected = state.followsDevice,
                            trailing = { RadioIcon(selected = state.followsDevice) },
                            modifier = Modifier.padding(horizontal = 16.dp).testTag("languageUseDevice"),
                        )
                        RunleafSectionHeader(
                            title = stringResource(R.string.language_section_languages),
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                    val languages = state.visibleLanguages
                    if (languages.isEmpty()) {
                        Text(
                            text = stringResource(R.string.language_search_no_match, state.query.trim()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = openCodeColor("text-weak"),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).testTag("languageNoMatch"),
                        )
                    }
                    languages.forEach { language ->
                        LanguageRow(
                            language = language,
                            selected = state.isSelected(language.tag),
                            onClick = { onSelect(language.tag) },
                        )
                    }

                    if (!state.searching) {
                        Text(
                            text = stringResource(R.string.language_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = openCodeColor("text-weak"),
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageRow(
    language: LanguageOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    RunleafListItem(
        // Both names come from the locale data and are shown as is.
        title = language.nativeName,
        subtitle = language.localizedName,
        style = RunleafListItemStyle.Card,
        onClick = onClick,
        // The row carries the radio-button role and selected state; the icon stays silent.
        choiceSelected = selected,
        trailing = { RadioIcon(selected = selected) },
        modifier = Modifier.padding(horizontal = 16.dp).testTag("languageRow_${language.tag}"),
    )
}

@Composable
private fun RadioIcon(selected: Boolean) {
    Icon(
        imageVector = if (selected) RunleafIcons.RadioButtonChecked else RunleafIcons.RadioButtonUnchecked,
        contentDescription = null,
        tint = openCodeColor("text-base"),
    )
}
