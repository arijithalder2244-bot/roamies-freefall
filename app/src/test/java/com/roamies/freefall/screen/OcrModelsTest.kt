package com.roamies.freefall.screen

import com.roamies.freefall.feature.screen.OcrLine
import com.roamies.freefall.feature.screen.OcrResult
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OcrModelsTest {

    @Test
    fun detectsSensitiveHintsInOcrText() {
        val sensitive = OcrResult(
            lines = listOf(OcrLine("Enter your OTP 482910 to continue")),
            capturedAtMs = 1L,
            frameWidth = 720,
            frameHeight = 1280
        )
        assertTrue(sensitive.containsSensitiveHint())
    }

    @Test
    fun buildsReviewedPromptFromCleanOcrResult() {
        val clean = OcrResult(
            lines = listOf(OcrLine("Quarterly report"), OcrLine("Total: 42")),
            capturedAtMs = 1L,
            frameWidth = 720,
            frameHeight = 1280
        )
        assertFalse(clean.containsSensitiveHint())
        assertTrue(clean.buildChatPrompt().contains("Quarterly report"))
    }
}
