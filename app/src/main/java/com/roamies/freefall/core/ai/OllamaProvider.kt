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
 * Local / self-hosted Ollama provider using `/api/chat` NDJSON streaming.
 * Permits cleartext HTTP strictly for local loopback / private LAN hosts
 * (validated by EndpointValidator).
 */
class OllamaProvider(
    private val httpClient: OkHttpClient,
    private val baseUrl: String = DEFAULT_BASE_URL,
    override val defaultModel: String = DEFAULT_MODEL,
    private val apiKeyProvider: () -> String? = { null }
) : AiProvider {

    override val providerId: String = "ollama"
    override val displayName: String = "Ollama (Local)"
    override val requiresApiKey: Boolean = false

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    override fun streamChat(request: AiRequest): Flow<AiStreamEvent> = flow {
        val startedAt = System.currentTimeMillis()
        val validated = EndpointValidator.validate(baseUrl, allowLocalHttp = true)
        if (validated is EndpointValidator.Result.Invalid) {
            emit(
                AiStreamEvent.Error(
                    code = AiErrorCode.INVALID_RESPONSE,
                    message = validated.reason
                )
            )
            return@flow
        }

        val model = request.model.ifBlank { defaultModel }
        val normalizedBase = (validated as EndpointValidator.Result.Valid).normalizedUrl
        val url = "$normalizedBase/api/chat"

        val messages = buildList {
            if (!request.systemInstruction.isNullOrBlank()) {
                add(OllamaMessage(role = "system", content = request.systemInstruction.trim()))
            }
            request.messages.forEach { msg ->
                add(OllamaMessage(role = msg.role.wireName, content = msg.content))
            }
        }

        val payload = OllamaChatRequest(
            model = model,
            messages = messages,
            stream = true
        )

        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/x-ndjson")
            .post(
                json.encodeToString(OllamaChatRequest.serializer(), payload)
                    .toRequestBody(JSON_MEDIA_TYPE)
            )

        val optionalToken = apiKeyProvider()?.trim()
        if (!optionalToken.isNullOrEmpty()) {
            reqBuilder.addHeader("Authorization", "Bearer $optionalToken")
        }

        emit(AiStreamEvent.Started(providerId = providerId, model = model))

        val call = httpClient.newCall(reqBuilder.build())
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val code = when (response.code) {
                        401, 403 -> AiErrorCode.AUTH_FAILED
                        429 -> AiErrorCode.RATE_LIMITED
                        in 500..599 -> AiErrorCode.NETWORK_ERROR
                        else -> AiErrorCode.INVALID_RESPONSE
                    }
                    emit(
                        AiStreamEvent.Error(
                            code = code,
                            message = "Ollama returned HTTP ${response.code}. Verify model '$model' is pulled.",
                            httpStatus = response.code
                        )
                    )
                    return@flow
                }

                val source = response.body?.source()
                if (source == null) {
                    emit(
                        AiStreamEvent.Error(
                            code = AiErrorCode.INVALID_RESPONSE,
                            message = "Empty response body from Ollama."
                        )
                    )
                    return@flow
                }

                val fullText = StringBuilder()
                var promptTokens = 0
                var completionTokens = 0

                while (!source.exhausted()) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line()?.trim() ?: break
                    if (line.isEmpty()) continue

                    val chunk = try {
                        json.decodeFromString(OllamaStreamChunk.serializer(), line)
                    } catch (_: Exception) {
                        emit(
                            AiStreamEvent.Error(
                                code = AiErrorCode.INVALID_RESPONSE,
                                message = "Malformed NDJSON chunk received from Ollama."
                            )
                        )
                        return@flow
                    }

                    val delta = chunk.message?.content.orEmpty()
                    if (delta.isNotEmpty()) {
                        fullText.append(delta)
                        emit(AiStreamEvent.Delta(delta))
                    }

                    if (chunk.done) {
                        promptTokens = chunk.promptEvalCount ?: promptTokens
                        completionTokens = chunk.evalCount ?: completionTokens
                        break
                    }
                }

                val latencyMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
                emit(
                    AiStreamEvent.Completed(
                        fullText = fullText.toString(),
                        promptTokens = promptTokens,
                        completionTokens = completionTokens,
                        totalTokens = promptTokens + completionTokens,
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
                    message = "Ollama request timed out. Ensure the server is running and reachable."
                )
            )
        } catch (_: IOException) {
            emit(
                AiStreamEvent.Error(
                    code = AiErrorCode.NETWORK_ERROR,
                    message = "Could not reach Ollama at $normalizedBase."
                )
            )
        } catch (_: Exception) {
            emit(
                AiStreamEvent.Error(
                    code = AiErrorCode.UNKNOWN,
                    message = "Unexpected error communicating with Ollama."
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        const val DEFAULT_BASE_URL = "http://127.0.0.1:11434"
        const val DEFAULT_MODEL = "qwen2.5:3b"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}

@Serializable
internal data class OllamaChatRequest(
    val model: String,
    val messages: List<OllamaMessage>,
    val stream: Boolean = true
)

@Serializable
internal data class OllamaMessage(
    val role: String,
    val content: String
)

@Serializable
internal data class OllamaStreamChunk(
    val message: OllamaMessage? = null,
    val done: Boolean = false,
    @SerialName("prompt_eval_count")
    val promptEvalCount: Int? = null,
    @SerialName("eval_count")
    val evalCount: Int? = null
)
