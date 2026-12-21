package ai.megacode.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ai.megacode.mobile.ui.AppViewModel

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MegaCodeApp(vm)
                }
            }
        }
    }
}

@Composable
fun MegaCodeApp(vm: AppViewModel) {
    val state by vm.state.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("MegaCode Mobile", style = MaterialTheme.typography.headlineMedium)
            Text(state.status, style = MaterialTheme.typography.bodyMedium)
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(state.baseUrl, vm::onBaseUrl, label = { Text("Bridge URL") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(state.password, vm::onPassword, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(state.directory, vm::onDirectory, label = { Text("Workspace directory (for new session)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = vm::connect, enabled = !state.connected) { Text("Connect") }
                        OutlinedButton(onClick = vm::disconnect, enabled = state.connected) { Text("Disconnect") }
                        OutlinedButton(onClick = vm::refreshSessions, enabled = state.connected) { Text("Refresh") }
                    }
                }
            }
        }

        if (state.connected) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = vm::createSession) { Text("New session") }
                    state.selectedSessionId?.let { Text("Selected: ${it.take(12)}") }
                }
            }

            item { Text("Sessions", style = MaterialTheme.typography.titleMedium) }
            items(state.sessions, key = { it.id }) { session ->
                Card(onClick = { vm.selectSession(session.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(session.title?.ifBlank { "(untitled)" } ?: "(untitled)")
                        Text(session.id, style = MaterialTheme.typography.bodySmall)
                        Text(session.location?.directory ?: "", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text("Messages", style = MaterialTheme.typography.titleMedium)
            }
            items(state.messages.size) { idx ->
                val msg = state.messages[idx]
                val body = msg.text ?: msg.content?.firstOrNull()?.get("text")?.toString()?.trim('"') ?: msg.type.orEmpty()
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text((msg.type ?: "message") + (msg.agent?.let { " · $it" } ?: ""))
                        if (body.isNotBlank()) Text(body)
                    }
                }
            }

            item {
                OutlinedTextField(state.prompt, vm::onPrompt, label = { Text("Prompt") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = vm::sendPrompt, enabled = state.selectedSessionId != null) { Text("Send") }
                    OutlinedButton(onClick = vm::interrupt, enabled = state.selectedSessionId != null) { Text("Interrupt") }
                }
            }

            if (state.lastEvent.isNotBlank()) {
                item {
                    Text("Last SSE event", style = MaterialTheme.typography.titleSmall)
                    Text(state.lastEvent, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
