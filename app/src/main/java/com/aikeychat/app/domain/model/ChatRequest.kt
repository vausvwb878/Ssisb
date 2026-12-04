package com.aikeychat.app.domain.model

data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val systemPrompt: String? = null,
    val temperature: Double? = null,
    val maxTokens: Int? = null
)
