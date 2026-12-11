package com.miamo.core5.util

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.net.toUri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Energy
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
        HealthPermission.getWritePermission(TotalCaloriesBurnedRecord::class)
    )

    fun isHealthConnectAvailable(): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    fun createRequestPermissionContract(): ActivityResultContract<Set<String>, Set<String>> {
        return PermissionController.createRequestPermissionResultContract()
    }

    suspend fun hasAllPermissions(): Boolean {
        if (!isHealthConnectAvailable()) return false
        return try {
            val granted = healthConnectClient.permissionController.getGrantedPermissions()
            granted.containsAll(permissions)
        } catch (e: Exception) {
            Log.e("HealthConnect", "Failed to check permissions: ${e.message}")
            false
        }
    }

    suspend fun writeWorkoutSession(session: WorkoutSession, exercise: Exercise) {
        if (!isHealthConnectAvailable()) return
        if (!hasAllPermissions()) return

        try {
            val startTime = Instant.ofEpochMilli(session.timestamp)
            val rawDurationSeconds = session.durationSeconds?.toLong() ?: ((session.reps ?: 0).toLong() * 5L)
            // Health Connect requires endTime > startTime
            val durationSeconds = rawDurationSeconds.coerceAtLeast(1L)
            val endTime = startTime.plusSeconds(durationSeconds)

            val exerciseType = when (exercise.name.lowercase()) {
                "push-ups", "push ups" -> ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS
                "pull-ups", "pull ups" -> ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS
                "squats" -> ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS
                "plank" -> ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS
                else -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
            }

            val zoneOffset = ZoneOffset.systemDefault().rules.getOffset(startTime)

            val sessionRecord = ExerciseSessionRecord(
                startTime = startTime,
                startZoneOffset = zoneOffset,
                endTime = endTime,
                endZoneOffset = zoneOffset,
                exerciseType = exerciseType,
                title = "Core5: ${exercise.name}",
                notes = session.notes ?: "Completed with Core5 App",
                metadata = Metadata.manualEntry(clientRecordId = "core5_session_${session.id}_${session.timestamp}")
            )

            // Estimate calories (~6 kcal/min for bodyweight strength training)
            val estimatedKcal = ((durationSeconds / 60.0) * 6.0).coerceAtLeast(0.5)
            val caloriesRecord = TotalCaloriesBurnedRecord(
                startTime = startTime,
                startZoneOffset = zoneOffset,
                endTime = endTime,
                endZoneOffset = zoneOffset,
                energy = Energy.kilocalories(estimatedKcal),
                metadata = Metadata.manualEntry(clientRecordId = "core5_cal_${session.id}_${session.timestamp}")
            )

            healthConnectClient.insertRecords(
                listOf<androidx.health.connect.client.records.Record>(sessionRecord, caloriesRecord)
            )
            Log.d("HealthConnect", "Workout session & calories written successfully: ${exercise.name}")

        } catch (e: Exception) {
            Log.e("HealthConnect", "Failed to write workout session: ${e.message}")
        }
    }

    fun getInstallIntent(): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            data = "market://details?id=com.google.android.apps.healthdata".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
