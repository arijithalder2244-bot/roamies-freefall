package com.roamies.freefall.safety

import com.roamies.freefall.core.safety.ActionType
import com.roamies.freefall.core.safety.SafetyConstants
import com.roamies.freefall.core.safety.StructuredActionValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests mirroring Freefall's `test_decide_malformed.py`:
 * strict rejection of malformed, incomplete, unknown, or out-of-range JSON.
 */
class StructuredActionValidatorTest {

    private val validator = StructuredActionValidator()

    @Test
    fun rejectsMalformedAndUnknownFields() {
        val badPayloads = listOf(
            "",
            "   ",
            "{not-json",
            """{"type":"shell","text":"ls"}""",
            """{"type":"select","unknown_field":123}""",
            """{"type":"select","risk_score":1.5}""",
            """{"type":"select","risk_score":-0.1}""",
            """{"type":"select","x":0.5}""",
            """{"type":"select","x":1.2,"y":0.5}""",
            """{"type":"type","text":""}""",
            """{"type":"navigate","uri":"javascript:alert(1)"}""",
            """{"type":"navigate","uri":"http://insecure.example"}"""
        )
        for (raw in badPayloads) {
            val result = validator.parseAndValidate(raw)
            assertTrue("Expected Invalid for $raw", result is StructuredActionValidator.ValidationResult.Invalid)
        }
    }

    @Test
    fun rejectsOversizedTextPayload() {
        val huge = "a".repeat(SafetyConstants.MAX_ACTION_TEXT_LENGTH + 1)
        val raw = """{"type":"explain","text":"$huge"}"""
        val result = validator.parseAndValidate(raw)
        assertTrue(result is StructuredActionValidator.ValidationResult.Invalid)
    }

    @Test
    fun acceptsValidStructuredAction() {
        val raw = """{"type":"select","target_label":"Report 01","x":0.42,"y":0.65,"risk_score":0.12}"""
        val result = validator.parseAndValidate(raw)
        assertTrue(result is StructuredActionValidator.ValidationResult.Valid)
        val action = (result as StructuredActionValidator.ValidationResult.Valid).action
        assertEquals(ActionType.SELECT, action.type)
        assertEquals("Report 01", action.targetLabel)
        assertEquals(0.42, action.x!!, 0.0001)
    }

    @Test
    fun acceptsValidHttpsNavigateAction() {
        val raw = """{"type":"navigate","uri":"https://example.com/docs","reason":"Open docs"}"""
        val result = validator.parseAndValidate(raw)
        assertTrue(result is StructuredActionValidator.ValidationResult.Valid)
    }
}
