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
        android.util.Log.d("StatisticsRepository", "Getting statistics for ${exercises.size} exercises")
        
        exercises.map { exercise ->
            android.util.Log.d("StatisticsRepository", "Processing exercise: ${exercise.name} (ID: ${exercise.id})")
            
            val totalReps = if (exercise.type == "rep") {
                val result = workoutSessionDao.getTotalRepsForExercise(exercise.id)
                android.util.Log.d("StatisticsRepository", "  - Total reps for ${exercise.name}: $result")
                result ?: 0
            } else null
            
            val totalTime = if (exercise.type == "timed") {
                val result = workoutSessionDao.getTotalDurationForExercise(exercise.id)
                android.util.Log.d("StatisticsRepository", "  - Total time for ${exercise.name}: $result")
                result ?: 0
            } else null
            
            val maxReps = if (exercise.type == "rep") {
                val result = workoutSessionDao.getMaxRepsForExercise(exercise.id)
                android.util.Log.d("StatisticsRepository", "  - Max reps for ${exercise.name}: $result")
                result ?: 0
            } else null
            
            val maxTime = if (exercise.type == "timed") {
                val result = workoutSessionDao.getMaxDurationForExercise(exercise.id)
                android.util.Log.d("StatisticsRepository", "  - Max time for ${exercise.name}: $result")
                result ?: 0
            } else null
            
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
        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        val calendar = java.util.Calendar.getInstance()
        
        for (i in 1 until days.size) {
            try {
                val prevDate = dateFormat.parse(days[i - 1])
                val currDate = dateFormat.parse(days[i])
                
                if (prevDate != null && currDate != null) {
                    calendar.time = prevDate
                    calendar.add(java.util.Calendar.DAY_OF_MONTH, -1)
                    val expectedDate = calendar.time
                    
                    if (dateFormat.format(expectedDate) == days[i]) {
                        streak++
                    } else {
                        break
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("StatisticsRepository", "Error parsing date: ${e.message}")
                break
            }
        }
        streak
    }

    suspend fun getAchievements(): List<Achievement> = withContext(Dispatchers.IO) {
        val stats = getStatistics()
        val streak = getWorkoutStreak()
        
        // Get exercise-specific stats
        val pushupStats = stats.find { it.exercise.name.equals("push-ups", true) }
        val plankStats = stats.find { it.exercise.name.equals("plank", true) }
        val pullupStats = stats.find { it.exercise.name.equals("pull-ups", true) }
        val squatStats = stats.find { it.exercise.name.equals("squats", true) }
        val handstandStats = stats.find { it.exercise.name.equals("handstand", true) }
        
        // Calculate totals and maxes
        val totalPushups = pushupStats?.totalReps ?: 0
        val maxPushups = pushupStats?.maxReps ?: 0
        val totalPlanks = plankStats?.let { it.totalTime?.div(60) ?: 0 } ?: 0
        val maxPlankTime = plankStats?.maxTime ?: 0
        val totalPullups = pullupStats?.totalReps ?: 0
        val maxPullups = pullupStats?.maxReps ?: 0
        val totalSquats = squatStats?.totalReps ?: 0
        val maxSquats = squatStats?.maxReps ?: 0
        val totalHandstandTime = handstandStats?.totalTime ?: 0
        val maxHandstandTime = handstandStats?.maxTime ?: 0
        
        // Check if user has completed all five exercises (full workout)
        val hasCompletedAllExercises = stats.count { (it.totalReps ?: 0) > 0 || (it.totalTime ?: 0) > 0 } >= 5
        
        val achievements = listOf(
            // General Achievements
            Achievement(
                id = "first_workout",
                name = "First Workout",
                description = "Log your first workout session.",
                iconResName = "ic_achievement_first_workout",
                isEarned = stats.any { (it.totalReps ?: 0) > 0 || (it.totalTime ?: 0) > 0 },
                dateEarned = null
            ),
            Achievement(
                id = "full_workout",
                name = "Full Core5 Workout",
                description = "Complete a workout including all five exercises.",
                iconResName = "ic_achievement_full_workout",
                isEarned = hasCompletedAllExercises,
                dateEarned = null
            ),
            Achievement(
                id = "weekly_streak",
                name = "Weekly Warrior",
                description = "Maintain a weekly workout streak (7 workouts in 7 days).",
                iconResName = "ic_achievement_weekly_streak",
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
            
            // Plank Achievements
            Achievement(
                id = "plank_30s",
                name = "30-Second Plank",
                description = "Hold a plank for 30 seconds.",
                iconResName = "ic_achievement_plank_30s",
                isEarned = maxPlankTime >= 30,
                dateEarned = null
            ),
            Achievement(
                id = "plank_1min",
                name = "1-Minute Plank",
                description = "Hold a plank for 1 minute.",
                iconResName = "ic_achievement_plank_1min",
                isEarned = maxPlankTime >= 60,
                dateEarned = null
            ),
            Achievement(
                id = "plank_3min",
                name = "3-Minute Plank",
                description = "Hold a plank for 3 minutes.",
                iconResName = "ic_achievement_plank_3min",
                isEarned = maxPlankTime >= 180,
                dateEarned = null
            ),
            Achievement(
                id = "plank_10_sessions",
                name = "10 Plank Sessions",
                description = "Complete 10 plank sessions.",
                iconResName = "ic_achievement_plank_10",
                isEarned = totalPlanks >= 10,
                dateEarned = null
            ),
            Achievement(
                id = "plank_50_sessions",
                name = "50 Plank Sessions",
                description = "Complete 50 plank sessions.",
                iconResName = "ic_achievement_plank_10",
                isEarned = totalPlanks >= 50,
                dateEarned = null
            ),
            Achievement(
                id = "plank_100_sessions",
                name = "100 Plank Sessions",
                description = "Complete 100 plank sessions.",
                iconResName = "ic_achievement_plank_10",
                isEarned = totalPlanks >= 100,
                dateEarned = null
            ),
            
            // Pushup Achievements
            Achievement(
                id = "pushup_first",
                name = "First Pushup",
                description = "Perform your first pushup.",
                iconResName = "ic_achievement_pushup_first",
                isEarned = totalPushups >= 1,
                dateEarned = null
            ),
            Achievement(
                id = "pushup_10_in_one",
                name = "10 Pushups in One Session",
                description = "Do 10 pushups in a single workout.",
                iconResName = "ic_achievement_pushup_10",
                isEarned = maxPushups >= 10,
                dateEarned = null
            ),
            Achievement(
                id = "pushup_25_in_one",
                name = "25 Pushups in One Session",
                description = "Do 25 pushups in a single workout.",
                iconResName = "ic_achievement_pushup_10",
                isEarned = maxPushups >= 25,
                dateEarned = null
            ),
            Achievement(
                id = "pushup_50_in_one",
                name = "50 Pushups in One Session",
                description = "Do 50 pushups in a single workout.",
                iconResName = "ic_achievement_pushups_50_in_one",
                isEarned = maxPushups >= 50,
                dateEarned = null
            ),
            Achievement(
                id = "pushup_100_in_one",
                name = "100 Pushups in One Session",
                description = "Do 100 pushups in a single workout.",
                iconResName = "ic_achievement_pushups_100",
                isEarned = maxPushups >= 100,
                dateEarned = null
            ),
            Achievement(
                id = "pushup_100_total",
                name = "100 Pushups Total",
                description = "Complete 100 pushups in total.",
                iconResName = "ic_achievement_pushups_100",
                isEarned = totalPushups >= 100,
                dateEarned = null
            ),
            
            // Pullup Achievements
            Achievement(
                id = "pullup_first",
                name = "First Pullup",
                description = "Complete your first pullup.",
                iconResName = "ic_achievement_pullup_first",
                isEarned = totalPullups >= 1,
                dateEarned = null
            ),
            Achievement(
                id = "pullup_5_in_row",
                name = "5 Pullups in a Row",
                description = "Reach milestone of 5 pullups in a row.",
                iconResName = "ic_achievement_pullup_5",
                isEarned = maxPullups >= 5,
                dateEarned = null
            ),
            Achievement(
                id = "pullup_10_in_row",
                name = "10 Pullups in a Row",
                description = "Reach milestone of 10 pullups in a row.",
                iconResName = "ic_achievement_pullup_5",
                isEarned = maxPullups >= 10,
                dateEarned = null
            ),
            Achievement(
                id = "pullup_20_in_row",
                name = "20 Pullups in a Row",
                description = "Reach milestone of 20 pullups in a row.",
                iconResName = "ic_achievement_pullup_5",
                isEarned = maxPullups >= 20,
                dateEarned = null
            ),
            
            // Squat Achievements
            Achievement(
                id = "squat_20_in_one",
                name = "20 Squats in One Session",
                description = "Perform 20 squats in one session.",
                iconResName = "ic_achievement_squat_20",
                isEarned = maxSquats >= 20,
                dateEarned = null
            ),
            Achievement(
                id = "squat_50_in_one",
                name = "50 Squats in One Session",
                description = "Perform 50 squats in one session.",
                iconResName = "ic_achievement_squat_50",
                isEarned = maxSquats >= 50,
                dateEarned = null
            ),
            Achievement(
                id = "squat_100_in_one",
                name = "100 Squats in One Session",
                description = "Perform 100 squats in one session.",
                iconResName = "ic_achievement_squat_50",
                isEarned = maxSquats >= 100,
                dateEarned = null
            ),
            
            // Handstand Achievements
            Achievement(
                id = "handstand_10s",
                name = "10-Second Handstand",
                description = "Hold a handstand for 10 seconds.",
                iconResName = "ic_achievement_handstand_10s",
                isEarned = maxHandstandTime >= 10,
                dateEarned = null
            ),
            Achievement(
                id = "handstand_30s",
                name = "30-Second Handstand",
                description = "Hold a handstand for 30 seconds.",
                iconResName = "ic_achievement_handstand_30s",
                isEarned = maxHandstandTime >= 30,
                dateEarned = null
            ),
            Achievement(
                id = "handstand_60s",
                name = "60-Second Handstand",
                description = "Hold a handstand for 60 seconds.",
                iconResName = "ic_achievement_handstand_30s",
                isEarned = maxHandstandTime >= 60,
                dateEarned = null
            ),
            
            // Personal Record Achievement
            Achievement(
                id = "personal_record",
                name = "Personal Record",
                description = "Set a new personal record in any exercise.",
                iconResName = "ic_achievement_personal_record",
                isEarned = stats.any { it.maxReps ?: 0 > 0 || it.maxTime ?: 0 > 0 },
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
