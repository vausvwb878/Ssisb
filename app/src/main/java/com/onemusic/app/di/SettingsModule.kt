// filepath: app/src/main/java/com/onemusic/app/di/SettingsModule.kt
package com.onemusic.app.di

import android.content.Context
import androidx.datastore.preferences.PreferencesDataStore
import androidx.datastore.preferences.preferencesDataStore
import com.google.dagger.hilt.InstallIn
import com.google.dagger.hilt.components.SingletonComponent
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SettingsModule {

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): PreferencesDataStore {
        return context.preferencesDataStore("settings")
    }
}
