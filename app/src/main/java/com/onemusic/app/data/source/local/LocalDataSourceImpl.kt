// filepath: app/src/main/java/com/onemusic/app/data/source/local/LocalDataSourceImpl.kt
package com.onemusic.app.data.source.local

import com.onemusic.app.data.model.DownloadTask
import com.onemusic.app.data.model.Playlist
import com.onemusic.app.data.model.Song
import com.onemusic.app.rust.RustBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalDataSourceImpl @Inject constructor(
    private val rustBridge: RustBridge
) : LocalDataSource {

    private val _librarySongs = MutableStateFlow<List<Song>>(emptyList())
    override val librarySongs = _librarySongs.asStateFlow()

    private val _favorites = MutableStateFlow<List<Song>>(emptyList())
    override val favorites = _favorites.asStateFlow()

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    override val playlists = _playlists.asStateFlow()

    private val _activeDownloads = MutableStateFlow<List<DownloadTask>>(emptyList())
    override val activeDownloads = _activeDownloads.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    override val queue = _queue.asStateFlow()

    override suspend fun getLibrarySongs(): List<Song> = withContext(Dispatchers.IO) {
        rustBridge.dbGetLibrarySongs().also { _librarySongs.value = it }
    }

    override suspend fun getFavorites(): List<Song> = withContext(Dispatchers.IO) {
        rustBridge.dbGetFavorites().also { _favorites.value = it }
    }

    override suspend fun getHistory(limit: Int): List<Song> = withContext(Dispatchers.IO) {
        rustBridge.dbGetHistory(limit)
    }

    override suspend fun addToHistory(song: Song) = withContext(Dispatchers.IO) {
        rustBridge.dbAddHistory(song)
    }

    override suspend fun toggleFavorite(songId: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        rustBridge.dbToggleFavorite(songId, isFavorite)
        _favorites.value = rustBridge.dbGetFavorites()
    }

    override suspend fun getPlaylists(): List<Playlist> = withContext(Dispatchers.IO) {
        rustBridge.dbGetPlaylists().also { _playlists.value = it }
    }

    override suspend fun createPlaylist(name: String): Playlist = withContext(Dispatchers.IO) {
        val playlist = rustBridge.dbCreatePlaylist(name)
        _playlists.value = rustBridge.dbGetPlaylists()
        playlist
    }

    override suspend fun addSongToPlaylist(playlistId: String, song: Song) = withContext(Dispatchers.IO) {
        rustBridge.dbAddSongToPlaylist(playlistId, song)
    }

    override suspend fun removeSongFromPlaylist(playlistId: String, songId: String) = withContext(Dispatchers.IO) {
        rustBridge.dbRemoveSongFromPlaylist(playlistId, songId)
    }

    override suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        rustBridge.dbDeletePlaylist(playlistId)
        _playlists.value = rustBridge.dbGetPlaylists()
    }

    override suspend fun getActiveDownloads(): List<DownloadTask> = withContext(Dispatchers.IO) {
        rustBridge.dbGetDownloads().also { _activeDownloads.value = it }
    }

    override suspend fun getDownloadTask(id: String): DownloadTask? = withContext(Dispatchers.IO) {
        rustBridge.dbGetDownloadTask(id)
    }

    override suspend fun insertDownloadTask(task: DownloadTask) = withContext(Dispatchers.IO) {
        rustBridge.dbInsertDownload(task)
        _activeDownloads.value = rustBridge.dbGetDownloads()
    }

    override suspend fun updateDownloadProgress(id: String, progress: Float, status: com.onemusic.app.data.model.DownloadStatus, bytes: Long) = withContext(Dispatchers.IO) {
        rustBridge.dbUpdateDownloadProgress(id, progress, status, bytes)
        _activeDownloads.value = rustBridge.dbGetDownloads()
    }

    override suspend fun completeDownload(id: String, localPath: String) = withContext(Dispatchers.IO) {
        rustBridge.dbCompleteDownload(id, localPath)
        _activeDownloads.value = rustBridge.dbGetDownloads()
    }

    override suspend fun deleteDownload(songId: String) = withContext(Dispatchers.IO) {
        rustBridge.dbDeleteDownload(songId)
        _activeDownloads.value = rustBridge.dbGetDownloads()
    }

    override suspend fun getCachedLyrics(songId: String): String? = withContext(Dispatchers.IO) {
        rustBridge.dbGetLyrics(songId)
    }

    override suspend fun cacheLyrics(songId: String, lrcContent: String) = withContext(Dispatchers.IO) {
        rustBridge.dbCacheLyrics(songId, lrcContent)
    }

    override suspend fun getEqPresets(): List<com.onemusic.app.data.model.EqualizerPreset> = withContext(Dispatchers.IO) {
        rustBridge.dbGetEqPresets()
    }

    override suspend fun saveEqPreset(preset: com.onemusic.app.data.model.EqualizerPreset) = withContext(Dispatchers.IO) {
        rustBridge.dbSaveEqPreset(preset)
    }
}
