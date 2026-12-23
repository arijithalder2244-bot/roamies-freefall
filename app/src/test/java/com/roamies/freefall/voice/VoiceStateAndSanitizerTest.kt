package com.roamies.freefall.voice

import com.roamies.freefall.service.voice.VoiceLanguage
import com.roamies.freefall.service.voice.VoiceSpeechSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceStateAndSanitizerTest {

    @Test
    fun sanitizerRedactsSecretsAndStripsCodeBlocks() {
        val raw = """
            Here is your answer: sk-abcdefghijklmnop12345 and password=secretpass
            ```kotlin
            val x = 1
            ```
            Done.
        """.trimIndent()

        val spoken = VoiceSpeechSanitizer.sanitizeForSpeech(raw)
        assertFalse(spoken.contains("sk-abcdefghijklmnop12345"))
        assertFalse(spoken.contains("secretpass"))
        assertTrue(spoken.contains("[redacted secret]"))
        assertTrue(spoken.contains("Code block omitted"))
    }

    @Test
    fun voiceLanguageLookupSupportsEnglishHindiBengaliAndFallsBack() {
        assertEquals(VoiceLanguage.ENGLISH, VoiceLanguage.fromTag("en-US"))
        assertEquals(VoiceLanguage.HINDI, VoiceLanguage.fromTag("hi-IN"))
        assertEquals(VoiceLanguage.BENGALI, VoiceLanguage.fromTag("bn-IN"))
        assertEquals(VoiceLanguage.ENGLISH, VoiceLanguage.fromTag("unknown-lang"))
        assertEquals(VoiceLanguage.ENGLISH, VoiceLanguage.fromTag(null))
    }
}
