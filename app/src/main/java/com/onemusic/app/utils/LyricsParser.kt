// filepath: app/src/main/java/com/onemusic/app/utils/LyricsParser.kt
package com.onemusic.app.utils

import com.onemusic.app.repository.LrcLine
import com.onemusic.app.rust.RustBridge

object LyricsParser {
    fun parse(lrcText: String): List<LrcLine> {
        val json = RustBridge.rustParseLrc(lrcText)
        return try {
            val array = com.google.gson.JsonParser.parseString(json).asJsonArray
            array.map { obj ->
                LrcLine(obj.getAsJsonObject().get("t").getAsLong(), obj.getAsJsonObject().get("l").getAsString())
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
