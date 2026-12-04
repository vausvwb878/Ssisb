// filepath: app/src/main/java/com/onemusic/app/data/repository/MusicRepositoryImpl.kt
package com.onemusic.app.data.repository

import com.onemusic.app.data.model.DownloadTask
import com.onemusic.app.data.model.EqualizerPreset
import com.onemusic.app.data.model.HomeSection
import com.onemusic.app.data.model.Lyrics
import com.onemusic.app.data.model.Playlist
import com.onemusic.app.data.model.SearchSuggestion
import com.onemusic.app.data.model.Song
import com.onemusic.app.data.source.local.LocalDataSource
import com.onemusic.app.data.source.remote.InnerTubeClient
import com.onemusic.app.player.EqualizerController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    private val remote: InnerTubeClient,
    private val local: LocalDataSource,
    private val prefs: com.onemusic.app.data.local.PreferencesManager,
    private val db: com.onemusic.app.data.local.DatabaseManager,
    private val eqController: EqualizerController
) : MusicRepository {

    // Remote State
    private val _homeSections = MutableStateFlow<List<HomeSection>>(emptyList())
    override val homeSections = _homeSections.asStateFlow()

    // Local State delegation
    override val librarySongs = local.librarySongs
    override val favorites = local.favorites
    override val playlists = local.playlists
    override val activeDownloads = local.activeDownloads
    override val queue = local.queue

    override suspend fun loadHome() {
        // Trigger remote fetch, update _homeSections
    }

    override suspend fun search(query: String): List<Song> = withContext(Dispatchers.IO) {
        remote.search(query, null)
    }

    override suspend fun getSearchSuggestions(query: String): List<SearchSuggestion> = withContext(Dispatchers.IO) {
        remote.getSearchSuggestions(query)
    }

    override suspend fun getSongStreamUrl(videoId: String): String = withContext(Dispatchers.IO) {
        val watchData = remote.getSongWatchData(videoId)
        // Check local cache first via RustBridge/DownloadManager
        val localPath = db.getLocalAudioPath(videoId)
        return@withContext localPath ?: watchData.streamUrl
    }

    override suspend fun getSongMetadata(videoId: String): Song = withContext(Dispatchers.IO) {
        remote.getSongWatchData(videoId).song
    }

    override suspend fun getNextSongs(videoId: String, params: String?): List<Song> = withContext(Dispatchers.IO) {
        remote.getNextWatchData(videoId, params)
    }

    override suspend fun getPlaylist(browseId: String): Playlist = withContext(Dispatchers.IO) {
        remote.getPlaylist(browseId, 500)
    }

    override suspend fun getAlbum(browseId: String): Playlist = withContext(Dispatchers.IO) {
        val album = remote.getAlbum(browseId)
        // Convert Album to Playlist model
        Playlist(album.id, album.title, null, album.artworkUrl, album.songCount, album.artist, false, album.songs)
    }

    override suspend fun getArtist(browseId: String): com.onemusic.app.data.model.Artist = withContext(Dispatchers.IO) {
        remote.getArtist(browseId)
    }

    override suspend fun getLyrics(browseId: String): Lyrics? = withContext(Dispatchers.IO) {
        // 1. Check Rust Cache
        val cached = local.getCachedLyrics(browseId)
        cached?.let { return@withContext Lyrics(com.onemusic.app.data.model.LyricsSource.LRC_FILE, parseLrc(it), true) }
        // 2. Fetch Remote
        return@withContext remote.getLyrics(browseId)?.also { lyrics ->
            if (lyrics != null && lyrics.isSynced) {
                local.cacheLyrics(browseId, lyricsToLrc(lyrics))
            }
        }
    }

    // Local Delegates
    override suspend fun getLibrarySongs() = local.getLibrarySongs()
    override suspend fun getFavorites() = local.getFavorites()
    override suspend fun getHistory(limit: Int) = local.getHistory(limit)
    override suspend fun addToHistory(song: Song) = local.addToHistory(song)
    override suspend fun toggleFavorite(songId: String, isFavorite: Boolean) = local.toggleFavorite(songId, isFavorite)
    override suspend fun createPlaylist(name: String) = local.createPlaylist(name)
    override suspend fun addSongToPlaylist(playlistId: String, song: Song) = local.addSongToPlaylist(playlistId, song)
    override suspend fun removeSongFromPlaylist(playlistId: String, songId: String) = local.removeSongFromPlaylist(playlistId, songId)
    override suspend fun deletePlaylist(playlistId: String) = local.deletePlaylist(playlistId)
    override suspend fun getSongByIdSync(id: String): Song? = db.getSongById(id)

    // Downloads
    override suspend fun downloadSong(song: Song, quality: String = "HIGH") = withContext(Dispatchers.IO) {
        val task = DownloadTask(
            id = song.id, songId = song.id, title = song.title, artist = song.artist,
            artworkUrl = song.artworkUrl, quality = quality
        )
        local.insertDownloadTask(task)
        // Start Rust Download Manager
        db.startDownload(task)
    }

    override suspend fun pauseDownload(id: String) = db.pauseDownload(id)
    override suspend fun resumeDownload(id: String) = db.resumeDownload(id)
    override suspend fun cancelDownload(id: String) = db.cancelDownload(id)
    override suspend fun deleteDownloadFile(songId: String) = withContext(Dispatchers.IO) {
        local.deleteDownload(songId)
        db.deleteDownloadFile(songId)
    }

    // Queue
    override suspend fun setQueue(songs: List<Song>, startIndex: Int) = local.setQueue(songs, startIndex) // Need to add to LocalDataSource
    override suspend fun addToQueue(song: Song) = local.addToQueue(song)
    override suspend fun removeFromQueue(index: Int) = local.removeFromQueue(index)
    override suspend fun moveQueueItem(from: Int, to: Int) = local.moveQueueItem(from, to)
    override suspend fun clearQueue() = local.clearQueue()

    // EQ
    override suspend fun getEqPresets() = local.getEqPresets()
    override suspend fun saveEqPreset(preset: EqualizerPreset) = local.saveEqPreset(preset)
    override suspend fun applyEqPreset(name: String) = eqController.applyPreset(name)
    override fun getEqController() = eqController

    private fun parseLrc(content: String): List<com.onemusic.app.data.model.LyricLine> {
        // Parse LRC format [mm:ss.xx]Line
        return content.lines().mapNotNull { line ->
            val regex = "\\[(\\d{2}):(\\d{2})[.:](\\d{2,3})\\](.*)".toRegex()
            regex.matchResult(line)?.let { match ->
                val min = match.groupValues[1].toLong()
                val sec = match.groupValues[2].toLong()
                val ms = match.groupValues[3].toLong()
                val text = match.groupValues[4].trim()
                val start = (min * 60 + sec) * 1000 + ms * 10
                com.onemusic.app.data.model.LyricLine(start, start + 5000, text)
            }
        }
    }

    private fun lyricsToLrc(lyrics: Lyrics): String {
        return lyrics.lines.joinToString("\n") { "[${formatTime(it.startTimeMs)}]${it.text}" }
    }

    private fun formatTime(ms: Long): String {
        val min = ms / 60000
        val sec = (ms % 60000) / 1000
        val cs = (ms % 1000) / 10
        return "%02d:%02d.%02d".format(min, sec, cs)
    }
}
