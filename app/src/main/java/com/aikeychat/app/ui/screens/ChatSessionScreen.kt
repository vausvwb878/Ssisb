package com.aikeychat.app.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aikeychat.app.ui.viewmodel.ChatViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ChatSessionViewModel @Inject constructor(
    private val chatRepository: com.aikeychat.app.data.repository.ChatRepository
) : androidx.lifecycle.ViewModel() {
    val sessionId: String = ""
}

@Composable
fun ChatSessionScreen(sessionId: String) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Text(text = "Session: $sessionId")
    }
}
