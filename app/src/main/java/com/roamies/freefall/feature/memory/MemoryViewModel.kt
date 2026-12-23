package com.roamies.freefall.feature.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roamies.freefall.RoamiesApp
import com.roamies.freefall.core.database.entity.MemoryEntity
import com.roamies.freefall.core.database.entity.ReminderEntity
import com.roamies.freefall.service.notification.ReminderNotificationHelper
import com.roamies.freefall.worker.ReminderRecurrence
import com.roamies.freefall.worker.ReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class MemoryViewModel : ViewModel() {

    private val app = RoamiesApp.instance
    private val container = app.container
    private val _uiState = MutableStateFlow(
        MemoryUiState(
            hasNotificationPermission = ReminderNotificationHelper.hasPermission(app)
        )
    )
    val uiState: StateFlow<MemoryUiState> = _uiState.asStateFlow()

    private var memoriesJob: Job? = null

    init {
        observeMemories()
        observeReminders()
    }

    fun selectTab(tab: MemoryTab) {
        _uiState.update { it.copy(selectedTab = tab, errorMessage = null, statusMessage = null) }
    }

    fun refreshNotificationPermission() {
        _uiState.update {
            it.copy(hasNotificationPermission = ReminderNotificationHelper.hasPermission(app))
        }
    }

    // ---------- MEMORIES ----------

    private fun observeMemories() {
        memoriesJob?.cancel()
        val query = _uiState.value.memorySearchQuery.trim()
        val category = _uiState.value.selectedCategory

        val flow = when {
            query.isNotEmpty() -> container.memoryRepository.search(query)
            category != "All" -> container.memoryRepository.observeByCategory(category)
            else -> container.memoryRepository.observeAll()
        }

        memoriesJob = viewModelScope.launch {
            flow.collect { list ->
                val filtered = if (query.isNotEmpty() && category != "All") {
                    list.filter { it.category.equals(category, ignoreCase = true) }
                } else {
                    list
                }
                _uiState.update { it.copy(memories = filtered) }
            }
        }
    }

    fun onSearchChanged(query: String) {
        _uiState.update { it.copy(memorySearchQuery = query) }
        observeMemories()
    }

    fun onCategorySelected(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
        observeMemories()
    }

    fun saveMemory(
        existingId: String?,
        category: String,
        title: String,
        content: String,
        userApproved: Boolean
    ) {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (!userApproved) {
            _uiState.update {
                it.copy(errorMessage = "Explicit approval is required before saving a memory.")
            }
            return
        }
        if (cleanTitle.isEmpty() || cleanContent.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Title and content cannot be empty.") }
            return
        }
        if (MemoryContentGuard.looksLikeSecret(cleanContent) || MemoryContentGuard.looksLikeSecret(cleanTitle)) {
            _uiState.update {
                it.copy(errorMessage = "Blocked: API keys, passwords, and tokens must never be stored in Memory.")
            }
            return
        }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entity = MemoryEntity(
                id = existingId ?: UUID.randomUUID().toString(),
                category = category.ifBlank { "fact" },
                title = cleanTitle,
                content = cleanContent,
                userApproved = true,
                createdAtMs = now,
                updatedAtMs = now
            )
            container.memoryRepository.save(entity)
            _uiState.update {
                it.copy(
                    statusMessage = if (existingId == null) "Memory saved." else "Memory updated.",
                    errorMessage = null
                )
            }
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            container.memoryRepository.delete(id)
            _uiState.update { it.copy(statusMessage = "Memory deleted.") }
        }
    }

    fun setForgetAllDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showForgetAllDialog = visible) }
    }

    fun confirmForgetEverything() {
        viewModelScope.launch {
            container.memoryRepository.forgetEverything()
            _uiState.update {
                it.copy(
                    showForgetAllDialog = false,
                    statusMessage = "All saved memories permanently deleted."
                )
            }
        }
    }

    // ---------- REMINDERS ----------

    private fun observeReminders() {
        viewModelScope.launch {
            container.reminderRepository.observeActive().collect { active ->
                val endOfTodayMs = LocalDate.now()
                    .plusDays(1)
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()

                val today = active.filter { it.dueAtMs < endOfTodayMs }
                val upcoming = active.filter { it.dueAtMs >= endOfTodayMs }
                _uiState.update {
                    it.copy(todayReminders = today, upcomingReminders = upcoming)
                }
            }
        }
        viewModelScope.launch {
            container.reminderRepository.observeCompleted().collect { completed ->
                _uiState.update { it.copy(completedReminders = completed) }
            }
        }
    }

    fun saveReminder(
        existing: ReminderEntity?,
        title: String,
        notes: String?,
        delayMinutes: Long,
        recurrenceRule: String
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Reminder title cannot be empty.") }
            return
        }
        val safeRule = recurrenceRule.uppercase().takeIf { it in ReminderRecurrence.SUPPORTED_RULES } ?: "NONE"
        val now = System.currentTimeMillis()
        val dueAtMs = if (delayMinutes > 0L) now + delayMinutes * 60_000L else existing?.dueAtMs ?: (now + 30 * 60_000L)

        viewModelScope.launch {
            val base = ReminderEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                title = cleanTitle,
                notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                dueAtMs = dueAtMs,
                recurrenceRule = safeRule,
                isCompleted = false,
                completedAtMs = null,
                createdAtMs = existing?.createdAtMs ?: now
            )
            val workId = ReminderScheduler.schedule(app, base, now)
            container.reminderRepository.save(base.copy(workRequestId = workId))
            _uiState.update {
                it.copy(
                    statusMessage = if (existing == null) "Reminder scheduled." else "Reminder updated.",
                    errorMessage = null
                )
            }
        }
    }

    fun toggleReminderCompleted(reminder: ReminderEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (!reminder.isCompleted) {
                ReminderScheduler.cancel(app, reminder.id)
                container.reminderRepository.setCompleted(reminder.id, true, now)
                _uiState.update { it.copy(statusMessage = "Reminder completed.") }
            } else {
                val nextDue = ReminderRecurrence.nextDueMs(reminder.dueAtMs, reminder.recurrenceRule, nowMs = now)
                    ?: (now + 60 * 60_000L)
                val restored = reminder.copy(isCompleted = false, completedAtMs = null, dueAtMs = nextDue)
                val workId = ReminderScheduler.schedule(app, restored, now)
                container.reminderRepository.save(restored.copy(workRequestId = workId))
                _uiState.update { it.copy(statusMessage = "Reminder restored.") }
            }
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            ReminderScheduler.cancel(app, reminder.id)
            container.reminderRepository.delete(reminder.id)
            _uiState.update { it.copy(statusMessage = "Reminder deleted.") }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
