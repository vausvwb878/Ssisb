package com.onemusic.app.player

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaController
import androidx.media3.session.CommandButton
import androidx.media3.session.CommandMenu
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaController
import androidx.media3.session.CommandButton
import androidx.media3.session.CommandMenu
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaController
import androidx.media3.session.CommandButton
import androidx.media3.session.CommandMenu
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaController
import androidx.media3.session.CommandButton
import androidx.media3.session.CommandMenu
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaController
import androidx.media3.session.CommandButton
import androidx.media3.session.CommandMenu
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaController
import androidx.media3.session.CommandButton
import androidx.media3.session.CommandMenu
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaController
import androidx.media3.session.CommandButton
import androidx.media3.session.CommandMenu
import com.onemusic.app.ui.MainActivity
import com.onemusic.app.data.remote.InnerTubeClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MusicService : MediaSessionService() {

    private lateinit var playerManager: PlayerManager
    private lateinit var innerTube: InnerTubeClient

    override fun onCreate() {
        super.onCreate()
        playerManager = PlayerManager(
            AudioExtractor(this),
            LyricsManager(),
            EqualizerManager(this, 0),
            SleepTimer(),
            DownloadManager(this)
        )
        innerTube = com.onemusic.app.di.NetworkModule.provideInnerTubeClient(
            com.squareup.okhttp3.OkHttpClient()
        )
    }

    override fun onGetSession(controllerSessionId: String): MediaSession? {
        return buildMediaSession(controllerSessionId)
    }

    private fun buildMediaSession(sessionId: String): MediaSession {
        val config = MediaSession.Config.Builder(context, sessionId).build()
        val session = MediaSession.Builder(context, config).build()
        session.addLibraryNode(MediaLibrarySession.LibraryNode.Builder().build())
        session.callback = object : MediaSession.Callback() {
            override fun onPlay() {
                playerManager.play()
            }
            override fun onPause() {
                playerManager.pause()
            }
            override fun onSeekTo(positionMs: Long) {
                playerManager.seek(positionMs)
            }
        }
        return session
    }
}
