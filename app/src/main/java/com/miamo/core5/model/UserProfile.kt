package com.miamo.core5.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * User profile with workout preferences and memory management settings
 */
@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // Basic user info
    val name: String,
    val age: Int,
    val weight: Float, // in kg
    val height: Float, // in cm
    
    // Workout preferences
    val workoutLevel: WorkoutLevel,
    val preferredWorkoutDuration: Int, // in minutes
    val restTimeBetweenExercises: Int, // in seconds
    val targetWorkoutsPerWeek: Int,
    
    // Exercise preferences
    val favoriteExercises: List<String>, // exercise names
    val avoidExercises: List<String>, // exercise names to avoid
    
    // Memory management profile
    val memoryProfile: MemoryProfile,
    
    // Performance tracking
    val personalRecords: Map<String, Int>, // exercise name -> best count/time
    val weeklyGoal: Int, // target workouts per week
    val currentStreak: Int,
    
    // Settings
    val enableVoiceCommands: Boolean = true,
    val enableAutoCounting: Boolean = true,
    val enableProgressPhotos: Boolean = true,
    val enableAchievements: Boolean = true,
    
    // Profile state
    val isActive: Boolean = false,
    
    // Timestamps
    val createdAt: Long = System.currentTimeMillis(),
    val lastUpdated: Long = System.currentTimeMillis()
)

/**
 * Workout difficulty levels
 */
enum class WorkoutLevel {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED,
    EXPERT
}

/**
 * Memory management profiles for different device capabilities
 */
enum class MemoryProfile(val displayName: String, val description: String) {
    PERFORMANCE("Performance", "Optimized for speed and responsiveness"),
    BALANCED("Balanced", "Good balance of performance and memory usage"),
    MEMORY_SAVER("Memory Saver", "Minimizes memory usage for older devices"),
    CUSTOM("Custom", "User-defined memory settings")
}

/**
 * Memory settings for each profile
 */
data class MemorySettings(
    val profile: MemoryProfile,
    val glideMemoryCacheSize: Float, // screens multiplier
    val glideBitmapPoolSize: Float, // fraction of memory cache
    val maxImageCacheSize: Long, // in bytes
    val enableProgressiveLoading: Boolean,
    val enableMemoryMonitoring: Boolean,
    val cacheCleanupThreshold: Float // percentage of available memory
)



