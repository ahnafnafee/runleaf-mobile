package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.markdown.RunleafMarkdownParser
import dev.runleaf.mobile.ui.components.RunleafAssistantMessage
import dev.runleaf.mobile.ui.components.RunleafLinkCards
import dev.runleaf.mobile.ui.components.RunleafOutgoingMessage

internal const val LINK_CARDS_GALLERY_REPLY =
    "Found it: the [event stream](https://example.com/docs/events) closes in the background. " +
        "Same as https://github.com/example/app/issues/12. Schema: http://localhost:4096/doc"

internal const val LINK_CARDS_GALLERY_PROMPT =
    "Can you check https://example.com/guide and https://example.org/changelog?"

internal const val LINK_CARDS_GALLERY_MANY =
    "https://example.com/a https://example.com/b https://example.com/c https://example.com/d https://example.com/e"

@Composable
fun LinkCardsGalleryScreen(modifier: Modifier = Modifier) {
    val reply = remember { RunleafMarkdownParser.parse(LINK_CARDS_GALLERY_REPLY) }
    val prompt = remember { RunleafMarkdownParser.parse(LINK_CARDS_GALLERY_PROMPT) }
    val many = remember { RunleafMarkdownParser.parse(LINK_CARDS_GALLERY_MANY) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text = "In an assistant message", style = MaterialTheme.typography.titleMedium)
        RunleafAssistantMessage(text = LINK_CARDS_GALLERY_REPLY, renderedMarkdown = reply, links = reply.links)
        Text(text = "In an outgoing message", style = MaterialTheme.typography.titleMedium)
        RunleafOutgoingMessage(
            text = LINK_CARDS_GALLERY_PROMPT,
            metadataLabel = "",
            renderedMarkdown = prompt,
            links = prompt.links,
        )
        Text(text = "More than three links", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "The first three show; the more row reveals the rest.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        RunleafLinkCards(links = many.links)
    }
}
