package com.roamies.freefall.worker

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

/**
 * Pure-Kotlin recurrence calculator handling one-time and recurring reminders
 * across timezones and missed-reminder catch-up.
 */
object ReminderRecurrence {

    val SUPPORTED_RULES: List<String> = listOf("NONE", "DAILY", "WEEKLY", "WEEKDAYS", "MONTHLY")

    /**
     * Computes the next due timestamp after [currentDueMs] for [rule],
     * or returns null for one-time ("NONE") reminders.
     */
    fun nextDueMs(
        currentDueMs: Long,
        rule: String,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMs: Long = System.currentTimeMillis()
    ): Long? {
        val normalized = rule.uppercase().trim()
        if (normalized == "NONE" || normalized.isEmpty()) return null

        var next = Instant.ofEpochMilli(currentDueMs).atZone(zoneId)
        var safetyIterations = 0
        do {
            next = when (normalized) {
                "DAILY" -> next.plusDays(1)
                "WEEKLY" -> next.plusWeeks(1)
                "WEEKDAYS" -> {
                    var candidate = next.plusDays(1)
                    while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
                        candidate = candidate.plusDays(1)
                    }
                    candidate
                }
                "MONTHLY" -> next.plusMonths(1)
                else -> return null
            }
            safetyIterations++
        } while (next.toInstant().toEpochMilli() <= nowMs && safetyIterations < 366)

        return next.toInstant().toEpochMilli()
    }
}
