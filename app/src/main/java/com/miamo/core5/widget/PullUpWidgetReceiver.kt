package com.miamo.core5.widget

import android.content.Context
import android.content.Intent
import android.util.Log
import com.miamo.core5.di.HiltBroadcastReceiver
import com.miamo.core5.model.WorkoutSession
import com.miamo.core5.repository.ExerciseRepository
import com.miamo.core5.repository.UserProfileRepository
import com.miamo.core5.repository.WorkoutSessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

class PullUpWidgetReceiver : HiltBroadcastReceiver() {

    @Inject
    lateinit var workoutSessionRepository: WorkoutSessionRepository

    @Inject
    lateinit var userProfileRepository: UserProfileRepository

    @Inject
    lateinit var exerciseRepository: ExerciseRepository

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun getEntryPointClass(): Class<*> {
        return PullUpWidgetReceiverEntryPoint::class.java
    }

    override fun onReceiveAfterInjection(context: Context, intent: Intent) {
        when (intent.action) {
            PullUpCounterWidget.ACTION_ADD_REP -> {
                scope.launch {
                    logManualExerciseIncrement(context)
                }
            }
            PullUpCounterWidget.ACTION_SWITCH_EXERCISE -> {
                scope.launch {
                    cycleSelectedExercise(context)
                }
            }
        }
    }

    private suspend fun cycleSelectedExercise(context: Context) {
        exerciseRepository.ensureDefaultExercises()
        val exercises = exerciseRepository.getAllExercises().sortedBy { it.displayOrder }
        if (exercises.isEmpty()) return

        val currentName = PullUpCounterWidget.getSelectedExerciseName(context)
        val currentIndex = exercises.indexOfFirst { it.name.equals(currentName, ignoreCase = true) }
        val nextIndex = if (currentIndex == -1) 0 else (currentIndex + 1) % exercises.size
        val nextExercise = exercises[nextIndex]

        PullUpCounterWidget.setSelectedExerciseName(context, nextExercise.name)
        Log.d("PullUpWidgetReceiver", "Switched widget exercise to: ${nextExercise.name}")
        PullUpCounterWidget.updateAllWidgets(context)
    }

    private suspend fun logManualExerciseIncrement(context: Context) {
        val activeProfile = userProfileRepository.getActiveUserProfile()
        if (activeProfile == null) {
            Log.w("PullUpWidgetReceiver", "Kein aktives Profil gefunden.")
            return
        }

        exerciseRepository.ensureDefaultExercises()
        val selectedName = PullUpCounterWidget.getSelectedExerciseName(context)
        val exercise = exerciseRepository.getExerciseByName(selectedName)
            ?: exerciseRepository.getExerciseByName(PullUpCounterWidget.DEFAULT_EXERCISE_NAME)
            ?: exerciseRepository.getAllExercises().firstOrNull()

        if (exercise == null) {
            Log.w("PullUpWidgetReceiver", "Keine Übung in der Datenbank gefunden.")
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

        Log.d(
            "PullUpWidgetReceiver",
            "MANUELL: ${exercise.name} protokolliert für Profil ${activeProfile.name}"
        )

        PullUpCounterWidget.updateAllWidgets(context)
    }
}
