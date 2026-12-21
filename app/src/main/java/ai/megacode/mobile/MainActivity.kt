package ai.megacode.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ai.megacode.mobile.data.MessageRecord
import ai.megacode.mobile.ui.AppViewModel
import ai.megacode.mobile.ui.MegaCodeTheme
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MegaCodeTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MegaCodeApp(vm)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MegaCodeApp(vm: AppViewModel) {
    val state by vm.state.collectAsState()
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents
        if (!contents.isNullOrBlank()) vm.applyQrRaw(contents)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("MegaCode", fontWeight = FontWeight.Bold)
                        Text(
                            if (state.connected) "Remote agent connected" else "Connect to your MegaCode bridge",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { StatusPill(state.status, state.connected) }

            item {
                SectionCard(title = "Connection", subtitle = "Point the app at your running MegaCode mobile-serve bridge") {
                    OutlinedTextField(state.baseUrl, vm::onBaseUrl, label = { Text("Bridge URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(state.password, vm::onPassword, label = { Text("Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(state.qrPayload, vm::onQrPayload, label = { Text("Paste QR JSON (optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            scanLauncher.launch(ScanOptions().apply {
                                setPrompt("Scan MegaCode bridge QR")
                                setBeepEnabled(true)
                                setOrientationLocked(false)
                                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                            })
                        }) { Text("Scan QR") }
                        OutlinedButton(onClick = vm::applyQrPayload) { Text("Use QR JSON") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!state.connected) Button(onClick = vm::connect) { Text("Connect") }
                        else OutlinedButton(onClick = vm::disconnect) { Text("Disconnect") }
                    }
                    Text(
                        "Tip: on same Wi-Fi run `megacode mobile-serve --host 0.0.0.0 --port 19750 --password <pw>`",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (state.connected) {
                item {
                    SectionCard(title = "Workspace", subtitle = "Create or refresh sessions") {
                        OutlinedTextField(state.directory, vm::onDirectory, label = { Text("Workspace directory (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = vm::createSession) { Text("New session") }
                            OutlinedButton(onClick = vm::refreshSessions) { Text("Refresh") }
                        }
                    }
                }

                item { SectionHeader("Sessions", "${state.sessions.size} available") }
                if (state.sessions.isEmpty()) {
                    item { EmptyState("No sessions yet", "Create a session or refresh to load existing ones.") }
                } else {
                    items(state.sessions, key = { it.id }) { session ->
                        val selected = state.selectedSessionId == session.id
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { vm.selectSession(session.id) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(session.title?.ifBlank { "Untitled session" } ?: "Untitled session", fontWeight = FontWeight.SemiBold)
                                Text(session.location?.directory ?: "No directory", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(session.id, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }

                item { SectionHeader("Chat", state.selectedSessionId?.take(12) ?: "Select a session") }
                if (state.selectedSessionId == null) {
                    item { EmptyState("No session selected", "Pick a session above to see messages and send prompts.") }
                } else {
                    if (state.messages.isEmpty()) {
                        item { EmptyState("No messages yet", "Send a prompt to start working through MegaCode.") }
                    } else {
                        items(state.messages.size) { idx -> MessageBubble(state.messages[idx]) }
                    }
                    item {
                        SectionCard(title = "Prompt", subtitle = "Send instructions to the selected MegaCode session") {
                            OutlinedTextField(state.prompt, vm::onPrompt, label = { Text("Ask MegaCode...") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = vm::sendPrompt) { Text("Send") }
                                OutlinedButton(onClick = vm::interrupt) { Text("Interrupt") }
                            }
                        }
                    }
                }

                if (state.lastEvent.isNotBlank()) {
                    item {
                        SectionCard(title = "Live event", subtitle = "Latest SSE update") {
                            Text(state.lastEvent, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun StatusPill(status: String, connected: Boolean) {
    val color = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.width(10.dp).height(10.dp).clip(RoundedCornerShape(99.dp)).background(color))
        Spacer(Modifier.width(8.dp))
        Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(top = 4.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@Composable
private fun EmptyState(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MessageBubble(msg: MessageRecord) {
    val isUser = msg.type == "user"
    val body = msg.text
        ?: msg.content?.firstOrNull()?.get("text")?.toString()?.trim('"')
        ?: msg.outcome?.let { "Outcome: $it" }
        ?: "(no text)"
    val align = if (isUser) Alignment.End else Alignment.Start
    val color = if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = align) {
        Card(colors = CardDefaults.cardColors(containerColor = color), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth(0.92f)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    when (msg.type) {
                        "user" -> "You"
                        "assistant" -> "MegaCode"
                        else -> msg.type ?: "message"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
