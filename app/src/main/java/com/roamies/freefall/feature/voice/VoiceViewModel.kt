package com.roamies.freefall.feature.voice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roamies.freefall.RoamiesApp
import com.roamies.freefall.service.voice.SpeechInputManager
import com.roamies.freefall.service.voice.TtsAvailability
import com.roamies.freefall.service.voice.VoiceLanguage
import com.roamies.freefall.service.voice.VoiceState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VoiceUiState(
    val language: VoiceLanguage = VoiceLanguage.ENGLISH,
    val speechRate: Float = 1.0f,
    val voiceOutputEnabled: Boolean = false,
    val voiceState: VoiceState = VoiceState.Idle,
    val isSpeaking: Boolean = false,
    val lastTranscript: String = "",
    val ttsAvailability: TtsAvailability = TtsAvailability(
        requestedLanguage = VoiceLanguage.ENGLISH,
        activeLanguage = VoiceLanguage.ENGLISH,
        isFallback = false
    )
)

class VoiceViewModel : ViewModel() {

    private val app = RoamiesApp.instance
    private val container = app.container
    private val ttsManager = container.textToSpeechManager

    private val _uiState = MutableStateFlow(VoiceUiState())
    val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

    private val speechInputManager = SpeechInputManager(
        context = app,
        onFinalTranscript = { text ->
            _uiState.update { it.copy(lastTranscript = text) }
        }
    )

    init {
        viewModelScope.launch {
            container.preferencesManager.preferences.collect { prefs ->
                val lang = VoiceLanguage.fromTag(prefs.voiceLanguageTag)
                _uiState.update {
                    it.copy(
                        language = lang,
                        speechRate = prefs.speechRate,
                        voiceOutputEnabled = prefs.voiceOutputEnabled
                    )
                }
            }
        }
        viewModelScope.launch {
            speechInputManager.state.collect { state ->
                _uiState.update { it.copy(voiceState = state) }
            }
        }
        viewModelScope.launch {
            ttsManager.isSpeaking.collect { speaking ->
                _uiState.update { it.copy(isSpeaking = speaking) }
            }
        }
        viewModelScope.launch {
            ttsManager.availability.collect { avail ->
                _uiState.update { it.copy(ttsAvailability = avail) }
            }
        }
    }

    fun hasMicrophonePermission(): Boolean = speechInputManager.hasMicrophonePermission()

    fun startListening() {
        stopSpeaking()
        _uiState.update { it.copy(lastTranscript = "") }
        speechInputManager.startListening(_uiState.value.language)
    }

    fun stopListening() {
        speechInputManager.stopAndRelease()
    }

    fun consumeTranscript(): String {
        val text = _uiState.value.lastTranscript
        _uiState.update { it.copy(lastTranscript = "") }
        return text
    }

    fun selectLanguage(language: VoiceLanguage) {
        viewModelScope.launch {
            container.preferencesManager.setVoiceLanguageTag(language.tag)
            ttsManager.applyLanguage(language)
        }
    }

    fun onSpeechRateChanged(rate: Float) {
        viewModelScope.launch {
            container.preferencesManager.setSpeechRate(rate)
        }
    }

    fun setVoiceOutputEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesManager.setVoiceOutputEnabled(enabled)
            if (!enabled) stopSpeaking()
        }
    }

    fun speak(text: String) {
        ttsManager.speak(
            text = text,
            language = _uiState.value.language,
            speechRate = _uiState.value.speechRate
        )
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun clearError() {
        speechInputManager.clearError()
    }

    override fun onCleared() {
        speechInputManager.stopAndRelease()
        super.onCleared()
    }
}
