// filepath: app/src/main/java/com/onemusic/app/di/AppModule.kt
package com.onemusic.app.di

import android.content.Context
import com.google.android.exoplayer2.DefaultLoadControl
import com.google.android.exoplayer2.DefaultRenderersFactory
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.onemusic.app.data.local.DatabaseManager
import com.onemusic.app.data.local.PreferencesManager
import com.onemusic.app.data.repository.MusicRepository
import com.onemusic.app.data.repository.MusicRepositoryImpl
import com.onemusic.app.data.source.local.LocalDataSource
import com.onemusic.app.data.source.local.LocalDataSourceImpl
import com.onemusic.app.data.source.remote.InnerTubeClient
import com.onemusic.app.data.source.remote.InnerTubeClientImpl
import com.onemusic.app.data.source.remote.YtMusicApi
import com.onemusic.app.player.EqualizerController
import com.onemusic.app.player.EqualizerControllerImpl
import com.onemusic.app.player.PlayerService
import com.onemusic.app.rust.RustBridge
import com.onemusic.app.rust.RustBridgeImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideYtMusicApi(client: OkHttpClient): YtMusicApi {
        // InnerTubeX setup
        return InnerTubeClientImpl(client)
    }

    @Provides
    @Singleton
    fun provideInnerTubeClient(api: YtMusicApi): InnerTubeClient = api

    @Provides
    @Singleton
    fun provideRustBridge(context: Context): RustBridge {
        return RustBridgeImpl(context)
    }

    @Provides
    @Singleton
    fun provideLocalDataSource(rustBridge: RustBridge): LocalDataSource = LocalDataSourceImpl(rustBridge)

    @Provides
    @Singleton
    fun providePreferencesManager(context: Context): PreferencesManager = PreferencesManager(context)

    @Provides
    @Singleton
    fun provideDatabaseManager(rustBridge: RustBridge): DatabaseManager = DatabaseManager(rustBridge)

    @Provides
    @Singleton
    fun provideEqualizerController(): EqualizerController = EqualizerControllerImpl()

    @Provides
    @Singleton
    fun provideMusicRepository(
        remote: InnerTubeClient,
        local: LocalDataSource,
        prefs: PreferencesManager,
        db: DatabaseManager,
        eq: EqualizerController
    ): MusicRepository = MusicRepositoryImpl(remote, local, prefs, db, eq)

    // ExoPlayer instance for MediaController/Service communication if needed globally, 
    // but usually created inside PlayerService.
    @Provides
    @Singleton
    fun provideExoPlayer(context: Context): ExoPlayer {
        return ExoPlayer.Builder(context, DefaultRenderersFactory(context))
            .setTrackSelector(DefaultTrackSelector(context))
            .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(30000, 100000, 2000, 2000).createDefaultLoadControl())
            .build()
    }
}
