package com.onemusic.app.domain.repository

interface PlaylistRepository {
    fun getPlaylists(): List<LocalPlaylist>
    fun createPlaylist(name: String): LocalPlaylist
    fun addTrack(playlistId: String, trackId: String)
    fun removeTrack(playlistId: String, trackId: String)
    fun getTracks(playlistId: String): List<LocalTrack>
}

data class LocalPlaylist(val id: String, val name: String, val trackCount: Int)
data class LocalTrack(val id: String, val title: String, val artist: String, val thumbnail: String)
