package dev.runleaf.mobile.ui.main

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.runleaf.mobile.R
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
internal fun NoProjectsEmptyState(modifier: Modifier = Modifier) {
    RunleafEmptyState(
        title = stringResource(R.string.home_empty_title),
        message = stringResource(R.string.home_empty_message),
        icon = RunleafIcons.CreateNewFolder,
        modifier = modifier,
    )
}
