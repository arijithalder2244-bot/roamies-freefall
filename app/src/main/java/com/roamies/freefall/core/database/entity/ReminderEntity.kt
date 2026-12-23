package com.roamies.freefall.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reminders",
    indices = [Index(value = ["due_at_ms"]), Index(value = ["is_completed"])]
)
data class ReminderEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val notes: String? = null,
    @ColumnInfo(name = "due_at_ms")
    val dueAtMs: Long,
    /** Recurrence rule: "NONE", "DAILY", "WEEKLY", "WEEKDAYS", or "MONTHLY". */
    @ColumnInfo(name = "recurrence_rule")
    val recurrenceRule: String = "NONE",
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,
    @ColumnInfo(name = "completed_at_ms")
    val completedAtMs: Long? = null,
    @ColumnInfo(name = "work_request_id")
    val workRequestId: String? = null,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long
)
