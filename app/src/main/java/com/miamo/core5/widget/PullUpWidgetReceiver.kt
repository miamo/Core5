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
        // Der Receiver wird nur bei Klick auf den Button ausgelöst. Wir zählen daher IMMER manuell.
        if (intent.action == PullUpCounterWidget.ACTION_ADD_REP) {
            scope.launch {
                logManualPullUpRep(context)
            }
        }
    }

    private suspend fun logManualPullUpRep(context: Context) {
        // 1. Prüfungen für grundlegende Daten bleiben bestehen.
        val activeProfile = userProfileRepository.getActiveUserProfile()
        if (activeProfile == null) {
            Log.w("PullUpWidgetReceiver", "Kein aktives Profil gefunden.")
            return
        }

        // Find the "Pull-ups" exercise. Ensure it exists in your DB.
        val pullUpExercise = exerciseRepository.getExerciseByName("Pull-ups")
        if (pullUpExercise == null) {
            Log.w("PullUpWidgetReceiver", "Pull-ups Übung nicht in der Datenbank gefunden.")
            return
        }

        // 2. Log one repetition: Hier zählt jeder Klick manuell als Rep, ohne Sensoranalyse.
        val session = WorkoutSession(
            profileId = activeProfile.id,
            exerciseId = pullUpExercise.id,
            reps = 1,
            durationSeconds = 0, // Rep-based
            timestamp = System.currentTimeMillis(),
            notes = null
        )
        workoutSessionRepository.insertSession(session)

        Log.d("PullUpWidgetReceiver", "MANUEL: Pull-up-Rep protokolliert für Profil ${activeProfile.name}")

        // After logging, trigger an update for the widget UI
        PullUpCounterWidget.updateAllWidgets(context)
    }
}