package com.roamies.freefall.feature.settings

data class DiagnosticsSnapshot(
    val appVersion: String,
    val packageName: String,
    val androidSdk: Int,
    val activeProviderId: String,
    val activeProviderType: String,
    val hasActiveApiKey: Boolean,
    val voiceLanguageTag: String,
    val notificationsGranted: Boolean,
    val speechRecognitionAvailable: Boolean,
    val savedMemoryCount: Int,
    val recentTaskStatuses: List<String>
)

/**
 * Generates redacted, content-free diagnostics previews.
 * Never includes API keys, passwords, chat messages, screenshots, OCR text,
 * or reminder titles/notes.
 */
object DiagnosticsRedactor {

    private val REDACTION_RULES: List<Pair<Regex, String>> = listOf(
        Regex("""sk-[a-zA-Z0-9_\-]{8,}""") to "[REDACTED_KEY]",
        Regex("""AIza[0-9A-Za-z\-_]{12,}""") to "[REDACTED_KEY]",
        Regex("""(?i)bearer\s+[a-zA-Z0-9._\-]{8,}""") to "Bearer [REDACTED]",
        Regex("""(?i)(password|api[_-]?key|secret|token)\s*[:=]\s*\S+""") to "$1=[REDACTED]",
        Regex("""[a-zA-Z0-9._%+\-]+@[a-zA-Z0-9.\-]+\.[a-zA-Z]{2,}""") to "[REDACTED_EMAIL]"
    )

    fun redactText(input: String): String {
        var output = input
        for ((pattern, replacement) in REDACTION_RULES) {
            output = pattern.replace(output, replacement)
        }
        return output
    }

    fun formatPreview(snapshot: DiagnosticsSnapshot): String {
        val raw = buildString {
            appendLine("Roamies Freefall Diagnostics (Redacted)")
            appendLine("---------------------------------------")
            appendLine("App Version: ${snapshot.appVersion}")
            appendLine("Package: ${snapshot.packageName}")
            appendLine("Android SDK: ${snapshot.androidSdk}")
            appendLine("Active Provider: ${snapshot.activeProviderId} (${snapshot.activeProviderType})")
            appendLine("API Key Stored: ${if (snapshot.hasActiveApiKey) "yes (Keystore)" else "no"}")
            appendLine("Voice Language: ${snapshot.voiceLanguageTag}")
            appendLine("Notifications Allowed: ${snapshot.notificationsGranted}")
            appendLine("Speech Recognizer Available: ${snapshot.speechRecognitionAvailable}")
            appendLine("Saved Approved Memories: ${snapshot.savedMemoryCount}")
            appendLine("Recent Task Statuses (count=${snapshot.recentTaskStatuses.size}):")
            snapshot.recentTaskStatuses.take(15).forEach { statusLine ->
                appendLine("  - $statusLine")
            }
        }
        return redactText(raw.trimEnd())
    }
}
