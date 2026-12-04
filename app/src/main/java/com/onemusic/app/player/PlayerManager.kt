package com.onemusic.app.player

import com.onemusic.app.data.remote.InnerTubeClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class PlayerManager(
    private val audioExtractor: AudioExtractor,
    private val lyricsManager: LyricsManager,
    private val equalizerManager: EqualizerManager,
    private val sleepTimer: SleepTimer,
    private val downloadManager: DownloadManager
) {

    private var currentVideoId: String? = null
    private var currentQuality: InnerTubeClient.AudioQuality = InnerTubeClient.AudioQuality.HIGH
    private var isPlaying = false
    private var positionMs = 0L

    fun load(videoId: String, quality: InnerTubeClient.AudioQuality) {
        currentVideoId = videoId
        currentQuality = quality
        positionMs = 0
    }

    fun play() {
        isPlaying = true
        audioExtractor.requestFocus()
    }

    fun pause() {
        isPlaying = false
        audioExtractor.abandonFocus()
    }

    fun seek(ms: Long) {
        positionMs = ms
    }

    fun getPositionMs(): Long = positionMs

    fun toggleSleepTimer(minutes: Long) {
        if (sleepTimer.isRunning()) {
            sleepTimer.stop()
        } else {
            sleepTimer.start(minutes)
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        equalizerManager.enable(enabled)
    }
}
