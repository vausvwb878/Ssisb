// filepath: app/src/main/java/com/onemusic/app/player/MusicService.kt
package com.onemusic.app.player

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.media3.session.MediaSessionService
import javax.inject.Inject
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MusicService : MediaSessionService() {
    @Inject lateinit var playerManager: AudioPlayerManager

    override fun onBind(intent: Intent): IBinder? = super.onBind(intent)
}
