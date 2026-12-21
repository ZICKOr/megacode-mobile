package ai.megacode.mobile.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class ConnectPayload(
    val urls: List<String> = emptyList(),
    val password: String = ""
)

@Serializable
data class HostProfile(
    val name: String,
    val baseUrl: String,
    val password: String
)

@Serializable
data class InfoResponse(
    val version: String? = null,
    val pid: Int? = null,
    val urls: List<String> = emptyList()
)

@Serializable
data class SessionLocation(val directory: String? = null)

@Serializable
data class SessionRecord(
    val id: String,
    val title: String? = null,
    val projectID: String? = null,
    val agent: String? = null,
    val model: JsonElement? = null,
    val location: SessionLocation? = null,
    val time: JsonObject? = null
)

@Serializable
data class SessionDataResponse(val data: SessionRecord)

@Serializable
data class SessionListResponse(
    val data: List<SessionRecord> = emptyList(),
    val cursor: JsonObject? = null
)

@Serializable
data class MessageRecord(
    val id: String? = null,
    val type: String? = null,
    val text: String? = null,
    val agent: String? = null,
    val outcome: String? = null,
    val content: List<JsonObject>? = null,
    val files: List<JsonObject>? = null,
    val time: JsonObject? = null
)

@Serializable
data class MessageListResponse(
    val data: List<MessageRecord> = emptyList(),
    val cursor: JsonObject? = null
)

@Serializable
data class CreateSessionRequest(
    val location: SessionLocation,
    val title: String? = null
)

@Serializable
data class PromptPayload(
    val text: String,
    @SerialName("resume") val resume: Boolean = true
)

@Serializable
data class InterruptResponse(val interrupted: Boolean = false)

@Serializable
data class ErrorResponse(
    val error: String? = null,
    val message: String? = null,
    @SerialName("_tag") val tag: String? = null
)
