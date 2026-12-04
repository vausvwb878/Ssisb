// filepath: app/src/main/java/com/onemusic/app/network/TokenProvider.kt
package com.onemusic.app.network

interface TokenProvider {
    fun getAccessToken(): String?
    fun saveAccessToken(token: String)
    fun clearSession()
}
