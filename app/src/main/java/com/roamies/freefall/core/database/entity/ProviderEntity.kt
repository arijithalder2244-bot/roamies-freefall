package com.roamies.freefall.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey
    val id: String,
    /** "demo", "gemini", "openai_compat", "openrouter", or "ollama". */
    @ColumnInfo(name = "provider_type")
    val providerType: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    /** Endpoint URL without any embedded API key. */
    @ColumnInfo(name = "base_url")
    val baseUrl: String,
    @ColumnInfo(name = "default_model")
    val defaultModel: String,
    @ColumnInfo(name = "supports_vision")
    val supportsVision: Boolean = false,
    @ColumnInfo(name = "supports_streaming")
    val supportsStreaming: Boolean = true,
    @ColumnInfo(name = "requires_api_key")
    val requiresApiKey: Boolean = true,
    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean = true,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = false,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long
)
