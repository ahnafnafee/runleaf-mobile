package dev.runleaf.mobile.ui.serverhealth

import dev.runleaf.mobile.domain.serverhealth.ServerHealthActivityEntry
import dev.runleaf.mobile.domain.serverhealth.ServerHealthActivityKind
import dev.runleaf.mobile.ui.text.english
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServerHealthActivityTextTest {
    @Test
    fun versionChange_showsAnArrowOnlyWhenTheVersionMayHaveChanged() {
        assertEquals("2.2.5", versionChange(previous = "2.2.5", version = "2.2.5"))
        assertEquals("2.2.4 → 2.2.5", versionChange(previous = "2.2.4", version = "2.2.5"))
        assertEquals("— → 2.2.5", versionChange(previous = null, version = "2.2.5"))
        assertEquals("2.2.4 → —", versionChange(previous = "2.2.4", version = null))
        assertNull(versionChange(previous = null, version = null))
    }

    private fun versionChange(
        previous: String?,
        version: String?,
    ): String? =
        ServerHealthActivityText
            .versionChange(
                ServerHealthActivityEntry(ServerHealthActivityKind.Restart, 0, version = version, previousVersion = previous),
            )?.english()
}
