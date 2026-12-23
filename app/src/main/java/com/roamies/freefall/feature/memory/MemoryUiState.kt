package com.roamies.freefall.feature.memory

import com.roamies.freefall.core.database.entity.MemoryEntity
import com.roamies.freefall.core.database.entity.ReminderEntity

enum class MemoryTab(val label: String) {
    MEMORIES("Memories"),
    REMINDERS("Reminders")
}

data class MemoryUiState(
    val selectedTab: MemoryTab = MemoryTab.MEMORIES,
    // Memory state
    val memories: List<MemoryEntity> = emptyList(),
    val memorySearchQuery: String = "",
    val selectedCategory: String = "All",
    val showForgetAllDialog: Boolean = false,
    // Reminder state
    val todayReminders: List<ReminderEntity> = emptyList(),
    val upcomingReminders: List<ReminderEntity> = emptyList(),
    val completedReminders: List<ReminderEntity> = emptyList(),
    val hasNotificationPermission: Boolean = true,
    // Feedback
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

object MemoryCategories {
    val ALL: List<String> = listOf("All", "preference", "project", "fact", "summary")
    val EDITABLE: List<String> = listOf("preference", "project", "fact", "summary")
}

/**
 * Prevents accidentally saving passwords, API keys, or bearer tokens
 * into persistent Room memories.
 */
object MemoryContentGuard {
    private val SECRET_PATTERN = Regex(
        """(sk-[a-zA-Z0-9_\-]{12,}|AIza[0-9A-Za-z\-_]{16,}|bearer\s+[a-zA-Z0-9._\-]{12,}|\bpassword\s*[:=]\s*\S+)""",
        RegexOption.IGNORE_CASE
    )

    fun looksLikeSecret(text: String): Boolean = SECRET_PATTERN.containsMatchIn(text)
}
