package com.roamies.freefall.ai

import com.roamies.freefall.core.ai.AiErrorCode
import com.roamies.freefall.core.ai.AiRequest
import com.roamies.freefall.core.ai.AiStreamEvent
import com.roamies.freefall.core.ai.ChatMessage
import com.roamies.freefall.core.ai.ChatRole
import com.roamies.freefall.core.ai.OllamaProvider
import com.roamies.freefall.core.ai.OpenAICompatibleProvider
import com.roamies.freefall.core.ai.OpenRouterProvider
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OpenAICompatibleAndOllamaProviderTest {

    private lateinit var server: MockWebServer
    private val fakeKey = "sk-or-v1-FAKE_SECRET_KEY_999"

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun sampleRequest(model: String = "test-model") = AiRequest(
        model = model,
        messages = listOf(ChatMessage(ChatRole.USER, "Ping"))
    )

    @Test
    fun openAiCompatibleSendsBearerHeaderAndStreamsSse() = runTest {
        val sse = listOf(
            """data: {"choices":[{"delta":{"content":"Hi "}}]}""",
            "",
            """data: {"choices":[{"delta":{"content":"there!"}}],"usage":{"prompt_tokens":4,"completion_tokens":2,"total_tokens":6}}""",
            "",
            "data: [DONE]",
            ""
        ).joinToString("\n")

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "text/event-stream")
                .setBody(sse)
        )

        val provider = OpenAICompatibleProvider(
            httpClient = OkHttpClient(),
            apiKeyProvider = { fakeKey },
            baseUrl = server.url("/v1").toString().trimEnd('/'),
            allowLocalHttp = true
        )

        val events = provider.streamChat(sampleRequest()).toList()
        val req = server.takeRequest()
        assertEquals("Bearer $fakeKey", req.getHeader("Authorization"))
        assertEquals("/v1/chat/completions", req.path)

        val completed = events.last() as AiStreamEvent.Completed
        assertEquals("Hi there!", completed.fullText)
        assertEquals(6, completed.totalTokens)
    }

    @Test
    fun openAiCompatibleAuthFailureNeverLeaksKey() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"unauthorized"}"""))
        val provider = OpenAICompatibleProvider(
            httpClient = OkHttpClient(),
            apiKeyProvider = { fakeKey },
            baseUrl = server.url("/v1").toString().trimEnd('/'),
            allowLocalHttp = true
        )

        val err = provider.streamChat(sampleRequest()).toList().filterIsInstance<AiStreamEvent.Error>().single()
        assertEquals(AiErrorCode.AUTH_FAILED, err.code)
        assertFalse(err.message.contains(fakeKey))
    }

    @Test
    fun openRouterRejectsInsecureHttpEndpoint() = runTest {
        val provider = OpenRouterProvider(
            httpClient = OkHttpClient(),
            apiKeyProvider = { fakeKey },
            baseUrl = "http://openrouter.ai/api/v1"
        )
        val err = provider.streamChat(sampleRequest()).toList().single() as AiStreamEvent.Error
        assertEquals(AiErrorCode.INVALID_RESPONSE, err.code)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun ollamaStreamsNdjsonWithTokenCounts() = runTest {
        val ndjson = listOf(
            """{"message":{"role":"assistant","content":"Local "},"done":false}""",
            """{"message":{"role":"assistant","content":"reply"},"done":true,"prompt_eval_count":10,"eval_count":4}"""
        ).joinToString("\n")

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/x-ndjson")
                .setBody(ndjson)
        )

        val provider = OllamaProvider(
            httpClient = OkHttpClient(),
            baseUrl = server.url("/").toString().trimEnd('/'),
            defaultModel = "qwen2.5:3b"
        )

        val events = provider.streamChat(sampleRequest("qwen2.5:3b")).toList()
        val req = server.takeRequest()
        assertEquals("/api/chat", req.path)
        assertTrue(events.first() is AiStreamEvent.Started)

        val completed = events.last() as AiStreamEvent.Completed
        assertEquals("Local reply", completed.fullText)
        assertEquals(10, completed.promptTokens)
        assertEquals(4, completed.completionTokens)
        assertEquals(14, completed.totalTokens)
    }
}
