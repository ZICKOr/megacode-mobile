package ai.megacode.mobile.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.util.concurrent.TimeUnit

class BridgeApi(private val profile: HostProfile) {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(0, TimeUnit.MILLISECONDS) // SSE/long calls
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private fun base(): String = profile.baseUrl.trimEnd('/')
    private fun auth(): String = Credentials.basic("opencode", profile.password)

    private fun req(path: String): Request.Builder =
        Request.Builder().url(base() + path).header("Authorization", auth())

    private inline fun <reified T> get(path: String): T {
        val request = req(path).get().build()
        client.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}: ${body.take(300)}")
            return json.decodeFromString(body)
        }
    }

    private inline fun <reified T> post(path: String, payload: Any?): T {
        val bodyStr = payload?.let { json.encodeToString(it) } ?: "{}"
        val request = req(path).post(bodyStr.toRequestBody(jsonMedia)).build()
        client.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}: ${body.take(300)}")
            return json.decodeFromString(body)
        }
    }

    fun info(): InfoResponse = get("/api/info")

    fun listSessions(): List<SessionRecord> = get<SessionListResponse>("/api/session").data

    fun createSession(directory: String, title: String? = null): SessionRecord {
        val payload = CreateSessionRequest(location = SessionLocation(directory), title = title)
        return post<SessionDataResponse>("/api/session", payload).data
    }

    fun getSession(id: String): SessionRecord = get<SessionDataResponse>("/api/session/$id").data

    fun listMessages(sessionId: String): List<MessageRecord> =
        get<MessageListResponse>("/api/session/$sessionId/message?order=asc&limit=200").data

    fun prompt(sessionId: String, text: String): MessageListResponse {
        // Bridge accepts prompt/inbox-style payloads; this matches the common mobile contract.
        val payload = mapOf("text" to text, "resume" to true)
        val bodyStr = json.encodeToString(payload)
        val request = req("/api/session/$sessionId/prompt").post(bodyStr.toRequestBody(jsonMedia)).build()
        client.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}: ${body.take(300)}")
            return runCatching { json.decodeFromString<MessageListResponse>(body) }
                .getOrElse { MessageListResponse() }
        }
    }

    fun interrupt(sessionId: String): InterruptResponse =
        post("/api/session/$sessionId/interrupt", emptyMap<String, String>())

    fun openEventStream(onEvent: (String) -> Unit, onFailure: (Throwable) -> Unit): EventSource {
        val request = req("/api/global/event").get().header("Accept", "text/event-stream").build()
        val factory = EventSources.createFactory(client)
        return factory.newEventSource(request, object : EventSourceListener() {
            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                onEvent(data)
            }
            override fun onFailure(eventSource: EventSource, t: Throwable?, response: okhttp3.Response?) {
                onFailure(t ?: RuntimeException("SSE failure: HTTP ${response?.code}"))
            }
        })
    }
}

fun parseConnectQrPayload(raw: String): ConnectPayload? {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("{")) return null
    return runCatching { Json { ignoreUnknownKeys = true }.decodeFromString<ConnectPayload>(trimmed) }.getOrNull()
}
