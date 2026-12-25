package dev.runleaf.mobile.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class RunleafBottomSheetHeaderTextActionTest {
    private fun action(
        enabled: Boolean = true,
        active: Boolean = false,
    ) = RunleafBottomSheetHeaderTextAction(title = "Edit", onClick = {}, enabled = enabled, active = active)

    @Test
    fun `enabled and not active is a normal segment`() {
        assertEquals(RunleafButtonGroupItemState.Normal, action().buttonGroupState)
    }

    @Test
    fun `active marks the toggled mode as on`() {
        assertEquals(RunleafButtonGroupItemState.Active, action(active = true).buttonGroupState)
    }

    @Test
    fun `disabled wins over active`() {
        assertEquals(RunleafButtonGroupItemState.Disabled, action(enabled = false).buttonGroupState)
        assertEquals(RunleafButtonGroupItemState.Disabled, action(enabled = false, active = true).buttonGroupState)
    }
}
