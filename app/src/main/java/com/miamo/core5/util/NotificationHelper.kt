package com.miamo.core5.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.miamo.core5.MainActivity
import com.miamo.core5.R

class NotificationHelper(private val context: Context) {

    companion object {
        const val REMINDER_CHANNEL_ID = "workout_reminder_channel"
        const val REMINDER_NOTIFICATION_ID = 1001
        const val STREAK_CHANNEL_ID = "workout_streak_channel"
        const val STREAK_NOTIFICATION_ID = 1002
    }

    fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Reminder Channel
            val reminderName = "Workout Reminder"
            val reminderDesc = "Notifications to remind you to workout"
            val reminderChannel = NotificationChannel(REMINDER_CHANNEL_ID, reminderName, NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = reminderDesc
            }
            notificationManager.createNotificationChannel(reminderChannel)

            // Streak Channel
            val streakName = "Workout Streaks & Achievements"
            val streakDesc = "Celebrate your workout consistency and records"
            val streakChannel = NotificationChannel(STREAK_CHANNEL_ID, streakName, NotificationManager.IMPORTANCE_HIGH).apply {
                description = streakDesc
                enableLights(true)
                lightColor = android.graphics.Color.YELLOW
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(streakChannel)
        }
    }

    fun showWorkoutReminder(userName: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_fitness)
            .setContentTitle("Zeit für dein Workout!")
            .setContentText("Hey $userName, du hast heute noch nicht trainiert. Los geht's!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(context)) {
            try {
                notify(REMINDER_NOTIFICATION_ID, builder.build())
            } catch (e: SecurityException) {
                // Permission not granted on Android 13+
            }
        }
    }

    fun showStreakNotification(userName: String, streakCount: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = when {
            streakCount == 1 -> "Erster Schritt getan!"
            streakCount % 7 == 0 -> "Wochen-Meilenstein!"
            streakCount % 30 == 0 -> "Monats-Legende!"
            else -> "Streak geht weiter!"
        }

        val message = when {
            streakCount == 1 -> "Super $userName! Dein Streak hat heute begonnen."
            streakCount == 7 -> "7 Tage in Folge! Du bist eine Maschine!"
            streakCount % 7 == 0 -> "$streakCount Tage Streak! Wahnsinnige Leistung!"
            else -> "Klasse! Du bist jetzt bei $streakCount Tagen in Folge."
        }

        val builder = NotificationCompat.Builder(context, STREAK_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_achievement_personal_record)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(context)) {
            try {
                notify(STREAK_NOTIFICATION_ID, builder.build())
            } catch (e: SecurityException) {
                // Permission not granted
            }
        }
    }
}
