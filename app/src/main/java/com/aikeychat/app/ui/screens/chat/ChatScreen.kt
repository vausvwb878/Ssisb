package com.aikeychat.app.ui.screens.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*;
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aikeychat.app.domain.model.ChatMessage
import com.aikeychat.app.domain.model.ChatRequest
import com.aikeychat.app.ui.viewmodel.ChatViewModel
import dagger.hilt.android.lifecycle.hiltViewModel
import kotlinx.coroutines.CoroutineScope

@Composable
fun ChatScreen(modifier: Modifier = Modifier) {
    val viewModel: ChatViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Chat AI") })
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(uiState.messages) { msg ->
                ChatMessageItem(message = msg)
            }
            if (uiState.streaming) {
                item { ChatMessageItem(message = ChatMessage(id = "stream", role = "assistant", content = "…", createdAt = 0)) }
            }
            uiState.streamError?.let { error ->
                item { Text(text = error, color = MaterialTheme.colorScheme.error) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            var text by remember { mutableStateOf("") }
            TextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Ketik pesan…") },
                modifier = Modifier.weight(1f),
                singleLine = false,
                maxLines = 4
            )
            IconButton(onClick = {
                if (text.isNotBlank()) {
                    val req = ChatRequest(
                        model = "default",
                        messages = listOf(
                            com.aikeychat.app.domain.model.ChatMessage(id = "u", role = "user", content = text, createdAt = System.currentTimeMillis())
                        )
                    )
                    viewModel.sendMessage(
                        scope = scope,
                        sessionId = "session_default",
                        request = req,
                        baseUrl = "",
                        apiKey = null,
                        providerType = "OPENAI"
                    )
                    text = ""
                }
            }) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Send, null)
            }
        }
    }
}
