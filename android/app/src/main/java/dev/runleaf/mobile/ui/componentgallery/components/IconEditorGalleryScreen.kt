package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.domain.icon.BadgeColorAssignment
import dev.runleaf.mobile.domain.icon.BadgeColorItem
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.ui.components.BadgeGlyph
import dev.runleaf.mobile.ui.components.RunleafIconEditor
import dev.runleaf.mobile.ui.components.RunleafIconEditorKind
import dev.runleaf.mobile.ui.components.RunleafIconEditorState
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.StartDecorator

private val galleryProjects = listOf("/Users/example/api", "/Users/example/web", "/Users/example/docs")

/** The icon editor on placeholder projects, every badge glyph kind, and the editable pencil. */
@Composable
fun IconEditorGalleryScreen(modifier: Modifier = Modifier) {
    var emoji by remember { mutableStateOf<String?>(null) }
    var color by remember { mutableStateOf<LetterAccent?>(null) }
    val key = "/Users/example/web-app"
    val resolution =
        BadgeColorAssignment.resolve(
            (galleryProjects + key).map { BadgeColorItem(it, if (it == key) color else null) },
            emptyMap(),
        )
    val others =
        resolution.colors
            .filterKeys { it != key }
            .values
            .groupingBy { it }
            .eachCount()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RunleafSectionHeader(title = "Badges")
        listOf(
            Triple("Letter", BadgeGlyph.letterOf("web-app"), LetterAccent.Blue),
            Triple("Emoji with modifiers", BadgeGlyph.Emoji("👩🏽‍💻"), LetterAccent.Amber),
            Triple("Flag", BadgeGlyph.Emoji("🇺🇦"), LetterAccent.Cyan),
            Triple("Keycap", BadgeGlyph.Emoji("1️⃣"), LetterAccent.Violet),
        ).forEach { (title, glyph, accent) ->
            RunleafListItem(
                title = title,
                subtitle = "~/example",
                style = RunleafListItemStyle.Card,
                startDecorator = StartDecorator.Letter(glyph = glyph, accent = accent, editable = title == "Letter"),
            )
        }
        RunleafSectionHeader(title = "Editor")
        RunleafIconEditor(
            state =
                RunleafIconEditorState(
                    kind = RunleafIconEditorKind.Project,
                    name = "web-app",
                    subtitle = "~/web-app",
                    emoji = emoji,
                    pickedColor = color,
                    resolvedColor = resolution.colors.getValue(key),
                    othersUsing = others,
                    serverName = "Studio",
                ),
            onEmojiChange = { emoji = it },
            onColorChange = { color = it },
            onReset = {
                emoji = null
                color = null
            },
        )
    }
}
