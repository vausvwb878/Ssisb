package com.aikeychat.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val baseUrl: String,
    val apiKeyEncrypted: String?,
    val customHeaders: String?,
    val type: String,
    val createdAt: Long
)
