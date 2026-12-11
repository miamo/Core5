package com.miamo.core5.util

data class LevelInfo(
    val currentLevel: Int,
    val currentLevelXP: Int,
    val nextLevelXP: Int,
    val progress: Float,
    val rank: String
)

object GamificationUtils {

    /**
     * Calculates level information based on total points.
     * Progression: Level 1 requires 100, Level 2 requires 200 more, Level 3 requires 300 more...
     */
    fun calculateLevelInfo(totalPoints: Int): LevelInfo {
        var level = 1
        var xpRequiredForNextLevel = 100
        var remainingPoints = totalPoints.coerceAtLeast(0)

        while (remainingPoints >= xpRequiredForNextLevel) {
            remainingPoints -= xpRequiredForNextLevel
            level++
            xpRequiredForNextLevel += 100 // Each level is 100 XP harder than previous
        }

        val progress = (remainingPoints.toFloat() / xpRequiredForNextLevel).coerceIn(0f, 1f)

        val rank = when {
            level < 5 -> "Einsteiger"
            level < 10 -> "Athlet"
            level < 20 -> "Krieger"
            level < 50 -> "Meister"
            else -> "Legende"
        }

        return LevelInfo(
            currentLevel = level,
            currentLevelXP = remainingPoints,
            nextLevelXP = xpRequiredForNextLevel,
            progress = progress,
            rank = rank
        )
    }
}
