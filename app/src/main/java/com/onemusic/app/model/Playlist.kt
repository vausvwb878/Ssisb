// filepath: app/src/main/java/com/onemusic/app/model/Playlist.kt
package com.onemusic.app.model

data class Playlist(
    val id: String,
    val title: String,
    val songIds: List<String> = emptyList(),
    val coverUrl: String? = null,
    val isLocal: Boolean = true
)
