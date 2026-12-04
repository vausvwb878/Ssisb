package com.aikeychat.app.domain.model

data class Provider(
    val id: String,
    val name: String,
    val baseUrl: String,
    val apiKey: String?,
    val customHeaders: Map<String, String>,
    val type: ProviderType,
    val createdAt: Long
)

enum class ProviderType { OPENAI, ANTHROPIC, GEMINI, CUSTOM }
