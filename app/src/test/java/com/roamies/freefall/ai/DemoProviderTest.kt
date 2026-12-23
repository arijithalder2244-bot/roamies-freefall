package com.roamies.freefall.ai

import com.roamies.freefall.core.ai.AiRequest
import com.roamies.freefall.core.ai.AiStreamEvent
import com.roamies.freefall.core.ai.ChatMessage
import com.roamies.freefall.core.ai.ChatRole
import com.roamies.freefall.core.ai.DemoProvider
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoProviderTest {

    private val provider = DemoProvider(chunkDelayMs = 0L)

    @Test
    fun emitsStartedDeltasAndCompletedOffline() = runTest {
        val request = AiRequest(
            model = provider.defaultModel,
            messages = listOf(ChatMessage(ChatRole.USER, "Hello"))
        )
        val events = provider.streamChat(request).toList()

        assertTrue(events.first() is AiStreamEvent.Started)
        val deltas = events.filterIsInstance<AiStreamEvent.Delta>()
        assertTrue("Expected multiple streaming delta chunks", deltas.size >= 2)

        val completed = events.last() as AiStreamEvent.Completed
        assertEquals(deltas.joinToString("") { it.text }, completed.fullText)
        assertTrue(completed.totalTokens > 0)
        assertTrue(completed.latencyMs >= 1L)
    }

    @Test
    fun mentionsSafetyGateWhenAskedAboutConsequentialActions() = runTest {
        val request = AiRequest(
            model = provider.defaultModel,
            messages = listOf(ChatMessage(ChatRole.USER, "Can you delete my file?"))
        )
        val completed = provider.streamChat(request)
            .toList()
            .filterIsInstance<AiStreamEvent.Completed>()
            .single()

        assertTrue(completed.fullText.contains("SafetyGate"))
    }

    @Test
    fun supportsEarlyStreamCancellation() = runTest {
        val request = AiRequest(
            model = provider.defaultModel,
            messages = listOf(ChatMessage(ChatRole.USER, "Tell me about memory and reminders"))
        )
        val partial = provider.streamChat(request).take(2).toList()
        assertEquals(2, partial.size)
        assertTrue(partial[0] is AiStreamEvent.Started)
        assertTrue(partial[1] is AiStreamEvent.Delta)
    }
}
