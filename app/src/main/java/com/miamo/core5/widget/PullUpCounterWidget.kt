package com.miamo.core5.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.miamo.core5.R
import com.miamo.core5.repository.UserProfileRepository
import com.miamo.core5.repository.WorkoutSessionRepository
import com.miamo.core5.repository.ExerciseRepository
import dagger.hilt.EntryPoints
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

class PullUpCounterWidget : AppWidgetProvider() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Called when the widget is created and at every updatePeriodMillis
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        android.util.Log.d("PullUpCounterWidget", "onUpdate triggered for ${appWidgetIds.size} widgets")
        scope.launch {
            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }
    }

    private suspend fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        // Use Hilt EntryPoint to get dependencies
        val hiltEntryPoint = EntryPoints.get(
            context.applicationContext,
            ExtendedWidgetEntryPoint::class.java
        )
        val workoutSessionRepository = hiltEntryPoint.workoutSessionRepository()
        val userProfileRepository = hiltEntryPoint.userProfileRepository()

        val remoteViews = RemoteViews(context.packageName, R.layout.widget_pullup_counter)

        // 1. Get today's pull-up count for the active user
        val activeProfile = userProfileRepository.getActiveUserProfile()
        val repsToday = if (activeProfile != null) {
            // Get start of today in milliseconds
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfToday = calendar.timeInMillis

            // Use the dedicated method that finds Pull-ups via subquery
            workoutSessionRepository.getPullUpRepsForProfileSince(
                activeProfile.id,
                startOfToday
            )
        } else {
            0
        }
        remoteViews.setTextViewText(R.id.widget_rep_count, repsToday.toString())

        // 2. Set up the PendingIntent for the button click
        val addRepIntent = Intent(context, PullUpWidgetReceiver::class.java).apply {
            action = ACTION_ADD_REP
        }
        val addRepPendingIntent = PendingIntent.getBroadcast(
            context,
            0, // requestCode
            addRepIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        remoteViews.setOnClickPendingIntent(R.id.widget_button_add_rep, addRepPendingIntent)

        // Instruct the widget manager to update the widget
        appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
    }

    companion object {
        const val ACTION_ADD_REP = "com.miamo.core5.widget.ACTION_ADD_REP"

        // Helper function to allow external classes (like the receiver) to trigger an update
        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, PullUpCounterWidget::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)

            if (appWidgetIds.isNotEmpty()) {
                val intent = Intent(context, PullUpCounterWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}

