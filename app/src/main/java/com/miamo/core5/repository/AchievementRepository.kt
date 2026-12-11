package com.miamo.core5.repository

import com.miamo.core5.model.Achievement
import com.miamo.core5.model.AchievementCategory
import com.miamo.core5.model.AchievementDao
import com.miamo.core5.model.AchievementProgress
import com.miamo.core5.model.AchievementType
import com.miamo.core5.model.AchievementUnlock
import com.miamo.core5.service.AchievementStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AchievementRepository @Inject constructor(
    private val achievementDao: AchievementDao,
) {
    suspend fun insertAchievement(achievement: Achievement): Long =
        achievementDao.insertAchievement(achievement)

    suspend fun updateAchievement(achievement: Achievement) =
        achievementDao.updateAchievement(achievement)

    fun getAchievementsByCategoryForUser(userId: Long, category: AchievementCategory): Flow<List<Achievement>> =
        achievementDao.getAchievementsByCategoryForUser(userId, category)

    fun getAchievementsByType(type: AchievementType): Flow<List<Achievement>> =
        achievementDao.getAchievementsByType(type)

    fun getAchievementsByTypeForUser(userId: Long, type: AchievementType): Flow<List<Achievement>> =
        achievementDao.getAchievementsByTypeForUser(userId, type)

    fun getAchievementsForExercise(exerciseName: String): Flow<List<Achievement>> =
        achievementDao.getAchievementsForExercise(exerciseName)

    fun getAchievementsForExerciseForUser(userId: Long, exerciseName: String): Flow<List<Achievement>> =
        achievementDao.getAchievementsForExerciseForUser(userId, exerciseName)

    fun getCompletedAchievementsForUser(userId: Long): Flow<List<Achievement>> =
        achievementDao.getCompletedAchievementsForUser(userId)

    fun getIncompleteAchievementsForUser(userId: Long): Flow<List<Achievement>> =
        achievementDao.getIncompleteAchievementsForUser(userId)

    fun getCompletedAchievementsCountForUser(userId: Long): Flow<Int> =
        achievementDao.getCompletedAchievementsCountForUser(userId)

    fun getTotalAchievementsCountForUser(userId: Long): Flow<Int> =
        achievementDao.getTotalAchievementsCountForUser(userId)

    fun searchAchievementsForUser(userId: Long, query: String): Flow<List<Achievement>> =
        achievementDao.searchAchievementsForUser(userId, query)

    suspend fun getAchievementProgress(userId: Long, achievementId: Long): AchievementProgress? =
        achievementDao.getAchievementProgress(userId, achievementId)

    suspend fun insertAchievementProgress(progress: AchievementProgress) =
        achievementDao.insertAchievementProgress(progress)

    suspend fun updateAchievementProgress(progress: AchievementProgress) =
        achievementDao.updateAchievementProgress(progress)

    suspend fun insertAchievementUnlock(unlock: AchievementUnlock) =
        achievementDao.insertAchievementUnlock(unlock)

    fun getAchievementsForUser(userId: Long): Flow<List<Achievement>> =
        achievementDao.getAchievementsForUser(userId)

    fun getTotalPointsForUser(userId: Long): Flow<Int> =
        achievementDao.getTotalPointsForUser(userId).map { it ?: 0 }

    fun getAchievementLevelDistributionForUser(userId: Long): Flow<Map<String, Int>> =
        achievementDao.getAchievementLevelDistributionForUser(userId).map { levelCounts ->
            levelCounts.associate { it.level to it.count }
        }

    fun getAchievementStats(userId: Long): Flow<AchievementStats> {
        return combine(
            getAchievementsForUser(userId),
            getTotalAchievementsCountForUser(userId),
            getCompletedAchievementsCountForUser(userId),
            getTotalPointsForUser(userId),
            getAchievementLevelDistributionForUser(userId),
        ) { achievements, total, completed, points, levelDist ->
            val categoryDist = achievements
                .filter { it.isCompleted }
                .groupingBy { it.category }
                .eachCount()

            AchievementStats(
                totalAchievements = total,
                completedAchievements = completed,
                totalPoints = points,
                levelDistribution = levelDist,
                categoryDistribution = categoryDist,
            )
        }
    }
}
