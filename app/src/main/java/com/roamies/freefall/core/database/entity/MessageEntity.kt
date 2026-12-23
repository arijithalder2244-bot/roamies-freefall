package com.roamies.freefall.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversation_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["conversation_id"])]
)
data class MessageEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "conversation_id")
    val conversationId: String,
    /** "user", "assistant", or "system" */
    val role: String,
    val content: String,
    /** Optional JSON payload for visual cards (charts, quizzes, timelines). */
    @ColumnInfo(name = "card_json")
    val cardJson: String? = null,
    @ColumnInfo(name = "token_count")
    val tokenCount: Int = 0,
    @ColumnInfo(name = "latency_ms")
    val latencyMs: Long? = null,
    @ColumnInfo(name = "is_error")
    val isError: Boolean = false,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long
)
