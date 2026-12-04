package com.aikeychat.app.data.repository

import com.aikeychat.app.data.local.dao.ProviderDao
import com.aikeychat.app.data.local.entity.ProviderEntity
import com.aikeychat.app.data.security.EncryptedPrefs
import com.aikeychat.app.domain.model.Provider
import com.aikeychat.app.domain.model.ProviderType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProviderRepository(
    private val dao: ProviderDao,
    private val encryptedPrefs: EncryptedPrefs
) {
    suspend fun getAll(): List<Provider> =
        withContext(Dispatchers.IO) {
            dao.getAll().first().map { toDomain(it) }
        }

    suspend fun getById(id: String): Provider? =
        withContext(Dispatchers.IO) {
            dao.getById(id)?.let { toDomain(it) }
        }

    suspend fun save(provider: Provider) {
        withContext(Dispatchers.IO) {
            val key = provider.apiKey?.let {
                encryptedPrefs.putString("provider_key_${provider.id}", it)
                "encrypted://provider_key_${provider.id}"
            } ?: null
            dao.insert(ProviderEntity(
                id = provider.id,
                name = provider.name,
                baseUrl = provider.baseUrl,
                apiKeyEncrypted = key,
                customHeaders = provider.customHeaders.entries.joinToString(",") { "${it.key}=${it.value}" },
                type = provider.type.name,
                createdAt = provider.createdAt
            ))
        }
    }

    suspend fun delete(id: String) {
        withContext(Dispatchers.IO) {
            encryptedPrefs.remove("provider_key_$id")
            dao.getById(id)?.let { dao.delete(it) }
        }
    }

    suspend fun getDecryptedApiKey(providerId: String): String? =
        withContext(Dispatchers.IO) {
            dao.getById(providerId)?.apiKeyEncrypted?.let { ref ->
                ref?.removePrefix("encrypted://")?.let { encryptedPrefs.getString(it) }
            }
        }

    private fun toDomain(e: ProviderEntity): Provider =
        Provider(
            id = e.id,
            name = e.name,
            baseUrl = e.baseUrl,
            apiKey = null, // key diambil terpisah via getDecryptedApiKey
            customHeaders = e.customHeaders?.split(",")?.associate { it.split("=", limit = 2) } ?: emptyMap(),
            type = ProviderType.valueOf(e.type),
            createdAt = e.createdAt
        )
}
