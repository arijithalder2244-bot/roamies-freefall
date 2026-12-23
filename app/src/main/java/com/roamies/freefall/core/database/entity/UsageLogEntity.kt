package com.roamies.freefall.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "usage_logs",
    indices = [Index(value = ["created_at_ms"]), Index(value = ["provider_id"])]
)
data class UsageLogEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "provider_id")
    val providerId: String,
    @ColumnInfo(name = "model_name")
    val modelName: String,
    @ColumnInfo(name = "prompt_tokens")
    val promptTokens: Int = 0,
    @ColumnInfo(name = "completion_tokens")
    val completionTokens: Int = 0,
    @ColumnInfo(name = "total_tokens")
    val totalTokens: Int = 0,
    @ColumnInfo(name = "latency_ms")
    val latencyMs: Long = 0L,
    val succeeded: Boolean = true,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long
)
