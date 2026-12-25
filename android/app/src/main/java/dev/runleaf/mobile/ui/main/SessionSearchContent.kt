package dev.runleaf.mobile.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.preferences.HomeDisplayPreferences
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafEmptyStateAction
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafTag
import dev.runleaf.mobile.ui.components.RunleafTagSize
import dev.runleaf.mobile.ui.components.SessionListRow
import dev.runleaf.mobile.ui.components.SessionListSession
import dev.runleaf.mobile.ui.text.resolve

object SessionSearchTags {
    const val MENU_ENTRY = "homeMenuSearchSessions"
    const val RESULTS = "sessionSearchResults"
}

/** Actions of [SessionSearchContentPane]'s no-match offers. */
data class SessionSearchCallbacks(
    val onSearchAllProjects: () -> Unit = {},
    val onIncludeArchived: () -> Unit = {},
)

/**
 * What search shows below its field: the hint, Searching, no match with its offers, or the
 * results: All sessions' content while its field has a query (#1217, #1336).
 */
@Composable
internal fun SessionSearchContentPane(
    state: SessionSearchUiState,
    callbacks: SessionSearchCallbacks,
    onOpenSession: (SessionListSession) -> Unit,
    modifier: Modifier = Modifier,
    selectedSessionId: String? = null,
) {
    val scopeTitle = state.scope.title.resolve()
    Box(modifier = modifier) {
        when (val content = state.content) {
            SessionSearchContent.Hint ->
                SessionSearchMessage(stringResource(R.string.session_search_hint, scopeTitle))
            SessionSearchContent.Searching ->
                SessionSearchMessage(stringResource(R.string.session_search_searching))
            is SessionSearchContent.NoMatch -> {
                val offers =
                    listOfNotNull(
                        RunleafEmptyStateAction(
                            title = stringResource(R.string.session_search_include_archived),
                            onClick = callbacks.onIncludeArchived,
                        ).takeIf { content.offerArchived },
                        RunleafEmptyStateAction(
                            title = stringResource(R.string.session_search_search_all_projects),
                            onClick = callbacks.onSearchAllProjects,
                        ).takeIf { content.offerAllProjects },
                    )
                RunleafEmptyState(
                    title = stringResource(R.string.session_search_no_match_title, state.query.trim()),
                    message = stringResource(R.string.session_search_no_match_message, scopeTitle),
                    // Each offer shows only when it would find something; Include archived first.
                    primaryAction = offers.getOrNull(0),
                    secondaryAction = offers.getOrNull(1),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
                )
            }
            is SessionSearchContent.Results ->
                SessionSearchResults(
                    content = content,
                    selectedSessionId = selectedSessionId,
                    onOpenSession = onOpenSession,
                )
        }
    }
}

@Composable
private fun SessionSearchResults(
    content: SessionSearchContent.Results,
    selectedSessionId: String?,
    onOpenSession: (SessionListSession) -> Unit,
) {
    val rowStyle = HomeDisplayPreferences.sessionRowStyle
    LazyColumn(modifier = Modifier.fillMaxSize().testTag(SessionSearchTags.RESULTS)) {
        item(key = "header") {
            RunleafSectionHeader(
                title = pluralStringResource(R.plurals.session_search_results, content.count, content.count),
            )
        }
        items(content.results, key = { it.session.id }) { result ->
            SessionListRow(
                session = result.session,
                showStatusDot = true,
                selected = result.session.id == selectedSessionId,
                onSessionSelected = onOpenSession,
                onSessionLongPress = null,
                rowStyle = rowStyle,
                titleHighlight = result.match,
            )
        }
        if (content.archived.isNotEmpty()) {
            item(key = "archived-header") {
                RunleafSectionHeader(title = stringResource(R.string.session_search_archived_section))
            }
            items(content.archived, key = { "archived-${it.session.id}" }) { result ->
                SessionListRow(
                    session = result.session,
                    showStatusDot = false,
                    selected = result.session.id == selectedSessionId,
                    onSessionSelected = onOpenSession,
                    onSessionLongPress = null,
                    rowStyle = rowStyle,
                    titleHighlight = result.match,
                    showsStatus = false,
                    trailing = {
                        RunleafTag(title = stringResource(R.string.session_search_archived_tag), size = RunleafTagSize.Small)
                    },
                )
            }
        }
    }
}

@Composable
private fun SessionSearchMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = openCodeColor("text-weak"),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 64.dp),
    )
}
