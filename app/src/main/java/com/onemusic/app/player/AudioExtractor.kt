package com.onemusic.app.player

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.content.Context
import com.onemusic.app.data.remote.InnerTubeClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AudioExtractor(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null

    fun requestFocus() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setWillPauseWhenDucked(true)
                .build()
            audioManager.requestAudioFocus(focusRequest)
        } else {
            audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
    }

    fun abandonFocus() {
        if (focusRequest != null) {
            audioManager.abandonAudioFocus(focusRequest)
        } else {
            audioManager.abandonAudioFocus(null)
        }
    }

    suspend fun resolveStream(videoId: String, quality: InnerTubeClient.AudioQuality): String {
        return withContext(Dispatchers.IO) {
            // Delegate to InnerTubeClient injected elsewhere; kept here for audio focus scope
            throw IllegalStateException("Use InnerTubeClient.resolveAudioUrl")
        }
    }
}
