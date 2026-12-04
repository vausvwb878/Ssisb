// filepath: app/src/main/java/com/onemusic/app/rust/RustBridge.kt
package com.onemusic.app.rust

object RustBridge {
    init {
        System.loadLibrary("onemusic_rust")
    }

    external fun rustInitDb(dbPath: String): Int
    external fun rustInsertSong(dbPath: String, title: String, artist: String, album: String?, durationMs: Long, path: String): Int
    external fun rustQuerySongs(dbPath: String, query: String): String
    external fun rustParseLrc(lrcText: String): String
    external fun rustEqualizerApply(band: Int, gain: Int): Int
}
