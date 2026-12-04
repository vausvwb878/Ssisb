package com.onemusic.app.di

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.onemusic.app.data.local.RustDatabase
import com.onemusic.app.data.remote.InnerTubeClient
import com.onemusic.app.domain.repository.MusicRepository
import com.onemusic.app.domain.repository.MusicRepositoryImpl
import com.onemusic.app.domain.repository.PlaylistRepository
import com.onemusic.app.domain.repository.PlaylistRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideContext(@ApplicationContext context: Context): Context = context

    @Provides
    @Singleton
    fun provideEncryptedPrefs(@ApplicationContext context: Context): androidx.security.crypto.EncryptedSharedPreferences {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        return EncryptedSharedPreferences.create(
            "onemusic_secure_prefs",
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    @Provides
    @Singleton
    fun provideRustDatabase(@ApplicationContext context: Context): RustDatabase {
        return RustDatabase(context)
    }

    @Provides
    @Singleton
    fun provideMusicRepository(
        innerTube: InnerTubeClient,
        rustDb: RustDatabase,
        prefs: androidx.security.crypto.EncryptedSharedPreferences
    ): MusicRepository {
        return MusicRepositoryImpl(innerTube, rustDb, prefs)
    }

    @Provides
    @Singleton
    fun providePlaylistRepository(
        rustDb: RustDatabase
    ): PlaylistRepository {
        return PlaylistRepositoryImpl(rustDb)
    }
}
