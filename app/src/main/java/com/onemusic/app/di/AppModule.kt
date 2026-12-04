// filepath: app/src/main/java/com/onemusic/app/di/AppModule.kt
package com.onemusic.app.di

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.github.metrolistgroup.innertubex.InnerTube
import com.github.metrolistgroup.innertubex.http.HttpClient
import com.github.metrolistgroup.innertubex.http.okhttp.OkHttpHttpClient
import com.onemusic.app.network.ClientFallbackStrategy
import com.onemusic.app.network.InnerTubeLogger
import com.onemusic.app.network.TokenProvider
import com.onemusic.app.repository.MusicRepository
import com.onemusic.app.repository.MusicRepositoryImpl
import com.onemusic.app.rust.RustBridge
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder().build()

    @Provides
    @Singleton
    fun provideHttpClient(okHttp: OkHttpClient): HttpClient = OkHttpHttpClient(okHttp)

    @Provides
    @Singleton
    fun provideTokenProvider(): TokenProvider = TokenProviderImpl()

    @Provides
    @Singleton
    fun provideLogger(): InnerTubeLogger = InnerTubeLoggerImpl()

    @Provides
    @Singleton
    fun provideFallbackStrategy(): ClientFallbackStrategy = ClientFallbackStrategyImpl()

    @Provides
    @Singleton
    fun provideInnerTube(
        @ApplicationContext context: Context,
        httpClient: HttpClient,
        tokenProvider: TokenProvider,
        logger: InnerTubeLogger,
        fallback: ClientFallbackStrategy
    ): InnerTube {
        return InnerTube.Builder(context)
            .httpClient(httpClient)
            .tokenProvider(tokenProvider)
            .logger(logger)
            .clientFallbackStrategy(fallback)
            .build()
    }

    @Provides
    @Singleton
    fun provideExoPlayer(@ApplicationContext context: Context): ExoPlayer {
        return ExoPlayer.Builder(context).build()
    }

    @Provides
    @Singleton
    fun provideMusicRepository(
        innerTube: InnerTube,
        player: ExoPlayer
    ): MusicRepository = MusicRepositoryImpl(innerTube, player)

    @Provides
    @Singleton
    fun provideRustBridge(): RustBridge = RustBridge
}
