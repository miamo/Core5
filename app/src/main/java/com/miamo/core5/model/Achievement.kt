package com.miamo.core5.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Date

/**
 * Represents an achievement in the workout app
 */
@Entity(
    tableName = "achievements",
    indices = [Index("userId")]
)
data class Achievement(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // User association
    val userId: Long, // User who owns this achievement
    
    // Basic achievement info
    val name: String,
    val description: String,
    val category: AchievementCategory,
    val type: AchievementType,
    
    // Achievement requirements
    val targetValue: Int, // e.g., 5 seconds, 10 reps, 7 days
    val unit: String, // e.g., "seconds", "reps", "days"
    
    // Achievement levels
    val level: AchievementLevel,
    val points: Int, // Points awarded for completing this achievement
    
    // Exercise specific (if applicable)
    val exerciseName: String? = null,
    
    // Achievement state
    val isCompleted: Boolean = false,
    val completedAt: Date? = null,
    val progress: Int = 0, // Current progress towards completion
    
    // Metadata
    val createdAt: Date = Date(),
    val iconResId: String? = null, // Resource name for achievement icon
    
    // Social features
    val isPublic: Boolean = true, // Whether to show in leaderboards
    val sharedAt: Date? = null
)

/**
 * Categories of achievements
 */
enum class AchievementCategory {
    MILESTONE,      // Reaching specific numbers (5, 30, 60 seconds)
    STREAK,         // Consistent daily/weekly progress
    CHALLENGE,      // Special difficult variations
    LEVEL,          // Bronze, Silver, Gold progression
    SOCIAL          // Community and competitive achievements
}

/**
 * Types of achievements
 */
enum class AchievementType {
    TIME_BASED,     // Duration achievements (plank, handstand)
    REP_BASED,      // Repetition achievements (pushups, pullups)
    STREAK_BASED,   // Consistency achievements
    SKILL_BASED,    // Technique achievements (muscle up, pistol squat)
    COMMUNITY_BASED // Social achievements
}

/**
 * Achievement levels
 */
enum class AchievementLevel(val displayName: String, val color: String) {
    BRONZE("Bronze", "#CD7F32"),
    SILVER("Silver", "#C0C0C0"),
    GOLD("Gold", "#FFD700"),
    PLATINUM("Platinum", "#E5E4E2"),
    DIAMOND("Diamond", "#B9F2FF")
}

/**
 * Achievement progress tracking
 */
@Entity(
    tableName = "achievement_progress",
    primaryKeys = ["achievementId", "userId"],
    indices = [Index("userId")]
)
data class AchievementProgress(
    val achievementId: Long,
    val userId: Long,
    val currentValue: Int,
    val targetValue: Int,
    val lastUpdated: Date = Date(),
    val isCompleted: Boolean = false
)

/**
 * Achievement unlock event
 */
@Entity(
    tableName = "achievement_unlocks",
    primaryKeys = ["achievementId", "userId", "unlockedAt"],
    indices = [
        Index("userId"),
        Index("achievementId")
    ]
)
data class AchievementUnlock(
    val achievementId: Long,
    val userId: Long,
    val unlockedAt: Date = Date(),
    val unlockedValue: Int, // The actual value that triggered the unlock
    val sessionId: Long? = null // Optional workout session reference
)
