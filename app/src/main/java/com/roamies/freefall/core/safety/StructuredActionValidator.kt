package com.roamies.freefall.core.safety

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.net.URI

/**
 * Strictly validates raw JSON emitted by any AI planner before it can reach
 * SafetyGate. Malformed JSON, wrong types, unknown actions, out-of-range
 * coordinates/scores, or unsafe URIs are rejected with a descriptive error
 * (fail closed).
 */
class StructuredActionValidator {

    private val strictJson = Json {
        ignoreUnknownKeys = false
        isLenient = false
        coerceInputValues = false
    }

    sealed class ValidationResult {
        data class Valid(val action: PlannedAction) : ValidationResult()
        data class Invalid(val error: String) : ValidationResult()
    }

    fun parseAndValidate(rawJson: String?): ValidationResult {
        if (rawJson.isNullOrBlank()) {
            return ValidationResult.Invalid("Empty planner payload.")
        }
        if (rawJson.length > MAX_RAW_JSON_LENGTH) {
            return ValidationResult.Invalid("Planner payload exceeds maximum allowed size.")
        }

        val parsed = try {
            strictJson.decodeFromString<PlannedAction>(rawJson)
        } catch (e: SerializationException) {
            return ValidationResult.Invalid("Malformed action JSON: ${e.message ?: "invalid schema"}")
        } catch (e: IllegalArgumentException) {
            return ValidationResult.Invalid("Invalid action argument: ${e.message ?: "bad value"}")
        }

        return validate(parsed)
    }

    fun validate(action: PlannedAction): ValidationResult {
        if (action.text != null && action.text.length > SafetyConstants.MAX_ACTION_TEXT_LENGTH) {
            return ValidationResult.Invalid("Action text exceeds ${SafetyConstants.MAX_ACTION_TEXT_LENGTH} characters.")
        }

        action.riskScore?.let { score ->
            if (score.isNaN() || score.isInfinite() || score < 0.0 || score > 1.0) {
                return ValidationResult.Invalid("risk_score must be a finite number in [0.0, 1.0].")
            }
        }

        if ((action.x == null) != (action.y == null)) {
            return ValidationResult.Invalid("Both x and y must be supplied together.")
        }

        action.x?.let { x ->
            if (x.isNaN() || x.isInfinite() || x < 0.0 || x > 1.0) {
                return ValidationResult.Invalid("x coordinate must be in [0.0, 1.0].")
            }
        }
        action.y?.let { y ->
            if (y.isNaN() || y.isInfinite() || y < 0.0 || y > 1.0) {
                return ValidationResult.Invalid("y coordinate must be in [0.0, 1.0].")
            }
        }

        if (action.type == ActionType.NAVIGATE) {
            val uriString = action.uri?.trim()
            if (uriString.isNullOrEmpty()) {
                return ValidationResult.Invalid("NAVIGATE action requires a non-empty uri.")
            }
            val scheme = try {
                URI(uriString).scheme?.lowercase()
            } catch (_: Exception) {
                return ValidationResult.Invalid("NAVIGATE uri is malformed.")
            }
            if (scheme !in ALLOWED_URI_SCHEMES) {
                return ValidationResult.Invalid("NAVIGATE scheme '$scheme' is not permitted; only HTTPS or safe app links are allowed.")
            }
        }

        if (action.type == ActionType.TYPE && action.text.isNullOrEmpty()) {
            return ValidationResult.Invalid("TYPE action requires non-empty text.")
        }

        return ValidationResult.Valid(action)
    }

    companion object {
        private const val MAX_RAW_JSON_LENGTH = 8_192
        private val ALLOWED_URI_SCHEMES = setOf("https", "mailto", "tel", "geo")
    }
}
