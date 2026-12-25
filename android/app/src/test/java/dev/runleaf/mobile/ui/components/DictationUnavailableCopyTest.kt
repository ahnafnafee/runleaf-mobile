package dev.runleaf.mobile.ui.components

import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.domain.text.resolve
import dev.runleaf.mobile.ui.text.EnglishStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DictationUnavailableCopyTest {
    @Test
    fun modelStates_nameAndroidAndTheLanguage() {
        val model =
            listOf(
                RunleafDictationUnavailableReason.ModelNotInstalled,
                RunleafDictationUnavailableReason.ModelDownloading,
                RunleafDictationUnavailableReason.ModelDownloadQueued,
                RunleafDictationUnavailableReason.ModelDownloadFailed,
            )
        for (reason in model) {
            val copy = unavailableCopy(reason, errorMessage = null, languageLabel = "English")
            val title = copy.title.resolve(EnglishStrings)
            assertTrue(title, title.startsWith("Android"))
            assertTrue(title, title.contains("English speech model"))
            assertNotNull(copy.detail)
        }
    }

    @Test
    fun blankLanguage_fallsBackToSpeechModel() {
        val copy = unavailableCopy(RunleafDictationUnavailableReason.ModelNotInstalled, null, languageLabel = "")
        assertEquals("Android needs its speech model", copy.title.resolve(EnglishStrings))
    }

    @Test
    fun recognizerError_usesTheMessageOrDefault() {
        assertEquals(
            "Busy",
            unavailableCopy(RunleafDictationUnavailableReason.RecognizerError, UiText.verbatim("Busy"), "English").title.resolve(EnglishStrings),
        )
        val fallback = unavailableCopy(RunleafDictationUnavailableReason.RecognizerError, UiText.verbatim(" "), "English")
        assertEquals("Dictation stopped", fallback.title.resolve(EnglishStrings))
        assertNull(fallback.detail)
    }
}
