package com.roamies.freefall.feature.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roamies.freefall.RoamiesApp
import com.roamies.freefall.core.ai.ConnectionTestResult
import com.roamies.freefall.core.ai.EndpointValidator
import com.roamies.freefall.core.database.entity.ProviderEntity
import com.roamies.freefall.core.security.SecureCredentialVault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class ModelViewModel : ViewModel() {

    private val container = RoamiesApp.instance.container
    private val _uiState = MutableStateFlow(ModelUiState())
    val uiState: StateFlow<ModelUiState> = _uiState.asStateFlow()

    init {
        observeProviders()
    }

    private fun observeProviders() {
        viewModelScope.launch {
            container.providerRepository.observeAll().collect { entities ->
                val items = entities.map { entity ->
                    val stored = container.credentialVault.getApiKey(entity.id)
                    ProviderUiItem(
                        entity = entity,
                        maskedKeyLabel = SecureCredentialVault.maskSecret(stored),
                        hasKeySaved = !stored.isNullOrBlank()
                    )
                }
                _uiState.update { state ->
                    val currentId = if (items.any { it.entity.id == state.selectedProviderId }) {
                        state.selectedProviderId
                    } else {
                        items.firstOrNull { it.entity.isActive }?.entity?.id
                            ?: items.firstOrNull()?.entity?.id
                            ?: "demo"
                    }
                    val selected = items.firstOrNull { it.entity.id == currentId }?.entity
                    state.copy(
                        providers = items,
                        selectedProviderId = currentId,
                        editModelName = state.editModelName.ifBlank { selected?.defaultModel.orEmpty() },
                        editBaseUrl = state.editBaseUrl.ifBlank { selected?.baseUrl.orEmpty() }
                    )
                }
            }
        }
    }

    fun selectProvider(providerId: String) {
        val selected = _uiState.value.providers.firstOrNull { it.entity.id == providerId }?.entity ?: return
        _uiState.update {
            it.copy(
                selectedProviderId = providerId,
                editModelName = selected.defaultModel,
                editBaseUrl = selected.baseUrl,
                editApiKeyInput = "",
                statusMessage = null,
                errorMessage = null,
                testBanner = null
            )
        }
    }

    fun onModelNameChanged(value: String) {
        _uiState.update { it.copy(editModelName = value, errorMessage = null) }
    }

    fun onBaseUrlChanged(value: String) {
        _uiState.update { it.copy(editBaseUrl = value, errorMessage = null) }
    }

    fun onApiKeyInputChanged(value: String) {
        _uiState.update { it.copy(editApiKeyInput = value, errorMessage = null) }
    }

    fun setActiveProvider(providerId: String) {
        viewModelScope.launch {
            container.providerRepository.setActive(providerId)
            container.preferencesManager.setActiveProviderId(providerId)
            _uiState.update {
                it.copy(
                    statusMessage = "Active provider updated.",
                    errorMessage = null
                )
            }
        }
    }

    fun saveConfiguration() {
        val item = _uiState.value.selectedItem ?: return
        val entity = item.entity
        val modelName = _uiState.value.editModelName.trim()
        val baseUrl = _uiState.value.editBaseUrl.trim()
        val keyInput = _uiState.value.editApiKeyInput.trim()

        if (modelName.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Model name cannot be empty.") }
            return
        }

        if (entity.providerType != "demo") {
            val allowLocalHttp = entity.providerType in setOf("ollama", "openai_compat")
            val check = EndpointValidator.validate(baseUrl, allowLocalHttp = allowLocalHttp)
            if (check is EndpointValidator.Result.Invalid) {
                _uiState.update { it.copy(errorMessage = check.reason) }
                return
            }
        }

        viewModelScope.launch {
            val updated = entity.copy(
                defaultModel = modelName,
                baseUrl = if (entity.providerType == "demo") "" else baseUrl.trimEnd('/'),
                updatedAtMs = System.currentTimeMillis()
            )
            container.providerRepository.save(updated)

            if (keyInput.isNotEmpty()) {
                container.credentialVault.saveApiKey(entity.id, keyInput)
            }

            _uiState.update {
                it.copy(
                    editApiKeyInput = "",
                    statusMessage = if (keyInput.isNotEmpty()) {
                        "Configuration saved. API key encrypted in Android Keystore."
                    } else {
                        "Configuration saved."
                    },
                    errorMessage = null
                )
            }
        }
    }

    fun removeApiKey(providerId: String) {
        container.credentialVault.removeApiKey(providerId)
        _uiState.update { state ->
            state.copy(
                providers = state.providers.map { item ->
                    if (item.entity.id == providerId) {
                        item.copy(maskedKeyLabel = "Not configured", hasKeySaved = false)
                    } else {
                        item
                    }
                },
                statusMessage = "API key removed from Keystore.",
                errorMessage = null
            )
        }
    }

    fun testConnection() {
        val item = _uiState.value.selectedItem ?: return
        val effectiveEntity = item.entity.copy(
            defaultModel = _uiState.value.editModelName.trim().ifBlank { item.entity.defaultModel },
            baseUrl = _uiState.value.editBaseUrl.trim().ifBlank { item.entity.baseUrl }
        )

        _uiState.update {
            it.copy(
                testBanner = TestBannerState(
                    providerId = effectiveEntity.id,
                    isTesting = true,
                    message = "Testing ${effectiveEntity.displayName}…"
                )
            )
        }

        viewModelScope.launch {
            when (val result = container.connectionTester.test(effectiveEntity)) {
                is ConnectionTestResult.Success -> _uiState.update {
                    it.copy(
                        testBanner = TestBannerState(
                            providerId = effectiveEntity.id,
                            isTesting = false,
                            isSuccess = true,
                            message = result.message
                        )
                    )
                }
                is ConnectionTestResult.Failure -> _uiState.update {
                    it.copy(
                        testBanner = TestBannerState(
                            providerId = effectiveEntity.id,
                            isTesting = false,
                            isSuccess = false,
                            message = result.message
                        )
                    )
                }
            }
        }
    }

    fun addCustomOpenAiServer(name: String, baseUrl: String, model: String) {
        val trimmedName = name.trim()
        val trimmedModel = model.trim()
        if (trimmedName.isEmpty() || trimmedModel.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Enter a server name and model.") }
            return
        }
        val check = EndpointValidator.validate(baseUrl, allowLocalHttp = true)
        if (check is EndpointValidator.Result.Invalid) {
            _uiState.update { it.copy(errorMessage = check.reason) }
            return
        }

        val normalized = (check as EndpointValidator.Result.Valid).normalizedUrl
        val id = "custom_${UUID.randomUUID().toString().take(8)}"
        val entity = ProviderEntity(
            id = id,
            providerType = "openai_compat",
            displayName = trimmedName,
            baseUrl = normalized,
            defaultModel = trimmedModel,
            supportsVision = false,
            supportsStreaming = true,
            requiresApiKey = !EndpointValidator.isLoopbackHost(
                normalized.substringAfter("://").substringBefore("/").substringBefore(":")
            ),
            isEnabled = true,
            isActive = false,
            updatedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            container.providerRepository.save(entity)
            selectProvider(id)
            _uiState.update { it.copy(statusMessage = "Added custom server '$trimmedName'.") }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
