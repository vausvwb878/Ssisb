package com.aikeychat.app.ui.screens.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.aikeychat.app.ui.theme.AiKeyChatTheme

@Composable
fun ChatScreen(modifier: Modifier = Modifier) {
    AiKeyChatTheme {
        Text(text = "Chat AI", modifier = modifier.fillMaxSize())
    }
}
