package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor

enum class RunleafKeyboardHintTone {
    /** Guidance, such as "Press Tab to answer with the keyboard". */
    Neutral,

    /** A pending keyboard action, such as "Esc again to interrupt". */
    Warning,
}

/** Horizontal inset that lines the hint up with composer and prompt content. */
private val KeyboardHintHorizontalInset = 4.dp

/**
 * One short line of hardware-keyboard guidance in caption text. Warning hints are announced
 * politely when they appear. The hint sets its own inset; callers place it in their layout.
 */
@Composable
fun RunleafKeyboardHint(
    text: String,
    modifier: Modifier = Modifier,
    tone: RunleafKeyboardHintTone = RunleafKeyboardHintTone.Neutral,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color =
            when (tone) {
                RunleafKeyboardHintTone.Neutral -> openCodeColor("text-weak")
                RunleafKeyboardHintTone.Warning -> openCodeColor("warning")
            },
        modifier =
            modifier
                .padding(horizontal = KeyboardHintHorizontalInset)
                .then(
                    if (tone == RunleafKeyboardHintTone.Warning) {
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    } else {
                        Modifier
                    },
                ),
    )
}

@Preview(showBackground = true)
@Composable
private fun RunleafKeyboardHintPreview() {
    RunleafTheme {
        RunleafKeyboardHint(text = "Press Tab to answer with the keyboard")
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafKeyboardHintWarningPreview() {
    RunleafTheme {
        RunleafKeyboardHint(text = "Esc again to interrupt", tone = RunleafKeyboardHintTone.Warning)
    }
}
