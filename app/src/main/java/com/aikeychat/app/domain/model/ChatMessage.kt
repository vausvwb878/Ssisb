package com.aikeychat.app.domain.model

data class ChatMessage(
    val id: String,
    val role: String,
    val content: String,
    val createdAt: Long
)
