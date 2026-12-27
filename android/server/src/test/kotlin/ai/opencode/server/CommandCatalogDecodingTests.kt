package ai.opencode.server

import ai.opencode.server.internal.WireJson
import ai.opencode.server.live.DataPayload
import ai.opencode.server.model.OpenCodeAutocompleteCommand
import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The `/api/command` catalog the Python server sends, with first-argument choices. */
class CommandCatalogDecodingTests {
    private fun decode(json: String): List<OpenCodeAutocompleteCommand> =
        WireJson.decodeFromString(
            DataPayload.serializer(ListSerializer(OpenCodeAutocompleteCommand.serializer())),
            json,
        ).data

    @Test fun oldServerCatalogWithBooleanChoiceDescriptionsLoads() {
        val commands = decode(
            """{"data":[
                {"name":"cyber","description":"Red-team mode: cyber prompt and tools",
                 "choices":[{"name":"on","description":true},{"name":"off","description":false}]},
                {"name":"fast","description":"Toggle fast mode",
                 "choices":[{"name":"on","description":"Enable fast mode"},{"name":"off","description":"Use normal speed"}]},
                {"name":"config","description":"Change engine preferences",
                 "choices":[{"name":"caveman on","description":"Ask for terse replies"}]},
                {"name":"quota","description":"Show 5-hour and weekly quota per provider",
                 "choices":[{"name":"all","description":"Show every provider's quota"},{"name":"anthropic","description":"Show anthropic's quota"}]},
                {"name":"compact","description":"Condense earlier messages"}
            ]}""",
        )
        assertEquals(listOf("cyber", "fast", "config", "quota", "compact"), commands.map { it.name })
        val cyber = commands.single { it.name == "cyber" }
        assertEquals(listOf("on", "off"), cyber.choices.map { it.name })
        assertEquals("true", cyber.choices[0].description)
        assertEquals("false", cyber.choices[1].description)
        assertEquals("caveman on", commands.single { it.name == "config" }.choices.single().name)
        assertEquals("anthropic", commands.single { it.name == "quota" }.choices[1].name)
    }

    @Test fun newServerCatalogWithStringChoiceDescriptionsLoads() {
        val commands = decode(
            """{"data":[
                {"name":"cyber","description":"Red-team mode: cyber prompt and tools",
                 "choices":[{"name":"on","description":"Turn red-team mode on"},{"name":"off","description":"Turn red-team mode off"},{"name":"status","description":"Show red-team mode"}]},
                {"name":"compact","description":"Condense earlier messages"}
            ]}""",
        )
        assertEquals(listOf("cyber", "compact"), commands.map { it.name })
        val cyber = commands.single { it.name == "cyber" }
        assertEquals(listOf("on", "off", "status"), cyber.choices.map { it.name })
        assertEquals("Turn red-team mode on", cyber.choices[0].description)
        assertTrue(commands.single { it.name == "compact" }.choices.isEmpty())
    }
}
