package com.roamies.freefall.settings

import com.roamies.freefall.feature.settings.DiagnosticsRedactor
import com.roamies.freefall.feature.settings.DiagnosticsSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsRedactorTest {

    @Test
    fun redactsKeysTokensPasswordsAndEmails() {
        val raw = "key=sk-1234567890abcdef email=alice@example.com password=mysecret Bearer abcdefgh12345678"
        val clean = DiagnosticsRedactor.redactText(raw)
        assertFalse(clean.contains("sk-1234567890abcdef"))
        assertFalse(clean.contains("alice@example.com"))
        assertFalse(clean.contains("mysecret"))
        assertFalse(clean.contains("abcdefgh12345678"))
        assertTrue(clean.contains("[REDACTED_KEY]"))
        assertTrue(clean.contains("[REDACTED_EMAIL]"))
    }

    @Test
    fun previewContainsStatusWithoutLeakingSecrets() {
        val snapshot = DiagnosticsSnapshot(
            appVersion = "0.1.0-alpha",
            packageName = "com.roamies.freefall",
            androidSdk = 35,
            activeProviderId = "gemini",
            activeProviderType = "gemini",
            hasActiveApiKey = true,
            voiceLanguageTag = "bn-IN",
            notificationsGranted = true,
            speechRecognitionAvailable = true,
            savedMemoryCount = 4,
            recentTaskStatuses = listOf("safety_check:DENIED", "skill:DONE")
        )
        val preview = DiagnosticsRedactor.formatPreview(snapshot)
        assertTrue(preview.contains("0.1.0-alpha"))
        assertTrue(preview.contains("bn-IN"))
        assertTrue(preview.contains("yes (Keystore)"))
        assertTrue(preview.contains("safety_check:DENIED"))
    }
}
