package com.roamies.freefall.feature.model

import com.roamies.freefall.core.database.entity.ProviderEntity

data class ProviderUiItem(
    val entity: ProviderEntity,
    val maskedKeyLabel: String,
    val hasKeySaved: Boolean
)

data class TestBannerState(
    val providerId: String,
    val isTesting: Boolean = false,
    val isSuccess: Boolean? = null,
    val message: String = ""
)

data class ModelUiState(
    val providers: List<ProviderUiItem> = emptyList(),
    val selectedProviderId: String = "demo",
    val editModelName: String = "",
    val editBaseUrl: String = "",
    val editApiKeyInput: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val testBanner: TestBannerState? = null
) {
    val selectedItem: ProviderUiItem?
        get() = providers.firstOrNull { it.entity.id == selectedProviderId }
            ?: providers.firstOrNull()
}
