package com.miamo.core5.repository

import com.miamo.core5.model.*
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*
import javax.inject.Inject

/**
 * Repository for handling workout statistics and analytics
 */
class StatisticsRepository @Inject constructor(
    private val userProfileDao: UserProfileDao,
    private val workoutSessionDao: WorkoutSessionDao,
    private val exerciseDao: ExerciseDao
) {
    
    // User Profile Statistics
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
                lastUpdated = profile.lastUpdated
            )
        } catch (e: Exception) {
            Log.e("StatisticsRepository", "Failed to get user profile statistics: ${e.message}", e)
            null
        }
    }
    
    suspend fun getProfileStreakData(profileId: Long): StreakData = withContext(Dispatchers.IO) {
        try {
            val profile = userProfileDao.getUserProfileById(profileId)
            
            val currentStreak = profile?.currentStreak ?: 0
            val longestStreak = profile?.longestStreak ?: 0
            val totalWorkouts = profile?.totalWorkouts ?: 0
            
            StreakData(
                currentStreak = currentStreak,
                longestStreak = longestStreak,
                totalWorkouts = totalWorkouts,
                weeklyWorkouts = 0, // Simplified for now
                isOnFire = currentStreak >= 7
            )
        } catch (e: Exception) {
            Log.e("StatisticsRepository", "Failed to get streak data: ${e.message}", e)
            StreakData()
        }
    }
    
    // Workout Session Statistics
    suspend fun getWorkoutSessionStatistics(profileId: Long, days: Int = 30): WorkoutSessionStatistics = withContext(Dispatchers.IO) {
        try {
            Log.d("StatisticsRepository", "Getting workout session statistics for profile ID: $profileId")
            
            // Get actual workout sessions from database filtered by profileId
            val allSessions = workoutSessionDao.getSessionsForProfile(profileId)
            
            Log.d("StatisticsRepository", "Found ${allSessions.size} workout sessions in database")
            
            // Log some session details for debugging
            allSessions.take(5).forEach { session ->
                Log.d("StatisticsRepository", "Session: exerciseId=${session.exerciseId}, reps=${session.reps}, duration=${session.durationSeconds}, timestamp=${session.timestamp}")
            }
            
            // Calculate real statistics from actual sessions
            val totalSessions = allSessions.size
            val totalDuration = allSessions.sumOf { session -> session.durationSeconds?.toLong() ?: 0L }
            val averageDuration = if (totalSessions > 0) totalDuration / totalSessions else 0L
            
            // Calculate sessions per day based on actual data
            val sessionsPerDay = if (days > 0) totalSessions.toFloat() / days else 0f
            
            // Find most active day (simplified for now)
            val mostActiveDay = "Monday" // TODO: Implement actual calculation
            
            Log.d("StatisticsRepository", "Real workout stats: sessions=$totalSessions, duration=$totalDuration, avg=$averageDuration, perDay=$sessionsPerDay")
            
            WorkoutSessionStatistics(
                totalSessions = totalSessions,
                totalDuration = totalDuration,
                averageDuration = averageDuration,
                mostActiveDay = mostActiveDay,
                sessionsPerDay = sessionsPerDay
            )
        } catch (e: Exception) {
            Log.e("StatisticsRepository", "Failed to get workout session statistics: ${e.message}", e)
            WorkoutSessionStatistics()
        }
    }
    
    // Exercise Statistics
    suspend fun getExerciseStatistics(profileId: Long): ExerciseStatistics = withContext(Dispatchers.IO) {
        try {
            Log.d("StatisticsRepository", "Getting exercise statistics for profile ID: $profileId")
            
            // Debug: Check all sessions in database regardless of profile
            val allSessionsInDatabase = workoutSessionDao.getAll()
            Log.d("StatisticsRepository", "Total sessions in database: ${allSessionsInDatabase.size}")
            allSessionsInDatabase.take(5).forEach { session ->
                Log.d("StatisticsRepository", "Debug - All sessions: profileId=${session.profileId}, exerciseId=${session.exerciseId}, reps=${session.reps}, duration=${session.durationSeconds}")
            }
            
            // Get actual workout sessions to calculate real exercise statistics (filtered by profileId)
            val allSessions = workoutSessionDao.getSessionsForProfile(profileId)
            val exercises = exerciseDao.getAll() // Exercises are global, no need to filter by profileId
            
            Log.d("StatisticsRepository", "Found ${allSessions.size} workout sessions and ${exercises.size} exercises")
            
            // Log all sessions for debugging
            allSessions.forEach { session ->
                Log.d("StatisticsRepository", "Session: profileId=${session.profileId}, exerciseId=${session.exerciseId}, reps=${session.reps}, duration=${session.durationSeconds}, timestamp=${session.timestamp}")
            }
            
            // Log some exercise details for debugging
            exercises.forEach { exercise: Exercise ->
                val sessionsForExercise = allSessions.count { it.exerciseId == exercise.id }
                Log.d("StatisticsRepository", "Exercise ${exercise.name}: $sessionsForExercise sessions")
            }
            
            // Calculate real statistics from actual sessions
            val totalExercises = exercises.size
            val totalSets = allSessions.size
            val totalReps = allSessions.sumOf { it.reps?.toLong() ?: 0L }.toInt()
            
            // Find most and least used exercises
            val exerciseUsage = exercises.associateWith { exercise: Exercise ->
                allSessions.count { it.exerciseId == exercise.id }
            }
            
            val mostUsedExercise = exerciseUsage.maxByOrNull { (_, value) -> value }?.key?.name ?: "None"
            val leastUsedExercise = exerciseUsage.minByOrNull { (_, value) -> value }?.key?.name ?: "None"
            
            val averageSetsPerSession = if (totalSets > 0) totalSets.toFloat() / totalSets else 0f
            
            Log.d("StatisticsRepository", "Real exercise stats: exercises=$totalExercises, sets=$totalSets, reps=$totalReps, mostUsed=$mostUsedExercise, leastUsed=$leastUsedExercise")
            
            ExerciseStatistics(
                totalExercises = totalExercises,
                totalSets = totalSets,
                totalReps = totalReps,
                mostUsedExercise = mostUsedExercise,
                leastUsedExercise = leastUsedExercise,
                averageSetsPerSession = averageSetsPerSession
            )
        } catch (e: Exception) {
            Log.e("StatisticsRepository", "Failed to get exercise statistics: ${e.message}", e)
            ExerciseStatistics()
        }
    }
    
    // Individual Exercise Statistics
    suspend fun getIndividualExerciseStatistics(profileId: Long): List<IndividualExerciseStats> = withContext(Dispatchers.IO) {
        try {
            Log.d("StatisticsRepository", "Getting individual exercise statistics for profile ID: $profileId")
            
            val allSessions = workoutSessionDao.getSessionsForProfile(profileId)
            val exercises = exerciseDao.getAll()
            
            Log.d("StatisticsRepository", "Found ${allSessions.size} workout sessions for profile $profileId and ${exercises.size} exercises")
            
            // Log some session details for debugging
            allSessions.take(3).forEach { session ->
                Log.d("StatisticsRepository", "Session for profile $profileId: exerciseId=${session.exerciseId}, reps=${session.reps}, duration=${session.durationSeconds}")
            }
            
            val exerciseStats = exercises.map { exercise ->
                val sessionsForExercise = allSessions.filter { it.exerciseId == exercise.id }
                val totalSessions = sessionsForExercise.size
                val totalReps = sessionsForExercise.sumOf { it.reps?.toLong() ?: 0L }.toInt()
                val totalDuration = sessionsForExercise.sumOf { it.durationSeconds?.toLong() ?: 0L }
                val averageReps = if (totalSessions > 0) totalReps.toFloat() / totalSessions else 0f
                val averageDuration = if (totalSessions > 0) totalDuration.toFloat() / totalSessions else 0f
                
            // Log detailed information for plank exercise
            if (exercise.name.lowercase() == "plank") {
                Log.d("StatisticsRepository", "Plank exercise stats: sessions=$totalSessions, totalDuration=$totalDuration seconds, averageDuration=$averageDuration")
                Log.d("StatisticsRepository", "Plank exercise ID: ${exercise.id}, type: ${exercise.type}")
                sessionsForExercise.forEach { session ->
                    Log.d("StatisticsRepository", "Plank session: exerciseId=${session.exerciseId}, duration=${session.durationSeconds}s, timestamp=${session.timestamp}, profileId=${session.profileId}")
                }
                
                // Also log all sessions in database for debugging
                val allPlankSessions = workoutSessionDao.getSessionsForProfile(profileId).filter { session ->
                    val sessionExercise = exercises.find { it.id == session.exerciseId }
                    sessionExercise?.name?.lowercase() == "plank"
                }
                Log.d("StatisticsRepository", "All plank sessions in database for profile $profileId: ${allPlankSessions.size}")
                allPlankSessions.forEach { session ->
                    Log.d("StatisticsRepository", "DB Plank session: exerciseId=${session.exerciseId}, duration=${session.durationSeconds}s, timestamp=${session.timestamp}")
                }
            }
                
                // Get last workout date
                val lastWorkoutDate = if (sessionsForExercise.isNotEmpty()) {
                    sessionsForExercise.maxOfOrNull { it.timestamp } ?: 0L
                } else 0L
                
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
                    isActive = totalSessions > 0
                )
            }.sortedByDescending { it.totalSessions } // Sort by most used first
            
            Log.d("StatisticsRepository", "Generated ${exerciseStats.size} individual exercise statistics")
            exerciseStats
            
        } catch (e: Exception) {
            Log.e("StatisticsRepository", "Failed to get individual exercise statistics: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getWorkoutDays(profileId: Long): List<String> = withContext(Dispatchers.IO) {
        try {
            workoutSessionDao.getWorkoutDaysForProfile(profileId)
        } catch (e: Exception) {
            Log.e("StatisticsRepository", "Failed to get workout days: ${e.message}", e)
            emptyList()
        }
    }
    
    // Progress Tracking
    suspend fun getProgressData(profileId: Long, metric: String, days: Int = 30): ProgressData = withContext(Dispatchers.IO) {
        try {
            val profile = userProfileDao.getUserProfileById(profileId)
            
            // Use days parameter to calculate data points
            val dataPoints = if (days > 0) days else 30
            
            ProgressData(
                metric = metric,
                currentValue = profile?.totalWorkouts ?: 0,
                averageValue = (profile?.totalWorkouts ?: 0).toDouble(),
                trend = "Stable",
                dataPoints = dataPoints
            )
        } catch (e: Exception) {
            Log.e("StatisticsRepository", "Failed to get progress data: ${e.message}", e)
            ProgressData(metric = metric)
        }
    }
    
    // Helper functions for testing (temporary)
    suspend fun getAllExercises(): List<Exercise> = withContext(Dispatchers.IO) {
        try {
            exerciseDao.getAll()
        } catch (e: Exception) {
            Log.e("StatisticsRepository", "Failed to get all exercises: ${e.message}", e)
            emptyList()
        }
    }
    
    suspend fun insertTestSession(session: WorkoutSession) = withContext(Dispatchers.IO) {
        try {
            workoutSessionDao.insert(session)
            Log.d("StatisticsRepository", "Inserted test session: exerciseId=${session.exerciseId}, duration=${session.durationSeconds}s")
        } catch (e: Exception) {
            Log.e("StatisticsRepository", "Failed to insert test session: ${e.message}", e)
        }
    }
    
    // Data Classes
    data class UserProfileStatistics(
        val name: String = "",
        val currentStreak: Int = 0,
        val longestStreak: Int = 0,
        val totalWorkouts: Int = 0,
        val totalWorkoutTime: Long = 0L,
        val workoutLevel: String = "",

        val createdAt: Long = 0L,
        val lastUpdated: Long = 0L
    )
    
    data class StreakData(
        val currentStreak: Int = 0,
        val longestStreak: Int = 0,
        val totalWorkouts: Int = 0,
        val weeklyWorkouts: Int = 0,
        val isOnFire: Boolean = false
    )
    
    data class WorkoutSessionStatistics(
        val totalSessions: Int = 0,
        val totalDuration: Long = 0L,
        val averageDuration: Long = 0L,
        val mostActiveDay: String = "",
        val sessionsPerDay: Float = 0f
    )
    
    data class ExerciseStatistics(
        val totalExercises: Int = 0,
        val totalSets: Int = 0,
        val totalReps: Int = 0,
        val mostUsedExercise: String = "",
        val leastUsedExercise: String = "",
        val averageSetsPerSession: Float = 0f
    )
    
    data class ProgressData(
        val metric: String = "",
        val currentValue: Int = 0,
        val averageValue: Double = 0.0,
        val trend: String = "",
        val dataPoints: Int = 0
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
        val isActive: Boolean
    )
}
