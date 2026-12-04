// filepath: app/src/main/java/com/onemusic/app/data/model/Playlist.kt
package com.onemusic.app.data.model

import com.onemusic.app.core.rust.onemusic.Playlist as RustPlaylist
import kotlinx.serialization.Serializable

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val description: String = "",
    val artworkUrl: String = "",
    val songIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis() / 1000,
    val updatedAt: Long = System.currentTimeMillis() / 1000,
    val isSystem: Boolean = false
) {
    companion object {
        fun fromRust(rust: RustPlaylist): Playlist = Playlist(
            id = rust.id, name = rust.name, description = rust.description,
            artworkUrl = rust.artworkUrl, songIds = rust.songIds,
            createdAt = rust.createdAt, updatedAt = rust.updatedAt, isSystem = rust.isSystem
        )
    }
}
