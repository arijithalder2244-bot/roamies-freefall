package com.roamies.freefall.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.roamiesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "roamies_preferences"
)

/**
 * Non-secret user preferences stored in Jetpack DataStore.
 * API keys and tokens MUST go through SecureCredentialVault instead.
 */
data class AppPreferences(
    val activeProviderId: String = "demo",
    val companionLook: String = "roamie",
    val voiceOutputEnabled: Boolean = false,
    val voiceLanguageTag: String = "en-US",
    val speechRate: Float = 1.0f,
    val safetyGateEnabled: Boolean = true,
    val screenCaptureOptIn: Boolean = false,
    val rememberContextEnabled: Boolean = true
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val ACTIVE_PROVIDER_ID = stringPreferencesKey("active_provider_id")
        val COMPANION_LOOK = stringPreferencesKey("companion_look")
        val VOICE_OUTPUT_ENABLED = booleanPreferencesKey("voice_output_enabled")
        val VOICE_LANGUAGE_TAG = stringPreferencesKey("voice_language_tag")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SAFETY_GATE_ENABLED = booleanPreferencesKey("safety_gate_enabled")
        val SCREEN_CAPTURE_OPT_IN = booleanPreferencesKey("screen_capture_opt_in")
        val REMEMBER_CONTEXT_ENABLED = booleanPreferencesKey("remember_context_enabled")
    }

    val preferences: Flow<AppPreferences> = context.roamiesDataStore.data.map { prefs ->
        AppPreferences(
            activeProviderId = prefs[Keys.ACTIVE_PROVIDER_ID] ?: "demo",
            companionLook = prefs[Keys.COMPANION_LOOK] ?: "roamie",
            voiceOutputEnabled = prefs[Keys.VOICE_OUTPUT_ENABLED] ?: false,
            voiceLanguageTag = prefs[Keys.VOICE_LANGUAGE_TAG] ?: "en-US",
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
            // SafetyGate defaults to ON and cannot be silently disabled by the AI.
            safetyGateEnabled = prefs[Keys.SAFETY_GATE_ENABLED] ?: true,
            screenCaptureOptIn = prefs[Keys.SCREEN_CAPTURE_OPT_IN] ?: false,
            rememberContextEnabled = prefs[Keys.REMEMBER_CONTEXT_ENABLED] ?: true
        )
    }

    suspend fun setActiveProviderId(providerId: String) {
        context.roamiesDataStore.edit { it[Keys.ACTIVE_PROVIDER_ID] = providerId }
    }

    suspend fun setCompanionLook(look: String) {
        context.roamiesDataStore.edit { it[Keys.COMPANION_LOOK] = look }
    }

    suspend fun setVoiceOutputEnabled(enabled: Boolean) {
        context.roamiesDataStore.edit { it[Keys.VOICE_OUTPUT_ENABLED] = enabled }
    }

    suspend fun setVoiceLanguageTag(tag: String) {
        context.roamiesDataStore.edit { it[Keys.VOICE_LANGUAGE_TAG] = tag }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.roamiesDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setScreenCaptureOptIn(enabled: Boolean) {
        context.roamiesDataStore.edit { it[Keys.SCREEN_CAPTURE_OPT_IN] = enabled }
    }

    suspend fun setRememberContextEnabled(enabled: Boolean) {
        context.roamiesDataStore.edit { it[Keys.REMEMBER_CONTEXT_ENABLED] = enabled }
    }

    suspend fun resetToDefaults() {
        context.roamiesDataStore.edit { it.clear() }
    }
}
