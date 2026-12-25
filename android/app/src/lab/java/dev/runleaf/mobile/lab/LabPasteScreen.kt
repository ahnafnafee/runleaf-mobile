package dev.runleaf.mobile.lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafTextInput
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading

@Composable
internal fun LabPasteScreen(
    state: LabPasteUiState,
    onNavigateBack: () -> Unit,
    onTextChange: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onOpen: () -> Unit,
) {
    Column(Modifier.fillMaxSize().imePadding()) {
        RunleafTopBar(
            title = "Paste text",
            leading = RunleafTopBarLeading.Close(onNavigateBack),
            showDivider = true,
        )
        RunleafReadableColumn(Modifier.weight(1f)) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LabChoiceRow(
                    label = "Language",
                    options = state.languages,
                    selected = { it == state.language },
                    title = { it },
                    onSelect = onSelectLanguage,
                )
                RunleafTextInput(
                    value = state.text,
                    onValueChange = onTextChange,
                    hint = "Paste code here",
                    accessibilityLabel = "Text to highlight",
                    minLines = 8,
                    maxLines = 16,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
                Text(
                    text = state.characterLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = openCodeColor("text-weak"),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                RunleafButton(
                    variant = RunleafButtonVariant.FullWidthText("Open as data set"),
                    enabled = state.canOpen,
                    onClick = onOpen,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}
