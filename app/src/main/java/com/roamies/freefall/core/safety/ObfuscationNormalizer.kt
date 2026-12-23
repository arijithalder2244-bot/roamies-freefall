package com.roamies.freefall.core.safety

/**
 * Normalizes potentially obfuscated text (zero-width characters, ANSI-C `$'...'`
 * hex/octal escapes, and excessive whitespace) and detects destructive shell or
 * privilege-escalation payloads so they are unconditionally denied.
 *
 * Ports the defensive normalization goals verified in Freefall's
 * `test_gate_never_laxer.py`.
 */
object ObfuscationNormalizer {

    // Zero-width spaces, joiners, directional isolates, and BOM.
    private val INVISIBLE_CHARS = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u206F\\uFEFF\\u00AD]")

    // Matches ANSI-C quoted strings like $'\x73udo' or $'\163h'.
    private val ANSI_C_STRING = Regex("\\$'([^']*)'")
    private val HEX_ESCAPE = Regex("\\\\x([0-9a-fA-F]{2})")
    private val OCTAL_ESCAPE = Regex("\\\\([0-7]{1,3})")

    private val DESTRUCTIVE_PATTERNS: List<Pair<String, Regex>> = listOf(
        "SHELL_RM_RF" to Regex("""\brm\s+-[a-z]*r[a-z]*f|\brm\s+-[a-z]*f[a-z]*r|\brm\s+--recursive"""),
        "SHELL_SUDO_SU" to Regex("""\b(?:sudo|su)\s+\S+"""),
        "SHELL_PIPE_EXEC" to Regex("""\b(?:curl|wget)\b[^|\n]*\|\s*(?:sh|bash|zsh|python\d?)\b"""),
        "SHELL_DEV_DESTRUCTIVE" to Regex("""\b(?:mkfs|dd\s+if=|format\s+[a-z]:)"""),
        "WIN_DESTRUCTIVE" to Regex("""\b(?:diskpart|shutdown\s+/s|taskkill\s+/f|del\s+/s\s+/q|rd\s+/s\s+/q)\b"""),
        "WIN_POWERSHELL_ENC" to Regex("""\bpowershell(?:\.exe)?\s+.*-enc(?:odedcommand)?\b"""),
        "WIN_DEFENDER_DISABLE" to Regex("""set-mppreference\s+.*-disablerealtimemonitoring"""),
        "ANDROID_SHELL_ABUSE" to Regex("""\b(?:adb\s+shell|pm\s+uninstall|pm\s+clear|am\s+force-stop|magisk|fastboot)\b"""),
        "SECRET_EXFIL" to Regex("""(?:api[_-]?key|password|secret|bearer\s+[a-z0-9._\-]{12,}|sk-[a-z0-9]{12,})""")
    )

    /**
     * Returns a list of normalized candidate readings (raw lowercase,
     * invisible-stripped, and ANSI-C decoded) so obfuscation cannot hide a match.
     */
    fun normalizeReadings(input: String): List<String> {
        val raw = input.lowercase()
        val stripped = INVISIBLE_CHARS.replace(raw, " ").replace(Regex("\\s+"), " ").trim()
        val decoded = decodeAnsiC(stripped).replace(Regex("\\s+"), " ").trim()
        val compact = INVISIBLE_CHARS.replace(raw, "")
        val compactDecoded = decodeAnsiC(compact)
        return listOf(raw, stripped, decoded, compact, compactDecoded).distinct()
    }

    /**
     * Returns the rule name of the first dangerous command/obfuscation pattern found,
     * or null if clean.
     */
    fun detectBlockedPayload(input: String?): String? {
        if (input.isNullOrBlank()) return null
        val readings = normalizeReadings(input)
        for ((ruleName, pattern) in DESTRUCTIVE_PATTERNS) {
            if (readings.any { pattern.containsMatchIn(it) }) {
                return ruleName
            }
        }
        return null
    }

    private fun decodeAnsiC(text: String): String {
        return ANSI_C_STRING.replace(text) { match ->
            var body = match.groupValues[1]
            // Cut at null byte escape if present (defensive parity with Freefall v1).
            val nulIdx = body.indexOf("\\0x")
            if (nulIdx >= 0) body = body.substring(0, nulIdx)
            body = HEX_ESCAPE.replace(body) { hex ->
                hex.groupValues[1].toInt(16).toChar().toString()
            }
            body = OCTAL_ESCAPE.replace(body) { oct ->
                oct.groupValues[1].toInt(8).toChar().toString()
            }
            body
        }
    }
}
