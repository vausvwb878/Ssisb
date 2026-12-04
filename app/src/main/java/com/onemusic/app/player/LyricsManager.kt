package com.onemusic.app.player

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LyricsManager {

    data class LyricLine(val startMs: Long, val endMs: Long, val text: String)

    fun parseLrc(lrc: String): List<LyricLine> {
        val lines = mutableListOf<LyricLine>()
        val lineRegex = Regex("\\[(\\d+):(\\d+)(?:\\.(\\d+))?\\](.*)")
        lrc.lines().forEach { line ->
            val matchResult = lineRegex.find(line) ?: return@forEach
            val minutes = matchResult.groupValues[1].toInt()
            val seconds = matchResult.groupValues[2].toInt()
            val millis = matchResult.groupValues[3].orEmpty().toIntOrNull() ?: 0
            val text = matchResult.groupValues[4]
            val startMs = ((minutes * 60L + seconds) * 1000) + millis
            lines.add(LyricLine(startMs, startMs + 5000, text))
        }
        return lines.sortedBy { it.startMs }
    }

    fun getCurrentLine(lines: List<LyricLine>, currentMs: Long): LyricLine? {
        return lines.lastOrNull { it.startMs <= currentMs }
    }

    suspend fun fetchLyrics(videoId: String): String? = withContext(Dispatchers.IO) {
        // Placeholder: integrate with lyrics provider
        null
    }
}
