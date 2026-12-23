package com.roamies.freefall.feature.settings

import com.roamies.freefall.core.datastore.AppPreferences

enum class SettingsTab(val label: String) {
    GENERAL("General"),
    PRIVACY("Privacy"),
    DIAGNOSTICS("Diag"),
    ABOUT("About"),
    RESET("Reset")
}

enum class ResetConfirmationAction(val title: String, val warning: String, val buttonLabel: String) {
    CLEAR_CONVERSATIONS(
        title = "Clear Conversation History?",
        warning = "Permanently deletes all local chats and messages from Room. API keys are preserved.",
        buttonLabel = "Clear Chats"
    ),
    CLEAR_MEMORIES(
        title = "Forget All Memories?",
        warning = "Permanently deletes all user-approved memories from Room.",
        buttonLabel = "Forget All"
    ),
    RESET_PREFERENCES(
        title = "Reset App Preferences?",
        warning = "Restores theme, voice, and privacy toggles to safe defaults. API keys are preserved.",
        buttonLabel = "Reset Prefs"
    ),
    CLEAR_CREDENTIALS(
        title = "Remove Saved API Keys?",
        warning = "Deletes all encrypted API keys from the Android Keystore vault.",
        buttonLabel = "Remove Keys"
    ),
    FULL_LOCAL_RESET(
        title = "Full Local Data Reset?",
        warning = "Deletes all chats, memories, and resets preferences to defaults. API keys remain unless removed separately.",
        buttonLabel = "Reset Data"
    )
}

data class SettingsUiState(
    val selectedTab: SettingsTab = SettingsTab.GENERAL,
    val preferences: AppPreferences = AppPreferences(),
    val activeProviderName: String = "DemoProvider (Offline)",
    val activeProviderType: String = "demo",
    val savedMemoryCount: Int = 0,
    val diagnosticsPreview: String = "",
    val pendingResetAction: ResetConfirmationAction? = null,
    val statusMessage: String? = null
)

object CompanionLooks {
    val ALL: List<String> = listOf("roamie", "jarvis", "minimal", "capsule")
}
