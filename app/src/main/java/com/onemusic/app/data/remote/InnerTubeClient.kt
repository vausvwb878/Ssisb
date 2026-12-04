package com.onemusic.app.data.remote

import com.metrolistgroup.innertubex.InnerTube
import com.metrolistgroup.innertubex.extract.InnerTubeExtractor
import com.metrolistgroup.innertubex.cipher.YouTubeCipherService
import com.metrolistgroup.innertubex.player.RemotePlayerConfigStore
import com.squareup.okhttp3.OkHttpClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class InnerTubeClient private constructor(
    private val okHttp: OkHttpClient
) {

    private val innerTube = InnerTube(
        httpClient = com.metrolistgroup.innertubex.network.HttpClient(okHttp),
        logger = InnerTubeLogger(),
        clientFallbackStrategy = ClientFallbackStrategy()
    )

    private val extractor = InnerTubeExtractor()
    private val cipherService = YouTubeCipherService(okHttp)
    private val configStore = RemotePlayerConfigStore()

    suspend fun search(query: String): List<SearchResult> = flow {
        val results = innerTube.search(query)
        for (item in results) {
            emit(SearchResult(
                id = item.videoId,
                title = item.title,
                artist = item.artistName.orEmpty(),
                thumbnail = item.thumbnailUrl.orEmpty(),
                durationMs = item.durationMs
            ))
        }
    }.flowOn(Dispatchers.IO).first()

    suspend fun browseHome(): List<HomeItem> = flow {
        val items = innerTube.browseHome()
        for (item in items) {
            emit(HomeItem(
                id = item.id,
                title = item.title,
                type = item.type,
                thumbnail = item.thumbnailUrl.orEmpty()
            ))
        }
    }.flowOn(Dispatchers.IO).first()

    suspend fun getPlaylist(playlistId: String): PlaylistDetail = flow {
        val detail = innerTube.getPlaylist(playlistId)
        emit(PlaylistDetail(
            id = detail.id,
            title = detail.title,
            tracks = detail.tracks.map { t ->
                Track(
                    id = t.videoId,
                    title = t.title,
                    artist = t.artistName.orEmpty(),
                    thumbnail = t.thumbnailUrl.orEmpty(),
                    durationMs = t.durationMs
                )
            }
        ))
    }.flowOn(Dispatchers.IO).first()

    suspend fun resolveAudioUrl(videoId: String, quality: AudioQuality): String {
        // Extract stream URL without logging it
        val stream = extractor.extract(videoId, quality.toInternal())
        val ciphered = stream.cipheredUrl
        val decoded = cipherService.decrypt(ciphered, videoId)
        return configStore.applyConfig(decoded, quality)
    }

    enum class AudioQuality { LOW, MEDIUM, HIGH }

    private fun AudioQuality.toInternal(): com.metrolistgroup.innertubex.model.AudioQuality {
        return when (this) {
            AudioQuality.LOW -> com.metrolistgroup.innertubex.model.AudioQuality.LOW
            AudioQuality.MEDIUM -> com.metrolistgroup.innertubex.model.AudioQuality.MEDIUM
            AudioQuality.HIGH -> com.metrolistgroup.innertubex.model.AudioQuality.HIGH
        }
    }
}

data class SearchResult(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnail: String,
    val durationMs: Long
)

data class HomeItem(
    val id: String,
    val title: String,
    val type: String,
    val thumbnail: String
)

data class PlaylistDetail(
    val id: String,
    val title: String,
    val tracks: List<Track>
)

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnail: String,
    val durationMs: Long
)
