package com.miamo.core5.service


import android.util.Log
import com.miamo.core5.model.*
import com.miamo.core5.repository.AchievementRepository
import com.miamo.core5.repository.WorkoutSessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AchievementService @Inject constructor(
    private val achievementRepository: AchievementRepository,
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val userProfileDao: UserProfileDao
) {
    
    companion object {
        private const val TAG = "AchievementService"
        
        // Predefined achievements based on the requirements
        val PREDEFINED_ACHIEVEMENTS = listOf(
            // Handstand achievements
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Handstand Beginner",
                description = "Hold handstand for 5 seconds",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.TIME_BASED,
                targetValue = 5,
                unit = "seconds",
                level = AchievementLevel.BRONZE,
                points = 10,
                exerciseName = "Handstand"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Handstand Intermediate",
                description = "Hold handstand for 30 seconds",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.TIME_BASED,
                targetValue = 30,
                unit = "seconds",
                level = AchievementLevel.SILVER,
                points = 25,
                exerciseName = "Handstand"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Handstand Master",
                description = "Hold handstand for 60 seconds",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.TIME_BASED,
                targetValue = 60,
                unit = "seconds",
                level = AchievementLevel.GOLD,
                points = 50,
                exerciseName = "Handstand"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Handstand Streak",
                description = "Practice handstand for 5 days in a row",
                category = AchievementCategory.STREAK,
                type = AchievementType.STREAK_BASED,
                targetValue = 5,
                unit = "days",
                level = AchievementLevel.BRONZE,
                points = 15,
                exerciseName = "Handstand"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Wall-Free Handstand",
                description = "Hold handstand without wall support",
                category = AchievementCategory.CHALLENGE,
                type = AchievementType.SKILL_BASED,
                targetValue = 1,
                unit = "attempts",
                level = AchievementLevel.SILVER,
                points = 30,
                exerciseName = "Handstand"
            ),
            
            // Plank achievements
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Plank Beginner",
                description = "Hold plank for 1 minute",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.TIME_BASED,
                targetValue = 60,
                unit = "seconds",
                level = AchievementLevel.BRONZE,
                points = 10,
                exerciseName = "Plank"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Plank Warrior",
                description = "Hold plank for 3 minutes",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.TIME_BASED,
                targetValue = 180,
                unit = "seconds",
                level = AchievementLevel.SILVER,
                points = 25,
                exerciseName = "Plank"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Plank Master",
                description = "Hold plank for 5 minutes",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.TIME_BASED,
                targetValue = 300,
                unit = "seconds",
                level = AchievementLevel.GOLD,
                points = 50,
                exerciseName = "Plank"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Plank Streak",
                description = "Practice plank for 7 days in a row",
                category = AchievementCategory.STREAK,
                type = AchievementType.STREAK_BASED,
                targetValue = 7,
                unit = "days",
                level = AchievementLevel.BRONZE,
                points = 20,
                exerciseName = "Plank"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Weighted Plank",
                description = "Hold plank with additional weight",
                category = AchievementCategory.CHALLENGE,
                type = AchievementType.SKILL_BASED,
                targetValue = 1,
                unit = "attempts",
                level = AchievementLevel.SILVER,
                points = 35,
                exerciseName = "Plank"
            ),
            
            // Push-up achievements
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Push-up Beginner",
                description = "Complete 10 push-ups",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.REP_BASED,
                targetValue = 10,
                unit = "reps",
                level = AchievementLevel.BRONZE,
                points = 10,
                exerciseName = "Push-ups"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Push-up Warrior",
                description = "Complete 50 push-ups",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.REP_BASED,
                targetValue = 50,
                unit = "reps",
                level = AchievementLevel.SILVER,
                points = 25,
                exerciseName = "Push-ups"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Push-up Master",
                description = "Complete 100 push-ups",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.REP_BASED,
                targetValue = 100,
                unit = "reps",
                level = AchievementLevel.GOLD,
                points = 50,
                exerciseName = "Push-ups"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Push-up Streak",
                description = "Do push-ups for 7 days in a row",
                category = AchievementCategory.STREAK,
                type = AchievementType.STREAK_BASED,
                targetValue = 7,
                unit = "days",
                level = AchievementLevel.BRONZE,
                points = 20,
                exerciseName = "Push-ups"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Pike Push-up Master",
                description = "Complete pike push-ups",
                category = AchievementCategory.CHALLENGE,
                type = AchievementType.SKILL_BASED,
                targetValue = 1,
                unit = "attempts",
                level = AchievementLevel.SILVER,
                points = 30,
                exerciseName = "Push-ups"
            ),
            
            // Pull-up achievements
            Achievement(
                userId = 0L,
                name = "Pull-up Beginner",
                description = "Complete 5 pull-ups in one session",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.REP_BASED,
                targetValue = 5,
                unit = "reps",
                level = AchievementLevel.BRONZE,
                points = 15,
                exerciseName = "Pull-ups"
            ),
            Achievement(
                userId = 0L,
                name = "Pull-up Warrior",
                description = "Complete 20 pull-ups in one session",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.REP_BASED,
                targetValue = 20,
                unit = "reps",
                level = AchievementLevel.SILVER,
                points = 30,
                exerciseName = "Pull-ups"
            ),
            Achievement(
                userId = 0L,
                name = "Pull-up Master",
                description = "Complete 50 pull-ups in one session",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.REP_BASED,
                targetValue = 50,
                unit = "reps",
                level = AchievementLevel.GOLD,
                points = 60,
                exerciseName = "Pull-ups"
            ),
            
            // Streak achievements
            Achievement(
                userId = 0L,
                name = "Consistent Starter",
                description = "Maintain a 3-day workout streak",
                category = AchievementCategory.STREAK,
                type = AchievementType.STREAK_BASED,
                targetValue = 3,
                unit = "days",
                level = AchievementLevel.BRONZE,
                points = 10,
                exerciseName = null
            ),
            Achievement(
                userId = 0L,
                name = "Week Warrior",
                description = "Maintain a 7-day workout streak",
                category = AchievementCategory.STREAK,
                type = AchievementType.STREAK_BASED,
                targetValue = 7,
                unit = "days",
                level = AchievementLevel.SILVER,
                points = 25,
                exerciseName = null
            ),
            Achievement(
                userId = 0L,
                name = "Habit Builder",
                description = "Maintain a 14-day workout streak",
                category = AchievementCategory.STREAK,
                type = AchievementType.STREAK_BASED,
                targetValue = 14,
                unit = "days",
                level = AchievementLevel.GOLD,
                points = 50,
                exerciseName = null
            ),
            Achievement(
                userId = 0L,
                name = "Unstoppable",
                description = "Maintain a 30-day workout streak",
                category = AchievementCategory.STREAK,
                type = AchievementType.STREAK_BASED,
                targetValue = 30,
                unit = "days",
                level = AchievementLevel.PLATINUM,
                points = 100,
                exerciseName = null
            ),
            
            // Squat achievements
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Squat Beginner",
                description = "Complete 20 squats",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.REP_BASED,
                targetValue = 20,
                unit = "reps",
                level = AchievementLevel.BRONZE,
                points = 10,
                exerciseName = "Squats"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Squat Warrior",
                description = "Complete 50 squats",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.REP_BASED,
                targetValue = 50,
                unit = "reps",
                level = AchievementLevel.SILVER,
                points = 25,
                exerciseName = "Squats"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Squat Master",
                description = "Complete 200 squats",
                category = AchievementCategory.MILESTONE,
                type = AchievementType.REP_BASED,
                targetValue = 200,
                unit = "reps",
                level = AchievementLevel.GOLD,
                points = 50,
                exerciseName = "Squats"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Squat Streak",
                description = "Practice squats for 30 days in a row",
                category = AchievementCategory.STREAK,
                type = AchievementType.STREAK_BASED,
                targetValue = 30,
                unit = "days",
                level = AchievementLevel.SILVER,
                points = 40,
                exerciseName = "Squats"
            ),
            Achievement(
                userId = 0L, // Placeholder, will be replaced when copying
                name = "Pistol Squat",
                description = "Complete a pistol squat",
                category = AchievementCategory.CHALLENGE,
                type = AchievementType.SKILL_BASED,
                targetValue = 1,
                unit = "attempts",
                level = AchievementLevel.GOLD,
                points = 60,
                exerciseName = "Squats"
            )
        )
    }
    
    /**
     * Initialize achievements for a new user
     */
    suspend fun initializeAchievementsForUser(userId: Long) {
        try {
            Log.d(TAG, "Initializing achievements for user $userId")
            
            // Check if user already has achievements
            val existingAchievements = achievementRepository.getAchievementsForUser(userId).first()
            if (existingAchievements.isNotEmpty()) {
                Log.d(TAG, "User $userId already has achievements, skipping initialization")
                return
            }
            
            // Create user-specific achievements
            val userAchievements = PREDEFINED_ACHIEVEMENTS.map { achievement ->
                achievement.copy(
                    id = 0, // Let Room generate new IDs
                    userId = userId, // Set the user ID
                    isCompleted = false,
                    progress = 0
                )
            }
            
            // Insert achievements
            userAchievements.forEach { achievement ->
                achievementRepository.insertAchievement(achievement)
            }
                        Log.d(TAG, "Initialized ${userAchievements.size} achievements for user $userId")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize achievements for user $userId", e)
        }
    }

    /**
     * Check and update streak achievements
     */
    suspend fun checkStreakAchievements(userId: Long, currentStreak: Int) {
        try {
            Log.d(TAG, "Checking streak achievements for user $userId, streak: $currentStreak")
            
            val streakAchievements = achievementRepository.getAchievementsByType(AchievementType.STREAK_BASED).first()
                .filter { it.userId == userId && it.exerciseName == null }
            
            streakAchievements.forEach { achievement ->
                if (!achievement.isCompleted) {
                    val progress = achievementRepository.getAchievementProgress(userId, achievement.id)
                    
                    val currentValue = currentStreak
                    val isNewlyCompleted = currentValue >= achievement.targetValue
                    
                    if (progress == null) {
                        achievementRepository.insertAchievementProgress(
                            AchievementProgress(
                                achievementId = achievement.id,
                                userId = userId,
                                currentValue = currentValue,
                                targetValue = achievement.targetValue,
                                isCompleted = isNewlyCompleted
                            )
                        )
                    } else {
                        achievementRepository.updateAchievementProgress(
                            progress.copy(
                                currentValue = maxOf(progress.currentValue, currentValue),
                                isCompleted = isNewlyCompleted || progress.isCompleted,
                                lastUpdated = Date()
                            )
                        )
                    }
                    
                    if (isNewlyCompleted) {
                        unlockAchievement(userId, achievement, currentValue)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check streak achievements", e)
        }
    }
    
    /**
     * Check and update achievement progress based on workout session
     */
    suspend fun checkAchievementProgress(userId: Long, exerciseName: String, value: Int, unit: String) {
        try {
            Log.d(TAG, "Checking achievement progress for user $userId, exercise: $exerciseName, value: $value $unit")
            
            val achievements = achievementRepository.getAchievementsForExercise(exerciseName).first()
            
            achievements.forEach { achievement ->
                if (!achievement.isCompleted) {
                    val progress = achievementRepository.getAchievementProgress(userId, achievement.id)
                    
                    if (progress == null) {
                        // Create new progress entry
                        val newProgress = AchievementProgress(
                            achievementId = achievement.id,
                            userId = userId,
                            currentValue = value,
                            targetValue = achievement.targetValue,
                            isCompleted = value >= achievement.targetValue
                        )
                        achievementRepository.insertAchievementProgress(newProgress)
                        
                        // Check if achievement is completed
                        if (newProgress.isCompleted) {
                            unlockAchievement(userId, achievement, value)
                        }
                    } else {
                        // Update existing progress
                        val updatedProgress = progress.copy(
                            currentValue = value,
                            isCompleted = value >= achievement.targetValue,
                            lastUpdated = Date()
                        )
                        achievementRepository.updateAchievementProgress(updatedProgress)
                        
                        // Check if achievement is completed
                        if (updatedProgress.isCompleted && !progress.isCompleted) {
                            unlockAchievement(userId, achievement, value)
                        }
                    }
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check achievement progress", e)
        }
    }
    
    /**
     * Unlock an achievement
     */
    private suspend fun unlockAchievement(userId: Long, achievement: Achievement, unlockedValue: Int) {
        try {
            Log.d(TAG, "Unlocking achievement: ${achievement.name} for user $userId")
            
            // Mark achievement as completed
            val completedAchievement = achievement.copy(
                isCompleted = true,
                completedAt = Date(),
                progress = unlockedValue
            )
            achievementRepository.updateAchievement(completedAchievement)
            
            // Record unlock event
            val unlock = AchievementUnlock(
                achievementId = achievement.id,
                userId = userId,
                unlockedValue = unlockedValue
            )
            achievementRepository.insertAchievementUnlock(unlock)
            
            // Update user profile points
            updateUserPoints(userId, achievement.points)
            
            Log.d(TAG, "Achievement unlocked: ${achievement.name} (+${achievement.points} points)")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unlock achievement", e)
        }
    }
    
    /**
     * Update user's total points
     */
    private suspend fun updateUserPoints(userId: Long, pointsToAdd: Int) {
        try {
            val profile = userProfileDao.getUserProfileById(userId)
            if (profile != null) {
                val updatedProfile = profile.copy(
                    totalPoints = (profile.totalPoints ?: 0) + pointsToAdd
                )
                userProfileDao.updateUserProfile(updatedProfile)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update user points", e)
        }
    }
    
    /**
     * Get achievements for a specific user
     */
    fun getAchievementsForUser(userId: Long): Flow<List<Achievement>> {
        return achievementRepository.getAchievementsForUser(userId)
    }
    
    /**
     * Get completed achievements for a user
     */
    fun getCompletedAchievementsForUser(userId: Long): Flow<List<Achievement>> {
        return achievementRepository.getCompletedAchievementsForUser(userId)
    }
    
    /**
     * Get achievement progress for a user
     */
    suspend fun getAchievementProgress(userId: Long, achievementId: Long): AchievementProgress? {
        return achievementRepository.getAchievementProgress(userId, achievementId)
    }
    
    /**
     * Get total points for a user
     */
    fun getTotalPointsForUser(userId: Long): Flow<Int> {
        return achievementRepository.getTotalPointsForUser(userId)
    }
    
    /**
     * Get achievement statistics
     */
    fun getAchievementStats(userId: Long): Flow<AchievementStats> {
        return achievementRepository.getAchievementStats(userId)
    }
}

/**
 * Achievement statistics for a user
 */
data class AchievementStats(
    val totalAchievements: Int,
    val completedAchievements: Int,
    val totalPoints: Int,
    val levelDistribution: Map<String, Int>,
    val categoryDistribution: Map<AchievementCategory, Int>
)
