// filepath: app/src/main/java/com/onemusic/app/di/MediaModule.kt
package com.onemusic.app.di

import android.content.Context
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionToken
import com.onemusic.app.player.PlayerService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MediaModule {

    @Provides
    @Singleton
    fun provideMediaController(context: Context): MediaController {
        val sessionToken = SessionToken(context, PlayerService::class.java)
        return MediaController.Builder(context, sessionToken).build()
    }
}
