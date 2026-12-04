// filepath: app/src/main/java/com/onemusic/app/repository/MusicRepository.kt
package com.onemusic.app.repository

import com.onemusic.app.model.AudioQuality
import com.onemusic.app.model.Playlist
import com.onemusic.app.model.Song
import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    fun getHomeRecommendations(): Flow<List<Song>>
    fun searchSongs(query: String): Flow<List<Song>>
    fun getSongDetail(videoId: String): Flow<Song?>
    fun getLocalSongs(): Flow<List<Song>>
    fun insertLocalSong(song: Song): Int
    fun searchLocalSongs(query: String): List<Song>
    fun parseLrc(lrcText: String): List<LrcLine>
    fun getPlaylists(): Flow<List<Playlist>>
    fun savePlaylist(playlist: Playlist): Int
    fun setAudioQuality(quality: AudioQuality)
    fun getAudioQuality(): AudioQuality
}

data class LrcLine(val timeMs: Long, val lyric: String)
