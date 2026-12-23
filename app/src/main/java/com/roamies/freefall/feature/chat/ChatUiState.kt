package com.roamies.freefall.feature.chat

import com.roamies.freefall.core.database.entity.ConversationEntity
import com.roamies.freefall.core.database.entity.MessageEntity
import com.roamies.freefall.core.safety.ConfirmationRequest

data class ChatUiState(
    val conversationId: String? = null,
    val conversationTitle: String = "New Chat",
    val activeProviderId: String = "demo",
    val activeProviderName: String = "DemoProvider (Offline)",
    val activeModelName: String = "demo-local-v1",
    val isOfflineDemo: Boolean = true,
    val messages: List<MessageEntity> = emptyList(),
    val inputText: String = "",
    val editingMessageId: String? = null,
    val isStreaming: Boolean = false,
    val streamingBuffer: String = "",
    val lastError: String? = null,
    val noticeMessage: String? = null,
    val showHistorySheet: Boolean = false,
    val historySearchQuery: String = "",
    val historyConversations: List<ConversationEntity> = emptyList(),
    val pendingConfirmation: ConfirmationRequest? = null
)
