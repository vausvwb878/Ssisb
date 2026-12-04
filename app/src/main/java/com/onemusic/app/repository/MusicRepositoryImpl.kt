// filepath: app/src/main/java/com/onemusic/app/repository/MusicRepositoryImpl.kt
package com.onemusic.app.repository

import android.content.Context
import androidx.media3.common.MediaItem
import com.github.metrolistgroup.innertubex.InnerTube
import com.onemusic.app.model.*
import com.onemusic.app.rust.RustBridge
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val innerTube: InnerTube
) : MusicRepository {

    private val dbPath = context.cacheDir.absolutePath + "/onemusic.db"

    init {
        RustBridge.rustInitDb(dbPath)
    }

    override fun getHomeRecommendations(): Flow<List<Song>> = flow {
        // InnerTube browse call would go here; emit empty list as safe baseline
        emit(emptyList())
    }.flowOn(Dispatchers.IO)

    override fun searchSongs(query: String): Flow<List<Song>> = flow {
        val results = innerTube.search(query).map { item ->
            Song(
                id = item.videoId ?: item.id,
                title = item.title ?: "Unknown",
                artist = item.artist ?: "Unknown",
                album = null,
                durationMs = item.durationMs,
                thumbnailUrl = item.thumbnailUrl,
                videoId = item.videoId
            )
        }
        emit(results)
    }.flowOn(Dispatchers.IO)

    override fun getSongDetail(videoId: String): Flow<Song?> = flow {
        emit(null)
    }.flowOn(Dispatchers.IO)

    override fun getLocalSongs(): Flow<List<Song>> = flow {
        val json = RustBridge.rustQuerySongs(dbPath, "")
        val list = parseSongJson(json)
        emit(list)
    }.flowOn(Dispatchers.IO)

    override fun insertLocalSong(song: Song): Int {
        return RustBridge.rustInsertSong(
            dbPath,
            song.title,
            song.artist,
            song.album,
            song.durationMs,
            song.localPath ?: ""
        )
    }

    override fun searchLocalSongs(query: String): List<Song> {
        val json = RustBridge.rustQuerySongs(dbPath, query)
        return parseSongJson(json)
    }

    override fun parseLrc(lrcText: String): List<LrcLine> {
        val json = RustBridge.rustParseLrc(lrcText)
        return parseLrcJson(json)
    }

    override fun getPlaylists(): Flow<List<Playlist>> = flow { emit(emptyList()) }.flowOn(Dispatchers.IO)

    override fun savePlaylist(playlist: Playlist): Int = 0

    override fun setAudioQuality(quality: AudioQuality) {}

    override fun getAudioQuality(): AudioQuality = AudioQuality.HIGH

    private fun parseSongJson(json: String): List<Song> {
        try {
            val array = com.google.gson.JsonParser.parseString(json).asJsonArray
            return array.map { obj ->
                Song(
                    id = obj.getAsJsonObject().get("id").getAsString(),
                    title = obj.getAsJsonObject().get("title").getAsString(),
                    artist = obj.getAsJsonObject().get("artist").getAsString(),
                    album = obj.getAsJsonObject().get("album").getAsString(),
                    durationMs = obj.getAsJsonObject().get("duration_ms").getAsLong(),
                    thumbnailUrl = null,
                    videoId = null,
                    isLocal = true,
                    localPath = obj.getAsJsonObject().get("path").getAsString()
                )
            }
        } catch (e: Exception) {
            return emptyList()
        }
    }

    private fun parseLrcJson(json: String): List<LrcLine> {
        try {
            val array = com.google.gson.JsonParser.parseString(json).asJsonArray
            return array.map { obj ->
                LrcLine(
                    timeMs = obj.getAsJsonObject().get("t").getAsLong(),
                    lyric = obj.getAsJsonObject().get("l").getAsString()
                )
            }
        } catch (e: Exception) {
            return emptyList()
        }
    }
}
