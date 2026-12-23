package com.roamies.freefall.core.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Official Google Gemini REST API provider using Server-Sent Events (SSE)
 * for streaming generation.
 *
 * Security:
 * - API key is retrieved lazily from the injected supplier (SecureCredentialVault).
 * - API key is sent via the `x-goog-api-key` HTTP header, NEVER in URL query parameters.
 * - Neither API keys nor prompt contents are logged or echoed in error messages.
 */
class GeminiProvider(
    private val httpClient: OkHttpClient,
    private val apiKeyProvider: () -> String?,
    private val baseUrl: String = DEFAULT_BASE_URL,
    override val defaultModel: String = DEFAULT_MODEL
) : AiProvider {

    override val providerId: String = "gemini"
    override val displayName: String = "Google Gemini"
    override val requiresApiKey: Boolean = true

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    override fun streamChat(request: AiRequest): Flow<AiStreamEvent> = flow {
        val startedAt = System.currentTimeMillis()
        val apiKey = apiKeyProvider()?.trim()
        if (apiKey.isNullOrEmpty()) {
            emit(
                AiStreamEvent.Error(
                    code = AiErrorCode.MISSING_API_KEY,
                    message = "Gemini API key is not configured. Add it in Model settings."
                )
            )
            return@flow
        }

        val model = request.model.ifBlank { defaultModel }
        val normalizedBase = baseUrl.trimEnd('/')
        val url = "$normalizedBase/v1beta/models/$model:streamGenerateContent?alt=sse"

        val payload = buildRequestPayload(request)
        val body = json.encodeToString(GeminiRequest.serializer(), payload)
            .toRequestBody(JSON_MEDIA_TYPE)

        val httpRequest = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Accept", "text/event-stream")
            .post(body)
            .build()

        emit(AiStreamEvent.Started(providerId = providerId, model = model))

        val call = httpClient.newCall(httpRequest)
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    emit(mapHttpError(response.code))
                    return@flow
                }

                val source = response.body?.source()
                if (source == null) {
                    emit(
                        AiStreamEvent.Error(
                            code = AiErrorCode.INVALID_RESPONSE,
                            message = "Empty response body received from Gemini."
                        )
                    )
                    return@flow
                }

                val fullText = StringBuilder()
                var promptTokens = 0
                var completionTokens = 0
                var totalTokens = 0

                while (!source.exhausted()) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue

                    val data = line.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue

                    val chunk = try {
                        json.decodeFromString(GeminiResponse.serializer(), data)
                    } catch (_: Exception) {
                        emit(
                            AiStreamEvent.Error(
                                code = AiErrorCode.INVALID_RESPONSE,
                                message = "Received malformed streaming chunk from Gemini."
                            )
                        )
                        return@flow
                    }

                    val delta = chunk.candidates
                        .firstOrNull()
                        ?.content
                        ?.parts
                        ?.joinToString("") { it.text.orEmpty() }
                        .orEmpty()

                    if (delta.isNotEmpty()) {
                        fullText.append(delta)
                        emit(AiStreamEvent.Delta(delta))
                    }

                    chunk.usageMetadata?.let { usage ->
                        promptTokens = usage.promptTokenCount ?: promptTokens
                        completionTokens = usage.candidatesTokenCount ?: completionTokens
                        totalTokens = usage.totalTokenCount ?: (promptTokens + completionTokens)
                    }
                }

                val latencyMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
                emit(
                    AiStreamEvent.Completed(
                        fullText = fullText.toString(),
                        promptTokens = promptTokens,
                        completionTokens = completionTokens,
                        totalTokens = if (totalTokens > 0) totalTokens else promptTokens + completionTokens,
                        latencyMs = latencyMs
                    )
                )
            }
        } catch (ce: CancellationException) {
            call.cancel()
            throw ce
        } catch (_: SocketTimeoutException) {
            call.cancel()
            emit(
                AiStreamEvent.Error(
                    code = AiErrorCode.TIMEOUT,
                    message = "Gemini request timed out. Please try again."
                )
            )
        } catch (_: IOException) {
            emit(
                AiStreamEvent.Error(
                    code = AiErrorCode.NETWORK_ERROR,
                    message = "Network error communicating with Gemini."
                )
            )
        } catch (_: Exception) {
            emit(
                AiStreamEvent.Error(
                    code = AiErrorCode.UNKNOWN,
                    message = "Unexpected error while streaming from Gemini."
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    private fun buildRequestPayload(request: AiRequest): GeminiRequest {
        val contents = request.messages
            .filter { it.role != ChatRole.SYSTEM }
            .map { msg ->
                GeminiContent(
                    role = if (msg.role == ChatRole.ASSISTANT) "model" else "user",
                    parts = listOf(GeminiPart(text = msg.content))
                )
            }

        val combinedSystem = buildList {
            if (!request.systemInstruction.isNullOrBlank()) add(request.systemInstruction.trim())
            request.messages
                .filter { it.role == ChatRole.SYSTEM && it.content.isNotBlank() }
                .forEach { add(it.content.trim()) }
        }.joinToString("\n\n").takeIf { it.isNotEmpty() }

        return GeminiRequest(
            contents = contents,
            systemInstruction = combinedSystem?.let {
                GeminiContent(role = null, parts = listOf(GeminiPart(text = it)))
            },
            generationConfig = GeminiGenerationConfig(
                temperature = request.temperature,
                maxOutputTokens = request.maxOutputTokens
            )
        )
    }

    private fun mapHttpError(statusCode: Int): AiStreamEvent.Error = when (statusCode) {
        401, 403 -> AiStreamEvent.Error(
            code = AiErrorCode.AUTH_FAILED,
            message = "Gemini authentication failed ($statusCode). Check your API key.",
            httpStatus = statusCode
        )
        429 -> AiStreamEvent.Error(
            code = AiErrorCode.RATE_LIMITED,
            message = "Gemini rate limit exceeded ($statusCode). Please wait and retry.",
            httpStatus = statusCode
        )
        in 500..599 -> AiStreamEvent.Error(
            code = AiErrorCode.NETWORK_ERROR,
            message = "Gemini service error ($statusCode). Please try again shortly.",
            httpStatus = statusCode
        )
        else -> AiStreamEvent.Error(
            code = AiErrorCode.INVALID_RESPONSE,
            message = "Gemini rejected the request ($statusCode).",
            httpStatus = statusCode
        )
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com"
        const val DEFAULT_MODEL = "gemini-2.5-flash"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}

@Serializable
internal data class GeminiRequest(
    val contents: List<GeminiContent>,
    val systemInstruction: GeminiContent? = null,
    val generationConfig: GeminiGenerationConfig? = null
)

@Serializable
internal data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart>
)

@Serializable
internal data class GeminiPart(
    val text: String? = null
)

@Serializable
internal data class GeminiGenerationConfig(
    val temperature: Double? = null,
    val maxOutputTokens: Int? = null
)

@Serializable
internal data class GeminiResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
    val usageMetadata: GeminiUsageMetadata? = null
)

@Serializable
internal data class GeminiCandidate(
    val content: GeminiContent? = null
)

@Serializable
internal data class GeminiUsageMetadata(
    val promptTokenCount: Int? = null,
    val candidatesTokenCount: Int? = null,
    val totalTokenCount: Int? = null
)
