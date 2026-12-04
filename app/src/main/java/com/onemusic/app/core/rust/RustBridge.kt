// filepath: app/src/main/java/com/onemusic/app/core/rust/RustBridge.kt
package com.onemusic.app.core.rust

import android.content.Context
import com.onemusic.app.core.rust.onemusic.* // Generated UniFFI package
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

object RustBridge {
    private var _initialized = false
    private val dbInstance: Database by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { Database.new() }
    private val searchEngine: SearchEngine by lazy { SearchEngine.new(dbInstance) }
    private val downloadManager: DownloadManager by lazy { DownloadManager.new(dbInstance) }
    private val lyricsParser: LyricsParser by lazy { LyricsParser.new() }
    private val dspInstance: AudioDSP by lazy { AudioDSP.new(48000, 2) } // Default, updated on player start

    fun initialize(context: Context) {
        if (_initialized) return
        val dbPath = File(context.filesDir, "onemusic.db").absolutePath
        dbInstance.init(dbPath)
        onemusic.init_logging() // Init Rust logging
        _initialized = true
    }

    // --- Database Accessors ---
    val database: Database get() = dbInstance
    val search: SearchEngine get() = searchEngine
    val downloads: DownloadManager get() = downloadManager
    val lyrics: LyricsParser get() = lyricsParser
    val dsp: AudioDSP get() = dspInstance

    // --- High Level Helpers ---
    suspend fun upsertSong(song: Song) = withContext(Dispatchers.IO) { dbInstance.upsertSong(song) }
    suspend fun getSong(id: String): Song? = withContext(Dispatchers.IO) { dbInstance.getSong(id) }
    suspend fun searchSongs(query: String, limit: Int = 50): List<Song> = 
        withContext(Dispatchers.IO) { searchEngine.fuzzySearch(query, limit) }
    
    // Download Progress Flow
    private val _downloadProgress = MutableStateFlow<Map<String, DownloadTask>>(emptyMap())
    val downloadProgress: kotlinx.coroutines.flow.StateFlow<Map<String, DownloadTask>> = _downloadProgress

    fun startDownload(task: DownloadTask) {
        downloadManager.startDownload(task)
        // Poll for progress (UniFFI doesn't support async streams easily across FFI boundary without callbacks)
        CoroutineScope(Dispatchers.IO).launch {
            while (true) {
                val current = dbInstance.getDownload(task.id) ?: break
                _downloadProgress.update { it + (task.id to current) }
                if (current.status == DownloadStatus.Completed || current.status == DownloadStatus.Failed || current.status == DownloadStatus.Cancelled) break
                kotlinx.coroutines.delay(500)
            }
        }
    }
}
