package com.aikeychat.app.ui.screens.chat

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ChatInput(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    var text by remember { mutableStateOf(value) }
    val onValueChangeUpdated = rememberUpdatedState(onValueChange)
    val onSendUpdated = rememberUpdatedState(onSend)

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                onValueChangeUpdated.value(it)
            },
            label = { Text(text = "Ketik pesan...") },
            singleLine = false,
            maxLines = 5,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            enabled = enabled
        )
        TextButton(
            onClick = { onSendUpdated.value() },
            enabled = enabled && text.isNotBlank()
        ) {
            Text(text = "Kirim")
        }
    }
}
