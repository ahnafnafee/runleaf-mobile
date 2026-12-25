package dev.runleaf.mobile.ui.components

import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.ui.text.EnglishStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionListCompactRowTest {
    @Test
    fun idle_hasNoStatus() {
        assertNull(session(SessionListStatus.Idle).compactStatus(EnglishStrings))
        assertNull(session(SessionListStatus.Idle, stale = true).compactStatus(EnglishStrings))
    }

    @Test
    fun otherStatuses_keepTodaysLabelsAndTones() {
        val expected =
            mapOf(
                SessionListStatus.Running to ("Running" to RunleafListItemStatusTone.Interactive),
                SessionListStatus.Retrying to ("Retrying · 2" to RunleafListItemStatusTone.Warning),
                SessionListStatus.Ready to ("Ready" to RunleafListItemStatusTone.Success),
                SessionListStatus.Done to ("Done" to RunleafListItemStatusTone.Success),
                SessionListStatus.Failed to ("Failed" to RunleafListItemStatusTone.Error),
                SessionListStatus.Stopped to ("Stopped" to RunleafListItemStatusTone.Warning),
            )
        expected.forEach { (status, labelAndTone) ->
            val compact = session(status).compactStatus(EnglishStrings)
            assertEquals(status.name, labelAndTone.first, compact?.text)
            assertEquals(status.name, labelAndTone.second, compact?.tone)
        }
    }

    @Test
    fun compactPath_projectThenWorktree() {
        assertEquals(
            RunleafListItemPath("opencode-mobile", "794-readable-tool-results"),
            session(projectName = "opencode-mobile", compactWorktree = "794-readable-tool-results").compactPath(),
        )
        assertEquals(RunleafListItemPath("opencode-mobile"), session(projectName = "opencode-mobile").compactPath())
    }

    @Test
    fun compactPath_withoutProjectName_usesFolder() {
        assertEquals(RunleafListItemPath("notes"), session(subtitle = "/Users/demo/notes/").compactPath())
    }

    private fun session(
        status: SessionListStatus = SessionListStatus.Idle,
        stale: Boolean = false,
        projectName: String? = null,
        compactWorktree: String? = null,
        subtitle: String = "/Users/demo/opencode-mobile",
    ) = SessionListSession(
        id = "s",
        title = "T",
        worktree = "prj",
        badge = BadgeSubject.project("prj", "O"),
        subtitle = subtitle,
        status = status,
        caption = UiText.verbatim("4m ago"),
        retryAttempt = 2,
        statusStale = stale,
        projectName = projectName,
        compactWorktree = compactWorktree,
    )
}
