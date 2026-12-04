// filepath: app/src/main/java/com/onemusic/app/di/DatabaseModule.kt
package com.onemusic.app.di

import android.content.Context
import com.onemusic.app.core.rust.RustBridge
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideRustBridge(@Suppress("UNUSED_PARAMETER") context: Context): RustBridge {
        return RustBridge.apply { initialize(context) }
    }
}
