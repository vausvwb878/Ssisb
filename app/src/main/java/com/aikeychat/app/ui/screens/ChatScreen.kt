package com.aikeychat.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aikeychat.app.domain.model.ChatMessage
import com.aikeychat.app.domain.model.ChatRequest
import com.aikeychat.app.ui.viewmodel.ChatViewModel
import com.aikeychat.app.ui.components.ChatBubble
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatScreenViewModel @Inject constructor(
    repository: com.aikeychat.app.data.repository.ChatRepository
) : ChatViewModel(repository)

@Composable
fun ChatScreen() {
    val viewModel: ChatScreenViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    var inputText by remember { mutableStateOf("") }
    var selectedModel by remember { mutableStateOf("gpt-4o-mini") }
    var temperature by remember { mutableStateOf(0.7) }
    var maxTokens by remember { mutableStateOf(2048) }
    var systemPrompt by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(text = "Chat") },
            actions = {
                IconButton(onClick = { viewModel.stopStreaming() }) {
                    Icon(imageVector = Icons.Default.Stop, contentDescription = "Stop")
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp)
        ) {
            items(items = uiState.messages, key = { it.id }) { message ->
                ChatBubble(message = message)
            }
            if (uiState.streaming) {
                ChatBubble(message = ChatMessage(id = "streaming", role = "assistant", content = "", createdAt = 0))
            }
        }

        uiState.streamError?.let { error ->
            SnackbarHostState().let { host ->
                LaunchedEffect(error) { host.showSnackbar(Snackbar(message = error)) }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            TextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text(text = "Ketik pesan...") },
                singleLine = false,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .align(Alignment.BottomCenter)
            )
            IconButton(
                onClick = {
                    if (inputText.isBlank()) return@IconButton
                    val request = ChatRequest(
                        model = selectedModel,
                        messages = uiState.messages + ChatMessage(
                            id = "user_${System.currentTimeMillis()}",
                            role = "user",
                            content = inputText,
                            createdAt = System.currentTimeMillis()
                        ),
                        systemPrompt = systemPrompt.takeIf { it.isNotBlank() },
                        temperature = temperature,
                        maxTokens = maxTokens
                    )
                    viewModel.sendMessage(
                        scope = scope,
                        sessionId = "session_${System.currentTimeMillis()}",
                        request = request,
                        baseUrl = "https://api.openai.com",
                        apiKey = null,
                        providerType = "OPENAI"
                    )
                    inputText = ""
                }
            ) {
                Icon(imageVector = Icons.Default.Send, contentDescription = "Kirim")
            }
        }
    }
}
