package com.aikeychat.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.aikeychat.app.domain.model.ChatMessage

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == "user"
    val density = LocalDensity.current
    val maxWidth = with(density) { 260.dp.toPx() }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isUser) {
            Icon(
                imageVector = Icons.Default.SmartToy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp).padding(end = 4.dp)
            )
        }

        Column(modifier = Modifier.width(maxWidth)) {
            Box(
                modifier = Modifier
                    .background(
                        if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium
                    )
                    .padding(12.dp)
                    .clickable(onLongClick = {
                        // Copy handler placeholder
                    })
            ) {
                MarkdownText(text = message.content, modifier = Modifier.fillMaxWidth())
            }
        }

        if (isUser) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp).padding(start = 4.dp)
            )
        }
    }
}
