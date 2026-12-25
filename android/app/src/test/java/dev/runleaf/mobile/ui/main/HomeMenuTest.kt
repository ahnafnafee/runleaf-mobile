package dev.runleaf.mobile.ui.main

import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntry
import dev.runleaf.mobile.ui.icons.RunleafIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HomeMenuTest {
    @Test
    fun settingsAloneHasNoDivider() {
        val entries = HomeMenu.entries(features = emptyList(), settingsTitle = "Settings", onSettingsClick = {})

        assertEquals(listOf("Settings"), entries.map { it.title })
        assertEquals(RunleafIcons.Settings, entries.single().icon)
        assertEquals(HomeMenu.SETTINGS_TEST_TAG, entries.single().testTag)
        assertFalse(entries.single().dividerAbove)
    }

    @Test
    fun featureEntriesKeepTheirOrderAndSettingsClosesAfterADivider() {
        val entries =
            HomeMenu.entries(
                features = listOf(feature("Search"), feature("Archived"), feature("Worktrees")),
                settingsTitle = "Settings",
                onSettingsClick = {},
            )

        assertEquals(listOf("Search", "Archived", "Worktrees", "Settings"), entries.map { it.title })
        assertEquals(listOf(false, false, false, true), entries.map { it.dividerAbove })
    }

    @Test
    fun settingsEntryOpensSettings() {
        var opened = 0
        val entries = HomeMenu.entries(features = emptyList(), settingsTitle = "Settings", onSettingsClick = { opened++ })

        entries.last().onClick()

        assertEquals(1, opened)
    }

    @Test
    fun viewOptionsEntry_carriesItsTagAndOpensTheSheet() {
        var opened = 0
        val entry = HomeMenu.viewOptionsEntry(title = "View options", onClick = { opened++ })

        assertEquals(HomeMenu.VIEW_OPTIONS_TEST_TAG, entry.testTag)
        assertEquals("homeMenuViewOptions", entry.testTag)
        assertFalse(entry.dividerAbove)
        entry.onClick()
        assertEquals(1, opened)
    }

    private fun feature(title: String) = RunleafOverflowMenuEntry(title = title, icon = RunleafIcons.Search, onClick = {})
}
