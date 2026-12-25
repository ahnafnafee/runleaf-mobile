package dev.runleaf.mobile.ui.sessionchat.region

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.command.ClientSlashAction
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntry
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntryTrailing
import dev.runleaf.mobile.ui.components.RunleafSessionBranchSummary
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.resolve

/** One entry of Session Chat's ⋯ menu for a created session. */
enum class SessionOverflowItem {
    NewSession,
    ForkSession,
    RenameSession,
    MoveToWorktree,
    ReviewChanges,
    SessionContext,
    CopySessionId,
    ViewOptions,
    ReportProblem,
    Archive,
    Delete,
}

/** A group of the ⋯ menu: the first two carry a heading, the others start after a divider. */
enum class SessionOverflowGroup {
    Session,
    Inspect,
    Support,
    Lifecycle,
}

data class SessionOverflowSection(
    val group: SessionOverflowGroup,
    val items: List<SessionOverflowItem>,
)

object SessionChatOverflowMenu {
    /** The menu's groups in order. Archive shows only when the server supports it. */
    fun sections(supportsArchive: Boolean): List<SessionOverflowSection> =
        listOf(
            SessionOverflowSection(
                SessionOverflowGroup.Session,
                listOf(
                    SessionOverflowItem.NewSession,
                    SessionOverflowItem.ForkSession,
                    SessionOverflowItem.RenameSession,
                    SessionOverflowItem.MoveToWorktree,
                ),
            ),
            SessionOverflowSection(
                SessionOverflowGroup.Inspect,
                listOf(
                    SessionOverflowItem.ReviewChanges,
                    SessionOverflowItem.SessionContext,
                    SessionOverflowItem.CopySessionId,
                ),
            ),
            SessionOverflowSection(
                SessionOverflowGroup.Support,
                listOf(SessionOverflowItem.ViewOptions, SessionOverflowItem.ReportProblem),
            ),
            SessionOverflowSection(
                SessionOverflowGroup.Lifecycle,
                listOfNotNull(SessionOverflowItem.Archive.takeIf { supportsArchive }, SessionOverflowItem.Delete),
            ),
        )

    /** The typed command an item shares with the Commands sheet, when that command is available now. */
    fun shortcut(
        item: SessionOverflowItem,
        visibleSlashActions: List<ClientSlashAction>,
    ): String? {
        val action =
            when (item) {
                SessionOverflowItem.NewSession -> ClientSlashAction.New
                SessionOverflowItem.ForkSession -> ClientSlashAction.Fork
                else -> return null
            }
        return if (action in visibleSlashActions) "/${action.command}" else null
    }
}

/** What the ⋯ menu needs from Session Chat to draw its entries. */
data class SessionChatOverflowMenuState(
    val sessionCreated: Boolean,
    /** Live and created: what the Commands sheet's New tile asks for. */
    val canStartNewSession: Boolean,
    val lifecycleActionsEnabled: Boolean,
    val supportsArchive: Boolean,
    val visibleSlashActions: List<ClientSlashAction>,
    /** The working tree's uncommitted changes, counted on Review changes; null while unknown. */
    val workingTreeChanges: RunleafSessionBranchSummary?,
    val moveToWorktree: SessionChatWorktreeMoveAvailability,
    /** Caller entries sit above the menu's own, so the first group starts after a divider. */
    val followsCallerEntries: Boolean = false,
)

/** Stable test tags of the ⋯ menu (UI tests and real-app evidence). */
object SessionChatOverflowMenuTags {
    const val VIEW_OPTIONS = "sessionMenuViewOptions"
    const val NEW_SESSION = "sessionMenuNewSession"
}

/** Session Chat's ⋯ entries for a created session, grouped as [SessionChatOverflowMenu.sections]. */
@Composable
fun sessionChatOverflowMenuEntries(
    state: SessionChatOverflowMenuState,
    onSelect: (SessionOverflowItem) -> Unit,
): List<RunleafOverflowMenuEntry> {
    val headings =
        mapOf(
            SessionOverflowGroup.Session to stringResource(R.string.session_chat_menu_section_session),
            SessionOverflowGroup.Inspect to stringResource(R.string.session_chat_menu_section_inspect),
        )
    val sections = SessionChatOverflowMenu.sections(state.supportsArchive)
    return sections.flatMapIndexed { sectionIndex, section ->
        section.items.mapIndexed { index, item ->
            val startsGroup = index == 0
            val heading = headings[section.group]?.takeIf { startsGroup }
            entry(
                item = item,
                state = state,
                onSelect = onSelect,
            ).copy(
                heading = heading,
                dividerAbove =
                    startsGroup &&
                        (if (sectionIndex == 0) state.followsCallerEntries else heading == null),
            )
        }
    }
}

@Composable
private fun entry(
    item: SessionOverflowItem,
    state: SessionChatOverflowMenuState,
    onSelect: (SessionOverflowItem) -> Unit,
): RunleafOverflowMenuEntry {
    val shortcut =
        SessionChatOverflowMenu.shortcut(item, state.visibleSlashActions)?.let {
            RunleafOverflowMenuEntryTrailing.Shortcut(it)
        }

    fun plain(
        title: String,
        icon: ImageVector,
        enabled: Boolean = state.sessionCreated,
        trailing: RunleafOverflowMenuEntryTrailing? = shortcut,
        testTag: String? = null,
    ) = RunleafOverflowMenuEntry(
        title = title,
        icon = icon,
        enabled = enabled,
        trailing = trailing,
        testTag = testTag,
        onClick = { onSelect(item) },
    )
    return when (item) {
        SessionOverflowItem.NewSession ->
            plain(
                stringResource(R.string.session_chat_menu_new_session),
                RunleafIcons.Add,
                enabled = state.canStartNewSession,
                testTag = SessionChatOverflowMenuTags.NEW_SESSION,
            )
        SessionOverflowItem.ForkSession -> plain(stringResource(R.string.session_chat_menu_fork), RunleafIcons.CallSplit)
        SessionOverflowItem.RenameSession -> plain(stringResource(R.string.session_chat_menu_rename), RunleafIcons.Edit)
        SessionOverflowItem.MoveToWorktree ->
            RunleafOverflowMenuEntry(
                title = stringResource(R.string.session_chat_move_worktree_menu_title),
                icon = RunleafIcons.CallSplit,
                enabled = state.moveToWorktree.enabled,
                subtitle = state.moveToWorktree.subtitle?.resolve(),
                testTag = SessionChatWorktreeMoveTags.MENU_ENTRY,
                onClick = { onSelect(item) },
            )
        SessionOverflowItem.ReviewChanges -> {
            val changes = state.workingTreeChanges?.takeIf { it.hasChanges }
            val countLabel = changes?.fileCountLabel?.resolve()
            plain(
                stringResource(R.string.session_chat_menu_review_changes),
                RunleafIcons.Description,
                trailing =
                    if (changes != null && countLabel != null) {
                        RunleafOverflowMenuEntryTrailing.Count(changes.files.size, countLabel)
                    } else {
                        null
                    },
            )
        }
        SessionOverflowItem.SessionContext ->
            plain(stringResource(R.string.session_chat_menu_session_context), RunleafIcons.Architecture)
        SessionOverflowItem.CopySessionId ->
            plain(stringResource(R.string.session_chat_menu_copy_session_id), RunleafIcons.ContentCopy)
        SessionOverflowItem.ViewOptions ->
            plain(
                stringResource(R.string.view_options_title),
                RunleafIcons.List,
                enabled = true,
                testTag = SessionChatOverflowMenuTags.VIEW_OPTIONS,
            )
        SessionOverflowItem.ReportProblem ->
            plain(stringResource(R.string.session_chat_menu_report_problem), RunleafIcons.Edit, enabled = true)
        SessionOverflowItem.Archive ->
            plain(stringResource(R.string.session_chat_menu_archive), RunleafIcons.Archive, enabled = state.lifecycleActionsEnabled)
        SessionOverflowItem.Delete ->
            plain(
                stringResource(R.string.session_chat_menu_delete),
                RunleafIcons.Close,
                enabled = state.lifecycleActionsEnabled,
            ).copy(destructive = true)
    }
}
