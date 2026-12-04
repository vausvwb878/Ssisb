// filepath: app/src/main/java/com/onemusic/app/data/source/remote/TokenProvider.kt
package com.onemusic.app.data.source.remote

interface TokenProvider {
    suspend fun getToken(): String?
    suspend fun saveToken(token: String)
    suspend fun clearToken()
}

class TokenProviderImpl : TokenProvider {
    // In real app: Use EncryptedSharedPreferences or Rust secure storage
    private var token: String? = null
    override suspend fun getToken() = token
    override suspend fun saveToken(t: String) { token = t }
    override suspend fun clearToken() { token = null }
}
