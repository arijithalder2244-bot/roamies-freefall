package com.roamies.freefall.core.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Streaming provider for OpenAI-compatible `/v1/chat/completions` endpoints
 * (OpenRouter, LM Studio, llama.cpp, vLLM, and custom gateways).
 *
 * Security:
 * - Validates base URL via EndpointValidator before sending any request.
 * - Sends API key strictly via `Authorization: Bearer <key>` header.
 * - Never logs keys, headers, or private prompt text.
 */
open class OpenAICompatibleProvider(
    private val httpClient: OkHttpClient,
    private val apiKeyProvider: () -> String?,
    override val providerId: String = "openai_compat",
    override val displayName: String = "OpenAI-Compatible",
    private val baseUrl: String = DEFAULT_BASE_URL,
    override val defaultModel: String = DEFAULT_MODEL,
    override val requiresApiKey: Boolean = true,
    private val allowLocalHttp: Boolean = true,
    private val extraHeaders: Map<String, String> = emptyMap()
) : AiProvider {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    override fun streamChat(request: AiRequest): Flow<AiStreamEvent> = flow {
        val startedAt = System.currentTimeMillis()
        val validated = EndpointValidator.validate(baseUrl, allowLocalHttp = allowLocalHttp)
        if (validated is EndpointValidator.Result.Invalid) {
            emit(
                AiStreamEvent.Error(
                    code = AiErrorCode.INVALID_RESPONSE,
                    message = validated.reason
                )
            )
            return@flow
        }

        val apiKey = apiKeyProvider()?.trim()
        if (requiresApiKey && apiKey.isNullOrEmpty()) {
            emit(
                AiStreamEvent.Error(
                    code = AiErrorCode.MISSING_API_KEY,
                    message = "$displayName API key is not configured. Add it in Model settings."
                )
            )
            return@flow
        }

        val model = request.model.ifBlank { defaultModel }
        val normalizedBase = (validated as EndpointValidator.Result.Valid).normalizedUrl
        val url = if (normalizedBase.endsWith("/chat/completions")) {
            normalizedBase
        } else if (normalizedBase.endsWith("/v1")) {
            "$normalizedBase/chat/completions"
        } else {
            "$normalizedBase/v1/chat/completions"
        }

        val payloadMessages = buildList {
            if (!request.systemInstruction.isNullOrBlank()) {
                add(OpenAiMessage(role = "system", content = request.systemInstruction.trim()))
            }
            request.messages.forEach { msg ->
                add(OpenAiMessage(role = msg.role.wireName, content = msg.content))
            }
        }

        val payload = OpenAiChatRequest(
            model = model,
            messages = payloadMessages,
            stream = true,
            temperature = request.temperature,
            maxTokens = request.maxOutputTokens
        )

        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("Accept", "text/event-stream")
            .post(
                json.encodeToString(OpenAiChatRequest.serializer(), payload)
                    .toRequestBody(JSON_MEDIA_TYPE)
            )

        if (!apiKey.isNullOrEmpty()) {
            reqBuilder.addHeader("Authorization", "Bearer $apiKey")
        }
        extraHeaders.forEach { (k, v) -> reqBuilder.addHeader(k, v) }

        emit(AiStreamEvent.Started(providerId = providerId, model = model))

        val call = httpClient.newCall(reqBuilder.build())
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
                            message = "Empty response body from $displayName."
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
                    if (data.isEmpty()) continue
                    if (data == "[DONE]") break

                    val chunk = try {
                        json.decodeFromString(OpenAiStreamChunk.serializer(), data)
                    } catch (_: Exception) {
                        emit(
                            AiStreamEvent.Error(
                                code = AiErrorCode.INVALID_RESPONSE,
                                message = "Malformed streaming chunk received from $displayName."
                            )
                        )
                        return@flow
                    }

                    val delta = chunk.choices.firstOrNull()?.delta?.content.orEmpty()
                    if (delta.isNotEmpty()) {
                        fullText.append(delta)
                        emit(AiStreamEvent.Delta(delta))
                    }

                    chunk.usage?.let { usage ->
                        promptTokens = usage.promptTokens ?: promptTokens
                        completionTokens = usage.completionTokens ?: completionTokens
                        totalTokens = usage.totalTokens ?: (promptTokens + completionTokens)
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
                    message = "$displayName request timed out."
                )
            )
        } catch (_: IOException) {
            emit(
                AiStreamEvent.Error(
                    code = AiErrorCode.NETWORK_ERROR,
                    message = "Network error communicating with $displayName."
                )
            )
        } catch (_: Exception) {
            emit(
                AiStreamEvent.Error(
                    code = AiErrorCode.UNKNOWN,
                    message = "Unexpected error while streaming from $displayName."
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    private fun mapHttpError(statusCode: Int): AiStreamEvent.Error = when (statusCode) {
        401, 403 -> AiStreamEvent.Error(
            code = AiErrorCode.AUTH_FAILED,
            message = "$displayName authentication failed ($statusCode). Check your API key.",
            httpStatus = statusCode
        )
        429 -> AiStreamEvent.Error(
            code = AiErrorCode.RATE_LIMITED,
            message = "$displayName rate limit exceeded ($statusCode). Try again shortly.",
            httpStatus = statusCode
        )
        in 500..599 -> AiStreamEvent.Error(
            code = AiErrorCode.NETWORK_ERROR,
            message = "$displayName server error ($statusCode).",
            httpStatus = statusCode
        )
        else -> AiStreamEvent.Error(
            code = AiErrorCode.INVALID_RESPONSE,
            message = "$displayName rejected the request ($statusCode).",
            httpStatus = statusCode
        )
    }

    companion object {
        const val DEFAULT_BASE_URL = "http://127.0.0.1:1234/v1"
        const val DEFAULT_MODEL = "local-model"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}

@Serializable
internal data class OpenAiChatRequest(
    val model: String,
    val messages: List<OpenAiMessage>,
    val stream: Boolean = true,
    val temperature: Double? = null,
    @SerialName("max_tokens")
    val maxTokens: Int? = null
)

@Serializable
internal data class OpenAiMessage(
    val role: String,
    val content: String
)

@Serializable
internal data class OpenAiStreamChunk(
    val choices: List<OpenAiChoice> = emptyList(),
    val usage: OpenAiUsage? = null
)

@Serializable
internal data class OpenAiChoice(
    val delta: OpenAiDelta? = null
)

@Serializable
internal data class OpenAiDelta(
    val content: String? = null
)

@Serializable
internal data class OpenAiUsage(
    @SerialName("prompt_tokens")
    val promptTokens: Int? = null,
    @SerialName("completion_tokens")
    val completionTokens: Int? = null,
    @SerialName("total_tokens")
    val totalTokens: Int? = null
)
