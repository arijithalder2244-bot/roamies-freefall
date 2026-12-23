package com.roamies.freefall.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Android Keystore-backed credential vault for API keys and MCP tokens.
 *
 * Uses AES256-SIV for key encryption and AES256-GCM for value encryption.
 * Raw secrets are never written to Room, DataStore, or diagnostic logs.
 */
class SecureCredentialVault(context: Context) {

    private val encryptedPrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context.applicationContext,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveApiKey(providerId: String, apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            removeApiKey(providerId)
            return
        }
        encryptedPrefs.edit().putString(keyForProvider(providerId), trimmed).apply()
    }

    fun getApiKey(providerId: String): String? {
        return encryptedPrefs.getString(keyForProvider(providerId), null)
    }

    fun hasApiKey(providerId: String): Boolean {
        return !getApiKey(providerId).isNullOrBlank()
    }

    fun removeApiKey(providerId: String) {
        encryptedPrefs.edit().remove(keyForProvider(providerId)).apply()
    }

    fun clearAll() {
        encryptedPrefs.edit().clear().apply()
    }

    private fun keyForProvider(providerId: String): String =
        "api_key_${providerId.lowercase().trim()}"

    companion object {
        private const val PREFS_FILE_NAME = "roamies_secure_vault"

        /**
         * Redacts a secret string for safe UI preview or diagnostics output.
         */
        fun maskSecret(secret: String?): String {
            if (secret.isNullOrBlank()) return "Not configured"
            return if (secret.length <= 8) "••••••••" else "••••${secret.takeLast(4)}"
        }
    }
}
