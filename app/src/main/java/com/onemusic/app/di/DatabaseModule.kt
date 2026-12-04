package com.onemusic.app.di

import com.onemusic.app.data.local.RustDatabase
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
    fun provideRustDatabase(context: android.content.Context): RustDatabase {
        return RustDatabase(context)
    }
}
