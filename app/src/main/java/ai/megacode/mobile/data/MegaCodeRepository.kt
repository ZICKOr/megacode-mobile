package ai.megacode.mobile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.sse.EventSource

class MegaCodeRepository {
    private var api: BridgeApi? = null
    private var eventSource: EventSource? = null

    fun connectedProfile(): HostProfile? = null // replace with persisted store

    suspend fun connect(profile: HostProfile): InfoResponse = withContext(Dispatchers.IO) {
        val next = BridgeApi(profile)
        val info = next.info() // verifies auth/connectivity
        api = next
        info
    }

    fun disconnect() {
        eventSource?.cancel()
        eventSource = null
        api = null
    }

    suspend fun sessions(): List<SessionRecord> = withContext(Dispatchers.IO) {
        requireApi().listSessions()
    }

    suspend fun createSession(directory: String, title: String?): SessionRecord =
        withContext(Dispatchers.IO) { requireApi().createSession(directory, title) }

    suspend fun messages(sessionId: String): List<MessageRecord> = withContext(Dispatchers.IO) {
        requireApi().listMessages(sessionId)
    }

    suspend fun sendPrompt(sessionId: String, text: String) = withContext(Dispatchers.IO) {
        requireApi().prompt(sessionId, text)
    }

    suspend fun interrupt(sessionId: String) = withContext(Dispatchers.IO) {
        requireApi().interrupt(sessionId)
    }

    fun startEvents(onEvent: (String) -> Unit, onFailure: (Throwable) -> Unit) {
        val current = requireApi()
        eventSource?.cancel()
        eventSource = current.openEventStream(onEvent, onFailure)
    }

    private fun requireApi(): BridgeApi = api ?: error("Not connected")
}
