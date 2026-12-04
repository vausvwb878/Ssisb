// filepath: app/src/main/java/com/onemusic/app/data/model/Song.kt
package com.onemusic.app.data.model

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.onemusic.app.core.rust.onemusic.Song as RustSong
import kotlinx.serialization.Serializable

@Serializable
data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: String,
    val durationMs: Long,
    val artworkUrl: String,
    val videoId: String,
    var audioUrl: String? = null,
    var isOffline: Boolean = false,
    var localPath: String? = null,
    val quality: String = "HIGH",
    val year: Int? = null,
    val trackNumber: Int? = null,
    val genre: String? = null
) {
    companion object {
        fun fromRust(rust: RustSong): Song = Song(
            id = rust.id, title = rust.title, artist = rust.artist, album = rust.album,
            albumId = rust.albumId, durationMs = rust.durationMs, artworkUrl = rust.artworkUrl,
            videoId = rust.videoId, audioUrl = rust.audioUrl, isOffline = rust.isOffline,
            localPath = rust.localPath, quality = rust.quality, year = rust.year,
            trackNumber = rust.trackNumber, genre = rust.genre
        )

        fun toMediaItem(song: Song): MediaItem {
            return MediaItem.fromUri(song.audioUrl ?: "https://www.youtube.com/watch?v=${song.videoId}")
                .copy(mediaId = song.id)
                .buildUpon()
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setMediaId(song.id)
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .setAlbumTitle(song.album)
                        .setArtworkUri(android.net.Uri.parse(song.artworkUrl))
                        .setDurationMs(song.durationMs)
                        .build()
                )
                .build()
        }
    }
}
