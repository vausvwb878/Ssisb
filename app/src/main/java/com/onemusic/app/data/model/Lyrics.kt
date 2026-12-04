// filepath: app/src/main/java/com/onemusic/app/data/model/Lyrics.kt
package com.onemusic.app.data.model

import com.onemusic.app.core.rust.onemusic.Lyrics as RustLyrics
import com.onemusic.app.core.rust.onemusic.LyricLine as RustLine
import kotlinx.serialization.Serializable

@Serializable
data class Lyrics(
    val songId: String,
    val lines: List<LyricLine>,
    val synced: Boolean
) {
    companion object {
        fun fromRust(rust: RustLyrics): Lyrics = Lyrics(
            songId = rust.songId,
            lines = rust.lines.map { LyricLine.fromRust(it) },
            synced = rust.synced
        )
    }
}

@Serializable
data class LyricLine(
    val timeMs: Long,
    val text: String,
    val translation: String? = null
) {
    companion object {
        fun fromRust(rust: RustLine): LyricLine = LyricLine(rust.timeMs, rust.text, rust.translation)
    }
}
