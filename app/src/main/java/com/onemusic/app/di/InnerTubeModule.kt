// filepath: app/src/main/java/com/onemusic/app/di/InnerTubeModule.kt
package com.onemusic.app.di

import com.github.metrolist.innertubex.InnerTube
import com.github.metrolist.innertubex.client.HttpClient
import com.github.metrolist.innertubex.client.okhttp.OkHttp
import com.github.metrolist.innertubex.config.RemotePlayerConfigStore
import com.github.metrolist.innertubex.extractor.InnerTubeExtractor
import com.github.metrolist.innertubex.extractor.cipher.YouTubeCipherService
import com.github.metrolist.innertubex.logger.InnerTubeLogger
import com.github.metrolist.innertubex.token.TokenProvider
import com.google.dagger.hilt.InstallIn
import com.google.dagger.hilt.components.SingletonComponent
import dagger.Module
import dagger.Provides
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object InnerTubeModule {

    // Custom Implementations (No logging of sensitive data)
    private class SilentLogger : InnerTubeLogger {
        override fun log(tag: String, message: String) {
            // Only log non-sensitive tags
            if (!tag.contains("stream", true) && !tag.contains("token", true) && !tag.contains("session", true)) {
                android.util.Log.d("InnerTubeX", "[$tag] $message")
            }
        }
    }

    private class FixedTokenProvider(private val sessionToken: String?) : TokenProvider {
        override fun getToken(): String = sessionToken ?: ""
        override fun invalidate() { /* Handle refresh logic if needed */ }
    }

    private class DefaultClientFallbackStrategy : com.github.metrolist.innertubex.client.ClientFallbackStrategy {
        override fun getFallbackClients() = listOf(OkHttp::class.java) // Only OkHttp
    }

    @Provides
    @Singleton
    fun provideInnerTube(okHttpClient: OkHttpClient): InnerTube {
        val httpClient = HttpClient(OkHttp(okHttpClient))
        return InnerTube(
            httpClient = httpClient,
            logger = SilentLogger(),
            tokenProvider = FixedTokenProvider(null), // Set later after login
            clientFallbackStrategy = DefaultClientFallbackStrategy()
        )
    }

    @Provides
    @Singleton
    fun provideExtractor(innerTube: InnerTube): InnerTubeExtractor {
        return InnerTubeExtractor(
            innerTube = innerTube,
            cipherService = YouTubeCipherService(),
            playerConfigStore = RemotePlayerConfigStore(innerTube)
        )
    }
}
