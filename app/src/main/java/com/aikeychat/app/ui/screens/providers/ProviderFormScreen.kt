package com.aikeychat.app.ui.screens.providers

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*;
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aikeychat.app.domain.model.Provider
import com.aikeychat.app.domain.model.ProviderType
import com.aikeychat.app.ui.components.ApiKeyField

@Composable
fun ProviderFormScreen(
    onSave: (Provider) -> Unit,
    onCancel: () -> Unit,
    initial: Provider? = null
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var baseUrl by remember { mutableStateOf(initial?.baseUrl ?: "") }
    var apiKey by remember { mutableStateOf(initial?.apiKey ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: ProviderType.CUSTOM) }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text(text = "Tambah Provider", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(16.dp))
        TextField(value = name, onValueChange = { name = it }, label = { Text("Nama Provider") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        TextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        ApiKeyField(value = apiKey, onValueChange = { apiKey = it })
        Spacer(modifier = Modifier.height(8.dp))
        DropdownMenu(expanded = true, onDismissRequest = {}) {
            DropdownMenuItem(text = { Text("OpenAI-compatible") }, onClick = { type = ProviderType.OPENAI })
            DropdownMenuItem(text = { Text("Anthropic") }, onClick = { type = ProviderType.ANTHROPIC })
            DropdownMenuItem(text = { Text("Gemini") }, onClick = { type = ProviderType.GEMINI })
            DropdownMenuItem(text = { Text("Custom") }, onClick = { type = ProviderType.CUSTOM })
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
            Button(onClick = { onCancel() }) { Text("Batal") }
            Button(onClick = {
                onSave(Provider(
                    id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                    name = name,
                    baseUrl = baseUrl,
                    apiKey = apiKey,
                    customHeaders = emptyMap(),
                    type = type,
                    createdAt = initial?.createdAt ?: System.currentTimeMillis()
                ))
            }) { Text("Simpan") }
        }
    }
}
