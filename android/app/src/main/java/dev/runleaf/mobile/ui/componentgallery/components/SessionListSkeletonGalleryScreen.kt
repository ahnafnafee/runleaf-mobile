package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSessionListSkeleton
import dev.runleaf.mobile.ui.components.RunleafSessionListSkeletonRow
import dev.runleaf.mobile.ui.components.SessionListScopeLoad

@Composable
fun SessionListSkeletonGalleryScreen(modifier: Modifier = Modifier) {
    var slow by rememberSaveable { mutableStateOf(false) }
    var accented by rememberSaveable { mutableStateOf(true) }
    var rowCount by rememberSaveable { mutableIntStateOf(6) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafChoiceBadge(label = "Slow caption", selected = slow, onClick = { slow = !slow })
            RunleafChoiceBadge(label = "Project accent", selected = accented, onClick = { accented = !accented })
            RunleafChoiceBadge(
                label = if (rowCount == 6) "6 rows" else "3 rows",
                selected = rowCount == 3,
                onClick = { rowCount = if (rowCount == 6) 3 else 6 },
            )
        }
        RunleafSectionHeader(title = "Row")
        RunleafSessionListSkeletonRow(accent = if (accented) LetterAccent.Cyan else null)
        RunleafSectionHeader(title = "List")
        RunleafSessionListSkeleton(
            rowCount = rowCount,
            accent = if (accented) LetterAccent.Violet else null,
            title = "opencode-mobile",
            caption = if (slow) stringResource(SessionListScopeLoad.SLOW_CAPTION) else null,
        )
    }
}
