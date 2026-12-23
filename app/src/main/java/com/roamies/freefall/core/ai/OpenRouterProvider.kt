package com.roamies.freefall.core.ai

import okhttp3.OkHttpClient

/**
 * OpenRouter provider built on OpenAICompatibleProvider.
 * Requires HTTPS and an API key stored in SecureCredentialVault.
 */
class OpenRouterProvider(
    httpClient: OkHttpClient,
    apiKeyProvider: () -> String?,
    baseUrl: String = DEFAULT_BASE_URL,
    defaultModel: String = DEFAULT_MODEL
) : OpenAICompatibleProvider(
    httpClient = httpClient,
    apiKeyProvider = apiKeyProvider,
    providerId = "openrouter",
    displayName = "OpenRouter",
    baseUrl = baseUrl,
    defaultModel = defaultModel,
    requiresApiKey = true,
    allowLocalHttp = false,
    extraHeaders = mapOf(
        "X-Title" to "Roamies Freefall"
    )
) {
    companion object {
        const val DEFAULT_BASE_URL = "https://openrouter.ai/api/v1"
        const val DEFAULT_MODEL = "google/gemini-2.5-flash"
    }
}
