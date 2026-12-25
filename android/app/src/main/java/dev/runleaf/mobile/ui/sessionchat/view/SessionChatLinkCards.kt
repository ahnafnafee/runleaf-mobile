package dev.runleaf.mobile.ui.sessionchat.view

import dev.runleaf.mobile.markdown.MarkdownDocument
import dev.runleaf.mobile.markdown.MarkdownLinkPreview

/**
 * The Link Cards a Session Chat message shows: its document's web links when the Link Cards
 * setting is on, none while the reply is still streaming so cards do not jump in mid-answer.
 */
internal fun sessionChatLinkCards(
    document: MarkdownDocument?,
    enabled: Boolean,
    isStreaming: Boolean = false,
): List<MarkdownLinkPreview> = if (enabled && !isStreaming) document?.links.orEmpty() else emptyList()
