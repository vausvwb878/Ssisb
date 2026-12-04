package com.aikeychat.app.ui.screens.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.icons.default.ContentCopy
import androidx.compose.material3.icons.default.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aikeychat.app.domain.model.ChatMessage
import com.aikeychat.app.domain.model.StreamEvent
import com.aikeychat.app.ui.theme.AiKeyChatTheme
import com.aikeychat.app.ui.viewmodel.ChatViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ChatScreen(modifier: Modifier = Modifier) {
    val viewModel: ChatViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    AiKeyChatTheme {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text(text = "Chat AI") })
            }
        ) { padding ->
            Column(modifier = modifier.fillMaxSize().padding(padding)) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.messages) { message ->
                        ChatMessageItem(message)
                    }
                    if (uiState.streaming) {
                        androidx.compose.foundation.lazy.item {
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                androidx.compose.foundation.layout.Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(imageVector = Stop, contentDescription = null)
                                    Text(text = "Menerima respons...", modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    uiState.streamError?.let { error ->
                        androidx.compose.foundation.lazy.item {
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                            ) {
                                Text(text = error, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(16.dp))
                            }
                        }
                    }
                }
                ChatInput(
                    value = "",
                    onValueChange = { },
                    onSend = { },
                    enabled = !uiState.streaming,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
