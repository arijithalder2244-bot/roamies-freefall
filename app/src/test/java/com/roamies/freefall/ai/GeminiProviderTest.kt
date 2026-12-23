package com.roamies.freefall.ai

import com.roamies.freefall.core.ai.AiErrorCode
import com.roamies.freefall.core.ai.AiRequest
import com.roamies.freefall.core.ai.AiStreamEvent
import com.roamies.freefall.core.ai.ChatMessage
import com.roamies.freefall.core.ai.ChatRole
import com.roamies.freefall.core.ai.GeminiProvider
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GeminiProviderTest {

    private lateinit var server: MockWebServer
    private val fakeApiKey = "AIzaSyTESTKEY_DO_NOT_LEAK_12345"

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun makeProvider(apiKey: String? = fakeApiKey) = GeminiProvider(
        httpClient = OkHttpClient(),
        apiKeyProvider = { apiKey },
        baseUrl = server.url("/").toString().trimEnd('/')
    )

    private fun sampleRequest() = AiRequest(
        model = "gemini-2.5-flash",
        messages = listOf(ChatMessage(ChatRole.USER, "Hi Gemini")),
        systemInstruction = "Be concise."
    )

    @Test
    fun missingApiKeyFailsWithoutNetworkCall() = runTest {
        val events = makeProvider(apiKey = null).streamChat(sampleRequest()).toList()
        assertEquals(0, server.requestCount)
        val err = events.single() as AiStreamEvent.Error
        assertEquals(AiErrorCode.MISSING_API_KEY, err.code)
    }

    @Test
    fun sendsApiKeyInHeaderAndParsesSseStream() = runTest {
        val sseBody = listOf(
            """data: {"candidates":[{"content":{"parts":[{"text":"Hello "}]}}]}""",
            "",
            """data: {"candidates":[{"content":{"parts":[{"text":"world!"}]}}],"usageMetadata":{"promptTokenCount":5,"candidatesTokenCount":2,"totalTokenCount":7}}""",
            ""
        ).joinToString("\n")

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "text/event-stream")
                .setBody(sseBody)
        )

        val events = makeProvider().streamChat(sampleRequest()).toList()
        val recorded = server.takeRequest()

        // API key MUST be in header, never leaked into URL query string.
        assertEquals(fakeApiKey, recorded.getHeader("x-goog-api-key"))
        assertNull(recorded.requestUrl?.queryParameter("key"))
        assertEquals("sse", recorded.requestUrl?.queryParameter("alt"))

        assertTrue(events.first() is AiStreamEvent.Started)
        val completed = events.last() as AiStreamEvent.Completed
        assertEquals("Hello world!", completed.fullText)
        assertEquals(5, completed.promptTokens)
        assertEquals(2, completed.completionTokens)
        assertEquals(7, completed.totalTokens)
    }

    @Test
    fun http401MapsToAuthFailedWithoutLeakingKey() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"bad key"}"""))
        val err = makeProvider().streamChat(sampleRequest()).toList().filterIsInstance<AiStreamEvent.Error>().single()
        assertEquals(AiErrorCode.AUTH_FAILED, err.code)
        assertEquals(401, err.httpStatus)
        assertFalse(err.message.contains(fakeApiKey))
    }

    @Test
    fun http429MapsToRateLimited() = runTest {
        server.enqueue(MockResponse().setResponseCode(429).setBody("""{"error":"quota"}"""))
        val err = makeProvider().streamChat(sampleRequest()).toList().filterIsInstance<AiStreamEvent.Error>().single()
        assertEquals(AiErrorCode.RATE_LIMITED, err.code)
        assertEquals(429, err.httpStatus)
    }

    @Test
    fun malformedSseJsonMapsToInvalidResponse() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "text/event-stream")
                .setBody("data: {not-valid-json\n\n")
        )
        val err = makeProvider().streamChat(sampleRequest()).toList().filterIsInstance<AiStreamEvent.Error>().single()
        assertEquals(AiErrorCode.INVALID_RESPONSE, err.code)
    }
}
