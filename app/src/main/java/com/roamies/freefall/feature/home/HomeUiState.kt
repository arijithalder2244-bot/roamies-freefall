package com.roamies.freefall.feature.home

data class RecentConversationPreview(
    val id: String,
    val title: String,
    val lastMessagePreview: String,
    val updatedLabel: String
)

enum class CompanionStatus(val label: String) {
    IDLE("Ready · Offline Demo"),
    LISTENING("Listening…"),
    THINKING("Thinking…"),
    GUARD_HOLD("Privacy Hold Active")
}

data class HomeUiState(
    val greeting: String = "Good evening",
    val dateLabel: String = "",
    val companionStatus: CompanionStatus = CompanionStatus.IDLE,
    val activeModelName: String = "DemoProvider (Offline)",
    val tokensUsedToday: Int = 0,
    val lastLatencyMs: Long? = null,
    val savedMemoryCount: Int = 0,
    val safetyGateEnabled: Boolean = true,
    val recentConversations: List<RecentConversationPreview> = emptyList(),
    val statusNotice: String? = null
)
