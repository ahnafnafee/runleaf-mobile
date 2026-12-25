package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonSize
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.icons.RunleafIcons

private enum class GalleryButtonVariant {
    FullWidthText,
    CompactText,
    PillText,
    IconSquare,
    IconCircle,
    Link,
}

@Composable
fun ButtonGalleryScreen(modifier: Modifier = Modifier) {
    var variantName by rememberSaveable { mutableStateOf(GalleryButtonVariant.FullWidthText.name) }
    var sizeName by rememberSaveable { mutableStateOf(RunleafButtonSize.Medium.name) }
    var contrastName by rememberSaveable { mutableStateOf(RunleafButtonContrast.High.name) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    val sampleFocus = remember { FocusRequester() }
    val inputModeManager = LocalInputModeManager.current

    val variantSelection =
        try {
            GalleryButtonVariant.valueOf(variantName)
        } catch (_: IllegalArgumentException) {
            GalleryButtonVariant.FullWidthText
        }

    val variant: RunleafButtonVariant =
        when (variantSelection) {
            GalleryButtonVariant.FullWidthText -> RunleafButtonVariant.FullWidthText("Run")
            GalleryButtonVariant.CompactText -> RunleafButtonVariant.CompactText("Build")
            GalleryButtonVariant.PillText -> RunleafButtonVariant.PillText("Insert")
            GalleryButtonVariant.IconSquare -> RunleafButtonVariant.IconSquare(RunleafIcons.ArrowUpward, "Send")
            GalleryButtonVariant.IconCircle -> RunleafButtonVariant.IconCircle(RunleafIcons.ArrowUpward, "Send")
            GalleryButtonVariant.Link -> RunleafButtonVariant.Link("Need the server first?")
        }
    val contrastSelection =
        try {
            RunleafButtonContrast.valueOf(contrastName)
        } catch (_: IllegalArgumentException) {
            RunleafButtonContrast.High
        }

    val sizeSelection =
        try {
            RunleafButtonSize.valueOf(sizeName)
        } catch (_: IllegalArgumentException) {
            RunleafButtonSize.Large
        }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Button", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GalleryButtonVariant.entries.forEach { option ->
                    RunleafChoiceBadge(
                        label =
                            when (option) {
                                GalleryButtonVariant.FullWidthText -> "Full width"
                                GalleryButtonVariant.CompactText -> "Compact"
                                GalleryButtonVariant.PillText -> "Pill"
                                GalleryButtonVariant.IconSquare -> "Icon"
                                GalleryButtonVariant.IconCircle -> "Circle"
                                GalleryButtonVariant.Link -> "Link"
                            },
                        selected = option == variantSelection,
                        onClick = { variantName = option.name },
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafChoiceBadge(label = "Enabled", selected = enabled, onClick = { enabled = !enabled })
            // Keyboard focus shows the design-system focus ring; Tab moves it with a hardware keyboard.
            RunleafChoiceBadge(
                label = "Show focus ring",
                selected = false,
                onClick = {
                    inputModeManager.requestInputMode(InputMode.Keyboard)
                    runCatching { sampleFocus.requestFocus() }
                },
            )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafButtonContrast.entries.forEach { option ->
                RunleafChoiceBadge(
                    label =
                        when (option) {
                            RunleafButtonContrast.High -> "High contrast"
                            RunleafButtonContrast.Low -> "Low contrast"
                            RunleafButtonContrast.Accent -> "Accent"
                            RunleafButtonContrast.Destructive -> "Destructive"
                            RunleafButtonContrast.Text -> "Text"
                        },
                    selected = option == contrastSelection,
                    onClick = { contrastName = option.name },
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafButtonSize.entries.forEach { option ->
                RunleafChoiceBadge(
                    label =
                        when (option) {
                            RunleafButtonSize.Large -> "Large"
                            RunleafButtonSize.Medium -> "Medium"
                        },
                    selected = option == sizeSelection,
                    onClick = { sizeName = option.name },
                )
            }
        }

        RunleafButton(
            variant = variant,
            enabled = enabled,
            contrast = contrastSelection,
            size = sizeSelection,
            onClick = {},
            modifier = Modifier.focusRequester(sampleFocus),
        )
        if (variantSelection == GalleryButtonVariant.PillText) {
            // Too narrow for its label: shrinks, then truncates, and never wraps.
            RunleafButton(
                variant = RunleafButtonVariant.PillText("Insert every recording into the message"),
                enabled = enabled,
                contrast = contrastSelection,
                size = sizeSelection,
                onClick = {},
                modifier = Modifier.width(200.dp),
            )
        }
    }
}
