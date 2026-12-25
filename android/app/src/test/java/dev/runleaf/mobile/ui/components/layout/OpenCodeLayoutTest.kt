package dev.runleaf.mobile.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class RunleafLayoutTest {
    @Test
    fun widthClassUsesCompactBelowBreakpoint() {
        assertEquals(RunleafLayoutWidth.Compact, RunleafLayoutWidth.fromWidth(599.dp))
        assertEquals(RunleafLayoutWidth.Compact, RunleafLayoutWidth.fromWidth(0.dp))
    }

    @Test
    fun widthClassUsesRegularAtBreakpoint() {
        assertEquals(RunleafLayoutWidth.Regular, RunleafLayoutWidth.fromWidth(600.dp))
        assertEquals(RunleafLayoutWidth.Regular, RunleafLayoutWidth.fromWidth(1024.dp))
    }

    @Test
    fun actionTileGridStaysTwoColumnsOnPhoneWidth() {
        assertEquals(2, RunleafLayout.actionTileColumnCount(390.dp))
        assertEquals(2, RunleafLayout.actionTileColumnCount(360.dp))
    }

    @Test
    fun actionTileGridGrowsOnWideSheet() {
        assertEquals(3, RunleafLayout.actionTileColumnCount(560.dp))
        assertEquals(4, RunleafLayout.actionTileColumnCount(720.dp))
    }
}
