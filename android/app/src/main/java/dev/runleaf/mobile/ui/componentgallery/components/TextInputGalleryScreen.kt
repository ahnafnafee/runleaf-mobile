package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafTextInput
import dev.runleaf.mobile.ui.components.RunleafTextInputKind

@Composable
fun TextInputGalleryScreen(modifier: Modifier = Modifier) {
    var value by rememberSaveable { mutableStateOf("") }
    var kindName by rememberSaveable { mutableStateOf(RunleafTextInputKind.Url.name) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var showsError by rememberSaveable { mutableStateOf(false) }
    var isEmpty by rememberSaveable { mutableStateOf(true) }
    var multiline by rememberSaveable { mutableStateOf(false) }
    var busy by rememberSaveable { mutableStateOf(false) }
    val kind = RunleafTextInputKind.valueOf(kindName)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RunleafTextInputKind.entries.forEach { option ->
                RunleafChoiceBadge(
                    label = option.name,
                    selected = option == kind,
                    onClick = {
                        kindName = option.name
                        if (option != RunleafTextInputKind.Text) multiline = false
                        value = if (isEmpty) "" else option.sampleValue
                    },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafChoiceBadge(label = "Enabled", selected = enabled, onClick = { enabled = !enabled })
            RunleafChoiceBadge(label = "Error", selected = showsError, onClick = { showsError = !showsError })
            RunleafChoiceBadge(
                label = "Empty",
                selected = isEmpty,
                onClick = {
                    isEmpty = !isEmpty
                    value = if (isEmpty) "" else kind.sampleValue
                },
            )
            RunleafChoiceBadge(
                label = "Multi-line",
                selected = multiline,
                onClick = {
                    multiline = !multiline
                    if (multiline) kindName = RunleafTextInputKind.Text.name
                },
            )
            if (kind == RunleafTextInputKind.Search) {
                RunleafChoiceBadge(label = "Busy", selected = busy, onClick = { busy = !busy })
            }
        }
        RunleafTextInput(
            value = value,
            onValueChange = { value = it },
            hint = kind.fieldHint,
            kind = kind,
            enabled = enabled,
            errorMessage = if (showsError) "Enter a valid ${kind.fieldHint.lowercase()}" else null,
            minLines = if (multiline) 4 else 1,
            maxLines = if (multiline) 8 else 1,
            busy = busy && kind == RunleafTextInputKind.Search,
        )
    }
}

internal val RunleafTextInputKind.fieldHint: String
    get() =
        when (this) {
            RunleafTextInputKind.Text -> "Project name"
            RunleafTextInputKind.Url -> "Server URL"
            RunleafTextInputKind.Username -> "Username"
            RunleafTextInputKind.Password -> "Password"
            RunleafTextInputKind.Filter -> "Filter models"
            RunleafTextInputKind.Search -> "Search in All projects"
        }

internal val RunleafTextInputKind.sampleValue: String
    get() =
        when (this) {
            RunleafTextInputKind.Text -> "Runleaf Mobile"
            RunleafTextInputKind.Url -> "http://127.0.0.1:4096/"
            RunleafTextInputKind.Username -> "opencode"
            RunleafTextInputKind.Password -> "correct horse battery staple"
            RunleafTextInputKind.Filter -> "claude"
            RunleafTextInputKind.Search -> "invoice"
        }
