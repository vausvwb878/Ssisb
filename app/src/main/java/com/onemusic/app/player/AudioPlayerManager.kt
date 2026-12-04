// filepath: app/src/main/java/com/onemusic/app/player/AudioPlayerManager.kt
package com.onemusic.app.player

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.onemusic.app.model.Song
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioPlayerManager @Inject constructor(private val context: Context, private val player: ExoPlayer) {

    fun loadSong(song: Song) {
        player.setMediaItem(song.toMediaItem())
        player.prepare()
        player.play()
    }

    fun play() = player.play()
    fun pause() = player.pause()
    fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    fun release() = player.release()
}
