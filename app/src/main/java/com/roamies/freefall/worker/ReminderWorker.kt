package com.roamies.freefall.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.roamies.freefall.RoamiesApp
import com.roamies.freefall.service.notification.ReminderNotificationHelper

/**
 * Executes a due reminder: verifies it is still active in Room, displays a
 * private-visibility notification, and reschedules recurring reminders.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val reminderId = inputData.getString(ReminderScheduler.KEY_REMINDER_ID)
            ?: return Result.failure()

        val repo = RoamiesApp.instance.container.reminderRepository
        val reminder = repo.getById(reminderId) ?: return Result.success()
        if (reminder.isCompleted) return Result.success()

        ReminderNotificationHelper.showReminderNotification(
            context = applicationContext,
            reminderId = reminder.id,
            title = reminder.title,
            notes = reminder.notes
        )

        val nowMs = System.currentTimeMillis()
        val nextDue = ReminderRecurrence.nextDueMs(
            currentDueMs = reminder.dueAtMs,
            rule = reminder.recurrenceRule,
            nowMs = nowMs
        )

        if (nextDue != null) {
            val rescheduled = reminder.copy(dueAtMs = nextDue)
            val workId = ReminderScheduler.schedule(applicationContext, rescheduled, nowMs)
            repo.save(rescheduled.copy(workRequestId = workId))
        } else {
            repo.setCompleted(reminder.id, completed = true, nowMs = nowMs)
        }

        return Result.success()
    }
}
