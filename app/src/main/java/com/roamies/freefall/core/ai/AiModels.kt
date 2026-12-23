package com.roamies.freefall.core.ai

import kotlinx.coroutines.flow.Flow

enum class ChatRole(val wireName: String) {
    USER("user"),
    ASSISTANT("assistant"),
    SYSTEM("system")
}

data class ChatMessage(
    val role: ChatRole,
    val content: String
)

data class AiRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val systemInstruction: String? = null,
    val temperature: Double = 0.7,
    val maxOutputTokens: Int = 2_048
)

enum class AiErrorCode {
    MISSING_API_KEY,
    AUTH_FAILED,
    RATE_LIMITED,
    NETWORK_ERROR,
    TIMEOUT,
    INVALID_RESPONSE,
    UNSUPPORTED_PROVIDER,
    CANCELLED,
    UNKNOWN
}

class AiException(
    val code: AiErrorCode,
    override val message: String,
    val httpStatus: Int? = null,
    cause: Throwable? = null
) : RuntimeException(message, cause)

/**
 * Streaming lifecycle emitted by every AiProvider implementation.
 * AI responses are strictly informational text/proposals; any proposed action
 * MUST be validated by SafetyGate before execution.
 */
sealed class AiStreamEvent {
    data class Started(val providerId: String, val model: String) : AiStreamEvent()
    data class Delta(val text: String) : AiStreamEvent()
    data class Completed(
        val fullText: String,
        val promptTokens: Int = 0,
        val completionTokens: Int = 0,
        val totalTokens: Int = promptTokens + completionTokens,
        val latencyMs: Long = 0L
    ) : AiStreamEvent()

    data class Error(
        val code: AiErrorCode,
        val message: String,
        val httpStatus: Int? = null
    ) : AiStreamEvent()
}

interface AiProvider {
    val providerId: String
    val displayName: String
    val defaultModel: String
    val requiresApiKey: Boolean

    fun streamChat(request: AiRequest): Flow<AiStreamEvent>
}
