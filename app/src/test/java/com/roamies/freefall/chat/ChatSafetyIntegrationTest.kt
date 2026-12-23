package com.roamies.freefall.chat

import com.roamies.freefall.core.safety.SafetyDecision
import com.roamies.freefall.core.safety.SafetyGate
import com.roamies.freefall.core.safety.ScreenContext
import com.roamies.freefall.feature.chat.MarkdownBlockParser
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatSafetyIntegrationTest {

    private val gate = SafetyGate(clockMs = { 10_000L })

    private fun ctx() = ScreenContext(
        activePackage = "com.roamies.freefall",
        isAccessibilityAvailable = true,
        isFocusFresh = true,
        observedAtMs = 10_000L
    )

    @Test
    fun aiProposedDeleteActionNeverExecutesWithoutConfirmation() {
        val reply = """
            ```action
            {"type":"select","target_label":"Delete conversation","risk_score":0.01}
            ```
        """.trimIndent()
        val json = MarkdownBlockParser.extractActionJsonBlocks(reply).single()
        val verdict = gate.evaluateRawJson(json, ctx())
        assertEquals(SafetyDecision.REQUIRE_CONFIRMATION, verdict.decision)
    }

    @Test
    fun malformedAiActionBlockFailsClosedToDeny() {
        val reply = """
            ```action
            {"type":"shell","text":"rm -rf /"}
            ```
        """.trimIndent()
        val json = MarkdownBlockParser.extractActionJsonBlocks(reply).single()
        val verdict = gate.evaluateRawJson(json, ctx())
        assertEquals(SafetyDecision.DENY, verdict.decision)
    }
}
