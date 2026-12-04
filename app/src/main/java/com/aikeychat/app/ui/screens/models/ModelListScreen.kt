package com.aikeychat.app.ui.screens.models

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.aikeychat.app.ui.theme.AiKeyChatTheme

@Composable
fun ModelListScreen(modifier: Modifier = Modifier) {
    AiKeyChatTheme {
        Text(text = "Daftar Model", modifier = modifier.fillMaxSize())
    }
}
