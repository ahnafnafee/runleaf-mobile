package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafServerAddressInput
import dev.runleaf.mobile.ui.components.RunleafTextInput

@Composable
fun ServerAddressInputGalleryScreen(modifier: Modifier = Modifier) {
    var value by rememberSaveable { mutableStateOf("http://127.0.0.1:4096/") }
    var username by rememberSaveable { mutableStateOf("opencode") }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var showsError by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafChoiceBadge(label = "Enabled", selected = enabled, onClick = { enabled = !enabled })
            RunleafChoiceBadge(label = "Error", selected = showsError, onClick = { showsError = !showsError })
            RunleafChoiceBadge(
                label = "Hostname sample",
                selected = value.contains("macbook.local"),
                onClick = { value = "https://macbook.local:8080/" },
            )
            RunleafChoiceBadge(
                label = "Empty",
                selected = value == "http://",
                onClick = { value = "http://" },
            )
        }
        RunleafServerAddressInput(
            value = value,
            onValueChange = { value = it },
            enabled = enabled,
            errorMessage = if (showsError) "Enter a valid host and port" else null,
        )
        RunleafTextInput(
            value = username,
            onValueChange = { username = it },
            hint = "Username",
            enabled = enabled,
            errorMessage = if (showsError) "Required" else null,
        )
    }
}
