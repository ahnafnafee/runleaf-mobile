package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.runleaf.mobile.ui.components.RunleafListGroup
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory

@Composable
fun ListGroupGalleryScreen(modifier: Modifier = Modifier) {
    val files = listGroupGalleryFiles
    RunleafListGroup(itemCount = files.size, modifier = modifier) { index ->
        RunleafListItem(
            title = files[index],
            accessory = RunleafListItemAccessory.Disclosure,
        )
    }
}

internal val listGroupGalleryFiles = listOf("Sources/App.kt", "README.md", "Tests/AppTest.kt")
