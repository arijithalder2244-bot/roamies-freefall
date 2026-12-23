package com.roamies.freefall.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "skills",
    indices = [Index(value = ["category"])]
)
data class SkillEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    /** Prompt template or documented workflow instructions (never arbitrary shell commands). */
    @ColumnInfo(name = "prompt_template")
    val promptTemplate: String,
    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean = true,
    /** True if the user explicitly approved running this skill. */
    @ColumnInfo(name = "is_trusted")
    val isTrusted: Boolean = false,
    @ColumnInfo(name = "last_run_at_ms")
    val lastRunAtMs: Long? = null,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long
)
