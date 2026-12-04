// filepath: app/src/main/java/com/onemusic/app/di/NetworkModule.kt
package com.onemusic.app.di

import com.onemusic.app.data.source.remote.TokenProvider
import com.onemusic.app.data.source.remote.TokenProviderImpl
import com.onemusic.app.data.source.remote.InnerTubeLogger
import com.onemusic.app.data.source.remote.InnerTubeLoggerImpl
import com.onemusic.app.data.source.remote.ClientFallbackStrategy
import com.onemusic.app.data.source.remote.ClientFallbackStrategyImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideTokenProvider(): TokenProvider = TokenProviderImpl()

    @Provides
    @Singleton
    fun provideLogger(): InnerTubeLogger = InnerTubeLoggerImpl()

    @Provides
    @Singleton
    fun provideFallbackStrategy(): ClientFallbackStrategy = ClientFallbackStrategyImpl()
}
