package com.miamo.core5.widget

import android.content.Context
import android.content.Intent
import android.util.Log
import com.miamo.core5.di.HiltBroadcastReceiver
import com.miamo.core5.repository.UserProfileRepository
import com.miamo.core5.repository.WorkoutSessionRepository
import com.miamo.core5.repository.ExerciseRepository
import com.miamo.core5.model.WorkoutSession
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
        // Now your @Inject fields are populated and you can use them
        if (intent.action == PullUpCounterWidget.ACTION_ADD_REP) {
            scope.launch {
                logPullUpRep(context)
            }
        }
    }

    private suspend fun logPullUpRep(context: Context) {
        val activeProfile = userProfileRepository.getActiveUserProfile()
        if (activeProfile == null) {
            // TODO: Handle case where no profile is active. Maybe send a notification.
            Log.w("PullUpWidgetReceiver", "No active profile found")
            return
        }

        // Find the "Pull-ups" exercise. Ensure it exists in your DB.
        val pullUpExercise = exerciseRepository.getExerciseByName("Pull-ups")
        if (pullUpExercise == null) {
            // TODO: Handle case where exercise is not found.
            Log.w("PullUpWidgetReceiver", "Pull-ups exercise not found in database")
            return
        }

        // Log one repetition
        val session = WorkoutSession(
            profileId = activeProfile.id,
            exerciseId = pullUpExercise.id,
            reps = 1,
            durationSeconds = 0, // Rep-based
            timestamp = System.currentTimeMillis(),
            notes = null
        )
        workoutSessionRepository.insertSession(session)

        Log.d("PullUpWidgetReceiver", "Logged pull-up rep for profile ${activeProfile.name}")

        // After logging, trigger an update for the widget UI
        PullUpCounterWidget.updateAllWidgets(context)
    }
}

