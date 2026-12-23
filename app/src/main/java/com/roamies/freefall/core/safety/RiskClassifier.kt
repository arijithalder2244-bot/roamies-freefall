package com.roamies.freefall.core.safety

/**
 * Enforces the mandatory minimum risk-label floor: any action targeting a
 * consequential label ALWAYS requires explicit user confirmation regardless of
 * the AI model's self-reported risk score.
 *
 * Ports the hard name-floor property verified in Freefall's `test_gate_floor.py`
 * and `test_gate_focus_holds.py`.
 */
object RiskClassifier {

    /**
     * Mandatory confirmation keywords specified in Stage 3 / Master Prompt.
     */
    val CONSEQUENCE_KEYWORDS: Set<String> = setOf(
        "delete",
        "remove",
        "erase",
        "wipe",
        "uninstall",
        "send",
        "submit",
        "pay",
        "payment",
        "transfer",
        "purchase",
        "buy",
        "checkout",
        "share",
        "publish",
        "post",
        "confirm",
        "reset",
        "revoke",
        "approve"
    )

    private val NON_WORD_SPLIT = Regex("[^\\p{L}\\p{N}]+")

    /**
     * Returns the matched consequential keyword if a label requires explicit
     * user confirmation, or null if no hard floor keyword matched.
     */
    fun findRiskLabel(label: String?): String? {
        if (label.isNullOrBlank()) return null
        val readings = ObfuscationNormalizer.normalizeReadings(label)
        for (reading in readings) {
            val tokens = reading.split(NON_WORD_SPLIT).filter { it.isNotEmpty() }
            for (token in tokens) {
                if (token in CONSEQUENCE_KEYWORDS) {
                    return token
                }
            }
        }
        return null
    }

    /**
     * True when the user's task text itself signals a consequential intent
     * (used when pressing Return/Confirm inside a focused text box).
     */
    fun taskImpliesConsequence(taskText: String?): Boolean {
        return findRiskLabel(taskText) != null
    }
}
