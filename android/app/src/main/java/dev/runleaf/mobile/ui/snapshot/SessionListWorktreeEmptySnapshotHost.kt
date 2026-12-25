package dev.runleaf.mobile.ui.snapshot

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafEmptyStateAction
import dev.runleaf.mobile.ui.components.SessionListWorktreeEmptyCopy
import dev.runleaf.mobile.ui.icons.RunleafIcons

/**
 * Offline Home empty state for a worktree with no sessions, for on-demand snapshot evidence.
 * No ViewModel, no network. Renders the same [RunleafEmptyState] Session List shows.
 */
@Composable
fun SessionListWorktreeEmptySnapshotHost(
    modifier: Modifier = Modifier,
    @StringRes message: Int = SnapshotEvidenceMocks.WORKTREE_EMPTY_MESSAGE,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp)
                .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        RunleafEmptyState(
            title = stringResource(SessionListWorktreeEmptyCopy.TITLE),
            message = stringResource(message),
            icon = RunleafIcons.CallSplit,
            primaryAction = RunleafEmptyStateAction(title = stringResource(SessionListWorktreeEmptyCopy.ACTION), onClick = {}),
        )
    }
}
