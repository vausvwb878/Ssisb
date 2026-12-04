package com.onemusic.app.data.remote

import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.security.MessageDigest

class TokenProvider private constructor(private val key: ByteArray) {

    companion object {
        @Volatile private var instance: TokenProvider? = null

        fun getInstance(seed: String): TokenProvider {
            return instance ?: synchronized(this) {
                instance ?: TokenProvider(seed.toByteArray(Charsets.UTF_8)).also { instance = it }
            }
        }
    }

    private init {
        // Derive a fixed 256-bit key from seed; never store raw tokens in logs
        val digest = MessageDigest.getInstance("SHA-256")
        key.copyInto(digest.digest(), 0, 0, key.size)
    }

    fun encrypt(plaintext: String): String {
        val iv = ByteArray(12)
        java.security.SecureRandom().nextBytes(iv)
        val spec = GCMParameterSpec(128, iv)
        val secretKey = SecretKeySpec(key, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, spec)
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val out = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, out, 0, iv.size)
        System.arraycopy(encrypted, 0, out, iv.size, encrypted.size)
        return android.util.Base64.encodeToString(out, android.util.Base64.NO_WRAP)
    }

    fun decrypt(ciphertext: String): String {
        val data = android.util.Base64.decode(ciphertext, android.util.Base64.NO_WRAP)
        val iv = data.copyOfRange(0, 12)
        val encrypted = data.copyOfRange(12, data.size)
        val spec = GCMParameterSpec(128, iv)
        val secretKey = SecretKeySpec(key, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
        val decrypted = cipher.doFinal(encrypted)
        return String(decrypted, Charsets.UTF_8)
    }
}
