// filepath: app/src/main/java/com/onemusic/app/data/repository/MusicRepository.kt
package com.onemusic.app.data.repository

import com.onemusic.app.data.model.DownloadTask
import com.onemusic.app.data.model.EqualizerPreset
import com.onemusic.app.data.model.HomeSection
import com.onemusic.app.data.model.Lyrics
import com.onemusic.app.data.model.Playlist
import com.onemusic.app.data.model.SearchSuggestion
import com.onemusic.app.data.model.Song
import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    // Remote
    suspend fun loadHome()
    val homeSections: Flow<List<HomeSection>>
    suspend fun search(query: String): List<Song>
    suspend fun getSearchSuggestions(query: String): List<SearchSuggestion>
    suspend fun getSongStreamUrl(videoId: String): String
    suspend fun getSongMetadata(videoId: String): Song
    suspend fun getNextSongs(videoId: String, params: String?): List<Song>
    suspend fun getPlaylist(browseId: String): Playlist
    suspend fun getAlbum(browseId: String): Playlist // Reuse model
    suspend fun getArtist(browseId: String): com.onemusic.app.data.model.Artist
    suspend fun getLyrics(browseId: String): Lyrics?

    // Local
    val librarySongs: Flow<List<Song>>
    val favorites: Flow<List<Song>>
    val playlists: Flow<List<Playlist>>
    val activeDownloads: Flow<List<DownloadTask>>
    val queue: Flow<List<Song>>
    suspend fun getLibrarySongs(): List<Song>
    suspend fun getFavorites(): List<Song>
    suspend fun getHistory(limit: Int): List<Song>
    suspend fun addToHistory(song: Song)
    suspend fun toggleFavorite(songId: String, isFavorite: Boolean)
    suspend fun createPlaylist(name: String): Playlist
    suspend fun addSongToPlaylist(playlistId: String, song: Song)
    suspend fun removeSongFromPlaylist(playlistId: String, songId: String)
    suspend fun deletePlaylist(playlistId: String)
    suspend fun getSongByIdSync(id: String): Song?

    // Downloads
    suspend fun downloadSong(song: Song, quality: String)
    suspend fun pauseDownload(id: String)
    suspend fun resumeDownload(id: String)
    suspend fun cancelDownload(id: String)
    suspend fun deleteDownloadFile(songId: String)

    // Playback Queue Management
    suspend fun setQueue(songs: List<Song>, startIndex: Int)
    suspend fun addToQueue(song: Song)
    suspend fun removeFromQueue(index: Int)
    suspend fun moveQueueItem(from: Int, to: Int)
    suspend fun clearQueue()

    // Equalizer
    suspend fun getEqPresets(): List<EqualizerPreset>
    suspend fun saveEqPreset(preset: EqualizerPreset)
    suspend fun applyEqPreset(name: String)
    fun getEqController(): com.onemusic.app.player.EqualizerController
}
