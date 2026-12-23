package com.roamies.freefall.feature.screen

data class OcrBox(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

data class OcrLine(
    val text: String,
    val box: OcrBox? = null
)

data class OcrResult(
    val lines: List<OcrLine>,
    val capturedAtMs: Long,
    val frameWidth: Int,
    val frameHeight: Int
) {
    val fullText: String
        get() = lines.joinToString("\n") { it.text }.trim()

    val isEmpty: Boolean
        get() = fullText.isBlank()

    /**
     * Checks OCR output for obvious password/token/card strings before the user
     * chooses whether to share it with an external AI provider.
     */
    fun containsSensitiveHint(): Boolean = SENSITIVE_PATTERN.containsMatchIn(fullText)

    fun buildChatPrompt(): String {
        val clipped = fullText.take(MAX_OCR_SHARE_LENGTH)
        return "Here is screen text I explicitly reviewed and approved to share:\n\n$clipped"
    }

    companion object {
        const val MAX_OCR_SHARE_LENGTH = 3_000
        private val SENSITIVE_PATTERN = Regex(
            """(?i)(sk-[a-zA-Z0-9_\-]{12,}|AIza[0-9A-Za-z\-_]{16,}|bearer\s+[a-zA-Z0-9._\-]{12,}|\bpassword\b|\bcvv\b|\bpin\b\s*[:=]\s*\d{4,}|\botp\b)""",
            RegexOption.IGNORE_CASE
        )
    }
}
