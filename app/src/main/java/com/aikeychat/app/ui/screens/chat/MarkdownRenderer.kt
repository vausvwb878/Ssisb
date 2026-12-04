package com.aikeychat.app.ui.screens.chat

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.aikeychat.app.domain.model.ChatMessage

@Composable
fun MarkdownRenderer(message: ChatMessage, modifier: Modifier = Modifier) {
    val content = message.content
    val annotated = buildAnnotatedString {
        append(content)
        // Deteksi blok kode sederhana (dikurung triple backtick)
        val parts = content.split("