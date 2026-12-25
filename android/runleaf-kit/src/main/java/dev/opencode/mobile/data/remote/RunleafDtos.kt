package dev.runleaf.mobile.data.remote

import dev.runleaf.mobile.data.remote.dto.HealthDto
import dev.runleaf.mobile.data.remote.dto.MessageDto
import dev.runleaf.mobile.data.remote.dto.MessageInfoDto
import dev.runleaf.mobile.data.remote.dto.MessageModelRefDto
import dev.runleaf.mobile.data.remote.dto.MessagePartDto
import dev.runleaf.mobile.data.remote.dto.SessionDto
import dev.runleaf.mobile.data.remote.dto.SessionTimeDto
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Runleaf `serve` wire shapes (see runleaf/serve.py). Adapted from opencode-mobile. */

@Serializable
data class RunleafSessionDto(
    val id: String,
    @Serializable(with = RunleafMessageContentSerializer::class) val title: String = "",
    val provider: String = "anthropic",
    val model: String = "opus",
    val cwd: String = "",
    @SerialName("modified_ms") val modifiedMs: Long = 0L,
)

@Serializable
data class RunleafHeaderDto(
    val type: String = "session",
    val schema: Int? = null,
    val id: String = "",
    val title: String = "",
    val cwd: String = "",
    val provider: String = "anthropic",
    val model: String = "opus",
    val effort: String? = null,
    @SerialName("compact_next") val compactNext: Boolean = false,
    @SerialName("updated_ms") val updatedMs: Long = 0L,
)

/**
 * Decodes `message.content` from either a plain JSON string (written by `serve.py`)
 * or a list of native content blocks (`[{"type": "text", "text": "..."}]`, written by
 * `harness.py` / `session_store.py`), joining text blocks with newlines like `serve.py`.
 */
object RunleafMessageContentSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("RunleafMessageContent", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeString()
        return when (val element = jsonDecoder.decodeJsonElement()) {
            JsonNull -> ""
            is JsonPrimitive -> element.contentOrNull.orEmpty()
            is JsonArray ->
                element
                    .mapNotNull { item ->
                        val block = item as? JsonObject ?: return@mapNotNull null
                        val type = (block["type"] as? JsonPrimitive)?.contentOrNull
                        if (type == "text") (block["text"] as? JsonPrimitive)?.contentOrNull else null
                    }.joinToString("\n")
            else -> ""
        }
    }

    override fun serialize(
        encoder: Encoder,
        value: String,
    ) {
        encoder.encodeString(value)
    }
}

@Serializable
data class RunleafMessageDto(
    val role: String,
    @Serializable(with = RunleafMessageContentSerializer::class) val content: String = "",
)

@Serializable
data class RunleafMessageRecordDto(
    val type: String = "message",
    val provider: String = "anthropic",
    val model: String = "opus",
    val message: RunleafMessageDto,
)

@Serializable
data class RunleafSessionPayloadDto(
    val header: RunleafHeaderDto,
    val messages: List<RunleafMessageRecordDto>,
)

@Serializable
data class RunleafHealthDto(
    val healthy: Boolean,
    val version: String = "",
)

@Serializable
data class RunleafCreateSessionRequest(
    val title: String? = null,
    val cwd: String? = null,
    val prompt: String = "Hello",
    val id: String? = null,
    val provider: String? = null,
    val model: String? = null,
    val effort: String? = null,
    val system: String? = null,
)

@Serializable
data class RunleafPostMessageRequest(
    val text: String,
)

@Serializable
data class RunleafReplyDto(
    val id: String,
    val role: String = "assistant",
    val content: String = "",
)

@Serializable
data class RunleafFileDto(
    val path: String,
    val content: String = "",
)

@Serializable
data class RunleafEventDto(
    val type: String,
    val id: String? = null,
    val version: String? = null,
)

data class RunleafSessionDetail(
    val session: SessionDto,
    val messages: List<MessageDto>,
    val header: RunleafHeaderDto,
)

object RunleafMapping {
    private const val MAX_TITLE_LENGTH = 96

    fun RunleafSessionDto.toSessionDto(): SessionDto =
        SessionDto(
            id = id,
            title = title.ifBlank { id },
            directory = cwd.takeIf { it.isNotBlank() },
            version = runleafVersion(model),
            time = modifiedMs.takeIf { it > 0L }?.let { SessionTimeDto(created = it, updated = it) },
        )

    fun RunleafSessionPayloadDto.toSessionDto(fallbackId: String = ""): SessionDto {
        val sessionId = header.id.ifBlank { fallbackId }
        val firstUserText =
            messages
                .firstOrNull { it.message.role == "user" && it.message.content.isNotBlank() }
                ?.message
                ?.content
                ?.take(MAX_TITLE_LENGTH)
                .orEmpty()
        val resolvedTitle = header.title.ifBlank { firstUserText }.ifBlank { sessionId }
        return SessionDto(
            id = sessionId,
            title = resolvedTitle,
            directory = header.cwd.takeIf { it.isNotBlank() },
            version = runleafVersion(header.model),
            time = header.updatedMs.takeIf { it > 0L }?.let { SessionTimeDto(created = it, updated = it) },
        )
    }

    fun RunleafMessageRecordDto.toMessageDto(
        index: Int,
        sessionId: String? = null,
    ): MessageDto {
        val messageId = "rl-$index"
        val normalizedSessionId = sessionId?.takeIf { it.isNotBlank() }
        val normalizedProvider = provider.takeIf { it.isNotBlank() }
        val normalizedModel = model.takeIf { it.isNotBlank() }
        val modelRef =
            if (normalizedProvider != null || normalizedModel != null) {
                MessageModelRefDto(modelId = normalizedModel, providerId = normalizedProvider)
            } else {
                null
            }
        return MessageDto(
            info =
                MessageInfoDto(
                    id = messageId,
                    sessionId = normalizedSessionId,
                    role = message.role,
                    model = modelRef,
                    modelId = normalizedModel,
                    providerId = normalizedProvider,
                ),
            parts =
                listOf(
                    MessagePartDto(
                        id = "$messageId-0",
                        sessionId = normalizedSessionId,
                        messageId = messageId,
                        type = "text",
                        text = message.content,
                    ),
                ),
        )
    }

    fun RunleafSessionPayloadDto.toMessageDtos(fallbackSessionId: String? = null): List<MessageDto> {
        val sessionId = header.id.ifBlank { fallbackSessionId.orEmpty() }.takeIf { it.isNotBlank() }
        return messages.mapIndexed { index, record -> record.toMessageDto(index = index, sessionId = sessionId) }
    }

    fun RunleafSessionPayloadDto.toSessionDetail(fallbackId: String = ""): RunleafSessionDetail =
        RunleafSessionDetail(
            session = toSessionDto(fallbackId = fallbackId),
            messages = toMessageDtos(fallbackSessionId = fallbackId),
            header = header,
        )

    fun RunleafReplyDto.toMessageDto(messageId: String = "rl-reply-$id"): MessageDto {
        val normalizedSessionId = id.takeIf { it.isNotBlank() }
        return MessageDto(
            info =
                MessageInfoDto(
                    id = messageId,
                    sessionId = normalizedSessionId,
                    role = role.ifBlank { "assistant" },
                ),
            parts =
                listOf(
                    MessagePartDto(
                        id = "$messageId-0",
                        sessionId = normalizedSessionId,
                        messageId = messageId,
                        type = "text",
                        text = content,
                    ),
                ),
        )
    }

    fun RunleafHealthDto.toHealthDto(): HealthDto =
        HealthDto(
            healthy = healthy,
            version = version.takeIf { it.isNotBlank() },
        )

    private fun runleafVersion(model: String): String = if (model.isNotBlank()) "runleaf-$model" else "runleaf"
}
