package com.miamo.core5.repository

import android.util.Log
import com.miamo.core5.model.Exercise
import com.miamo.core5.model.ExerciseDao
import com.miamo.core5.model.UserProfileDao
import com.miamo.core5.model.WorkoutSessionDao
import com.miamo.core5.util.OverloadSuggestion
import com.miamo.core5.util.PersonalRecord
import com.miamo.core5.util.ProgressiveOverloadCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Repository for workout statistics and analytics.
 */
class StatisticsRepository @Inject constructor(
    private val userProfileDao: UserProfileDao,
    private val workoutSessionDao: WorkoutSessionDao,
    private val exerciseDao: ExerciseDao,
) {

    suspend fun getUserProfileStatistics(profileId: Long): UserProfileStatistics? = withContext(Dispatchers.IO) {
        try {
            val profile = userProfileDao.getUserProfileById(profileId) ?: return@withContext null
            UserProfileStatistics(
                name = profile.name,
                currentStreak = profile.currentStreak,
                longestStreak = profile.longestStreak,
                totalWorkouts = profile.totalWorkouts,
                totalWorkoutTime = profile.totalWorkoutTime,
                workoutLevel = profile.workoutLevel.displayName,
                createdAt = profile.createdAt,
                lastUpdated = profile.lastUpdated,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get user profile statistics: ${e.message}", e)
            null
        }
    }

    suspend fun getProfileStreakData(profileId: Long): StreakData = withContext(Dispatchers.IO) {
        try {
            val profile = userProfileDao.getUserProfileById(profileId)
            val sessions = workoutSessionDao.getSessionsForProfile(profileId)

            val currentStreak = profile?.currentStreak ?: 0
            val longestStreak = profile?.longestStreak ?: 0
            val totalWorkouts = profile?.totalWorkouts ?: 0
            val weeklyWorkouts = ProgressiveOverloadCalculator.calculateWeeklyWorkoutDays(sessions)

            StreakData(
                currentStreak = currentStreak,
                longestStreak = longestStreak,
                totalWorkouts = totalWorkouts,
                weeklyWorkouts = weeklyWorkouts,
                isOnFire = currentStreak >= 7,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get streak data: ${e.message}", e)
            StreakData()
        }
    }

    suspend fun getWorkoutSessionStatistics(profileId: Long, days: Int = 30): WorkoutSessionStatistics = withContext(Dispatchers.IO) {
        try {
            val allSessions = workoutSessionDao.getSessionsForProfile(profileId)
            val totalSessions = allSessions.size
            val totalDuration = allSessions.sumOf { it.durationSeconds?.toLong() ?: 0L }
            val averageDuration = if (totalSessions > 0) totalDuration / totalSessions else 0L
            val sessionsPerDay = if (days > 0) totalSessions.toFloat() / days else 0f
            val mostActiveDay = ProgressiveOverloadCalculator.calculateMostActiveDay(allSessions)

            WorkoutSessionStatistics(
                totalSessions = totalSessions,
                totalDuration = totalDuration,
                averageDuration = averageDuration,
                mostActiveDay = mostActiveDay,
                sessionsPerDay = sessionsPerDay,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get workout session statistics: ${e.message}", e)
            WorkoutSessionStatistics()
        }
    }

    suspend fun getExerciseStatistics(profileId: Long): ExerciseStatistics = withContext(Dispatchers.IO) {
        try {
            val allSessions = workoutSessionDao.getSessionsForProfile(profileId)
            val exercises = exerciseDao.getAll()

            val totalExercises = exercises.size
            val totalSets = allSessions.size
            val totalReps = allSessions.sumOf { it.reps?.toLong() ?: 0L }.toInt()

            val exerciseUsage = exercises.associateWith { exercise: Exercise ->
                allSessions.count { it.exerciseId == exercise.id }
            }

            val mostUsedExercise = exerciseUsage.filterValues { it > 0 }.maxByOrNull { (_, value) -> value }?.key?.name ?: "-"
            val leastUsedExercise = exerciseUsage.filterValues { it > 0 }.minByOrNull { (_, value) -> value }?.key?.name ?: "-"
            val averageSetsPerSession = ProgressiveOverloadCalculator.calculateAverageSetsPerWorkoutDay(allSessions)

            ExerciseStatistics(
                totalExercises = totalExercises,
                totalSets = totalSets,
                totalReps = totalReps,
                mostUsedExercise = mostUsedExercise,
                leastUsedExercise = leastUsedExercise,
                averageSetsPerSession = averageSetsPerSession,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get exercise statistics: ${e.message}", e)
            ExerciseStatistics()
        }
    }

    suspend fun getIndividualExerciseStatistics(profileId: Long): List<IndividualExerciseStats> = withContext(Dispatchers.IO) {
        try {
            val allSessions = workoutSessionDao.getSessionsForProfile(profileId)
            val exercises = exerciseDao.getAll()
            val sessionsByExercise = allSessions.groupBy { it.exerciseId }

            exercises.asSequence().map { exercise ->
                val sessionsForExercise = sessionsByExercise[exercise.id].orEmpty()
                val totalSessions = sessionsForExercise.size
                val totalReps = sessionsForExercise.sumOf { it.reps?.toLong() ?: 0L }.toInt()
                val totalDuration = sessionsForExercise.sumOf { it.durationSeconds?.toLong() ?: 0L }
                val averageReps = if (totalSessions > 0) totalReps.toFloat() / totalSessions else 0f
                val averageDuration = if (totalSessions > 0) totalDuration.toFloat() / totalSessions else 0f
                val lastWorkoutDate = sessionsForExercise.maxOfOrNull { it.timestamp } ?: 0L

                val isTimed = exercise.type.equals("timed", ignoreCase = true)
                val personalBest = sessionsForExercise.maxOfOrNull {
                    if (isTimed) it.durationSeconds ?: 0 else it.reps ?: 0
                } ?: 0
                val progressRatio = if (personalBest > 0) {
                    val avg = if (isTimed) averageDuration else averageReps
                    (avg / personalBest.toFloat()).coerceIn(0f, 1f)
                } else 0f

                IndividualExerciseStats(
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    exerciseType = exercise.type,
                    totalSessions = totalSessions,
                    totalReps = totalReps,
                    totalDuration = totalDuration,
                    averageReps = averageReps,
                    averageDuration = averageDuration,
                    lastWorkoutDate = lastWorkoutDate,
                    isActive = totalSessions > 0,
                    personalBest = personalBest,
                    progressRatio = progressRatio,
                )
            }.sortedByDescending { it.totalSessions }.toList()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get individual exercise statistics: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getWorkoutDays(profileId: Long): List<String> = withContext(Dispatchers.IO) {
        try {
            workoutSessionDao.getWorkoutDaysForProfile(profileId)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get workout days: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getPersonalRecords(profileId: Long): List<PersonalRecord> = withContext(Dispatchers.IO) {
        try {
            val exercises = exerciseDao.getAll()
            val sessions = workoutSessionDao.getSessionsForProfile(profileId)
            ProgressiveOverloadCalculator.calculatePersonalRecords(exercises, sessions)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get personal records: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getOverloadSuggestions(profileId: Long): List<OverloadSuggestion> = withContext(Dispatchers.IO) {
        try {
            val exercises = exerciseDao.getAll()
            val sessions = workoutSessionDao.getSessionsForProfile(profileId)
            ProgressiveOverloadCalculator.calculateOverloadSuggestions(exercises, sessions)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get overload suggestions: ${e.message}", e)
            emptyList()
        }
    }

    data class UserProfileStatistics(
        val name: String = "",
        val currentStreak: Int = 0,
        val longestStreak: Int = 0,
        val totalWorkouts: Int = 0,
        val totalWorkoutTime: Long = 0L,
        val workoutLevel: String = "",
        val createdAt: Long = 0L,
        val lastUpdated: Long = 0L,
    )

    data class StreakData(
        val currentStreak: Int = 0,
        val longestStreak: Int = 0,
        val totalWorkouts: Int = 0,
        val weeklyWorkouts: Int = 0,
        val isOnFire: Boolean = false,
    )

    data class WorkoutSessionStatistics(
        val totalSessions: Int = 0,
        val totalDuration: Long = 0L,
        val averageDuration: Long = 0L,
        val mostActiveDay: String = "",
        val sessionsPerDay: Float = 0f,
    )

    data class ExerciseStatistics(
        val totalExercises: Int = 0,
        val totalSets: Int = 0,
        val totalReps: Int = 0,
        val mostUsedExercise: String = "",
        val leastUsedExercise: String = "",
        val averageSetsPerSession: Float = 0f,
    )

    data class IndividualExerciseStats(
        val exerciseId: Int,
        val exerciseName: String,
        val exerciseType: String,
        val totalSessions: Int,
        val totalReps: Int,
        val totalDuration: Long,
        val averageReps: Float,
        val averageDuration: Float,
        val lastWorkoutDate: Long,
        val isActive: Boolean,
        val personalBest: Int = 0,
        val progressRatio: Float = 0f,
    )

    companion object {
        private const val TAG = "StatisticsRepository"
    }
}
