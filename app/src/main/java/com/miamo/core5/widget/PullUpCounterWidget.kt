package com.miamo.core5.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.edit
import com.miamo.core5.R
import dagger.hilt.EntryPoints
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

class PullUpCounterWidget : AppWidgetProvider() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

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
        val hiltEntryPoint = EntryPoints.get(
            context.applicationContext,
            ExtendedWidgetEntryPoint::class.java
        )
        val workoutSessionRepository = hiltEntryPoint.workoutSessionRepository()
        val userProfileRepository = hiltEntryPoint.userProfileRepository()
        val exerciseRepository = hiltEntryPoint.exerciseRepository()

        val remoteViews = RemoteViews(context.packageName, R.layout.widget_pullup_counter)

        // Ensure default exercises exist and resolve the currently selected widget exercise
        exerciseRepository.ensureDefaultExercises()
        val allExercises = exerciseRepository.getAllExercises().sortedBy { it.displayOrder }
        val selectedName = getSelectedExerciseName(context)
        val selectedExercise = allExercises.find { it.name.equals(selectedName, ignoreCase = true) }
            ?: allExercises.find { it.name.equals(DEFAULT_EXERCISE_NAME, ignoreCase = true) }
            ?: allExercises.firstOrNull()

        val isTimed = selectedExercise?.type.equals("timed", ignoreCase = true)
        val title = selectedExercise?.name ?: DEFAULT_EXERCISE_NAME
        remoteViews.setTextViewText(R.id.widget_title, title)
        remoteViews.setTextViewText(
            R.id.widget_reps_today_label,
            if (isTimed) "Sek. heute (+10s)" else "Wdh. heute (+1)"
        )

        val activeProfile = userProfileRepository.getActiveUserProfile()
        val valueToday = if (activeProfile != null && selectedExercise != null) {
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfToday = calendar.timeInMillis

            if (isTimed) {
                workoutSessionRepository.getTotalDurationForExerciseSince(
                    activeProfile.id,
                    selectedExercise.id,
                    startOfToday
                )
            } else {
                workoutSessionRepository.getTotalRepsForExerciseSince(
                    activeProfile.id,
                    selectedExercise.id,
                    startOfToday
                )
            }
        } else {
            0
        }

        remoteViews.setTextViewText(
            R.id.widget_rep_count,
            if (isTimed) "${valueToday}s" else valueToday.toString()
        )

        // PendingIntent for adding rep / +10s
        val addRepIntent = Intent(context, PullUpWidgetReceiver::class.java).apply {
            action = ACTION_ADD_REP
        }
        val addRepPendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            addRepIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        remoteViews.setOnClickPendingIntent(R.id.widget_button_add_rep, addRepPendingIntent)

        // PendingIntent for switching exercise (title or cycle button)
        val switchIntent = Intent(context, PullUpWidgetReceiver::class.java).apply {
            action = ACTION_SWITCH_EXERCISE
        }
        val switchPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            switchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        remoteViews.setOnClickPendingIntent(R.id.widget_button_switch, switchPendingIntent)
        remoteViews.setOnClickPendingIntent(R.id.widget_title, switchPendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
    }

    companion object {
        const val ACTION_ADD_REP = "com.miamo.core5.widget.ACTION_ADD_REP"
        const val ACTION_SWITCH_EXERCISE = "com.miamo.core5.widget.ACTION_SWITCH_EXERCISE"
        private const val WIDGET_PREFS = "core5_widget_prefs"
        private const val KEY_SELECTED_EXERCISE = "selected_exercise_name"
        const val DEFAULT_EXERCISE_NAME = "Pull-ups"
        const val TIMED_INCREMENT_SECONDS = 10

        fun getSelectedExerciseName(context: Context): String {
            return context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_SELECTED_EXERCISE, DEFAULT_EXERCISE_NAME)
                ?: DEFAULT_EXERCISE_NAME
        }

        fun setSelectedExerciseName(context: Context, exerciseName: String) {
            context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE).edit {
                putString(KEY_SELECTED_EXERCISE, exerciseName)
            }
        }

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
