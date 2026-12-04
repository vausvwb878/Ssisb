package com.onemusic.app.domain.repository

import com.onemusic.app.data.remote.InnerTubeClient
import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    suspend fun search(query: String): List<InnerTubeClient.SearchResult>
    suspend fun browseHome(): List<InnerTubeClient.HomeItem>
    suspend fun getPlaylist(playlistId: String): InnerTubeClient.PlaylistDetail
    suspend fun resolveAudioUrl(videoId: String, quality: InnerTubeClient.AudioQuality): String
    suspend fun login(email: String, password: String): Boolean
    fun isLoggedIn(): Boolean
    fun logout()
    fun saveSessionEncrypted(token: String)
    fun loadSessionEncrypted(): String?
}
