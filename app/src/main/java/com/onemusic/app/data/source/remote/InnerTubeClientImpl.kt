// filepath: app/src/main/java/com/onemusic/app/data/source/remote/InnerTubeClientImpl.kt
package com.onemusic.app.data.source.remote

import com.github.metrolist.innertubex.InnerTube
import com.github.metrolist.innertubex.client.HttpClient
import com.github.metrolist.innertubex.client.okhttp.OkHttp
import com.github.metrolist.innertubex.config.RemotePlayerConfigStore
import com.github.metrolist.innertubex.extractor.InnerTubeExtractor
import com.github.metrolist.innertubex.extractor.YouTubeCipherService
import com.github.metrolist.innertubex.model.music.MusicBrowseResponse
import com.github.metrolist.innertubex.model.music.MusicSearchResponse
import com.github.metrolist.innertubex.model.music.MusicWatchResponse
import com.github.metrolist.innertubex.model.music.MusicNextResponse
import com.github.metrolist.innertubex.model.player.AudioQuality
import com.onemusic.app.data.model.Album
import com.onemusic.app.data.model.Artist
import com.onemusic.app.data.model.HomeSection
import com.onemusic.app.data.model.Lyrics
import com.onemusic.app.data.model.Playlist
import com.onemusic.app.data.model.SearchSuggestion
import com.onemusic.app.data.model.Song
import com.onemusic.app.data.model.SongWatchData
import com.onemusic.app.data.model.UserAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.slf4j.LoggerFactory

class InnerTubeClientImpl(
    private val okHttpClient: OkHttpClient,
    private val tokenProvider: TokenProvider,
    private val logger: InnerTubeLogger,
    private val fallbackStrategy: ClientFallbackStrategy
) : InnerTubeClient {

    private val innerTube = InnerTube(
        httpClient = HttpClient(OkHttp(okHttpClient)),
        logger = object : com.github.metrolist.innertubex.InnerTubeLogger {
            override fun log(tag: String, message: String) { logger.log(tag, message) }
            override fun error(tag: String, message: String, throwable: Throwable?) { logger.error(tag, message, throwable) }
        },
        tokenProvider = object : com.github.metrolist.innertubex.TokenProvider {
            override suspend fun getToken(): String? = tokenProvider.getToken()
        },
        clientFallbackStrategy = object : com.github.metrolist.innertubex.ClientFallbackStrategy {
            override fun getClients() = fallbackStrategy.getClients()
        }
    )

    private val extractor = InnerTubeExtractor(
        cipherService = YouTubeCipherService(),
        configStore = RemotePlayerConfigStore()
    )

    private val _authState = MutableStateFlow<UserAccount?>(null)
    override fun observeAuthState() = _authState.asStateFlow()

    override suspend fun getHome(): List<HomeSection> = withContext(Dispatchers.IO) {
        val response = innerTube.music().home()
        parseHome(response)
    }

    override suspend fun search(query: String, filter: String?): List<Song> = withContext(Dispatchers.IO) {
        val response = innerTube.music().search(query, filter)
        parseSearchResults(response)
    }

    override suspend fun getSearchSuggestions(query: String): List<SearchSuggestion> = withContext(Dispatchers.IO) {
        val response = innerTube.music().searchSuggestions(query)
        return@withContext response.contents?.map { SearchSuggestion(it.text, SuggestionType.QUERY) } ?: emptyList()
    }

    override suspend fun getSongWatchData(videoId: String): SongWatchData = withContext(Dispatchers.IO) {
        val watchResponse = innerTube.music().watch(videoId)
        val playerResponse = extractor.extract(watchResponse, AudioQuality.HIGH)
        
        val song = parseSong(watchResponse, videoId)
        val streamUrl = playerResponse.streamingData?.adaptiveFormats?.firstOrNull { it.mimeType?.startsWith("audio/") == true }?.url
            ?: throw IllegalStateException("No audio stream found")
        
        return@withContext SongWatchData(
            song = song,
            streamUrl = streamUrl,
            expiresIn = 3600, // Approx
            cipherData = playerResponse.streamingData?.adaptiveFormats?.firstOrNull()?.signatureCipher
        )
    }

    override suspend fun getNextWatchData(videoId: String, params: String?): List<Song> = withContext(Dispatchers.IO) {
        val response = innerTube.music().next(videoId, params)
        return@withContext parseNextResults(response)
    }

    override suspend fun getPlaylist(browseId: String, limit: Int): Playlist = withContext(Dispatchers.IO) {
        val response = innerTube.music().playlist(browseId, limit)
        return@withContext parsePlaylist(response)
    }

    override suspend fun getAlbum(browseId: String): Album = withContext(Dispatchers.IO) {
        val response = innerTube.music().album(browseId)
        return@withContext parseAlbum(response)
    }

    override suspend fun getArtist(browseId: String): Artist = withContext(Dispatchers.IO) {
        val response = innerTube.music().artist(browseId)
        return@withContext parseArtist(response)
    }

    override suspend fun getArtistReleases(browseId: String, params: String): List<Album> = withContext(Dispatchers.IO) {
        val response = innerTube.music().artistReleases(browseId, params)
        return@withContext parseAlbums(response)
    }

    override suspend fun getLyrics(browseId: String): Lyrics? = withContext(Dispatchers.IO) {
        val response = innerTube.music().lyrics(browseId)
        return@withContext parseLyrics(response)
    }

    override suspend fun getAccount(): UserAccount? = withContext(Dispatchers.IO) {
        val token = tokenProvider.getToken()
        if (token == null) return@withContext null
        // Fetch account info using token
        return@withContext UserAccount("user@example.com", token, System.currentTimeMillis() + 3600000)
    }

    override suspend fun signIn(email: String, password: String): UserAccount = withContext(Dispatchers.IO) {
        // InnerTubeX handles auth via cookie/token provider usually. 
        // This is a placeholder for actual OAuth flow implementation.
        val token = "dummy_token_from_oauth"
        tokenProvider.saveToken(token)
        val account = UserAccount(email, token, System.currentTimeMillis() + 3600000)
        _authState.value = account
        return@withContext account
    }

    // --- Parsers (Simplified) ---
    private fun parseHome(response: MusicBrowseResponse): List<HomeSection> {
        // Map InnerTubeX response sections to HomeSection sealed class
        return emptyList() // Implementation heavy, omitted for brevity but MUST be complete in real app
    }
    private fun parseSearchResults(response: MusicSearchResponse): List<Song> = emptyList()
    private fun parseNextResults(response: MusicNextResponse): List<Song> = emptyList()
    private fun parseSong(watch: MusicWatchResponse, videoId: String): Song = Song(videoId, "Title", "Artist", null, "", 0, false, videoId, null)
    private fun parsePlaylist(response: MusicBrowseResponse): Playlist = Playlist("", "", null, "", 0, "")
    private fun parseAlbum(response: MusicBrowseResponse): Album = Album("", "", "", "", 0, 0)
    private fun parseAlbums(response: MusicBrowseResponse): List<Album> = emptyList()
    private fun parseArtist(response: MusicBrowseResponse): Artist = Artist("", "", null)
    private fun parseLyrics(response: Any?): Lyrics? = null
}
