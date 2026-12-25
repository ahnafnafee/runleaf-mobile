package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.RunleafPillShape
import dev.runleaf.mobile.theme.openCodeColor

/** Fill opacity of the interactive color behind an [RunleafTagTone.Accent] tag. */
internal const val OPEN_CODE_TAG_ACCENT_FILL_ALPHA = 0.12f

enum class RunleafTagSize {
    /** Standalone label, such as the onboarding "Unofficial" tag. */
    Regular,

    /** Inline marker on a title line, such as a list row's "git". */
    Small,
}

/** Color treatment of an [RunleafTag]. */
enum class RunleafTagTone {
    /** Quiet gray label; the default. */
    Neutral,

    /** Interactive-tinted label that draws the eye, such as a "Recommended" choice. */
    Accent,
}

/** Static capsule label. */
@Composable
fun RunleafTag(
    title: String,
    modifier: Modifier = Modifier,
    size: RunleafTagSize = RunleafTagSize.Regular,
    tone: RunleafTagTone = RunleafTagTone.Neutral,
) {
    require(title.isNotBlank()) { "Tag requires a non-blank title" }
    val accentFill = openCodeColor("interactive").copy(alpha = OPEN_CODE_TAG_ACCENT_FILL_ALPHA)
    val accentText = openCodeColor("text-interactive-base")
    when (size) {
        RunleafTagSize.Regular ->
            Surface(
                modifier = modifier,
                shape = RunleafPillShape,
                color =
                    when (tone) {
                        RunleafTagTone.Neutral -> MaterialTheme.colorScheme.surfaceVariant
                        RunleafTagTone.Accent -> accentFill
                    },
                contentColor =
                    when (tone) {
                        RunleafTagTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
                        RunleafTagTone.Accent -> accentText
                    },
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        RunleafTagSize.Small ->
            Surface(
                modifier = modifier,
                shape = RunleafPillShape,
                color =
                    when (tone) {
                        RunleafTagTone.Neutral -> openCodeColor("surface-raised-base")
                        RunleafTagTone.Accent -> accentFill
                    },
                contentColor =
                    when (tone) {
                        RunleafTagTone.Neutral -> openCodeColor("text-weak")
                        RunleafTagTone.Accent -> accentText
                    },
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
    }
}
