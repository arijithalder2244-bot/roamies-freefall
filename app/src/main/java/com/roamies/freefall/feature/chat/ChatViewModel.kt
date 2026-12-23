package com.roamies.freefall.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roamies.freefall.RoamiesApp
import com.roamies.freefall.core.ai.AiRequest
import com.roamies.freefall.core.ai.AiStreamEvent
import com.roamies.freefall.core.ai.ChatMessage
import com.roamies.freefall.core.ai.ChatRole
import com.roamies.freefall.core.database.entity.ConversationEntity
import com.roamies.freefall.core.database.entity.MessageEntity
import com.roamies.freefall.core.database.entity.ProviderEntity
import com.roamies.freefall.core.database.entity.UsageLogEntity
import com.roamies.freefall.core.safety.ActionType
import com.roamies.freefall.core.safety.PlannedAction
import com.roamies.freefall.core.safety.SafetyDecision
import com.roamies.freefall.core.safety.ScreenContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class ChatViewModel(
    initialConversationId: String? = null
) : ViewModel() {

    private val container = RoamiesApp.instance.container
    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var activeProviderEntity: ProviderEntity? = null
    private var messagesJob: Job? = null
    private var streamJob: Job? = null

    init {
        observeActiveProvider()
        observeHistory("")
        if (!initialConversationId.isNullOrBlank() && initialConversationId != "new") {
            loadConversation(initialConversationId)
        }
    }

    private fun observeActiveProvider() {
        viewModelScope.launch {
            container.providerRepository.observeActive().collect { entity ->
                activeProviderEntity = entity
                _uiState.update { state ->
                    state.copy(
                        activeProviderId = entity?.id ?: "demo",
                        activeProviderName = entity?.displayName ?: "DemoProvider (Offline)",
                        activeModelName = entity?.defaultModel ?: "demo-local-v1",
                        isOfflineDemo = (entity?.providerType ?: "demo") == "demo"
                    )
                }
            }
        }
    }

    private fun observeHistory(query: String) {
        viewModelScope.launch {
            val flow = if (query.isBlank()) {
                container.chatRepository.observeRecentConversations(limit = 60)
            } else {
                container.chatRepository.searchConversations(query.trim())
            }
            flow.collect { list ->
                _uiState.update { it.copy(historyConversations = list) }
            }
        }
    }

    fun loadConversation(conversationId: String) {
        stopGeneration()
        messagesJob?.cancel()
        _uiState.update {
            it.copy(
                conversationId = conversationId,
                showHistorySheet = false,
                editingMessageId = null,
                lastError = null
            )
        }
        viewModelScope.launch {
            val conv = container.chatRepository.getConversation(conversationId)
            if (conv != null) {
                _uiState.update { it.copy(conversationTitle = conv.title) }
            }
        }
        messagesJob = viewModelScope.launch {
            container.chatRepository.observeMessages(conversationId).collect { list ->
                _uiState.update { it.copy(messages = list) }
            }
        }
    }

    fun startNewConversation() {
        stopGeneration()
        messagesJob?.cancel()
        _uiState.update {
            it.copy(
                conversationId = null,
                conversationTitle = "New Chat",
                messages = emptyList(),
                inputText = "",
                editingMessageId = null,
                streamingBuffer = "",
                lastError = null,
                showHistorySheet = false
            )
        }
    }

    fun onInputChanged(text: String) {
        _uiState.update { it.copy(inputText = text, lastError = null) }
    }

    fun beginEditMessage(message: MessageEntity) {
        if (message.role != "user" || _uiState.value.isStreaming) return
        _uiState.update {
            it.copy(
                editingMessageId = message.id,
                inputText = message.content,
                lastError = null
            )
        }
    }

    fun cancelEdit() {
        _uiState.update { it.copy(editingMessageId = null, inputText = "") }
    }

    fun sendMessage() {
        val text = _uiState.value.inputText.trim()
        if (text.isEmpty() || _uiState.value.isStreaming) return

        val editingId = _uiState.value.editingMessageId
        if (editingId != null) {
            submitEditedMessage(editingId, text)
            return
        }

        viewModelScope.launch {
            val convId = ensureConversation(firstPrompt = text)
            val userMsg = MessageEntity(
                id = UUID.randomUUID().toString(),
                conversationId = convId,
                role = "user",
                content = text,
                createdAtMs = System.currentTimeMillis()
            )
            container.chatRepository.saveMessage(userMsg)
            _uiState.update { it.copy(inputText = "", lastError = null) }
            val history = _uiState.value.messages + userMsg
            streamAssistantReply(convId, history)
        }
    }

    private fun submitEditedMessage(messageId: String, newText: String) {
        val convId = _uiState.value.conversationId ?: return
        val original = _uiState.value.messages.firstOrNull { it.id == messageId } ?: return
        viewModelScope.launch {
            // Remove this message and everything after it, then re-send cleanly.
            container.chatRepository.deleteMessagesFrom(convId, original.createdAtMs)
            val updatedMsg = original.copy(
                content = newText,
                createdAtMs = System.currentTimeMillis()
            )
            container.chatRepository.saveMessage(updatedMsg)
            _uiState.update { it.copy(inputText = "", editingMessageId = null, lastError = null) }
            val truncatedHistory = _uiState.value.messages
                .filter { it.createdAtMs < original.createdAtMs } + updatedMsg
            streamAssistantReply(convId, truncatedHistory)
        }
    }

    fun regenerateAssistantMessage(message: MessageEntity) {
        val convId = _uiState.value.conversationId ?: return
        if (_uiState.value.isStreaming || message.role != "assistant") return
        viewModelScope.launch {
            container.chatRepository.deleteMessagesFrom(convId, message.createdAtMs)
            val priorHistory = _uiState.value.messages.filter { it.createdAtMs < message.createdAtMs }
            streamAssistantReply(convId, priorHistory)
        }
    }

    fun stopGeneration() {
        val currentStream = streamJob ?: return
        val partial = _uiState.value.streamingBuffer
        val convId = _uiState.value.conversationId
        currentStream.cancel()
        streamJob = null

        // Preserve any partial streamed response safely in Room instead of losing it.
        if (partial.isNotBlank() && convId != null) {
            viewModelScope.launch {
                container.chatRepository.saveMessage(
                    MessageEntity(
                        id = UUID.randomUUID().toString(),
                        conversationId = convId,
                        role = "assistant",
                        content = "$partial\n\n_(Generation stopped)_",
                        createdAtMs = System.currentTimeMillis()
                    )
                )
            }
        }
        _uiState.update {
            it.copy(
                isStreaming = false,
                streamingBuffer = "",
                noticeMessage = "Generation stopped."
            )
        }
    }

    private fun streamAssistantReply(convId: String, history: List<MessageEntity>) {
        streamJob?.cancel()
        val provider = container.aiProviderRegistry.resolve(activeProviderEntity)
        val modelName = activeProviderEntity?.defaultModel ?: provider.defaultModel
        val request = AiRequest(
            model = modelName,
            messages = history.map { msg ->
                ChatMessage(
                    role = when (msg.role) {
                        "assistant" -> ChatRole.ASSISTANT
                        "system" -> ChatRole.SYSTEM
                        else -> ChatRole.USER
                    },
                    content = msg.content
                )
            },
            systemInstruction = "You are Roamies Freefall, a helpful, privacy-first Android AI assistant."
        )

        _uiState.update { it.copy(isStreaming = true, streamingBuffer = "", lastError = null) }

        streamJob = viewModelScope.launch {
            try {
                provider.streamChat(request).collect { event ->
                    when (event) {
                        is AiStreamEvent.Started -> Unit
                        is AiStreamEvent.Delta -> {
                            _uiState.update { it.copy(streamingBuffer = it.streamingBuffer + event.text) }
                        }
                        is AiStreamEvent.Completed -> {
                            val now = System.currentTimeMillis()
                            container.chatRepository.saveMessage(
                                MessageEntity(
                                    id = UUID.randomUUID().toString(),
                                    conversationId = convId,
                                    role = "assistant",
                                    content = event.fullText,
                                    tokenCount = event.totalTokens,
                                    latencyMs = event.latencyMs,
                                    createdAtMs = now
                                )
                            )
                            container.usageAndTaskRepository.recordUsage(
                                UsageLogEntity(
                                    id = UUID.randomUUID().toString(),
                                    providerId = provider.providerId,
                                    modelName = modelName,
                                    promptTokens = event.promptTokens,
                                    completionTokens = event.completionTokens,
                                    totalTokens = event.totalTokens,
                                    latencyMs = event.latencyMs,
                                    succeeded = true,
                                    createdAtMs = now
                                )
                            )
                            _uiState.update { it.copy(isStreaming = false, streamingBuffer = "") }
                            evaluateAnyProposedActions(event.fullText)
                        }
                        is AiStreamEvent.Error -> {
                            container.usageAndTaskRepository.recordUsage(
                                UsageLogEntity(
                                    id = UUID.randomUUID().toString(),
                                    providerId = provider.providerId,
                                    modelName = modelName,
                                    succeeded = false,
                                    createdAtMs = System.currentTimeMillis()
                                )
                            )
                            _uiState.update {
                                it.copy(
                                    isStreaming = false,
                                    streamingBuffer = "",
                                    lastError = event.message
                                )
                            }
                        }
                    }
                }
            } catch (_: CancellationException) {
                // Handled gracefully by stopGeneration()
            } finally {
                streamJob = null
            }
        }
    }

    /**
     * Routes any AI-proposed ```action {...} ``` block strictly through SafetyGate.
     * Never executes actions automatically.
     */
    private suspend fun evaluateAnyProposedActions(assistantText: String) {
        val blocks = MarkdownBlockParser.extractActionJsonBlocks(assistantText)
        val firstBlock = blocks.firstOrNull() ?: return

        val context = ScreenContext(
            activePackage = "com.roamies.freefall",
            isAccessibilityAvailable = false,
            isFocusFresh = true,
            observedAtMs = System.currentTimeMillis()
        )
        val verdict = container.safetyGate.evaluateRawJson(firstBlock, context)
        when (verdict.decision) {
            SafetyDecision.DENY -> _uiState.update {
                it.copy(lastError = "SafetyGate blocked proposed action: ${verdict.reason}")
            }
            SafetyDecision.REQUIRE_CONFIRMATION -> {
                val request = container.safetyGate.createConfirmationRequest(
                    action = PlannedAction(type = ActionType.CONFIRM, reason = verdict.reason),
                    verdict = verdict
                )
                _uiState.update { it.copy(pendingConfirmation = request) }
            }
            SafetyDecision.ALLOW -> _uiState.update {
                it.copy(noticeMessage = "SafetyGate validated a safe read-only proposal.")
            }
        }
    }

    fun approvePendingAction() {
        _uiState.update {
            it.copy(
                pendingConfirmation = null,
                noticeMessage = "Action approved by user (recorded safely; screen automation connects in Stage 10)."
            )
        }
    }

    fun denyPendingAction() {
        _uiState.update {
            it.copy(
                pendingConfirmation = null,
                noticeMessage = "Action denied."
            )
        }
    }

    private suspend fun ensureConversation(firstPrompt: String): String {
        val existing = _uiState.value.conversationId
        if (existing != null) return existing

        val newId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val title = firstPrompt.take(40).ifBlank { "New Chat" }
        val conv = ConversationEntity(
            id = newId,
            title = title,
            providerId = _uiState.value.activeProviderId,
            modelName = _uiState.value.activeModelName,
            createdAtMs = now,
            updatedAtMs = now
        )
        container.chatRepository.saveConversation(conv)
        loadConversation(newId)
        return newId
    }

    fun toggleHistorySheet(show: Boolean) {
        _uiState.update { it.copy(showHistorySheet = show) }
    }

    fun onHistorySearchChanged(query: String) {
        _uiState.update { it.copy(historySearchQuery = query) }
        observeHistory(query)
    }

    fun archiveConversation(conversation: ConversationEntity) {
        viewModelScope.launch {
            container.chatRepository.saveConversation(conversation.copy(isArchived = true))
            if (_uiState.value.conversationId == conversation.id) {
                startNewConversation()
            }
        }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            container.chatRepository.deleteConversation(id)
            if (_uiState.value.conversationId == id) {
                startNewConversation()
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(lastError = null, noticeMessage = null) }
    }
}
