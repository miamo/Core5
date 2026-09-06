package com.miamo.core5.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.metadata.Metadata
import com.miamo.core5.model.WorkoutSession
import com.miamo.core5.model.Exercise
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HealthConnectManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val healthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    val permissions = setOf(
        HealthPermission.getWritePermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getWritePermission(TotalCaloriesBurnedRecord::class)
    )

    fun isHealthConnectAvailable(): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    suspend fun hasAllPermissions(): Boolean {
        if (!isHealthConnectAvailable()) return false
        val granted = healthConnectClient.permissionController.getGrantedPermissions()
        return granted.containsAll(permissions)
    }

    suspend fun writeWorkoutSession(session: WorkoutSession, exercise: Exercise) {
        if (!isHealthConnectAvailable()) return
        if (!hasAllPermissions()) return

        try {
            val startTime = Instant.ofEpochMilli(session.timestamp)
            val durationSeconds = session.durationSeconds?.toLong() ?: ((session.reps ?: 0).toLong() * 5L)
            val endTime = startTime.plusSeconds(durationSeconds)

            val exerciseType = when (exercise.name.lowercase()) {
                "push-ups", "push ups" -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
                "pull-ups", "pull ups" -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
                "squats" -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
                "plank" -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
                else -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
            }

            val zoneOffset = ZoneOffset.systemDefault().rules.getOffset(startTime)

            val record = ExerciseSessionRecord(
                startTime = startTime,
                startZoneOffset = zoneOffset,
                endTime = endTime,
                endZoneOffset = zoneOffset,
                exerciseType = exerciseType,
                title = "Core5: ${exercise.name}",
                notes = session.notes ?: "Completed with Core5 App",
                metadata = Metadata(clientRecordId = "core5_session_${session.id}")
            )

            healthConnectClient.insertRecords(listOf(record))
            Log.d("HealthConnect", "Workout session written successfully: ${exercise.name}")

        } catch (e: Exception) {
            Log.e("HealthConnect", "Failed to write workout session: ${e.message}")
        }
    }
    
    fun getInstallIntent(): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("market://details?id=com.google.android.apps.healthdata")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
