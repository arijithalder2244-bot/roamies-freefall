package com.roamies.freefall.service.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Android TextToSpeech wrapper supporting English, Hindi, and Bengali with
 * automatic fallback when a language pack is not installed on the device.
 */
class TextToSpeechManager(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availability = MutableStateFlow(
        TtsAvailability(
            requestedLanguage = VoiceLanguage.ENGLISH,
            activeLanguage = VoiceLanguage.ENGLISH,
            isFallback = false
        )
    )
    val availability: StateFlow<TtsAvailability> = _availability.asStateFlow()

    init {
        tts = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }
            })
            applyLanguage(VoiceLanguage.ENGLISH)
        } else {
            isInitialized = false
            _availability.value = TtsAvailability(
                requestedLanguage = VoiceLanguage.ENGLISH,
                activeLanguage = VoiceLanguage.ENGLISH,
                isFallback = true,
                message = "Text-to-Speech engine could not be initialized on this device."
            )
        }
    }

    fun applyLanguage(language: VoiceLanguage): TtsAvailability {
        val engine = tts
        if (!isInitialized || engine == null) {
            val pending = TtsAvailability(
                requestedLanguage = language,
                activeLanguage = VoiceLanguage.ENGLISH,
                isFallback = language != VoiceLanguage.ENGLISH,
                message = "TTS engine is still initializing."
            )
            _availability.value = pending
            return pending
        }

        val check = engine.isLanguageAvailable(language.locale)
        val result = if (check >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = language.locale
            TtsAvailability(
                requestedLanguage = language,
                activeLanguage = language,
                isFallback = false
            )
        } else {
            engine.language = VoiceLanguage.ENGLISH.locale
            TtsAvailability(
                requestedLanguage = language,
                activeLanguage = VoiceLanguage.ENGLISH,
                isFallback = true,
                message = "${language.displayName} voice pack is unavailable on this device. Falling back to English."
            )
        }
        _availability.value = result
        return result
    }

    fun speak(text: String, language: VoiceLanguage, speechRate: Float) {
        val engine = tts
        if (!isInitialized || engine == null) return

        val safeText = VoiceSpeechSanitizer.sanitizeForSpeech(text)
        if (safeText.isBlank()) return

        applyLanguage(language)
        engine.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
        val utteranceId = UUID.randomUUID().toString()
        engine.speak(safeText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        _isSpeaking.value = true
    }

    fun stop() {
        try {
            tts?.stop()
        } finally {
            _isSpeaking.value = false
        }
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } finally {
            tts = null
            isInitialized = false
        }
    }
}
