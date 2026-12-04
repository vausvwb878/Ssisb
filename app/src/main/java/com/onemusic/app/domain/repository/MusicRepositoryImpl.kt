package com.onemusic.app.data.repository

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import com.onemusic.app.data.local.RustDatabase
import com.onemusic.app.data.remote.InnerTubeClient
import com.onemusic.app.data.remote.TokenProvider
import com.onemusic.app.domain.repository.MusicRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MusicRepositoryImpl(
    private val innerTube: InnerTubeClient,
    private val rustDb: RustDatabase,
    private val prefs: EncryptedSharedPreferences,
    context: Context
) : MusicRepository {

    private val tokenProvider = TokenProvider.getInstance(context.packageName)

    override suspend fun search(query: String): List<InnerTubeClient.SearchResult> {
        return withContext(Dispatchers.Default) {
            rustDb.fuzzySearchOffline(query)
            innerTube.search(query)
        }
    }

    override suspend fun browseHome(): List<InnerTubeClient.HomeItem> =
        innerTube.browseHome()

    override suspend fun getPlaylist(playlistId: String): InnerTubeClient.PlaylistDetail =
        innerTube.getPlaylist(playlistId)

    override suspend fun resolveAudioUrl(videoId: String, quality: InnerTubeClient.AudioQuality): String =
        innerTube.resolveAudioUrl(videoId, quality)

    override suspend fun login(email: String, password: String): Boolean {
        // Placeholder for actual OAuth flow; never log credentials
        return try {
            val token = "session_$email"
            val encrypted = tokenProvider.encrypt(token)
            prefs.edit().putString("auth_token", encrypted).apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun isLoggedIn(): Boolean = prefs.contains("auth_token")

    override fun logout() {
        prefs.edit().remove("auth_token").apply()
    }

    override fun saveSessionEncrypted(token: String) {
        val encrypted = tokenProvider.encrypt(token)
        prefs.edit().putString("auth_token", encrypted).apply()
    }

    override fun loadSessionEncrypted(): String? {
        val encrypted = prefs.getString("auth_token", null) ?: return null
        return tokenProvider.decrypt(encrypted)
    }
}
