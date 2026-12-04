// filepath: app/src/main/java/com/onemusic/app/model/Song.kt
package com.onemusic.app.model

import androidx.media3.common.MediaItem

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String?,
    val durationMs: Long,
    val thumbnailUrl: String?,
    val videoId: String?,
    val isLocal: Boolean = false,
    val localPath: String? = null
) {
    fun toMediaItem(): MediaItem = MediaItem.Builder()
        .setId(id)
        .setTitle(title)
        .setArtist(artist)
        .setMediaId(videoId ?: id)
        .build()
}
