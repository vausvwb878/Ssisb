package com.aikeychat.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ChatSettingsBottomSheet(
    systemPrompt: String,
    onSystemPromptChange: (String) -> Unit,
    temperature: Double,
    onTemperatureChange: (Double) -> Unit,
    maxTokens: Int?,
    onMaxTokensChange: (Int?) -> Unit,
    onClose: () -> Unit
) {
    var sp by remember { mutableStateOf(systemPrompt) }
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text(text = "System Prompt", style = MaterialTheme.typography.titleMedium)
        TextField(
            value = sp,
            onValueChange = { sp = it; onSystemPromptChange(it) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 5
        )
        Text(text = "Temperature: $temperature", style = MaterialTheme.typography.bodyMedium)
        TextField(
            value = temperature.toString(),
            onValueChange = { onTemperatureChange(it.toDoubleOrNull() ?: temperature) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Text(text = "Max Tokens: ${maxTokens ?: "tanpa batas"}", style = MaterialTheme.typography.bodyMedium)
        TextField(
            value = maxTokens?.toString() ?: "",
            onValueChange = { onMaxTokensChange(it.toIntOrNull()) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Text(text = "Tutup", modifier = Modifier.clickable(onClose).padding(top = 8.dp), color = MaterialTheme.colorScheme.primary)
    }
}
