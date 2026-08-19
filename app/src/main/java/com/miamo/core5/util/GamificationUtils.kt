package com.miamo.core5.util

import kotlin.math.floor
import kotlin.math.sqrt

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
        var xpRequiredForCurrentLevel = 0
        var xpRequiredForNextLevel = 100
        
        var remainingPoints = totalPoints
        
        while (remainingPoints >= xpRequiredForNextLevel) {
            remainingPoints -= xpRequiredForNextLevel
            level++
            xpRequiredForCurrentLevel = xpRequiredForNextLevel
            xpRequiredForNextLevel += 100 // Each level is 100 XP harder than previous
        }
        
        val progress = remainingPoints.toFloat() / xpRequiredForNextLevel
        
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
