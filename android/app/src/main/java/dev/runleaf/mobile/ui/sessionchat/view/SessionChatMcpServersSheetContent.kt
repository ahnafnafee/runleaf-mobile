package dev.runleaf.mobile.ui.sessionchat.view

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.mcp.McpServer
import dev.runleaf.mobile.domain.mcp.McpServerStatus
import dev.runleaf.mobile.domain.mcp.McpServerSummary
import dev.runleaf.mobile.ui.components.LocalRunleafBottomSheetBodyHeight
import dev.runleaf.mobile.ui.components.RunleafActionTileBadge
import dev.runleaf.mobile.ui.components.RunleafActionTileBadgeTone
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemStatus
import dev.runleaf.mobile.ui.components.RunleafListItemStatusTone
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderVariant
import dev.runleaf.mobile.ui.components.RunleafStatusStack
import dev.runleaf.mobile.ui.icons.RunleafIcons

/**
 * Read-only MCP server status page inside the Commands sheet. Connect,
 * disconnect and sign-in stay on the server machine in this release.
 */
@Composable
fun SessionChatMcpServersSheetContent(
    servers: List<McpServer>,
    loading: Boolean,
    errorMessage: String?,
    summary: McpServerSummary,
    modifier: Modifier = Modifier,
) {
    // Set while the sheet rests at its scrolling height: the empty and error states then
    // centre in the body instead of sitting under the header.
    val centred = LocalRunleafBottomSheetBodyHeight.current?.let { Modifier.heightIn(min = it) } ?: Modifier
    when {
        loading && servers.isEmpty() ->
            RunleafStatusStack(
                title = stringResource(R.string.session_chat_sheet_mcp_loading_title),
                subtitle = stringResource(R.string.session_chat_sheet_mcp_loading_subtitle),
                modifier = modifier.padding(vertical = 24.dp),
            )
        errorMessage != null && servers.isEmpty() ->
            RunleafEmptyState(
                title = stringResource(R.string.session_chat_sheet_mcp_error_title),
                message = errorMessage.ifBlank { stringResource(R.string.session_chat_sheet_mcp_error_message) },
                icon = RunleafIcons.Plug,
                modifier = modifier.then(centred),
            )
        servers.isEmpty() ->
            RunleafEmptyState(
                title = stringResource(R.string.session_chat_sheet_mcp_empty_title),
                message = stringResource(R.string.session_chat_sheet_mcp_empty_message),
                icon = RunleafIcons.Plug,
                modifier = modifier.then(centred),
            )
        else ->
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                RunleafSectionHeader(
                    title =
                        pluralStringResource(
                            R.plurals.session_chat_sheet_mcp_headline,
                            summary.total,
                            summary.connected,
                            summary.total,
                        ),
                    variant = RunleafSectionHeaderVariant.Plain,
                )
                servers.forEach { server ->
                    RunleafListItem(
                        title = server.name,
                        subtitle = server.errorMessage,
                        status =
                            RunleafListItemStatus(
                                text = stringResource(server.status.labelRes()),
                                tone = server.status.listItemTone(),
                            ),
                    )
                }
            }
    }
}

@StringRes
private fun McpServerStatus.labelRes(): Int =
    when (this) {
        McpServerStatus.Connected -> R.string.session_chat_sheet_mcp_status_connected
        McpServerStatus.Connecting -> R.string.session_chat_sheet_mcp_status_connecting
        McpServerStatus.Disabled -> R.string.session_chat_sheet_mcp_status_disabled
        McpServerStatus.Failed -> R.string.session_chat_sheet_mcp_status_failed
        McpServerStatus.NeedsSignIn -> R.string.session_chat_sheet_mcp_status_needs_sign_in
    }

private fun McpServerStatus.listItemTone(): RunleafListItemStatusTone =
    when (this) {
        McpServerStatus.Connected -> RunleafListItemStatusTone.Success
        McpServerStatus.Connecting -> RunleafListItemStatusTone.Warning
        McpServerStatus.Disabled -> RunleafListItemStatusTone.Stale
        McpServerStatus.Failed -> RunleafListItemStatusTone.Error
        McpServerStatus.NeedsSignIn -> RunleafListItemStatusTone.Warning
    }

/** Commands tile badge: count of servers needing attention, else a health dot. */
fun McpServerSummary.toActionTileBadge(): RunleafActionTileBadge? {
    val worst = worst ?: return null
    return when (worst) {
        McpServerStatus.Failed -> RunleafActionTileBadge(RunleafActionTileBadgeTone.Error, count = attention)
        McpServerStatus.NeedsSignIn -> RunleafActionTileBadge(RunleafActionTileBadgeTone.Warning, count = attention)
        McpServerStatus.Connecting -> RunleafActionTileBadge(RunleafActionTileBadgeTone.Warning)
        McpServerStatus.Connected -> RunleafActionTileBadge(RunleafActionTileBadgeTone.Success)
        McpServerStatus.Disabled -> RunleafActionTileBadge(RunleafActionTileBadgeTone.Neutral)
    }
}
