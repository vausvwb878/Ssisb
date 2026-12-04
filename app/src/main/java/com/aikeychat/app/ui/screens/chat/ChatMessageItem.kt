package com.aikeychat.app.ui.screens.chat

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.aikeychat.app.domain.model.ChatMessage

@Composable
fun ChatMessageItem(message: ChatMessage) {
    Text(text = "${message.role}: ${message.content}")
}
