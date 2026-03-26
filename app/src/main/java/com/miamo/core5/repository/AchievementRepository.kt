package com.miamo.core5.repository

import com.miamo.core5.model.*
import com.miamo.core5.service.AchievementStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AchievementRepository @Inject constructor(
    private val achievementDao: AchievementDao
) {
    
    // Basic CRUD operations
    fun getAllAchievements(): Flow<List<Achievement>> = achievementDao.getAllAchievements()
    
    suspend fun getAchievementById(achievementId: Long): Achievement? = 
        achievementDao.getAchievementById(achievementId)
    
    suspend fun insertAchievement(achievement: Achievement): Long = 
        achievementDao.insertAchievement(achievement)
    
    suspend fun updateAchievement(achievement: Achievement) = 
        achievementDao.updateAchievement(achievement)
    
    suspend fun deleteAchievement(achievement: Achievement) = 
        achievementDao.deleteAchievement(achievement)
    
    // Achievement queries by category
    fun getAchievementsByCategory(category: AchievementCategory): Flow<List<Achievement>> = 
        achievementDao.getAchievementsByCategory(category)
    
    fun getAchievementsByCategoryForUser(userId: Long, category: AchievementCategory): Flow<List<Achievement>> = 
        achievementDao.getAchievementsByCategoryForUser(userId, category)
    
    fun getAchievementsByType(type: AchievementType): Flow<List<Achievement>> = 
        achievementDao.getAchievementsByType(type)
    
    fun getAchievementsByTypeForUser(userId: Long, type: AchievementType): Flow<List<Achievement>> = 
        achievementDao.getAchievementsByTypeForUser(userId, type)
    
    // Exercise-specific achievements
    fun getAchievementsForExercise(exerciseName: String): Flow<List<Achievement>> = 
        achievementDao.getAchievementsForExercise(exerciseName)
    
    fun getAchievementsForExerciseForUser(userId: Long, exerciseName: String): Flow<List<Achievement>> = 
        achievementDao.getAchievementsForExerciseForUser(userId, exerciseName)
    
    // Level-based queries
    fun getAchievementsByLevel(level: AchievementLevel): Flow<List<Achievement>> = 
        achievementDao.getAchievementsByLevel(level)
    
    // Completion status queries
    fun getCompletedAchievements(): Flow<List<Achievement>> = 
        achievementDao.getCompletedAchievements()
    
    fun getCompletedAchievementsForUser(userId: Long): Flow<List<Achievement>> = 
        achievementDao.getCompletedAchievementsForUser(userId)
    
    fun getIncompleteAchievements(): Flow<List<Achievement>> = 
        achievementDao.getIncompleteAchievements()
    
    fun getIncompleteAchievementsForUser(userId: Long): Flow<List<Achievement>> = 
        achievementDao.getIncompleteAchievementsForUser(userId)
    
    // Progress tracking
    fun getCompletedAchievementsCount(): Flow<Int> = 
        achievementDao.getCompletedAchievementsCount()
    
    fun getCompletedAchievementsCountForUser(userId: Long): Flow<Int> = 
        achievementDao.getCompletedAchievementsCountForUser(userId)
    
    fun getTotalAchievementsCount(): Flow<Int> = 
        achievementDao.getTotalAchievementsCount()
    
    fun getTotalAchievementsCountForUser(userId: Long): Flow<Int> = 
        achievementDao.getTotalAchievementsCountForUser(userId)
    
    // Social achievements
    fun getPublicAchievements(): Flow<List<Achievement>> = 
        achievementDao.getPublicAchievements()
    
    // Search achievements
    fun searchAchievements(query: String): Flow<List<Achievement>> = 
        achievementDao.searchAchievements(query)
    
    fun searchAchievementsForUser(userId: Long, query: String): Flow<List<Achievement>> = 
        achievementDao.searchAchievementsForUser(userId, query)
    
    // Achievement progress tracking
    suspend fun getAchievementProgress(userId: Long, achievementId: Long): AchievementProgress? = 
        achievementDao.getAchievementProgress(userId, achievementId)
    
    suspend fun insertAchievementProgress(progress: AchievementProgress) = 
        achievementDao.insertAchievementProgress(progress)
    
    suspend fun updateAchievementProgress(progress: AchievementProgress) = 
        achievementDao.updateAchievementProgress(progress)
    
    // Achievement unlocks
    fun getAchievementUnlocks(userId: Long): Flow<List<AchievementUnlock>> = 
        achievementDao.getAchievementUnlocks(userId)
    
    suspend fun insertAchievementUnlock(unlock: AchievementUnlock) = 
        achievementDao.insertAchievementUnlock(unlock)
    
    // Statistics
    fun getTotalPoints(): Flow<Int?> = 
        achievementDao.getTotalPoints()
    
    fun getAchievementLevelDistribution(): Flow<Map<String, Int>> = 
        achievementDao.getAchievementLevelDistribution().map { levelCounts ->
            levelCounts.associate { it.level to it.count }
        }
    
    // User-specific queries
    fun getAchievementsForUser(userId: Long): Flow<List<Achievement>> = 
        achievementDao.getAchievementsForUser(userId)
    
    fun getTotalPointsForUser(userId: Long): Flow<Int> = 
        achievementDao.getTotalPointsForUser(userId).map { it ?: 0 }
    
    fun getAchievementLevelDistributionForUser(userId: Long): Flow<Map<String, Int>> = 
        achievementDao.getAchievementLevelDistributionForUser(userId).map { levelCounts ->
            levelCounts.associate { it.level to it.count }
        }
    
    fun getAchievementStats(userId: Long): Flow<AchievementStats> {
        return kotlinx.coroutines.flow.combine(
            getTotalAchievementsCountForUser(userId),
            getCompletedAchievementsCountForUser(userId),
            getTotalPointsForUser(userId),
            getAchievementLevelDistributionForUser(userId)
        ) { total, completed, points, levelDist ->
            AchievementStats(
                totalAchievements = total,
                completedAchievements = completed,
                totalPoints = points,
                levelDistribution = levelDist,
                categoryDistribution = emptyMap() // TODO: Implement category distribution
            )
        }
    }
}
