package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.CodeTextStyle
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor

enum class RunleafCodeSnippetSurface {
    /** Raised fill for a snippet sitting on the page background. */
    Raised,

    /** Base fill for a snippet sitting on a raised card. */
    Base,
}

/** Monospace command or code block. Span colors on [code] stay. */
@Composable
fun RunleafCodeSnippet(
    code: String,
    modifier: Modifier = Modifier,
    surface: RunleafCodeSnippetSurface = RunleafCodeSnippetSurface.Raised,
) {
    RunleafCodeSnippet(
        code = AnnotatedString(code),
        modifier = modifier,
        surface = surface,
        defaultColor = openCodeColor("text-strong"),
    )
}

/** Monospace block for syntax-colored text. Unspanned runs use text-strong. */
@Composable
fun RunleafCodeSnippet(
    code: AnnotatedString,
    modifier: Modifier = Modifier,
    surface: RunleafCodeSnippetSurface = RunleafCodeSnippetSurface.Base,
) {
    RunleafCodeSnippet(
        code = code,
        modifier = modifier,
        surface = surface,
        defaultColor = openCodeColor("text-strong"),
    )
}

/**
 * Monospace block for highlighted code drawn with [colors]: unspanned runs use the code text color,
 * and a syntax preset's editor background replaces the [surface] fill.
 */
@Composable
internal fun RunleafCodeSnippet(
    code: AnnotatedString,
    colors: CodeColors,
    modifier: Modifier = Modifier,
    surface: RunleafCodeSnippetSurface = RunleafCodeSnippetSurface.Base,
) {
    RunleafCodeSnippet(
        code = code,
        modifier = modifier,
        fill = colors.surface(surface.fill()),
        defaultColor = colors.plain,
    )
}

@Composable
private fun RunleafCodeSnippet(
    code: AnnotatedString,
    modifier: Modifier,
    surface: RunleafCodeSnippetSurface,
    defaultColor: Color,
) {
    RunleafCodeSnippet(code = code, modifier = modifier, fill = surface.fill(), defaultColor = defaultColor)
}

@Composable
private fun RunleafCodeSnippet(
    code: AnnotatedString,
    modifier: Modifier,
    fill: Color,
    defaultColor: Color,
) {
    require(code.text.isNotBlank()) { "Code Snippet requires non-blank text" }
    val shape = RoundedCornerShape(10.dp)
    Text(
        text = code,
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(fill, shape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        style = CodeTextStyle,
        color = defaultColor,
    )
}

@Composable
private fun RunleafCodeSnippetSurface.fill(): Color =
    when (this) {
        RunleafCodeSnippetSurface.Raised -> openCodeColor("surface-raised-base")
        RunleafCodeSnippetSurface.Base -> openCodeColor("surface-base")
    }

@Preview(showBackground = true)
@Composable
private fun RunleafCodeSnippetPreview() {
    RunleafTheme {
        RunleafCodeSnippet(code = "opencode serve")
    }
}
