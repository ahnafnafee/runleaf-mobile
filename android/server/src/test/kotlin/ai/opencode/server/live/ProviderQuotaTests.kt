package ai.opencode.server.live

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderQuotaTests {
    private val model = ModelInfoPayload(modelID = "m", providerID = "p", name = "M", enabled = true, status = "active")

    private fun decoded(json: String) =
        model.model(null, listOf(Json.decodeFromString<ProviderInfoPayload>(json)).associateBy { it.id })

    @Test fun aModelCarriesItsProvidersQuota() {
        val result = decoded("""{"id":"p","name":"Claude","quota":"5h 8% left","quotaLow":true}""")
        assertEquals("Claude", result.providerName)
        assertEquals("5h 8% left", result.providerQuota)
        assertTrue(result.providerQuotaLow)
    }

    @Test fun olderServersAndUnknownQuotasShowNothing() {
        for (json in listOf("""{"id":"p","name":"Claude"}""", """{"id":"p","quota":null,"quotaLow":false}""")) {
            val result = decoded(json)
            assertNull(result.providerQuota)
            assertFalse(result.providerQuotaLow)
        }
    }
}
