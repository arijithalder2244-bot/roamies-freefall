package com.roamies.freefall.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "memories",
    indices = [Index(value = ["category"])]
)
data class MemoryEntity(
    @PrimaryKey
    val id: String,
    /** User-facing category such as "preference", "project", "fact", or "summary". */
    val category: String,
    val title: String,
    val content: String,
    /** True only when the user explicitly approved persisting this item. */
    @ColumnInfo(name = "user_approved")
    val userApproved: Boolean = true,
    /** Optional source conversation ID; null if manually added by the user. */
    @ColumnInfo(name = "source_conversation_id")
    val sourceConversationId: String? = null,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long
)
