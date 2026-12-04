package com.onemusic.app.player

import android.media.AudioEffect
import android.media.Equalizer
import android.content.Context

class EqualizerManager(private val context: Context, private val audioSessionId: Int) {

    private var equalizer: Equalizer? = null

    fun enable(enabled: Boolean) {
        if (equalizer == null) {
            equalizer = Equalizer(0, audioSessionId)
        }
        equalizer?.enabled = enabled
    }

    fun setBandLevel(band: Short, level: Short) {
        equalizer?.let { eq ->
            eq.setBandLevel(band, level)
        }
    }

    fun getBandLevel(band: Short): Short {
        return equalizer?.getBandLevel(band) ?: 0
    }

    fun release() {
        equalizer?.release()
        equalizer = null
    }
}
