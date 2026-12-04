// filepath: app/src/main/java/com/onemusic/app/data/source/remote/InnerTubeClient.kt
package com.onemusic.app.data.source.remote

import com.onemusic.app.data.model.Album
import com.onemusic.app.data.model.Artist
import com.onemusic.app.data.model.HomeSection
import com.onemusic.app.data.model.Lyrics
import com.onemusic.app.data.model.Playlist
import com.onemusic.app.data.model.SearchSuggestion
import com.onemusic.app.data.model.Song
import kotlinx.coroutines.flow.Flow

interface InnerTubeClient {
    suspend fun getHome(): List<HomeSection>
    suspend fun search(query: String, filter: String?): List<Song>
    suspend fun getSearchSuggestions(query: String): List<SearchSuggestion>
    suspend fun getSongWatchData(videoId: String): SongWatchData
    suspend fun getNextWatchData(videoId: String, params: String?): List<Song>
    suspend fun getPlaylist(browseId: String, limit: Int): Playlist
    suspend fun getAlbum(browseId: String): Album
    suspend fun getArtist(browseId: String): Artist
    suspend fun getArtistReleases(browseId: String, params: String): List<Album>
    suspend fun getLyrics(browseId: String): Lyrics?
    suspend fun getAccount(): UserAccount?
    suspend fun signIn(email: String, password: String): UserAccount
    fun observeAuthState(): Flow<UserAccount?>
}

data class SongWatchData(
    val song: Song,
    val streamUrl: String,
    val expiresIn: Long,
    val cipherData: String?
)
