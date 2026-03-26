package com.miamo.core5.model

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data class to hold level count results from DAO queries
 */
data class LevelCount(
    val level: String,
    val count: Int
)

@Dao
interface AchievementDao {
    
    // Basic CRUD operations
    @Query("SELECT * FROM achievements ORDER BY createdAt DESC")
    fun getAllAchievements(): Flow<List<Achievement>>
    
    @Query("SELECT * FROM achievements WHERE userId = :userId ORDER BY createdAt DESC")
    fun getAchievementsForUser(userId: Long): Flow<List<Achievement>>
    
    @Query("SELECT * FROM achievements WHERE id = :achievementId")
    suspend fun getAchievementById(achievementId: Long): Achievement?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievement(achievement: Achievement): Long
    
    @Update
    suspend fun updateAchievement(achievement: Achievement)
    
    @Delete
    suspend fun deleteAchievement(achievement: Achievement)
    
    // Achievement queries by category
    @Query("SELECT * FROM achievements WHERE category = :category ORDER BY level ASC, targetValue ASC")
    fun getAchievementsByCategory(category: AchievementCategory): Flow<List<Achievement>>
    
    @Query("SELECT * FROM achievements WHERE userId = :userId AND category = :category ORDER BY level ASC, targetValue ASC")
    fun getAchievementsByCategoryForUser(userId: Long, category: AchievementCategory): Flow<List<Achievement>>
    
    @Query("SELECT * FROM achievements WHERE type = :type ORDER BY level ASC, targetValue ASC")
    fun getAchievementsByType(type: AchievementType): Flow<List<Achievement>>
    
    @Query("SELECT * FROM achievements WHERE userId = :userId AND type = :type ORDER BY level ASC, targetValue ASC")
    fun getAchievementsByTypeForUser(userId: Long, type: AchievementType): Flow<List<Achievement>>
    
    // Exercise-specific achievements
    @Query("SELECT * FROM achievements WHERE exerciseName = :exerciseName ORDER BY level ASC, targetValue ASC")
    fun getAchievementsForExercise(exerciseName: String): Flow<List<Achievement>>
    
    @Query("SELECT * FROM achievements WHERE userId = :userId AND exerciseName = :exerciseName ORDER BY level ASC, targetValue ASC")
    fun getAchievementsForExerciseForUser(userId: Long, exerciseName: String): Flow<List<Achievement>>
    
    // Level-based queries
    @Query("SELECT * FROM achievements WHERE level = :level ORDER BY category ASC, targetValue ASC")
    fun getAchievementsByLevel(level: AchievementLevel): Flow<List<Achievement>>
    
    // Completion status queries
    @Query("SELECT * FROM achievements WHERE isCompleted = 1 ORDER BY completedAt DESC")
    fun getCompletedAchievements(): Flow<List<Achievement>>
    
    @Query("SELECT * FROM achievements WHERE userId = :userId AND isCompleted = 1 ORDER BY completedAt DESC")
    fun getCompletedAchievementsForUser(userId: Long): Flow<List<Achievement>>
    
    @Query("SELECT * FROM achievements WHERE isCompleted = 0 ORDER BY createdAt DESC")
    fun getIncompleteAchievements(): Flow<List<Achievement>>
    
    @Query("SELECT * FROM achievements WHERE userId = :userId AND isCompleted = 0 ORDER BY createdAt DESC")
    fun getIncompleteAchievementsForUser(userId: Long): Flow<List<Achievement>>
    
    // Progress tracking
    @Query("SELECT COUNT(*) FROM achievements WHERE isCompleted = 1")
    fun getCompletedAchievementsCount(): Flow<Int>
    
    @Query("SELECT COUNT(*) FROM achievements WHERE userId = :userId AND isCompleted = 1")
    fun getCompletedAchievementsCountForUser(userId: Long): Flow<Int>
    
    @Query("SELECT COUNT(*) FROM achievements")
    fun getTotalAchievementsCount(): Flow<Int>
    
    @Query("SELECT COUNT(*) FROM achievements WHERE userId = :userId")
    fun getTotalAchievementsCountForUser(userId: Long): Flow<Int>
    
    // Social achievements
    @Query("SELECT * FROM achievements WHERE isPublic = 1 ORDER BY points DESC")
    fun getPublicAchievements(): Flow<List<Achievement>>
    
    // Search achievements
    @Query("SELECT * FROM achievements WHERE name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'")
    fun searchAchievements(query: String): Flow<List<Achievement>>
    
    @Query("SELECT * FROM achievements WHERE userId = :userId AND (name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%')")
    fun searchAchievementsForUser(userId: Long, query: String): Flow<List<Achievement>>
    
    // Achievement progress tracking
    @Query("SELECT * FROM achievement_progress WHERE userId = :userId AND achievementId = :achievementId")
    suspend fun getAchievementProgress(userId: Long, achievementId: Long): AchievementProgress?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievementProgress(progress: AchievementProgress)
    
    @Update
    suspend fun updateAchievementProgress(progress: AchievementProgress)
    
    // Achievement unlocks
    @Query("SELECT * FROM achievement_unlocks WHERE userId = :userId ORDER BY unlockedAt DESC")
    fun getAchievementUnlocks(userId: Long): Flow<List<AchievementUnlock>>
    
    @Insert
    suspend fun insertAchievementUnlock(unlock: AchievementUnlock)
    
    // Statistics
    @Query("SELECT SUM(points) FROM achievements WHERE isCompleted = 1")
    fun getTotalPoints(): Flow<Int?>
    
    @Query("SELECT SUM(points) FROM achievements WHERE userId = :userId AND isCompleted = 1")
    fun getTotalPointsForUser(userId: Long): Flow<Int?>
    
    @Query("SELECT level, COUNT(*) as count FROM achievements WHERE isCompleted = 1 GROUP BY level")
    fun getAchievementLevelDistribution(): Flow<List<LevelCount>>
    
    @Query("SELECT level, COUNT(*) as count FROM achievements WHERE userId = :userId AND isCompleted = 1 GROUP BY level")
    fun getAchievementLevelDistributionForUser(userId: Long): Flow<List<LevelCount>>
}
