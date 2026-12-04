package com.onemusic.app.data.repository

import com.onemusic.app.data.local.RustDatabase
import com.onemusic.app.domain.repository.LocalPlaylist
import com.onemusic.app.domain.repository.LocalTrack
import com.onemusic.app.domain.repository.PlaylistRepository

class PlaylistRepositoryImpl(private val rustDb: RustDatabase) : PlaylistRepository {
    override fun getPlaylists(): List<LocalPlaylist> = emptyList()
    override fun createPlaylist(name: String): LocalPlaylist = LocalPlaylist("1", name, 0)
    override fun addTrack(playlistId: String, trackId: String) {}
    override fun removeTrack(playlistId: String, trackId: String) {}
    override fun getTracks(playlistId: String): List<LocalTrack> = emptyList()
}
