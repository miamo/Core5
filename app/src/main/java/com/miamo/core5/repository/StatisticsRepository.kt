package com.miamo.core5.repository

import com.miamo.core5.model.Achievement
import com.miamo.core5.model.Exercise
import com.miamo.core5.model.ExerciseDao
import com.miamo.core5.model.WorkoutSessionDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StatisticsRepository(
    private val exerciseDao: ExerciseDao,
    private val workoutSessionDao: WorkoutSessionDao
) {
    suspend fun getStatistics(): List<ExerciseStats> = withContext(Dispatchers.IO) {
        val exercises = exerciseDao.getAll()
        exercises.map { exercise ->
            val totalReps = if (exercise.type == "rep") workoutSessionDao.getTotalRepsForExercise(exercise.id) ?: 0 else null
            val totalTime = if (exercise.type == "timed") workoutSessionDao.getTotalDurationForExercise(exercise.id) ?: 0 else null
            val maxReps = if (exercise.type == "rep") workoutSessionDao.getMaxRepsForExercise(exercise.id) ?: 0 else null
            val maxTime = if (exercise.type == "timed") workoutSessionDao.getMaxDurationForExercise(exercise.id) ?: 0 else null
            ExerciseStats(
                exercise = exercise,
                totalReps = totalReps,
                totalTime = totalTime,
                maxReps = maxReps,
                maxTime = maxTime
            )
        }
    }

    suspend fun getWorkoutStreak(): Int = withContext(Dispatchers.IO) {
        val days = workoutSessionDao.getWorkoutDays().map { it } // List of date strings
        if (days.isEmpty()) return@withContext 0
        var streak = 1
        for (i in 1 until days.size) {
            val prev = java.time.LocalDate.parse(days[i - 1])
            val curr = java.time.LocalDate.parse(days[i])
            if (prev.minusDays(1) == curr) {
                streak++
            } else {
                break
            }
        }
        streak
    }

    suspend fun getAchievements(): List<Achievement> = withContext(Dispatchers.IO) {
        val stats = getStatistics()
        val streak = getWorkoutStreak()
        val totalPushups = stats.find { it.exercise.name.equals("push-ups", true) }?.totalReps ?: 0
        val totalPlanks = stats.find { it.exercise.name.equals("plank", true) }?.let { it.totalTime?.div(60) ?: 0 } ?: 0
        val maxPushups = stats.find { it.exercise.name.equals("push-ups", true) }?.maxReps ?: 0
        val achievements = listOf(
            Achievement(
                id = "first_workout",
                name = "First Workout",
                description = "Log your first workout session.",
                iconResName = "ic_achievement_first_workout",
                isEarned = stats.any { (it.totalReps ?: 0) > 0 || (it.totalTime ?: 0) > 0 },
                dateEarned = null
            ),
            Achievement(
                id = "streak_7",
                name = "7-Day Streak",
                description = "Work out 7 days in a row.",
                iconResName = "ic_achievement_streak_7",
                isEarned = streak >= 7,
                dateEarned = null
            ),
            Achievement(
                id = "streak_30",
                name = "30-Day Streak",
                description = "Work out 30 days in a row.",
                iconResName = "ic_achievement_streak_30",
                isEarned = streak >= 30,
                dateEarned = null
            ),
            Achievement(
                id = "pushups_100",
                name = "100 Push-ups",
                description = "Complete 100 push-ups in total.",
                iconResName = "ic_achievement_pushups_100",
                isEarned = totalPushups >= 100,
                dateEarned = null
            ),
            Achievement(
                id = "plank_10",
                name = "10 Plank Sessions",
                description = "Complete 10 plank sessions.",
                iconResName = "ic_achievement_plank_10",
                isEarned = totalPlanks >= 10,
                dateEarned = null
            ),
            Achievement(
                id = "pushups_50_in_one",
                name = "50 Push-ups in One Session",
                description = "Do 50 push-ups in a single session.",
                iconResName = "ic_achievement_pushups_50_in_one",
                isEarned = maxPushups >= 50,
                dateEarned = null
            )
        )
        achievements
    }
}

data class ExerciseStats(
    val exercise: Exercise,
    val totalReps: Int? = null,
    val totalTime: Int? = null,
    val maxReps: Int? = null,
    val maxTime: Int? = null
)
