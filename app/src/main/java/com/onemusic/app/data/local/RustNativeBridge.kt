package com.onemusic.app.data.local

class RustNativeBridge {

    external fun initDatabase(path: String)
    external fun saveHistory(id: String, title: String, artist: String, thumbnail: String, durationMs: Long)
    external fun getHistory(path: String): List<List<String>>
    external fun clearHistory(path: String)
    external fun saveFavorite(path: String, trackId: String, title: String, artist: String, thumbnail: String)
    external fun removeFavorite(path: String, trackId: String)
    external fun getFavorites(path: String): List<List<String>>
    external fun isFavorite(path: String, trackId: String): Boolean
    external fun fuzzySearch(path: String, query: String): List<List<String>>

    companion object {
        init {
            System.loadLibrary("onemusic_rust")
        }
    }
}
