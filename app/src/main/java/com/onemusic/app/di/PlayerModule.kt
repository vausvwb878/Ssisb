package com.onemusic.app.di

import com.onemusic.app.player.AudioExtractor
import com.onemusic.app.player.DownloadManager
import com.onemusic.app.player.EqualizerManager
import com.onemusic.app.player.LyricsManager
import com.onemusic.app.player.PlayerManager
import com.onemusic.app.player.SleepTimer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PlayerModule {

    @Provides
    @Singleton
    fun provideAudioExtractor(): AudioExtractor {
        return AudioExtractor()
    }

    @Provides
    @Singleton
    fun provideLyricsManager(): LyricsManager {
        return LyricsManager()
    }

    @Provides
    @Singleton
    fun provideEqualizerManager(): EqualizerManager {
        return EqualizerManager()
    }

    @Provides
    @Singleton
    fun provideSleepTimer(): SleepTimer {
        return SleepTimer()
    }

    @Provides
    @Singleton
    fun provideDownloadManager(): DownloadManager {
        return DownloadManager()
    }

    @Provides
    @Singleton
    fun providePlayerManager(
        audioExtractor: AudioExtractor,
        lyricsManager: LyricsManager,
        equalizerManager: EqualizerManager,
        sleepTimer: SleepTimer,
        downloadManager: DownloadManager
    ): PlayerManager {
        return PlayerManager(
            audioExtractor,
            lyricsManager,
            equalizerManager,
            sleepTimer,
            downloadManager
        )
    }
}
