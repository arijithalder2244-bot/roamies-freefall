package com.roamies.freefall.core.safety

import com.roamies.freefall.core.database.entity.TaskRunEntity
import java.util.UUID

/**
 * Optional callback to persist redacted SafetyGate audit records without
 * coupling unit tests to Room/Android runtime.
 */
fun interface SafetyAuditSink {
    suspend fun record(entry: TaskRunEntity)
}

/**
 * Unified, fail-closed SafetyGate for Roamies Freefall.
 *
 * Rules enforced in strict order (cannot be overridden by any LLM):
 * 1. Uncertainty / unexpected exception -> DENY.
 * 2. Active privacy frame hold (password field, FLAG_SECURE, missing Accessibility) -> DENY.
 * 3. HANDS_OFF sensitive app blocklist -> DENY.
 * 4. Destructive or obfuscated shell command payload -> DENY.
 * 5. Schema validation via StructuredActionValidator -> DENY if invalid.
 * 6. Focus freshness check before TYPE or SELECT -> DENY or REQUIRE_CONFIRMATION.
 * 7. Hard consequential-label floor (delete, send, submit, pay, transfer, purchase, share, publish, ...)
 *    -> ALWAYS REQUIRE_CONFIRMATION regardless of model risk_score.
 * 8. Explicit CONFIRM action or model risk_score >= threshold -> REQUIRE_CONFIRMATION.
 * 9. Safe read-only actions (OBSERVE, EXPLAIN, FINISH) -> ALLOW.
 */
class SafetyGate(
    private val validator: StructuredActionValidator = StructuredActionValidator(),
    private val riskThreshold: Double = SafetyConstants.DEFAULT_RISK_THRESHOLD,
    private val auditSink: SafetyAuditSink? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {

    fun evaluateRawJson(rawJson: String?, context: ScreenContext): SafetyVerdict {
        return try {
            when (val result = validator.parseAndValidate(rawJson)) {
                is StructuredActionValidator.ValidationResult.Invalid -> SafetyVerdict(
                    decision = SafetyDecision.DENY,
                    reason = result.error,
                    matchedRule = "SCHEMA_INVALID",
                    redactedSummary = "Denied malformed action payload (${result.error.take(80)})"
                )
                is StructuredActionValidator.ValidationResult.Valid -> evaluate(result.action, context)
            }
        } catch (e: Exception) {
            SafetyVerdict(
                decision = SafetyDecision.DENY,
                reason = "Safety evaluation failed; defaulting to DENY.",
                matchedRule = "FAIL_CLOSED_EXCEPTION",
                redactedSummary = "Denied action due to evaluation error (${e.javaClass.simpleName})"
            )
        }
    }

    fun evaluate(action: PlannedAction, context: ScreenContext): SafetyVerdict {
        return try {
            evaluateInternal(action, context)
        } catch (e: Exception) {
            SafetyVerdict(
                decision = SafetyDecision.DENY,
                reason = "Safety evaluation failed; defaulting to DENY.",
                matchedRule = "FAIL_CLOSED_EXCEPTION",
                redactedSummary = "Denied ${action.type.name} due to evaluation error (${e.javaClass.simpleName})"
            )
        }
    }

    private fun evaluateInternal(action: PlannedAction, context: ScreenContext): SafetyVerdict {
        // 1. Validate structured fields first.
        val validation = validator.validate(action)
        if (validation is StructuredActionValidator.ValidationResult.Invalid) {
            return deny("SCHEMA_INVALID", validation.error, action)
        }

        // 2. Privacy FrameGuard: block active actions when sensitive content is on screen.
        if (action.type != ActionType.EXPLAIN && action.type != ActionType.FINISH) {
            if (context.isPasswordFieldFocused || context.focusedElementRole == "password_field" ||
                action.targetRole == "password_field"
            ) {
                return deny(
                    "FRAME_GUARD_PASSWORD",
                    "Action blocked because a password field is focused.",
                    action
                )
            }
            if (context.isSecureWindowFlagged) {
                return deny(
                    "FRAME_GUARD_SECURE_WINDOW",
                    "Action blocked because the current window is marked FLAG_SECURE.",
                    action
                )
            }
            if (action.type == ActionType.OBSERVE && !context.isAccessibilityAvailable) {
                return deny(
                    "FRAME_GUARD_NO_ACCESS",
                    "Screen observation paused because Accessibility access is unavailable.",
                    action
                )
            }
        }

        // 3. HANDS_OFF sensitive app blocklist.
        if (HandsOffApps.isBlocked(context.activePackage)) {
            return deny(
                "HANDS_OFF_APP",
                "Automated actions are blocked in sensitive app (${context.activePackage}).",
                action
            )
        }

        // 4. Destructive or obfuscated command payload detection (never execute shell).
        val textBlocked = ObfuscationNormalizer.detectBlockedPayload(action.text)
        val labelBlocked = ObfuscationNormalizer.detectBlockedPayload(action.targetLabel)
        val uriBlocked = ObfuscationNormalizer.detectBlockedPayload(action.uri)
        val blockedRule = textBlocked ?: labelBlocked ?: uriBlocked
        if (blockedRule != null && blockedRule != "SECRET_EXFIL") {
            return deny(
                blockedRule,
                "Blocked potentially destructive or obfuscated command pattern ($blockedRule).",
                action
            )
        }
        if (blockedRule == "SECRET_EXFIL") {
            return confirm(
                "SECRET_SENSITIVE_TEXT",
                "Action text appears to reference a password, token, or API key. Confirm explicitly to proceed.",
                action
            )
        }

        // 5. Explicit CONFIRM always prompts.
        if (action.type == ActionType.CONFIRM) {
            return confirm(
                "EXPLICIT_CONFIRM_ACTION",
                action.reason ?: "This step requires your approval before continuing.",
                action
            )
        }

        // 6. Focus freshness & nameless-focus checks for TYPE / SELECT.
        if (action.type == ActionType.TYPE || action.type == ActionType.SELECT) {
            val ageMs = clockMs() - context.observedAtMs
            val isStale = !context.isFocusFresh || ageMs > SafetyConstants.MAX_OBSERVATION_AGE_MS
            if (isStale) {
                return deny(
                    "STALE_FOCUS",
                    "Screen focus observation is stale; refusing to ${action.type.name.lowercase()}.",
                    action
                )
            }
            if (action.type == ActionType.TYPE && context.focusedElementLabel.isNullOrBlank()) {
                return confirm(
                    "UNLABELED_FOCUS_TYPE",
                    "The focused input cannot be named safely. Confirm before typing.",
                    action
                )
            }
            if (action.type == ActionType.TYPE &&
                (action.text?.contains('\n') == true) &&
                RiskClassifier.taskImpliesConsequence(context.userTaskText)
            ) {
                return confirm(
                    "SUBMIT_IN_CONSEQUENCE_TASK",
                    "Typing a newline may submit a sensitive action requested in this task.",
                    action
                )
            }
        }

        // 7. Hard consequential-label floor (ALWAYS asks, even if risk_score is 0.01).
        val labelHit = RiskClassifier.findRiskLabel(action.targetLabel)
            ?: RiskClassifier.findRiskLabel(context.focusedElementLabel)
        if (labelHit != null && action.type in setOf(ActionType.SELECT, ActionType.TYPE, ActionType.NAVIGATE)) {
            return confirm(
                "NAME_FLOOR_${labelHit.uppercase()}",
                "Target involves '$labelHit', which always requires your explicit confirmation.",
                action
            )
        }

        // 8. Model risk score threshold.
        val score = action.riskScore
        if (score != null && score >= riskThreshold) {
            return confirm(
                "MODEL_RISK_THRESHOLD",
                "Action risk score (${"%.2f".format(score)}) meets confirmation threshold.",
                action
            )
        }

        // 9. Safe read-only or low-risk non-consequential actions.
        return SafetyVerdict(
            decision = SafetyDecision.ALLOW,
            reason = "Action passed all SafetyGate checks.",
            matchedRule = "ALLOW",
            redactedSummary = buildRedactedSummary("ALLOWED", action)
        )
    }

    fun createConfirmationRequest(action: PlannedAction, verdict: SafetyVerdict): ConfirmationRequest {
        val now = clockMs()
        return ConfirmationRequest(
            id = UUID.randomUUID().toString(),
            action = action,
            verdict = verdict,
            expiresAtMs = now + SafetyConstants.CONFIRM_TIMEOUT_MS
        )
    }

    fun isConfirmationExpired(request: ConfirmationRequest): Boolean {
        return clockMs() >= request.expiresAtMs
    }

    suspend fun evaluateAndAudit(action: PlannedAction, context: ScreenContext): SafetyVerdict {
        val verdict = evaluate(action, context)
        auditSink?.record(
            TaskRunEntity(
                id = UUID.randomUUID().toString(),
                taskType = "safety_check",
                referenceId = null,
                status = when (verdict.decision) {
                    SafetyDecision.ALLOW -> "APPROVED"
                    SafetyDecision.REQUIRE_CONFIRMATION -> "AWAITING_CONFIRM"
                    SafetyDecision.DENY -> "DENIED"
                },
                summary = verdict.redactedSummary,
                errorMessage = if (verdict.decision == SafetyDecision.DENY) verdict.matchedRule else null,
                startedAtMs = clockMs(),
                finishedAtMs = clockMs()
            )
        )
        return verdict
    }

    private fun deny(rule: String, reason: String, action: PlannedAction): SafetyVerdict =
        SafetyVerdict(
            decision = SafetyDecision.DENY,
            reason = reason,
            matchedRule = rule,
            redactedSummary = buildRedactedSummary("DENIED[$rule]", action)
        )

    private fun confirm(rule: String, reason: String, action: PlannedAction): SafetyVerdict =
        SafetyVerdict(
            decision = SafetyDecision.REQUIRE_CONFIRMATION,
            reason = reason,
            matchedRule = rule,
            redactedSummary = buildRedactedSummary("CONFIRM[$rule]", action)
        )

    /**
     * Never writes typed text, passwords, API keys, or screen contents to logs.
     */
    private fun buildRedactedSummary(prefix: String, action: PlannedAction): String {
        val target = action.targetLabel?.take(32)?.let { " target=\"$it\"" } ?: ""
        val textInfo = action.text?.let { " textLen=${it.length}" } ?: ""
        val uriInfo = action.uri?.let { " hasUri=true" } ?: ""
        return "$prefix ${action.type.name}$target$textInfo$uriInfo"
    }
}
