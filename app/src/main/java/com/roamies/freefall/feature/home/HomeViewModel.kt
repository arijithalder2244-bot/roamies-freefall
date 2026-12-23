package com.roamies.freefall.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roamies.freefall.RoamiesApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeLocalData()
    }

    private fun initialState(): HomeUiState {
        val hour = LocalTime.now().hour
        val greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late session"
        }
        val formatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())
        return HomeUiState(
            greeting = greeting,
            dateLabel = LocalDate.now().format(formatter)
        )
    }

    private fun observeLocalData() {
        val container = RoamiesApp.instance.container
        val startOfDayMs = LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

        viewModelScope.launch {
            combine(
                container.providerRepository.observeActive(),
                container.memoryRepository.observeCount(),
                container.usageAndTaskRepository.observeTokensSince(startOfDayMs),
                container.usageAndTaskRepository.observeLastLatencyMs(),
                container.chatRepository.observeRecentConversations(limit = 5)
            ) { activeProvider, memoryCount, tokensToday, lastLatencyMs, recent ->
                Triple(activeProvider, memoryCount, Triple(tokensToday, lastLatencyMs, recent))
            }.collect { (activeProvider, memoryCount, metrics) ->
                val (tokensToday, lastLatencyMs, recent) = metrics
                _uiState.update { state ->
                    state.copy(
                        activeModelName = activeProvider?.displayName ?: "DemoProvider (Offline)",
                        savedMemoryCount = memoryCount,
                        tokensUsedToday = tokensToday,
                        lastLatencyMs = lastLatencyMs,
                        recentConversations = recent.map { conv ->
                            val updatedTime = Instant.ofEpochMilli(conv.updatedAtMs)
                                .atZone(ZoneId.systemDefault())
                                .toLocalTime()
                                .format(timeFmt)
                            RecentConversationPreview(
                                id = conv.id,
                                title = conv.title,
                                lastMessagePreview = conv.summary ?: "Model: ${conv.modelName}",
                                updatedLabel = updatedTime
                            )
                        }
                    )
                }
            }
        }
    }

    fun onQuickActionNotice(message: String) {
        _uiState.update { it.copy(statusNotice = message) }
    }

    fun dismissNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }
}
