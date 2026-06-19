package com.example.ticnewsreader.data

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.SecureRandom

object SecureStorage {

    private const val PREFS_NAME = "secure_news_storage"
    private const val ROOM_KEY = "room_passphrase_b64"

    // Hardware-backed cryptography via Android Keystore.
    // Generates an AES256-GCM Master Key stored securely in the
    // Trusted Execution Environment (TEE), preventing unauthorized
    // extraction of the SQLite database passphrase.
    fun getOrCreateDatabasePassphrase(context: Context): ByteArray {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        val prefs = EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        val existing = prefs.getString(ROOM_KEY, null)
        if (existing != null) {
            return Base64.decode(existing, Base64.NO_WRAP)
        }

        val generated = ByteArray(32)
        SecureRandom().nextBytes(generated)
        prefs.edit()
            .putString(ROOM_KEY, Base64.encodeToString(generated, Base64.NO_WRAP))
            .apply()
        return generated
    }
}