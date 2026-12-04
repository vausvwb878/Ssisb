// filepath: app/src/main/java/com/onemusic/app/data/source/local/LocalDataSource.kt
package com.onemusic.app.data.source.local

import com.onemusic.app.data.model.DownloadTask
import com.onemusic.app.data.model.Playlist
import com.onemusic.app.data.model.Song
import kotlinx.coroutines.flow.Flow

interface LocalDataSource {
    // Library
    suspend fun getLibrarySongs(): List<Song>
    suspend fun getFavorites(): List<Song>
    suspend fun getHistory(limit: Int): List<Song>
    suspend fun addToHistory(song: Song)
    suspend fun toggleFavorite(songId: String, isFavorite: Boolean)

    // Playlists
    suspend fun getPlaylists(): List<Playlist>
    suspend fun createPlaylist(name: String): Playlist
    suspend fun addSongToPlaylist(playlistId: String, song: Song)
    suspend fun removeSongFromPlaylist(playlistId: String, songId: String)
    suspend fun deletePlaylist(playlistId: String)

    // Downloads
    suspend fun getActiveDownloads(): List<DownloadTask>
    suspend fun getDownloadTask(id: String): DownloadTask?
    suspend fun insertDownloadTask(task: DownloadTask)
    suspend fun updateDownloadProgress(id: String, progress: Float, status: com.onemusic.app.data.model.DownloadStatus, bytes: Long)
    suspend fun completeDownload(id: String, localPath: String)
    suspend fun deleteDownload(songId: String)

    // Lyrics Cache
    suspend fun getCachedLyrics(songId: String): String?
    suspend fun cacheLyrics(songId: String, lrcContent: String)

    // Equalizer
    suspend fun getEqPresets(): List<com.onemusic.app.data.model.EqualizerPreset>
    suspend fun saveEqPreset(preset: com.onemusic.app.data.model.EqualizerPreset)

    // Observables
    val librarySongs: Flow<List<Song>>
    val favorites: Flow<List<Song>>
    val playlists: Flow<List<Playlist>>
    val activeDownloads: Flow<List<DownloadTask>>
    val queue: Flow<List<Song>>
}
