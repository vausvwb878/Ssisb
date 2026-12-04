package com.onemusic.app.di

import com.onemusic.app.data.remote.InnerTubeClient
import com.squareup.okhttp3.OkHttpClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.newSingleThreadContext

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(30_000, java.util.concurrent.TimeUnit.MILLISECONDS)
            .readTimeout(30_000, java.util.concurrent.TimeUnit.MILLISECONDS)
            .writeTimeout(30_000, java.util.concurrent.TimeUnit.MILLISECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideDispatcher(): CoroutineContext {
        val io = Dispatchers.IO
        val handler = CoroutineExceptionHandler { _, exception ->
            // Never log session or stream URLs here
            exception.printStackTrace()
        }
        return SupervisorJob() + io + handler
    }

    @Provides
    @Singleton
    fun provideInnerTubeClient(okHttp: OkHttpClient): InnerTubeClient {
        return InnerTubeClient(okHttp)
    }
}
