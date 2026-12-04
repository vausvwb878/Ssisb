package com.aikeychat.app.domain.model

data class ChatSession(
    val id: String,
    val title: String,
    val providerId: String,
    val modelId: String?,
    val systemPrompt: String?,
    val temperature: Double,
    val maxTokens: Int?,
    val createdAt: Long,
    val updatedAt: Long
)
