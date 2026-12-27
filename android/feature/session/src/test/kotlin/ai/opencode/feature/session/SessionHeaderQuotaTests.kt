package ai.opencode.feature.session

import ai.opencode.server.model.OpenCodeModel
import ai.opencode.server.model.OpenCodeModelRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionHeaderQuotaTests {
    private val models = listOf(
        OpenCodeModel("a", "codex", "A", providerQuota = "wk 90% left"),
        OpenCodeModel("b", "anthropic", "B", providerQuota = "5h 88% left"),
    )

    @Test fun theHeaderFollowsTheCurrentProvider() {
        assertEquals("5h 88% left", SessionHeaderModel.providerOf(models, OpenCodeModelRef("b", "anthropic"))?.providerQuota)
        assertEquals("wk 90% left", SessionHeaderModel.providerOf(models, OpenCodeModelRef("gone", "codex"))?.providerQuota)
        assertNull(SessionHeaderModel.providerOf(models, OpenCodeModelRef("c", "agy")))
        assertNull(SessionHeaderModel.providerOf(models, null))
    }
}
