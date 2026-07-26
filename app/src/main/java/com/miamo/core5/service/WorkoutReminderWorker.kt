package com.miamo.core5.service

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.miamo.core5.repository.UserProfileRepository
import com.miamo.core5.repository.WorkoutSessionRepository
import com.miamo.core5.util.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@HiltWorker
class WorkoutReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val userProfileRepository: UserProfileRepository,
    private val workoutSessionRepository: WorkoutSessionRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        Log.d("WorkoutReminderWorker", "Starting workout reminder check")
        
        try {
            val activeProfile = userProfileRepository.getActiveUserProfile()
            if (activeProfile == null || !activeProfile.workoutReminderEnabled) {
                Log.d("WorkoutReminderWorker", "Reminder disabled or no active profile")
                return Result.success()
            }

            val profileId = activeProfile.id
            val sessions = workoutSessionRepository.getSessionsForProfile(profileId)
            
            val today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            val hasWorkedOutToday = sessions.any { session ->
                val sessionDate = java.time.Instant.ofEpochMilli(session.timestamp)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                sessionDate == today
            }

            if (!hasWorkedOutToday) {
                Log.d("WorkoutReminderWorker", "User hasn't worked out today, showing notification")
                val notificationHelper = NotificationHelper(applicationContext)
                notificationHelper.showWorkoutReminder(activeProfile.name)
            } else {
                Log.d("WorkoutReminderWorker", "User already worked out today")
            }

            return Result.success()
        } catch (e: Exception) {
            Log.e("WorkoutReminderWorker", "Error checking for workout reminder", e)
            return Result.retry()
        }
    }
}
