package dev.runleaf.mobile.ui.icons

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.RunleafTheme

enum class RunleafFileIconKind {
    File,
    Directory,
}

/**
 * File or folder icon picked from a path's name or extension, ported from
 * opencode's `FileIcon` (`packages/ui/src/components/file-icon.tsx`).
 *
 * [mono] draws the icon in [LocalContentColor] instead of its colours.
 */
@Composable
fun RunleafFileIcon(
    path: String,
    modifier: Modifier = Modifier,
    kind: RunleafFileIconKind = RunleafFileIconKind.File,
    expanded: Boolean = false,
    mono: Boolean = false,
    size: Dp = 24.dp,
) {
    val painter = painterResource(RunleafFileIconLookup.drawable(path, kind, expanded))
    if (mono) {
        Icon(painter = painter, contentDescription = null, modifier = modifier.size(size), tint = LocalContentColor.current)
    } else {
        Image(painter = painter, contentDescription = null, modifier = modifier.size(size))
    }
}

object RunleafFileIconLookup {
    @DrawableRes
    fun drawable(
        path: String,
        kind: RunleafFileIconKind,
        expanded: Boolean,
    ): Int =
        RunleafFileTypeIconTables.drawables[iconName(path, kind, expanded)]
            ?: RunleafFileTypeIconTables.drawables.getValue(RunleafFileTypeIconTables.DEFAULT_FILE)

    /**
     * Upstream `chooseIconName`: file names, then dotted suffixes longest
     * first, then the default. Folders try `name`, `.name`, `_name`, `__name__`.
     */
    fun iconName(
        path: String,
        kind: RunleafFileIconKind,
        expanded: Boolean,
    ): String {
        val base = basename(path).lowercase()
        if (kind == RunleafFileIconKind.Directory) {
            for (candidate in listOf(base, ".$base", "_$base", "__${base}__")) {
                val icon = RunleafFileTypeIconTables.folderNames[candidate] ?: continue
                return if (expanded) openVariant(icon) else icon
            }
            return if (expanded) {
                RunleafFileTypeIconTables.DEFAULT_FOLDER_OPEN
            } else {
                RunleafFileTypeIconTables.DEFAULT_FOLDER
            }
        }
        RunleafFileTypeIconTables.fileNames[base]?.let { return it }
        for (suffix in dottedSuffixesLongestFirst(base)) {
            RunleafFileTypeIconTables.fileExtensions[suffix]?.let { return it }
        }
        return RunleafFileTypeIconTables.DEFAULT_FILE
    }

    private fun basename(path: String): String = path.replace('\\', '/').split('/').lastOrNull { it.isNotEmpty() } ?: ""

    /** The whole name plus every suffix after a dot, longest first. */
    private fun dottedSuffixesLongestFirst(name: String): List<String> {
        val suffixes = linkedSetOf(name)
        name.forEachIndexed { index, char ->
            if (char == '.' && index + 1 < name.length) suffixes += name.substring(index + 1)
        }
        // Suffixes of one string are unique by length, so this order is total.
        return suffixes.sortedByDescending { it.length }
    }

    private fun openVariant(icon: String): String =
        when {
            !icon.startsWith("Folder") -> icon
            icon.endsWith("_light") -> icon.replace("_light", "Open_light")
            !icon.endsWith("Open") -> icon + "Open"
            else -> icon
        }
}

@Preview(showBackground = true)
@Composable
private fun RunleafFileIconPreview() {
    RunleafTheme {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("Package.swift", "build.gradle", "README.md", "src/app.test.ts", "unknown.zzz").forEach { path ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RunleafFileIcon(path = path, size = 18.dp)
                    Text(path)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RunleafFileIcon(path = "src", kind = RunleafFileIconKind.Directory, size = 18.dp)
                RunleafFileIcon(path = "src", kind = RunleafFileIconKind.Directory, expanded = true, size = 18.dp)
                RunleafFileIcon(path = "Main.kt", mono = true, size = 18.dp)
            }
        }
    }
}
