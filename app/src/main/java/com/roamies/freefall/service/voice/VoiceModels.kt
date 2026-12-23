package com.roamies.freefall.service.voice

import java.util.Locale

enum class VoiceLanguage(
    val tag: String,
    val displayName: String,
    val locale: Locale
) {
    ENGLISH("en-US", "English", Locale("en", "US")),
    HINDI("hi-IN", "हिन्दी (Hindi)", Locale("hi", "IN")),
    BENGALI("bn-IN", "বাংলা (Bengali)", Locale("bn", "IN"));

    companion object {
        fun fromTag(tag: String?): VoiceLanguage =
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: ENGLISH
    }
}

sealed class VoiceState {
    data object Idle : VoiceState()
    data class Listening(val partialText: String = "") : VoiceState()
    data object Processing : VoiceState()
    data class Speaking(val utteranceId: String) : VoiceState()
    data class Error(val message: String, val isPermissionError: Boolean = false) : VoiceState()
}

data class TtsAvailability(
    val requestedLanguage: VoiceLanguage,
    val activeLanguage: VoiceLanguage,
    val isFallback: Boolean,
    val message: String? = null
)

/**
 * Ensures secrets, API keys, bearer tokens, and passwords are never spoken aloud
 * through TextToSpeech.
 */
object VoiceSpeechSanitizer {
    private val SECRET_PATTERNS = listOf(
        Regex("""sk-[a-zA-Z0-9_\-]{12,}"""),
        Regex("""AIza[0-9A-Za-z\-_]{16,}"""),
        Regex("""(?i)bearer\s+[a-zA-Z0-9._\-]{12,}"""),
        Regex("""(?i)(password|api[_-]?key|token)\s*[:=]\s*\S+""")
    )

    fun sanitizeForSpeech(text: String): String {
        var cleaned = text
        for (pattern in SECRET_PATTERNS) {
            cleaned = pattern.replace(cleaned, "[redacted secret]")
        }
        // Strip fenced code blocks and markdown syntax for cleaner spoken output.
        cleaned = cleaned.replace(Regex("```[\\s\\S]*?```"), " Code block omitted. ")
        cleaned = cleaned.replace(Regex("[#*_`|]"), " ")
        return cleaned.replace(Regex("\\s+"), " ").trim()
    }
}
