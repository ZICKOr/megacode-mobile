package ai.megacode.mobile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.megacode.mobile.data.HostProfile
import ai.megacode.mobile.data.InfoResponse
import ai.megacode.mobile.data.MegaCodeRepository
import ai.megacode.mobile.data.MessageRecord
import ai.megacode.mobile.data.SessionRecord
import ai.megacode.mobile.data.parseConnectQrPayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val baseUrl: String = "http://192.168.1.20:19750",
    val password: String = "",
    val qrPayload: String = "",
    val directory: String = "",
    val connected: Boolean = false,
    val info: InfoResponse? = null,
    val sessions: List<SessionRecord> = emptyList(),
    val selectedSessionId: String? = null,
    val messages: List<MessageRecord> = emptyList(),
    val prompt: String = "",
    val status: String = "Disconnected",
    val lastEvent: String = ""
)

class AppViewModel : ViewModel() {
    private val repo = MegaCodeRepository()
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    fun onBaseUrl(v: String) = _state.update { it.copy(baseUrl = v) }
    fun onPassword(v: String) = _state.update { it.copy(password = v) }
    fun onQrPayload(v: String) = _state.update { it.copy(qrPayload = v) }
    fun onDirectory(v: String) = _state.update { it.copy(directory = v) }
    fun onPrompt(v: String) = _state.update { it.copy(prompt = v) }

    fun applyQrPayload() {
        applyQrRaw(_state.value.qrPayload)
    }

    fun applyQrRaw(raw: String) {
        val payload = parseConnectQrPayload(raw) ?: run {
            _state.update { it.copy(status = "QR content not recognized. Expected JSON with urls/password.") }
            return
        }
        val url = payload.urls.firstOrNull() ?: run {
            _state.update { it.copy(status = "QR JSON has no URL") }
            return
        }
        _state.update { it.copy(baseUrl = url, password = payload.password, qrPayload = raw, status = "QR scanned/applied") }
    }

    fun connect() {
        val s = _state.value
        viewModelScope.launch {
            runCatching {
                _state.update { it.copy(status = "Connecting...") }
                val info = repo.connect(HostProfile("default", s.baseUrl.trim(), s.password))
                val sessions = repo.sessions()
                _state.update {
                    it.copy(
                        connected = true,
                        info = info,
                        sessions = sessions,
                        status = "Connected to MegaCode ${info.version ?: ""}".trim()
                    )
                }
                repo.startEvents(
                    onEvent = { evt -> _state.update { it.copy(lastEvent = evt.take(800)) }; refreshSelectedMessages() },
                    onFailure = { err -> _state.update { it.copy(status = "Live updates paused: ${err.message}") } }
                )
            }.onFailure { err ->
                _state.update { it.copy(connected = false, status = "Connect failed: ${err.message}") }
            }
        }
    }

    fun disconnect() {
        repo.disconnect()
        _state.update { UiState(baseUrl = it.baseUrl, password = it.password, directory = it.directory, qrPayload = it.qrPayload, status = "Disconnected") }
    }

    fun refreshSessions() {
        viewModelScope.launch {
            runCatching { repo.sessions() }
                .onSuccess { sessions -> _state.update { it.copy(sessions = sessions, status = "Sessions updated") } }
                .onFailure { err -> _state.update { it.copy(status = "Load sessions failed: ${err.message}") } }
        }
    }

    fun createSession() {
        val dir = _state.value.directory.ifBlank { "." }
        viewModelScope.launch {
            runCatching { repo.createSession(dir, "Mobile session") }
                .onSuccess { session ->
                    _state.update { it.copy(selectedSessionId = session.id, status = "Session created") }
                    refreshSessions(); refreshSelectedMessages()
                }
                .onFailure { err -> _state.update { it.copy(status = "Create session failed: ${err.message}") } }
        }
    }

    fun selectSession(id: String) {
        _state.update { it.copy(selectedSessionId = id, status = "Session selected") }
        refreshSelectedMessages()
    }

    fun sendPrompt() {
        val s = _state.value
        val sessionId = s.selectedSessionId ?: return
        val text = s.prompt.trim()
        if (text.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(prompt = "", status = "Sending prompt...") }
            runCatching { repo.sendPrompt(sessionId, text) }
                .onSuccess { _state.update { it.copy(status = "Prompt sent") }; refreshSelectedMessages() }
                .onFailure { err -> _state.update { it.copy(status = "Prompt failed: ${err.message}") } }
        }
    }

    fun interrupt() {
        val sessionId = _state.value.selectedSessionId ?: return
        viewModelScope.launch {
            runCatching { repo.interrupt(sessionId) }
                .onSuccess { _state.update { it.copy(status = "Interrupted") }; refreshSelectedMessages() }
                .onFailure { err -> _state.update { it.copy(status = "Interrupt failed: ${err.message}") } }
        }
    }

    private fun refreshSelectedMessages() {
        val sessionId = _state.value.selectedSessionId ?: return
        viewModelScope.launch {
            runCatching { repo.messages(sessionId) }
                .onSuccess { msgs -> _state.update { it.copy(messages = msgs) } }
        }
    }
}
