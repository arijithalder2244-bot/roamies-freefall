package com.roamies.freefall.feature.settings

data class LicenseEntry(
    val component: String,
    val license: String,
    val role: String,
    val origin: String
)

/**
 * Transparent attribution catalog distinguishing original Kotlin implementation
 * from referenced architecture and third-party libraries.
 */
object LicensesCatalog {
    val ENTRIES: List<LicenseEntry> = listOf(
        LicenseEntry(
            component = "Roamies (KenKaiii/Roamies)",
            license = "AGPL-3.0",
            role = "Design, panel concepts, LED-panel visual identity, and safety reference",
            origin = "Referenced / Adapted"
        ),
        LicenseEntry(
            component = "Freefall (Skydive folder tests)",
            license = "Referenced behavioral specification",
            role = "SafetyGate name-floor, FrameGuard, FrameRing, and malformed-JSON validation design",
            origin = "Referenced / Re-implemented in Kotlin"
        ),
        LicenseEntry(
            component = "AndroidX, Jetpack Compose, Room, DataStore, WorkManager",
            license = "Apache-2.0",
            role = "Core Android UI, local database, preferences, and background scheduling",
            origin = "Third-party dependency"
        ),
        LicenseEntry(
            component = "AndroidX Security Crypto",
            license = "Apache-2.0",
            role = "Android Keystore-backed EncryptedSharedPreferences",
            origin = "Third-party dependency"
        ),
        LicenseEntry(
            component = "OkHttp & MockWebServer",
            license = "Apache-2.0",
            role = "HTTPS networking, SSE/NDJSON streaming, and unit test server",
            origin = "Third-party dependency"
        ),
        LicenseEntry(
            component = "Kotlinx Coroutines & Kotlinx Serialization",
            license = "Apache-2.0",
            role = "Async streaming and strict JSON validation",
            origin = "Third-party dependency"
        ),
        LicenseEntry(
            component = "Google ML Kit Text Recognition",
            license = "Google ML Kit Terms of Service",
            role = "On-device OCR text extraction for Screen Helper",
            origin = "Third-party dependency"
        ),
        LicenseEntry(
            component = "Doto, Martian Mono & Readex Pro fonts",
            license = "SIL Open Font License 1.1",
            role = "Intended font family stack (add .ttf files manually to res/font/ if desired)",
            origin = "Referenced font licenses"
        )
    )
}
