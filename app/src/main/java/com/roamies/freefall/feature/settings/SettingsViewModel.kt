package com.roamies.freefall.feature.settings

import android.os.Build
import android.speech.SpeechRecognizer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roamies.freefall.BuildConfig
import com.roamies.freefall.RoamiesApp
import com.roamies.freefall.service.notification.ReminderNotificationHelper
import com.roamies.freefall.service.voice.VoiceLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel : ViewModel() {

    private val app = RoamiesApp.instance
    private val container = app.container
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            container.preferencesManager.preferences.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
        viewModelScope.launch {
            container.providerRepository.observeActive().collect { provider ->
                _uiState.update {
                    it.copy(
                        activeProviderName = provider?.displayName ?: "DemoProvider (Offline)",
                        activeProviderType = provider?.providerType ?: "demo"
                    )
                }
            }
        }
        viewModelScope.launch {
            container.memoryRepository.observeCount().collect { count ->
                _uiState.update { it.copy(savedMemoryCount = count) }
            }
        }
    }

    fun selectTab(tab: SettingsTab) {
        _uiState.update { it.copy(selectedTab = tab, statusMessage = null) }
        if (tab == SettingsTab.DIAGNOSTICS) {
            refreshDiagnostics()
        }
    }

    fun setVoiceLanguage(language: VoiceLanguage) {
        viewModelScope.launch {
            container.preferencesManager.setVoiceLanguageTag(language.tag)
            container.textToSpeechManager.applyLanguage(language)
        }
    }

    fun setVoiceOutputEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesManager.setVoiceOutputEnabled(enabled)
            if (!enabled) container.textToSpeechManager.stop()
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch {
            container.preferencesManager.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
        }
    }

    fun setCompanionLook(look: String) {
        if (look !in CompanionLooks.ALL) return
        viewModelScope.launch {
            container.preferencesManager.setCompanionLook(look)
        }
    }

    fun setRememberContextEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesManager.setRememberContextEnabled(enabled)
        }
    }

    fun setScreenCaptureOptIn(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesManager.setScreenCaptureOptIn(enabled)
        }
    }

    fun refreshDiagnostics() {
        viewModelScope.launch {
            val active = container.providerRepository.observeActive().first()
            val memoryCount = container.memoryRepository.observeCount().first()
            val runs = container.usageAndTaskRepository.observeRecentTaskRuns(limit = 15).first()
            val prefs = container.preferencesManager.preferences.first()
            val snapshot = DiagnosticsSnapshot(
                appVersion = BuildConfig.VERSION_NAME,
                packageName = app.packageName,
                androidSdk = Build.VERSION.SDK_INT,
                activeProviderId = active?.id ?: "demo",
                activeProviderType = active?.providerType ?: "demo",
                hasActiveApiKey = active != null && container.credentialVault.hasApiKey(active.id),
                voiceLanguageTag = prefs.voiceLanguageTag,
                notificationsGranted = ReminderNotificationHelper.hasPermission(app),
                speechRecognitionAvailable = SpeechRecognizer.isRecognitionAvailable(app),
                savedMemoryCount = memoryCount,
                recentTaskStatuses = runs.map { "${it.taskType}:${it.status}" }
            )
            _uiState.update {
                it.copy(diagnosticsPreview = DiagnosticsRedactor.formatPreview(snapshot))
            }
        }
    }

    fun requestResetAction(action: ResetConfirmationAction) {
        _uiState.update { it.copy(pendingResetAction = action) }
    }

    fun dismissResetDialog() {
        _uiState.update { it.copy(pendingResetAction = null) }
    }

    fun confirmResetAction() {
        val action = _uiState.value.pendingResetAction ?: return
        _uiState.update { it.copy(pendingResetAction = null) }

        viewModelScope.launch {
            when (action) {
                ResetConfirmationAction.CLEAR_CONVERSATIONS -> {
                    container.chatRepository.deleteAllConversations()
                    setStatus("Conversation history cleared. API keys preserved.")
                }
                ResetConfirmationAction.CLEAR_MEMORIES -> {
                    container.memoryRepository.forgetEverything()
                    setStatus("All approved memories deleted.")
                }
                ResetConfirmationAction.RESET_PREFERENCES -> {
                    container.preferencesManager.resetToDefaults()
                    setStatus("Preferences restored to defaults. API keys preserved.")
                }
                ResetConfirmationAction.CLEAR_CREDENTIALS -> {
                    container.credentialVault.clearAll()
                    setStatus("All API keys removed from Android Keystore.")
                }
                ResetConfirmationAction.FULL_LOCAL_RESET -> {
                    container.chatRepository.deleteAllConversations()
                    container.memoryRepository.forgetEverything()
                    container.preferencesManager.resetToDefaults()
                    setStatus("Local data reset complete. API keys preserved unless removed separately.")
                }
            }
        }
    }

    fun resetAppearanceOnly() {
        viewModelScope.launch {
            container.preferencesManager.setCompanionLook("roamie")
            setStatus("Appearance reset to default 'roamie' look.")
        }
    }

    private fun setStatus(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
