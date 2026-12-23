package com.roamies.freefall.service.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Push-to-talk SpeechRecognizer wrapper.
 *
 * Privacy:
 * - Never listens continuously or silently in the background.
 * - Never saves raw audio files.
 * - Releases the recognizer immediately on cancel, stop, or error.
 */
class SpeechInputManager(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit
) {

    private var recognizer: SpeechRecognizer? = null
    private val _state = MutableStateFlow<VoiceState>(VoiceState.Idle)
    val state: StateFlow<VoiceState> = _state.asStateFlow()

    fun hasMicrophonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun startListening(language: VoiceLanguage) {
        if (!hasMicrophonePermission()) {
            _state.value = VoiceState.Error(
                message = "Microphone permission is required for push-to-talk voice input.",
                isPermissionError = true
            )
            return
        }
        if (!isRecognitionAvailable()) {
            _state.value = VoiceState.Error(
                message = "Speech recognition service is not available on this device."
            )
            return
        }

        stopAndRelease()

        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = VoiceState.Listening()
            }

            override fun onBeginningOfSpeech() {
                _state.value = VoiceState.Listening()
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _state.value = VoiceState.Processing
            }

            override fun onError(error: Int) {
                val message = mapSpeechError(error)
                _state.value = VoiceState.Error(message)
                stopAndRelease(resetState = false)
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()

                if (text.isNotEmpty()) {
                    _state.value = VoiceState.Idle
                    onFinalTranscript(text)
                } else {
                    _state.value = VoiceState.Error("No speech detected. Please try again.")
                }
                stopAndRelease(resetState = false)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    _state.value = VoiceState.Listening(partialText = partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }

        recognizer = sr
        _state.value = VoiceState.Listening()
        sr.startListening(intent)
    }

    fun stopAndRelease(resetState: Boolean = true) {
        try {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
            // Safe cleanup when service already disconnected.
        } finally {
            recognizer = null
            if (resetState) {
                _state.value = VoiceState.Idle
            }
        }
    }

    fun clearError() {
        if (_state.value is VoiceState.Error) {
            _state.value = VoiceState.Idle
        }
    }

    private fun mapSpeechError(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
        SpeechRecognizer.ERROR_CLIENT -> "Voice capture cancelled."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission denied."
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during speech recognition."
        SpeechRecognizer.ERROR_NO_MATCH -> "Could not recognize speech. Try speaking closer to the mic."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Wait a moment and retry."
        SpeechRecognizer.ERROR_SERVER -> "Speech service error."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard. Tap the mic to try again."
        else -> "Speech recognition error ($error)."
    }
}
