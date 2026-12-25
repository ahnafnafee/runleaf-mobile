package dev.runleaf.mobile.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunleafPointerRulesTest {
    @Test
    fun aRightClickDoesNotClickAControl() {
        assertTrue(RunleafPointerRules.controlSwallowsPress(primaryPressed = false, secondaryPressed = true))
    }

    @Test
    fun aPrimaryClickOrTapStillClicks() {
        assertFalse(RunleafPointerRules.controlSwallowsPress(primaryPressed = true, secondaryPressed = false))
        // Touch sets no mouse buttons.
        assertFalse(RunleafPointerRules.controlSwallowsPress(primaryPressed = false, secondaryPressed = false))
    }

    @Test
    fun aSecondaryButtonAddedDuringAPrimaryPressIsNotSwallowed() {
        assertFalse(RunleafPointerRules.controlSwallowsPress(primaryPressed = true, secondaryPressed = true))
    }
}
