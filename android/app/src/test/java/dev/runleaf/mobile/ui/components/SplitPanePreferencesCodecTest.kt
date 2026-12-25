package dev.runleaf.mobile.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class SplitPanePreferencesCodecTest {
    @Test
    fun keys_areNamespacedPerScreen() {
        assertEquals("home.leadingWidthDp", SplitPanePreferencesCodec.leadingWidthKey(RunleafSplitPaneScreen.Home))
        assertEquals("home.isCollapsed", SplitPanePreferencesCodec.isCollapsedKey(RunleafSplitPaneScreen.Home))
        assertEquals("settings.leadingWidthDp", SplitPanePreferencesCodec.leadingWidthKey(RunleafSplitPaneScreen.Settings))
        assertEquals("settings.isCollapsed", SplitPanePreferencesCodec.isCollapsedKey(RunleafSplitPaneScreen.Settings))
        assertEquals("changes.leadingWidthDp", SplitPanePreferencesCodec.leadingWidthKey(RunleafSplitPaneScreen.Changes))
        assertEquals("terminals.isCollapsed", SplitPanePreferencesCodec.isCollapsedKey(RunleafSplitPaneScreen.Terminals))
        assertEquals("files.leadingWidthDp", SplitPanePreferencesCodec.leadingWidthKey(RunleafSplitPaneScreen.Files))
    }

    @Test
    fun decode_missingValuesUseOpenDefault() {
        assertEquals(
            RunleafSplitPaneState(leadingWidth = 360.dp, isCollapsed = false),
            SplitPanePreferencesCodec.decode(storedLeadingWidthDp = null, storedIsCollapsed = null),
        )
    }

    @Test
    fun decode_clampsStoredWidth() {
        assertEquals(280.dp, SplitPanePreferencesCodec.decode(100f, false).leadingWidth)
        assertEquals(480.dp, SplitPanePreferencesCodec.decode(2000f, false).leadingWidth)
        assertEquals(400.dp, SplitPanePreferencesCodec.decode(400f, false).leadingWidth)
    }

    @Test
    fun decode_invalidWidthFallsBackToDefault() {
        assertEquals(360.dp, SplitPanePreferencesCodec.decode(Float.NaN, null).leadingWidth)
        assertEquals(360.dp, SplitPanePreferencesCodec.decode(0f, null).leadingWidth)
    }

    @Test
    fun decode_keepsCollapsedFlag() {
        assertEquals(true, SplitPanePreferencesCodec.decode(320f, true).isCollapsed)
    }

    @Test
    fun sanitize_clampsWidthAndKeepsCollapsed() {
        assertEquals(
            RunleafSplitPaneState(leadingWidth = 480.dp, isCollapsed = true),
            SplitPanePreferencesCodec.sanitize(RunleafSplitPaneState(leadingWidth = 900.dp, isCollapsed = true)),
        )
    }

    @Test
    fun changesAndTerminals_clampToSidebarRange() {
        assertEquals(480.dp, SplitPanePreferencesCodec.decode(640f, false).leadingWidth)
        assertEquals(
            RunleafSplitPaneState(leadingWidth = 480.dp, isCollapsed = false),
            SplitPanePreferencesCodec.sanitize(RunleafSplitPaneState(leadingWidth = 640.dp, isCollapsed = false)),
        )
    }
}
