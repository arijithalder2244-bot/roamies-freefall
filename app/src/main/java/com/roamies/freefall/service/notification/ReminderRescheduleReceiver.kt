package com.roamies.freefall.service.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.roamies.freefall.RoamiesApp
import com.roamies.freefall.worker.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Reschedules active reminders after device reboot, manual clock adjustment,
 * or timezone changes.
 */
class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = RoamiesApp.instance.container.reminderRepository
                val active = repo.observeActive().first()
                val nowMs = System.currentTimeMillis()
                active.forEach { reminder ->
                    ReminderScheduler.schedule(context, reminder, nowMs)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}
