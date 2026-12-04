package com.onemusic.app.data.local

import android.content.Context
import com.onemusic.app.data.remote.SearchResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class RustDatabase(context: Context) {

    private val dbPath = context.databasePath("onemusic.db").absolutePath
    private val native = RustNativeBridge()

    init {
        native.initDatabase(dbPath)
    }

    fun saveHistory(item: SearchResult) {
        native.saveHistory(item.id, item.title, item.artist, item.thumbnail, item.durationMs)
    }

    fun getHistory(): List<SearchResult> {
        return native.getHistory(dbPath).map { row ->
            SearchResult(row[0], row[1], row[2], row[3], row[4].toLong())
        }
    }

    fun clearHistory() {
        native.clearHistory(dbPath)
    }

    fun saveFavorite(trackId: String, title: String, artist: String, thumbnail: String) {
        native.saveFavorite(dbPath, trackId, title, artist, thumbnail)
    }

    fun removeFavorite(trackId: String) {
        native.removeFavorite(dbPath, trackId)
    }

    fun getFavorites(): List<SearchResult> {
        return native.getFavorites(dbPath).map { row ->
            SearchResult(row[0], row[1], row[2], row[3], 0)
        }
    }

    fun isFavorite(trackId: String): Boolean {
        return native.isFavorite(dbPath, trackId)
    }

    fun fuzzySearchOffline(query: String): List<SearchResult> {
        return native.fuzzySearch(dbPath, query).map { row ->
            SearchResult(row[0], row[1], row[2], row[3], row[4].toLong())
        }
    }

    fun observeHistory(): Flow<List<SearchResult>> = flow {
        while (true) {
            emit(getHistory())
            delay(2_000)
        }
    }

    private suspend fun delay(ms: Long) = kotlinx.coroutines.delay(ms)
}
