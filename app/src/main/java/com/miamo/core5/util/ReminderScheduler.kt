package com.miamo.core5.util

import android.content.Context
import android.util.Log
import androidx.work.*
import com.miamo.core5.service.WorkoutReminderWorker
import com.miamo.core5.service.WidgetMidnightResetWorker
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val WORK_NAME = "workout_reminder_work"

    fun scheduleReminder(context: Context, reminderTime: String) {
        Log.d("ReminderScheduler", "Scheduling reminder for $reminderTime")
        
        val workManager = WorkManager.getInstance(context)
        
        // Parse the reminder time (format HH:mm)
        val timeParts = reminderTime.split(":")
        val hour = timeParts[0].toInt()
        val minute = timeParts[1].toInt()
        
        val now = LocalDateTime.now()
        var scheduledTime = LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour, minute))
        
        // If the time has already passed today, schedule for tomorrow
        if (scheduledTime.isBefore(now)) {
            scheduledTime = scheduledTime.plusDays(1)
        }
        
        val delay = Duration.between(now, scheduledTime).toMillis()
        Log.d("ReminderScheduler", "Delay until first reminder: ${delay / 1000} seconds")

        val workRequest = PeriodicWorkRequestBuilder<WorkoutReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.MINUTES)
            .addTag("reminder")
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    fun cancelReminder(context: Context) {
        Log.d("ReminderScheduler", "Cancelling reminder")
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private const val RESET_WORK_NAME = "widget_midnight_reset_work"

    fun scheduleMidnightWidgetReset(context: Context) {
        Log.d("ReminderScheduler", "Scheduling midnight widget reset")
        
        val workManager = WorkManager.getInstance(context)
        
        val now = LocalDateTime.now()
        // Schedule for 00:01 AM
        var scheduledTime = LocalDateTime.of(now.toLocalDate(), LocalTime.of(0, 1))
        
        // If it's already past 00:01 AM today, schedule for tomorrow
        if (scheduledTime.isBefore(now)) {
            scheduledTime = scheduledTime.plusDays(1)
        }
        
        val delay = Duration.between(now, scheduledTime).toMillis()
        Log.d("ReminderScheduler", "Delay until midnight reset: ${delay / 1000} seconds")

        val workRequest = PeriodicWorkRequestBuilder<WidgetMidnightResetWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag("widget_reset")
            .build()

        workManager.enqueueUniquePeriodicWork(
            RESET_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP, // Keep existing so we don't reset the timer unnecessarily on every app start
            workRequest
        )
    }
}
