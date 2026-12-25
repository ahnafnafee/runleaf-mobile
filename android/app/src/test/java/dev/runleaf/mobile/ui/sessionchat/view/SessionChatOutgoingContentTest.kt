package dev.runleaf.mobile.ui.sessionchat.view

import dev.runleaf.mobile.domain.message.MessageRole
import dev.runleaf.mobile.ui.components.RunleafAttachmentImageSource
import dev.runleaf.mobile.ui.components.RunleafAttachmentVariant
import dev.runleaf.mobile.ui.components.RunleafOutgoingMessageContent
import dev.runleaf.mobile.ui.sessionchat.SessionChatAttachmentItem
import dev.runleaf.mobile.ui.sessionchat.SessionChatMessageItem
import dev.runleaf.mobile.ui.sessionchat.SessionChatTimelineBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionChatOutgoingContentTest {
    @Test
    fun `a lone sent attachment sits above the text, as on iOS`() {
        val message =
            userMessage(
                SessionChatTimelineBlock.Text(blockID = "text", text = "These buttons don't match."),
                SessionChatTimelineBlock.Attachment(blockID = "file", attachment = image("file")),
            )

        val content = message.outgoingContent(onShowFullMessage = null)

        assertEquals(2, content.size)
        assertTrue(content[0] is RunleafOutgoingMessageContent.Attachment)
        assertTrue(content[1] is RunleafOutgoingMessageContent.Text)
    }

    @Test
    fun `text alone stays a single text block`() {
        val message = userMessage(SessionChatTimelineBlock.Text(blockID = "text", text = "Run the tests."))

        val content = message.outgoingContent(onShowFullMessage = null)

        assertEquals(listOf(RunleafOutgoingMessageContent.Text(text = "Run the tests.")), content)
    }

    private fun userMessage(vararg blocks: SessionChatTimelineBlock): SessionChatMessageItem =
        SessionChatMessageItem(id = "msg", role = MessageRole.User, text = "", metadataLabel = "", blocks = blocks.toList())

    private fun image(id: String): SessionChatAttachmentItem =
        SessionChatAttachmentItem(
            id = id,
            filename = "$id.png",
            variant = RunleafAttachmentVariant.Image,
            signature = id,
            imageSource = RunleafAttachmentImageSource.DataUrl("data:image/png;base64,AQID", "image/png"),
        )
}
