package com.aikeychat.app.domain.model

data class Model(
    val id: String,
    val providerId: String,
    val modelId: String,
    val isFavorite: Boolean,
    val isFree: Boolean,
    val contextWindow: Int?
)
