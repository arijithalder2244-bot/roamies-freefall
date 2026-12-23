package com.roamies.freefall.core.ai

import com.roamies.freefall.core.database.entity.ProviderEntity
import com.roamies.freefall.core.security.SecureCredentialVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException

sealed class ConnectionTestResult {
    data class Success(val latencyMs: Long, val message: String) : ConnectionTestResult()
    data class Failure(val code: AiErrorCode, val message: String) : ConnectionTestResult()
}

/**
 * Performs lightweight reachability/auth checks without sending user prompts,
 * memory facts, or private screen data.
 */
class ConnectionTester(
    private val httpClient: OkHttpClient,
    private val credentialVault: SecureCredentialVault
) {

    suspend fun test(provider: ProviderEntity): ConnectionTestResult = withContext(Dispatchers.IO) {
        if (provider.providerType.equals("demo", ignoreCase = true)) {
            return@withContext ConnectionTestResult.Success(
                latencyMs = 1L,
                message = "Offline DemoProvider is ready (no network needed)."
            )
        }

        val allowLocalHttp = provider.providerType.lowercase() in setOf("ollama", "openai_compat")
        val validated = EndpointValidator.validate(provider.baseUrl, allowLocalHttp = allowLocalHttp)
        if (validated is EndpointValidator.Result.Invalid) {
            return@withContext ConnectionTestResult.Failure(
                code = AiErrorCode.INVALID_RESPONSE,
                message = validated.reason
            )
        }

        val apiKey = credentialVault.getApiKey(provider.id)?.trim()
        if (provider.requiresApiKey && apiKey.isNullOrEmpty()) {
            return@withContext ConnectionTestResult.Failure(
                code = AiErrorCode.MISSING_API_KEY,
                message = "Save an API key first to test ${provider.displayName}."
            )
        }

        val base = (validated as EndpointValidator.Result.Valid).normalizedUrl
        val probeUrl = when (provider.providerType.lowercase()) {
            "gemini" -> "$base/v1beta/models"
            "ollama" -> "$base/api/tags"
            "openrouter", "openai_compat" -> if (base.endsWith("/v1")) "$base/models" else "$base/v1/models"
            else -> base
        }

        val reqBuilder = Request.Builder().url(probeUrl).get()
        if (!apiKey.isNullOrEmpty()) {
            if (provider.providerType.equals("gemini", ignoreCase = true)) {
                reqBuilder.addHeader("x-goog-api-key", apiKey)
            } else {
                reqBuilder.addHeader("Authorization", "Bearer $apiKey")
            }
        }

        val startedAt = System.currentTimeMillis()
        try {
            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                val latency = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
                when {
                    response.isSuccessful -> ConnectionTestResult.Success(
                        latencyMs = latency,
                        message = "Connected to ${provider.displayName} in ${latency} ms."
                    )
                    response.code == 401 || response.code == 403 -> ConnectionTestResult.Failure(
                        code = AiErrorCode.AUTH_FAILED,
                        message = "Authentication failed (${response.code}). Check your API key."
                    )
                    response.code == 429 -> ConnectionTestResult.Failure(
                        code = AiErrorCode.RATE_LIMITED,
                        message = "Rate limit reached (${response.code}). Endpoint is reachable."
                    )
                    else -> ConnectionTestResult.Failure(
                        code = AiErrorCode.INVALID_RESPONSE,
                        message = "Server responded with HTTP ${response.code}."
                    )
                }
            }
        } catch (_: SocketTimeoutException) {
            ConnectionTestResult.Failure(AiErrorCode.TIMEOUT, "Connection timed out.")
        } catch (_: IOException) {
            ConnectionTestResult.Failure(AiErrorCode.NETWORK_ERROR, "Could not reach ${provider.displayName}.")
        } catch (_: Exception) {
            ConnectionTestResult.Failure(AiErrorCode.UNKNOWN, "Unexpected connection test error.")
        }
    }
}
