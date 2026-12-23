package com.roamies.freefall.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "task_runs",
    indices = [Index(value = ["task_type"]), Index(value = ["started_at_ms"])]
)
data class TaskRunEntity(
    @PrimaryKey
    val id: String,
    /** "skill", "routine", "safety_check", "screen_ocr", or "planner". */
    @ColumnInfo(name = "task_type")
    val taskType: String,
    @ColumnInfo(name = "reference_id")
    val referenceId: String? = null,
    /** "PENDING", "AWAITING_CONFIRM", "APPROVED", "DENIED", "DONE", "FAILED", "CANCELLED". */
    val status: String,
    /** Redacted audit summary (never store passwords, raw API keys, or sensitive text). */
    val summary: String,
    @ColumnInfo(name = "error_message")
    val errorMessage: String? = null,
    @ColumnInfo(name = "started_at_ms")
    val startedAtMs: Long,
    @ColumnInfo(name = "finished_at_ms")
    val finishedAtMs: Long? = null
)
