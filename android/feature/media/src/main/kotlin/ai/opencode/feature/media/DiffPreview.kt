package ai.opencode.feature.media

import ai.opencode.core.files.AttachmentFileType
import ai.opencode.core.ui.OpenCodeFonts
import ai.opencode.core.ui.OpenCodeTextStyles
import ai.opencode.core.ui.OpenCodeTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** A unified diff's changed lines, tinted, without the file headers. A line that doesn't fit is cut unless [wraps]. */
@Composable
fun DiffPreview(
    lines: List<DiffPreviewLines.Line>,
    modifier: Modifier = Modifier,
    wraps: Boolean = false,
    filePath: String? = null,
) {
    val colors = OpenCodeTheme.colors
    val palette = SyntaxHighlighter.Palette.current
    val tokens = remember(lines, filePath) { DiffPreviewLines.tokens(lines, filePath) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier) {
            for ((index, line) in lines.withIndex()) {
                val (foreground, fill) = when (line.kind) {
                    DiffPreviewLines.Kind.Added -> colors.diffAddedText to colors.diffAddedFill
                    DiffPreviewLines.Kind.Removed -> colors.diffRemovedText to colors.diffRemovedFill
                    DiffPreviewLines.Kind.Context -> colors.text to Color.Transparent
                    DiffPreviewLines.Kind.Hunk -> colors.secondaryText to Color.Transparent
                }
                val body = line.text.substring(line.prefixLength)
                val spoken = when (line.kind) {
                    DiffPreviewLines.Kind.Added -> stringResource(R.string.media_diff_added_description, body)
                    DiffPreviewLines.Kind.Removed -> stringResource(R.string.media_diff_removed_description, body)
                    DiffPreviewLines.Kind.Context, DiffPreviewLines.Kind.Hunk -> body
                }
                Text(
                    SyntaxHighlighter.annotated(line.text.ifEmpty { " " }, tokens[index].orEmpty(), palette),
                    style = OpenCodeTextStyles.footnote.copy(fontFamily = OpenCodeFonts.monospace, textDirection = TextDirection.Ltr),
                    color = foreground,
                    maxLines = if (wraps) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(fill)
                        .padding(horizontal = 6.dp)
                        .semantics { contentDescription = spoken },
                )
            }
        }
    }
}

object DiffPreviewLines {
    private const val maxHighlightedRows = 4_096

    enum class Kind { Added, Removed, Context, Hunk }

    data class Line(val kind: Kind, val text: String, internal val patchPath: String? = null) {
        internal val prefixLength: Int
            get() = when (kind) {
                Kind.Added -> if (text.startsWith('+')) 1 else 0
                Kind.Removed -> if (text.startsWith('-')) 1 else 0
                Kind.Context -> if (text.startsWith(' ')) 1 else 0
                Kind.Hunk -> 0
            }
    }

    fun lines(patch: String, limit: Int = 60): List<Line> {
        if (limit <= 0) return emptyList()
        val result = mutableListOf<Line>()
        var inHunk = false
        var patchPath: String? = null
        for (line in patch.splitToSequence('\n')) {
            if (line.startsWith("diff --git ") || line.startsWith("Index:")) {
                inHunk = false
                patchPath = null
                continue
            }
            if (line.startsWith("\\ No newline")) continue
            if (!inHunk) {
                when {
                    line.startsWith("--- ") || line.startsWith("+++ ") -> {
                        val path = line.substring(4).substringBefore('\t').trimEnd('\r')
                        if (path.isNotEmpty() && path != "/dev/null") patchPath = path
                        continue
                    }
                    line.startsWith("===") || line.startsWith("index ") -> continue
                }
            }
            val kind = when {
                line.startsWith("@@") -> {
                    inHunk = true
                    Kind.Hunk
                }
                line.startsWith("+") -> Kind.Added
                line.startsWith("-") -> Kind.Removed
                else -> Kind.Context
            }
            if (kind == Kind.Context && line.isEmpty() && result.isEmpty()) continue
            result += Line(kind, line, patchPath)
            if (result.size == limit) break
        }
        while (result.lastOrNull()?.let { it.kind == Kind.Context && it.text.isEmpty() } == true) result.removeAt(result.lastIndex)
        return result
    }

    internal fun tokens(lines: List<Line>, filePath: String?): Map<Int, List<SyntaxHighlighter.Token>> {
        val result = mutableMapOf<Int, List<SyntaxHighlighter.Token>>()
        val old = Side()
        val new = Side()
        var remainingBytes = SyntaxHighlighter.maxHighlightedUTF8Bytes
        var path = filePath ?: lines.firstOrNull()?.patchPath
        var language = languageFor(path)
        for ((index, line) in lines.withIndex()) {
            if (index == maxHighlightedRows) break
            val rowPath = filePath ?: line.patchPath
            if (line.kind == Kind.Hunk || rowPath != path) {
                old.collect(language, result)
                new.collect(language, result)
                path = rowPath
                language = languageFor(path)
            }
            if (line.kind == Kind.Hunk || (language != null && language in AgentTextDocument.proseExtensions)) continue
            val limit = SyntaxHighlighter.maxHighlightedLineUTF8Bytes
            val prefix = line.prefixLength
            val body = if (line.text.length - prefix <= limit) line.text.substring(prefix) else null
            val bytes = body?.encodeToByteArray()?.size ?: (limit + 1)
            remainingBytes -= bytes.coerceAtMost(limit + 1) + 1
            if (remainingBytes < 0) break
            val source = body?.takeIf { bytes <= limit }.orEmpty()
            if (line.kind != Kind.Added) old.append(index, prefix, source, visible = line.kind == Kind.Removed)
            if (line.kind != Kind.Removed) new.append(index, prefix, source, visible = true)
        }
        old.collect(language, result)
        new.collect(language, result)
        return result
    }

    private fun languageFor(path: String?): String? = path
        ?.let { AttachmentFileType.fileExtension(it.replace('\\', '/')) }
        ?.ifEmpty { null }

    private class Side {
        private data class Row(val index: Int, val prefix: Int, val start: Int, val end: Int)

        private val source = StringBuilder()
        private val rows = mutableListOf<Row>()

        fun append(index: Int, prefix: Int, body: String, visible: Boolean) {
            val start = source.length
            source.append(body).append('\n')
            if (visible && body.isNotEmpty()) rows += Row(index, prefix, start, start + body.length)
        }

        fun collect(language: String?, result: MutableMap<Int, List<SyntaxHighlighter.Token>>) {
            if (rows.isNotEmpty()) {
                val tokens = SyntaxHighlighter.tokens(source.toString(), language)
                var first = 0
                for (row in rows) {
                    while (first < tokens.size && tokens[first].end <= row.start) first++
                    val rowTokens = mutableListOf<SyntaxHighlighter.Token>()
                    var index = first
                    while (index < tokens.size && tokens[index].start < row.end) {
                        val token = tokens[index++]
                        rowTokens += token.copy(
                            start = maxOf(token.start, row.start) - row.start + row.prefix,
                            end = minOf(token.end, row.end) - row.start + row.prefix,
                        )
                    }
                    if (rowTokens.isNotEmpty()) result[row.index] = rowTokens
                }
            }
            source.clear()
            rows.clear()
        }
    }

    /** A diff of one replaced passage, with the lines both versions share at either end as context. */
    fun replacement(old: String, new: String): List<Line> {
        val oldLines = if (old.isEmpty()) emptyList() else old.split("\n")
        val newLines = if (new.isEmpty()) emptyList() else new.split("\n")
        var start = 0
        while (start < oldLines.size && start < newLines.size && oldLines[start] == newLines[start]) start += 1
        var end = 0
        while (end < oldLines.size - start && end < newLines.size - start && oldLines[oldLines.size - 1 - end] == newLines[newLines.size - 1 - end]) end += 1
        val result = mutableListOf<Line>()
        for (line in oldLines.subList(0, start)) result += Line(Kind.Context, " $line")
        for (line in oldLines.subList(start, oldLines.size - end)) result += Line(Kind.Removed, "-$line")
        for (line in newLines.subList(start, newLines.size - end)) result += Line(Kind.Added, "+$line")
        for (line in oldLines.subList(oldLines.size - end, oldLines.size)) result += Line(Kind.Context, " $line")
        return result
    }
}
