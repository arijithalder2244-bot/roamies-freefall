package com.roamies.freefall.core.safety

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Conceptual actions supported by the Android-safe Action Planner.
 * Arbitrary shell/command execution is intentionally NOT part of this enum.
 */
@Serializable
enum class ActionType {
    @SerialName("observe") OBSERVE,
    @SerialName("explain") EXPLAIN,
    @SerialName("navigate") NAVIGATE,
    @SerialName("select") SELECT,
    @SerialName("type") TYPE,
    @SerialName("confirm") CONFIRM,
    @SerialName("finish") FINISH
}

/**
 * Strict, validated action proposal produced by an AI planner.
 */
@Serializable
data class PlannedAction(
    val type: ActionType,
    /** Human-readable target label (e.g. button text "Delete selected" or "Submit"). */
    @SerialName("target_label")
    val targetLabel: String? = null,
    /** Optional element role (e.g. "button", "text_field", "password_field", "link"). */
    @SerialName("target_role")
    val targetRole: String? = null,
    /** Optional text payload for TYPE, EXPLAIN, or FINISH. */
    val text: String? = null,
    /** Optional HTTPS URL or safe Android deep-link for NAVIGATE. */
    val uri: String? = null,
    /** Optional normalized screen coordinates in [0.0, 1.0]. */
    val x: Double? = null,
    val y: Double? = null,
    /** Optional model-estimated risk in [0.0, 1.0]; NEVER overrides hard safety floors. */
    @SerialName("risk_score")
    val riskScore: Double? = null,
    /** Optional brief reasoning for display on the confirmation sheet. */
    val reason: String? = null
)

/**
 * Snapshot of active screen/focus state passed into SafetyGate before any action.
 * Never store raw passwords or private screen contents in this structure.
 */
data class ScreenContext(
    val activePackage: String? = null,
    val focusedElementLabel: String? = null,
    val focusedElementRole: String? = null,
    val isPasswordFieldFocused: Boolean = false,
    val isSecureWindowFlagged: Boolean = false,
    val isAccessibilityAvailable: Boolean = true,
    val isFocusFresh: Boolean = true,
    val userTaskText: String? = null,
    /** Timestamp of the observation in epoch millis. */
    val observedAtMs: Long = System.currentTimeMillis()
)

enum class SafetyDecision {
    ALLOW,
    REQUIRE_CONFIRMATION,
    DENY
}

data class SafetyVerdict(
    val decision: SafetyDecision,
    val reason: String,
    val matchedRule: String,
    /** Safe, redacted summary suitable for TaskRunEntity audit logs and UI. */
    val redactedSummary: String
)

data class ConfirmationRequest(
    val id: String,
    val action: PlannedAction,
    val verdict: SafetyVerdict,
    val expiresAtMs: Long
)

object SafetyConstants {
    /** Default confirmation timeout before auto-denying (fail closed). */
    const val CONFIRM_TIMEOUT_MS: Long = 60_000L

    /** Maximum age of a screen observation before focus is considered stale. */
    const val MAX_OBSERVATION_AGE_MS: Long = 10_000L

    /** Risk threshold above which non-floored actions still ask the user. */
    const val DEFAULT_RISK_THRESHOLD: Double = 0.60

    /** Hard ceiling for text length in any single action payload. */
    const val MAX_ACTION_TEXT_LENGTH: Int = 4_000
}
