package com.aikeychat.app.data.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

object EncryptedPrefs {
    private const val PREFS_NAME = "aikeychat_encrypted_prefs"
    private var instance: EncryptedSharedPreferences? = null

    fun init(context: Context) {
        if (instance == null) {
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SCHEME)
            instance = EncryptedSharedPreferences.create(
                PREFS_NAME,
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }
    }

    fun getPreferences(): EncryptedSharedPreferences = instance!!

    fun putString(key: String, value: String?) {
        getPreferences().edit().putString(key, value).apply()
    }

    fun getString(key: String, default: String? = null): String? =
        getPreferences().getString(key, default)

    fun remove(key: String) {
        getPreferences().edit().remove(key).apply()
    }
}
