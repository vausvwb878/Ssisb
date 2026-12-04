// filepath: app/src/main/java/com/onemusic/app/data/model/Models.kt
package com.onemusic.app.data.model

import androidx.media3.common.MediaMetadata
import kotlinx.serialization.Serializable
import java.io.Serializable

@Serializable
data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String?,
    val artworkUrl: String,
    val durationMs: Long,
    val isExplicit: Boolean = false,
    val videoId: String, // YouTube Video ID
    val browseId: String?, // Playlist/Album ID
    val year: Int? = null,
    val trackNumber: Int? = null,
    var isFavorite: Boolean = false,
    var localPath: String? = null, // For offline
    var downloadStatus: DownloadStatus = DownloadStatus.NONE
) {
    fun toMediaMetadata(): MediaMetadata {
        return MediaMetadata.Builder()
            .setMediaId(id)
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album ?: "")
            .setArtworkUri(android.net.Uri.parse(artworkUrl))
            .setDuration(durationMs)
            .build()
    }
}

enum class DownloadStatus { NONE, QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED }

@Serializable
data class Playlist(
    val id: String,
    val title: String,
    val description: String?,
    val artworkUrl: String,
    val songCount: Int,
    val owner: String,
    val isLocal: Boolean = false,
    var songs: List<Song> = emptyList()
)

@Serializable
data class Artist(
    val id: String,
    val name: String,
    val artworkUrl: String?,
    val subscriberCount: Long? = null
)

@Serializable
data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val artworkUrl: String,
    val year: Int,
    val songCount: Int,
    var songs: List<Song> = emptyList()
)

@Serializable
data class Lyrics(
    val source: LyricsSource,
    val lines: List<LyricLine>,
    val isSynced: Boolean
) {
    fun getLineAt(positionMs: Long): LyricLine? {
        return lines.lastOrNull { it.startTimeMs <= positionMs }
    }
}

@Serializable
data class LyricLine(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val text: String,
    val translation: String? = null
)

enum class LyricsSource { LRC_FILE, YOUTUBE_MUSIC, GENIUS, NONE }

@Serializable
data class DownloadTask(
    val id: String,
    val songId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String,
    var progress: Float = 0f,
    var status: DownloadStatus = DownloadStatus.QUEUED,
    var downloadedBytes: Long = 0,
    var totalBytes: Long = -1,
    var localPath: String? = null,
    val quality: String = "HIGH"
)

sealed interface HomeSection {
    @Serializable data class Carousel(val title: String, val items: List<Song>, val subtitle: String? = null) : HomeSection
    @Serializable data class Grid(val title: String, val items: List<Song>, val seeAllAction: String? = null) : HomeSection
    @Serializable data class Promo(val title: String, val subtitle: String, val artwork: String, val action: String) : HomeSection
    @Serializable data class Mixed(val title: String, val items: List<Any>, val layoutType: String) : HomeSection
}

@Serializable
data class SearchSuggestion(
    val text: String,
    val type: SuggestionType
)
enum class SuggestionType { QUERY, ARTIST, ALBUM, PLAYLIST, SONG }

@Serializable
data class EqualizerPreset(
    val name: String,
    val bands: FloatArray, // Gains in dB for each band
    val isSystem: Boolean = false
)

@Serializable
data class UserAccount(
    val email: String,
    val token: String, // Encrypted
    val expiresAt: Long
)
