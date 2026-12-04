package com.aikeychat.app.ui.screens.providers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.aikeychat.app.ui.theme.AiKeyChatTheme

@Composable
fun ProviderFormScreen(modifier: Modifier = Modifier) {
    var name by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }

    AiKeyChatTheme {
        Column(modifier = modifier.fillMaxSize()) {
            TextField(value = name, onValueChange = { name = it }, label = { Text("Nama Provider") })
            TextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") })
            TextField(value = apiKey, onValueChange = { apiKey = it }, label = { Text("API Key") })
            Button(onClick = { }) { Text(text = "Simpan Provider") }
        }
    }
}
