package com.roamies.freefall.core.ai

import com.roamies.freefall.core.database.entity.ProviderEntity
import com.roamies.freefall.core.security.SecureCredentialVault
import okhttp3.OkHttpClient

/**
 * Resolves all supported AiProvider implementations using SecureCredentialVault
 * for credentials. Never silently switches providers on failure.
 */
class AiProviderRegistry(
    private val httpClient: OkHttpClient,
    private val credentialVault: SecureCredentialVault,
    val demoProvider: DemoProvider = DemoProvider()
) {

    fun resolve(entity: ProviderEntity?): AiProvider {
        if (entity == null) return demoProvider
        return when (entity.providerType.lowercase()) {
            "demo" -> demoProvider

            "gemini" -> GeminiProvider(
                httpClient = httpClient,
                apiKeyProvider = { credentialVault.getApiKey(entity.id) },
                baseUrl = entity.baseUrl.ifBlank { GeminiProvider.DEFAULT_BASE_URL },
                defaultModel = entity.defaultModel.ifBlank { GeminiProvider.DEFAULT_MODEL }
            )

            "openrouter" -> OpenRouterProvider(
                httpClient = httpClient,
                apiKeyProvider = { credentialVault.getApiKey(entity.id) },
                baseUrl = entity.baseUrl.ifBlank { OpenRouterProvider.DEFAULT_BASE_URL },
                defaultModel = entity.defaultModel.ifBlank { OpenRouterProvider.DEFAULT_MODEL }
            )

            "ollama" -> OllamaProvider(
                httpClient = httpClient,
                baseUrl = entity.baseUrl.ifBlank { OllamaProvider.DEFAULT_BASE_URL },
                defaultModel = entity.defaultModel.ifBlank { OllamaProvider.DEFAULT_MODEL },
                apiKeyProvider = { credentialVault.getApiKey(entity.id) }
            )

            "openai_compat" -> OpenAICompatibleProvider(
                httpClient = httpClient,
                apiKeyProvider = { credentialVault.getApiKey(entity.id) },
                providerId = entity.id,
                displayName = entity.displayName,
                baseUrl = entity.baseUrl.ifBlank { OpenAICompatibleProvider.DEFAULT_BASE_URL },
                defaultModel = entity.defaultModel.ifBlank { OpenAICompatibleProvider.DEFAULT_MODEL },
                requiresApiKey = entity.requiresApiKey,
                allowLocalHttp = true
            )

            else -> UnsupportedProvider(entity.id, entity.displayName, entity.defaultModel)
        }
    }

    private class UnsupportedProvider(
        override val providerId: String,
        override val displayName: String,
        override val defaultModel: String
    ) : AiProvider {
        override val requiresApiKey: Boolean = false
        override fun streamChat(request: AiRequest) = kotlinx.coroutines.flow.flowOf(
            AiStreamEvent.Error(
                code = AiErrorCode.UNSUPPORTED_PROVIDER,
                message = "Provider '$displayName' is not supported in this build."
            )
        )
    }
}
