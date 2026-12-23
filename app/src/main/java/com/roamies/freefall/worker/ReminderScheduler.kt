package com.roamies.freefall.worker

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.roamies.freefall.core.database.entity.ReminderEntity
import java.util.concurrent.TimeUnit

/**
 * Schedules, updates, and cancels unique WorkManager jobs for reminders.
 */
object ReminderScheduler {

    const val KEY_REMINDER_ID = "reminder_id"

    fun uniqueWorkName(reminderId: String): String = "reminder_$reminderId"

    fun schedule(
        context: Context,
        reminder: ReminderEntity,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val delayMs = (reminder.dueAtMs - nowMs).coerceAtLeast(0L)
        val input = Data.Builder()
            .putString(KEY_REMINDER_ID, reminder.id)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag("roamies_reminder")
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(
                uniqueWorkName(reminder.id),
                ExistingWorkPolicy.REPLACE,
                request
            )
        return request.id.toString()
    }

    fun cancel(context: Context, reminderId: String) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(uniqueWorkName(reminderId))
    }
}
