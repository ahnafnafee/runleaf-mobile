package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.markdown.RunleafHighlightCoreCodeHighlighter
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafCodeFile
import dev.runleaf.mobile.ui.components.RunleafCodeLines
import dev.runleaf.mobile.ui.components.RunleafCodeMark

internal val CodeFileSamples =
    listOf(
        Triple(
            "Kotlin",
            "kotlin",
            """
            package demo

            /** Greets everyone in the list. */
            fun greet(names: List<String>) {
            	for (name in names) {
                    println("Hello, ${'$'}name! This line is long enough to need horizontal scrolling on a phone screen.")
                }
            }
            """.trimIndent(),
        ),
        Triple(
            "JSON",
            "json",
            "{\n  \"name\": \"opencode-mobile\",\n  \"private\": true,\n  \"version\": 1\n}",
        ),
        Triple("Plain text", null, "Line one\n\nLine three after an empty line"),
    )

@Composable
fun CodeFileGalleryScreen(modifier: Modifier = Modifier) {
    var sample by rememberSaveable { mutableIntStateOf(0) }
    var wrap by rememberSaveable { mutableStateOf(false) }
    var marked by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Interactive", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CodeFileSamples.forEachIndexed { index, (label, _, _) ->
                RunleafChoiceBadge(label = label, selected = sample == index, onClick = { sample = index })
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafChoiceBadge(label = "Wrap lines", selected = wrap, onClick = { wrap = !wrap })
            RunleafChoiceBadge(label = "Marked ranges", selected = marked, onClick = { marked = !marked })
        }
        CodeFileGallerySample(sample = sample, wrap = wrap, marked = marked)
    }
}

/** One sample in its bordered frame; shared with the debug Component Capture registry. */
@Composable
internal fun CodeFileGallerySample(
    sample: Int,
    wrap: Boolean,
    marked: Boolean,
    highlighted: Boolean = true,
) {
    val (_, grammar, source) = CodeFileSamples[sample]
    val lines =
        remember(sample, highlighted) {
            val spans =
                grammar
                    ?.takeIf { highlighted }
                    ?.let { RunleafHighlightCoreCodeHighlighter.highlight(it, source).spans }
                    .orEmpty()
            RunleafCodeLines.split(source, spans)
        }
    // Marks every other line's first word, the way the Highlighting Lab marks engine disagreements.
    val shownLines =
        remember(lines, marked) {
            if (!marked) {
                lines
            } else {
                lines.mapIndexed { index, line ->
                    val end = line.text.indexOf(' ', startIndex = line.text.indexOfFirst { it != ' ' }.coerceAtLeast(0))
                    if (index % 2 == 1 && end > 0) line.copy(marks = listOf(RunleafCodeMark(0, end))) else line
                }
            }
        }
    RunleafCodeFile(
        lines = shownLines,
        wrapLines = wrap,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RunleafSmallShape)
                .border(1.dp, openCodeColor("border-weaker-base"), RunleafSmallShape),
    )
}
