// filepath: app/src/main/java/com/onemusic/app/player/PlayerService.kt
package com.onemusic.app.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DataSource
import androidx.media3.exoplayer.upstream.DefaultDataSourceFactory
import androidx.media3.exoplayer.upstream.DefaultHttpDataSource
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionCommandGroup
import androidx.media3.session.SessionResult
import androidx.media3.session.controller.MediaController
import com.google.common.util.concurrent.ListenableFuture
import com.onemusic.app.data.model.Song
import com.onemusic.app.data.repository.MusicRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class PlayerService : MediaSessionService(), AudioManager.OnAudioFocusChangeListener {

    @Inject lateinit var repository: MusicRepository
    @Inject lateinit var eqController: EqualizerController

    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var currentSong: Song? = null
    private var sleepTimerRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        initPlayer()
        initWakeLock()
        initAudioFocus()
        eqController.init(this)
    }

    private fun initPlayer() {
        exoPlayer = ExoPlayer.Builder(this).build().apply {
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    updateNotification()
                    if (state == Player.STATE_ENDED) playNext()
                }
                override fun onPlayerError(error: com.google.android.exoplayer2.PlaybackException) {
                    // Handle error, skip next
                    playNext()
                }
            })
        }
        mediaSession = MediaSession.Builder(this, exoPlayer!!)
            .setSessionCallback(object : MediaSession.Callback() {
                override fun onAddMediaItems(controller: MediaController, mediaItems: List<MediaItem>): ListenableFuture<SessionResult> {
                    return addToQueue(mediaItems)
                }
                override fun onSetMediaItems(controller: MediaController, mediaItems: List<MediaItem>, startIndex: Int, startPosition: Long): ListenableFuture<SessionResult> {
                    return setQueue(mediaItems, startIndex)
                }
                override fun onCustomCommand(session: MediaSession, controller: MediaController, command: SessionCommand, args: Bundle): ListenableFuture<SessionResult> {
                    return when (command.customAction) {
                        "skip_next" -> { playNext(); immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS)) }
                        "skip_prev" -> { playPrevious(); immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS)) }
                        "sleep_timer" -> { startSleepTimer(args.getInt("minutes")); immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS)) }
                        "eq_preset" -> { eqController.applyPreset(args.getString("preset")!!); immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS)) }
                        else -> super# OneMusic - Complete Project Files (Final Batch: Rust FFI, ViewModels, Navigation, App, Theme, Build Scripts)

Here are the **remaining critical files** to achieve a 100% buildable project. This batch focuses on the **Rust UniFFI Bridge**, **ViewModels**, **Navigation**, **Application Class**, **Theme**, and **Build Configuration**.

---

## 14. Rust Core Library (`rust/` module)

### `rust/Cargo.toml`
