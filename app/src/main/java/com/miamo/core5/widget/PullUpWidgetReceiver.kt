package com.miamo.core5.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.miamo.core5.model.WorkoutSession
import dagger.hilt.EntryPoints
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PullUpWidgetReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != PullUpCounterWidget.ACTION_ADD_REP &&
            action != PullUpCounterWidget.ACTION_SWITCH_EXERCISE
        ) {
            return
        }

        val pendingResult = goAsync()
        scope.launch {
            try {
                // Direct Hilt EntryPoint lookup (no reflection -> 100% safe under R8 minification)
                val entryPoint = EntryPoints.get(
                    context.applicationContext,
                    PullUpWidgetReceiverEntryPoint::class.java
                )
                when (action) {
                    PullUpCounterWidget.ACTION_ADD_REP -> logManualExerciseIncrement(context, entryPoint)
                    PullUpCounterWidget.ACTION_SWITCH_EXERCISE -> cycleSelectedExercise(context, entryPoint)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling widget action: $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun cycleSelectedExercise(
        context: Context,
        entryPoint: PullUpWidgetReceiverEntryPoint
    ) {
        val exerciseRepository = entryPoint.exerciseRepository()
        exerciseRepository.ensureDefaultExercises()
        val exercises = exerciseRepository.getAllExercises().sortedBy { it.displayOrder }
        if (exercises.isEmpty()) return

        val currentName = PullUpCounterWidget.getSelectedExerciseName(context)
        val nextName = PullUpCounterWidget.nextExerciseName(
            orderedNames = exercises.map { it.name },
            currentName = currentName
        ) ?: return

        PullUpCounterWidget.setSelectedExerciseName(context, nextName)
        Log.d(TAG, "Switched widget exercise to: $nextName")
        PullUpCounterWidget.updateAllWidgetsNow(context)
    }

    private suspend fun logManualExerciseIncrement(
        context: Context,
        entryPoint: PullUpWidgetReceiverEntryPoint
    ) {
        val userProfileRepository = entryPoint.userProfileRepository()
        val exerciseRepository = entryPoint.exerciseRepository()
        val workoutSessionRepository = entryPoint.workoutSessionRepository()

        val activeProfile = userProfileRepository.getActiveUserProfile()
        if (activeProfile == null) {
            Log.w(TAG, "No active profile found for widget quick-log.")
            PullUpCounterWidget.updateAllWidgetsNow(context)
            return
        }

        exerciseRepository.ensureDefaultExercises()
        val selectedName = PullUpCounterWidget.getSelectedExerciseName(context)
        val exercise = exerciseRepository.getExerciseByName(selectedName)
            ?: exerciseRepository.getExerciseByName(PullUpCounterWidget.DEFAULT_EXERCISE_NAME)
            ?: exerciseRepository.getAllExercises().firstOrNull()

        if (exercise == null) {
            Log.w(TAG, "No exercise found in database for widget quick-log.")
            return
        }

        val isTimed = exercise.type.equals("timed", ignoreCase = true)
        val session = WorkoutSession(
            profileId = activeProfile.id,
            exerciseId = exercise.id,
            reps = if (isTimed) 0 else 1,
            durationSeconds = if (isTimed) PullUpCounterWidget.TIMED_INCREMENT_SECONDS else 0,
            timestamp = System.currentTimeMillis(),
            notes = "Widget Quick-Log"
        )
        workoutSessionRepository.insertSession(session)

        Log.d(TAG, "Widget logged ${exercise.name} for profile ${activeProfile.name}")
        PullUpCounterWidget.updateAllWidgetsNow(context)
    }

    companion object {
        private const val TAG = "PullUpWidgetReceiver"
    }
}
