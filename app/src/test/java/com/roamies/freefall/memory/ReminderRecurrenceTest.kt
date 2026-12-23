package com.roamies.freefall.memory

import com.roamies.freefall.worker.ReminderRecurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderRecurrenceTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun oneTimeReminderReturnsNull() {
        val now = ZonedDateTime.of(2026, 12, 23, 9, 0, 0, 0, utc).toInstant().toEpochMilli()
        assertNull(ReminderRecurrence.nextDueMs(now, "NONE", utc, now))
    }

    @Test
    fun dailyReminderAdvancesToNextFutureDay() {
        val past = ZonedDateTime.of(2026, 12, 20, 9, 0, 0, 0, utc).toInstant().toEpochMilli()
        val now = ZonedDateTime.of(2026, 12, 23, 10, 0, 0, 0, utc).toInstant().toEpochMilli()
        val next = ReminderRecurrence.nextDueMs(past, "DAILY", utc, now)!!
        assertTrue(next > now)
        val nextDate = Instant.ofEpochMilli(next).atZone(utc)
        assertEquals(24, nextDate.dayOfMonth)
        assertEquals(9, nextDate.hour)
    }

    @Test
    fun weekdaysSkipsSaturdayAndSunday() {
        // Friday Dec 25, 2026 09:00 UTC -> Monday Dec 28, 2026 09:00 UTC
        val friday = ZonedDateTime.of(2026, 12, 25, 9, 0, 0, 0, utc).toInstant().toEpochMilli()
        val next = ReminderRecurrence.nextDueMs(friday, "WEEKDAYS", utc, friday)!!
        val nextZdt = Instant.ofEpochMilli(next).atZone(utc)
        assertEquals(DayOfWeek.MONDAY, nextZdt.dayOfWeek)
        assertEquals(28, nextZdt.dayOfMonth)
    }
}
