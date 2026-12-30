package ai.opencode.feature.composer

import ai.opencode.server.model.OpenCodeAutocompleteCommand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RunleafCommandTests {
    private val commands = listOf(
        OpenCodeAutocompleteCommand("pwd", "Show the working folder"),
        OpenCodeAutocompleteCommand(
            "model", "Choose the model",
            listOf(OpenCodeAutocompleteCommand.Choice("claude-opus", "Opus"), OpenCodeAutocompleteCommand.Choice("gpt-5", "GPT-5")),
        ),
    )

    private fun rows(draft: String): List<String>? = AutocompleteTrigger.detect(draft, commands = commands)?.let { trigger ->
        AutocompleteFuzzy.displayRows(trigger.mode, trigger.query, emptyList(), emptyList(), emptyList(), commands).map { it.title }
    }

    @Test fun choicesFollowTheirCommand() {
        assertEquals(listOf("/model claude-opus", "/model gpt-5"), rows("/model "))
        assertEquals(listOf("/model gpt-5"), rows("/model gp"))
        assertEquals(listOf("/model claude-opus"), rows("/MODEL opus"))
        assertNull("Words that fit no choice are the command's text", rows("/model what is this"))
        assertNull(rows("/pwd "))
        assertNull(rows("/unknown "))
    }

    @Test fun aChosenChoiceIsSentWithItsCommand() {
        val item = commands.choiceItems("model gp").single()
        val sent = ComposerAutocompleteDraftResolution.resolve("/model gpt-5 ", chips = listOf(ComposerAutocompleteChip(item)))
        assertEquals("model gpt-5", (sent as ComposerAutocompleteDraftResolution.Command).execution.name)
    }

    @Test fun theAppRecognizesItsOwnCommands() {
        assertEquals(AppCommand.New to 1, AppCommand.of("/new "))
        assertEquals(AppCommand.Rewind to 1, AppCommand.of("/rewind"))
        assertEquals(AppCommand.Rewind to 3, AppCommand.of("/Rewind 3"))
        assertEquals(AppCommand.Restore to 1, AppCommand.of("/restore"))
        assertEquals(AppCommand.Restore to 1, AppCommand.of("/Restore "))
        assertEquals(AppCommand.Swarm to 1, AppCommand.of("/swarm"))
        assertNull("With words it is the server's", AppCommand.of("/swarm run build it"))
        for (text in listOf("/new idea for the app", "/rewind 0", "/rewind the tape", "/newest", "new", "")) assertNull(text, AppCommand.of(text))
    }
}
