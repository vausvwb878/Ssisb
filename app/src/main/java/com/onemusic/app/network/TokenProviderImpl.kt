// filepath: app/src/main/java/com/onemusic/app/network/TokenProviderImpl.kt
package com.onemusic.app.network

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenProviderImpl @Inject constructor(@ApplicationContext private val context: Context) : TokenProvider {

    private val prefs by lazy {
        EncryptedSharedPreferences.create(
            "onemusic_secure_prefs",
            MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SIV_KEY),
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    override fun getAccessToken(): String? = prefs.getString("ytm_access_token", null)

    override fun saveAccessToken(token: String) = prefs.edit().putString("ytm_access_token", token).apply()

    override fun clearSession() = prefs.edit().clear().apply()
}
