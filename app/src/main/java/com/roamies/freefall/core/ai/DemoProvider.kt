package com.roamies.freefall.core.ai

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Fully offline AI provider requiring no network access and no API key.
 * Enables testing chat streaming, visual cards, SafetyGate prompts, and UI flows
 * immediately upon install.
 */
class DemoProvider(
    private val chunkDelayMs: Long = 28L
) : AiProvider {

    override val providerId: String = "demo"
    override val displayName: String = "DemoProvider (Offline)"
    override val defaultModel: String = "demo-local-v1"
    override val requiresApiKey: Boolean = false

    override fun streamChat(request: AiRequest): Flow<AiStreamEvent> = flow {
        val startedAt = System.currentTimeMillis()
        val model = request.model.ifBlank { defaultModel }
        emit(AiStreamEvent.Started(providerId = providerId, model = model))

        val lastPrompt = request.messages.lastOrNull { it.role == ChatRole.USER }?.content.orEmpty()
        val reply = buildDemoReply(lastPrompt)

        val chunks = chunkByWords(reply, wordsPerChunk = 3)
        val buffer = StringBuilder()
        for (chunk in chunks) {
            if (chunkDelayMs > 0L) delay(chunkDelayMs)
            buffer.append(chunk)
            emit(AiStreamEvent.Delta(chunk))
        }

        val fullText = buffer.toString()
        val promptTokens = estimateTokens(request.messages.joinToString(" ") { it.content })
        val completionTokens = estimateTokens(fullText)
        val latencyMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)

        emit(
            AiStreamEvent.Completed(
                fullText = fullText,
                promptTokens = promptTokens,
                completionTokens = completionTokens,
                totalTokens = promptTokens + completionTokens,
                latencyMs = latencyMs
            )
        )
    }

    private fun buildDemoReply(prompt: String): String {
        val lower = prompt.lowercase()
        return when {
            lower.contains("safety") || lower.contains("delete") || lower.contains("pay") ->
                "DemoProvider is offline and cannot execute actions. Any consequential action " +
                    "(delete, send, submit, pay, transfer, purchase, share, or publish) is " +
                    "always routed through SafetyGate for your explicit Approve/Deny confirmation."

            lower.contains("gemini") || lower.contains("api key") || lower.contains("model") ->
                "You can connect Google Gemini in the Model tab by saving your own API key. " +
                    "Keys are stored exclusively in the Android Keystore-backed SecureCredentialVault " +
                    "and are never written to Room, DataStore, or logs."

            lower.contains("memory") || lower.contains("reminder") ->
                "Roamies Freefall keeps temporary chat context separate from persistent Memory. " +
                    "Only facts you explicitly approve are saved to Room, and reminders are scheduled " +
                    "locally with WorkManager."

            lower.contains("hello") || lower.contains("hi") || lower.isBlank() ->
                "Hello from Roamies Freefall (Offline Demo Mode). Streaming, SafetyGate checks, " +
                    "and local storage work without internet or API keys. Ask me about safety rules, " +
                    "memory, reminders, or connecting Gemini."

            else ->
                "Demo mode reply for: \"${prompt.take(120)}\". Connect a live provider (Gemini, " +
                    "OpenRouter, or local Ollama) in the Model tab to receive real model responses."
        }
    }

    private fun chunkByWords(text: String, wordsPerChunk: Int): List<String> {
        val words = text.split(" ")
        val chunks = mutableListOf<String>()
        var i = 0
        while (i < words.size) {
            val end = (i + wordsPerChunk).coerceAtMost(words.size)
            val piece = words.subList(i, end).joinToString(" ")
            chunks.add(if (end < words.size) "$piece " else piece)
            i = end
        }
        return chunks
    }

    private fun estimateTokens(text: String): Int =
        if (text.isBlank()) 0 else (text.length / 4).coerceAtLeast(1)
}
