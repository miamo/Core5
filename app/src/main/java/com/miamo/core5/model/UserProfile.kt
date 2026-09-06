package com.miamo.core5.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters

@Entity(tableName = "user_profiles")
@TypeConverters(Converters::class)
data class UserProfile(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // Basic Information
    val name: String,
    val age: Int,
    val weight: Float, // in kg
    val height: Float, // in cm
    
    // Workout Preferences
    val workoutLevel: WorkoutLevel,
    
    // Feature Settings
    val pocketCounting: Boolean = false,
    val voiceCommands: Boolean = false,
    val progressPhotos: Boolean = false,
    val achievements: Boolean = false,
    val healthSyncEnabled: Boolean = false,
    val audioCoach: Boolean = true,
    
    // Calibration Settings
    val squatSensitivity: Float = 0.5f,
    val squatThreshold: Float = 0.7f,
    val pushupSensitivity: Float = 0.5f,
    val pushupThreshold: Float = 0.7f,
    val pullupSensitivity: Float = 0.5f,
    val pullupThreshold: Float = 0.7f,
    val plankSensitivity: Float = 0.5f,
    val plankThreshold: Float = 0.7f,
    val deadbugSensitivity: Float = 0.5f,
    val deadbugThreshold: Float = 0.7f,
    
    // Notification Settings
    val workoutReminderEnabled: Boolean = false,
    val workoutReminderTime: String = "20:00", // stored as "HH:mm"
    
    // Progress Tracking
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalWorkouts: Int = 0,
    val totalWorkoutTime: Long = 0L, // in milliseconds
    val totalPoints: Int? = null, // Achievement points
    
    // Profile Management
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastUpdated: Long = System.currentTimeMillis()
) {
    // Computed properties
    val bmi: Float
        get() = if (height > 0) weight / ((height / 100) * (height / 100)) else 0f
    
    val bmiCategory: String
        get() = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25 -> "Normal weight"
            bmi < 30 -> "Overweight"
            else -> "Obese"
        }
    
    val ageGroup: String
        get() = when {
            age < 18 -> "Teenager"
            age < 30 -> "Young Adult"
            age < 50 -> "Adult"
            age < 65 -> "Middle-aged"
            else -> "Senior"
        }
    
    val workoutLevelDescription: String
        get() = workoutLevel.description
    

    
    // Validation
    fun isValid(): Boolean {
        return name.isNotBlank() && 
               age in 1..150 && 
               weight in 20f..300f && 
               height in 100f..250f
    }
    
    fun getValidationErrors(): List<String> {
        val errors = mutableListOf<String>()
        
        if (name.isBlank()) errors.add("Name cannot be empty")
        if (age !in 1..150) errors.add("Age must be between 1 and 150")
        if (weight !in 20f..300f) errors.add("Weight must be between 20 and 300 kg")
        if (height !in 100f..250f) errors.add("Height must be between 100 and 250 cm")
        
        return errors
    }
    
    // Profile statistics
    fun getWorkoutFrequency(): String {
        return when {
            totalWorkouts == 0 -> "No workouts yet"
            totalWorkouts < 5 -> "Beginner"
            totalWorkouts < 20 -> "Regular"
            totalWorkouts < 50 -> "Frequent"
            else -> "Dedicated"
        }
    }
    
    fun getStreakStatus(): String {
        return when {
            currentStreak == 0 -> "No current streak"
            currentStreak < 7 -> "Building momentum"
            currentStreak < 30 -> "Consistent"
            currentStreak < 100 -> "Impressive"
            else -> "Legendary"
        }
    }
    
    fun getProgressPercentage(): Float {
        val maxStreak = maxOf(longestStreak, 1)
        return (currentStreak.toFloat() / maxStreak) * 100
    }
    
    // Profile comparison
    fun compareTo(other: UserProfile): ProfileComparison {
        return ProfileComparison(
            this,
            other,
            ageDifference = age - other.age,
            weightDifference = weight - other.weight,
            heightDifference = height - other.height,
            streakDifference = currentStreak - other.currentStreak,
            workoutDifference = totalWorkouts - other.totalWorkouts
        )
    }
    
    // Profile cloning with modifications
    fun copyWith(
        name: String = this.name,
        age: Int = this.age,
        weight: Float = this.weight,
        height: Float = this.height,
        workoutLevel: WorkoutLevel = this.workoutLevel,
        pocketCounting: Boolean = this.pocketCounting,
        voiceCommands: Boolean = this.voiceCommands,
        progressPhotos: Boolean = this.progressPhotos,
        achievements: Boolean = this.achievements,
        healthSyncEnabled: Boolean = this.healthSyncEnabled,
        workoutReminderEnabled: Boolean = this.workoutReminderEnabled,
        workoutReminderTime: String = this.workoutReminderTime,
        isActive: Boolean = this.isActive
    ): UserProfile {
        return copy(
            name = name,
            age = age,
            weight = weight,
            height = height,
            workoutLevel = workoutLevel,
            pocketCounting = pocketCounting,
            voiceCommands = voiceCommands,
            progressPhotos = progressPhotos,
            achievements = achievements,
            healthSyncEnabled = healthSyncEnabled,
            workoutReminderEnabled = workoutReminderEnabled,
            workoutReminderTime = workoutReminderTime,
            isActive = isActive,
            lastUpdated = System.currentTimeMillis()
        )
    }
    
    // Profile export/import
    fun toMap(): Map<String, Any> {
        return mapOf(
            "id" to id,
            "name" to name,
            "age" to age,
            "weight" to weight,
            "height" to height,
            "workoutLevel" to workoutLevel.name,
            "pocketCounting" to pocketCounting,
            "voiceCommands" to voiceCommands,
        "progressPhotos" to progressPhotos,
        "achievements" to achievements,
        "healthSyncEnabled" to healthSyncEnabled,
        "audioCoach" to audioCoach,
        "workoutReminderEnabled" to workoutReminderEnabled,
        "workoutReminderTime" to workoutReminderTime,
        "squatSensitivity" to squatSensitivity,
        "squatThreshold" to squatThreshold,
        "pushupSensitivity" to pushupSensitivity,
        "pushupThreshold" to pushupThreshold,
        "pullupSensitivity" to pullupSensitivity,
        "pullupThreshold" to pullupThreshold,
        "plankSensitivity" to plankSensitivity,
        "plankThreshold" to plankThreshold,
        "deadbugSensitivity" to deadbugSensitivity,
        "deadbugThreshold" to deadbugThreshold,
        "currentStreak" to currentStreak,
            "longestStreak" to longestStreak,
            "totalWorkouts" to totalWorkouts,
            "totalWorkoutTime" to totalWorkoutTime,
            "isActive" to isActive,
            "createdAt" to createdAt,
            "lastUpdated" to lastUpdated
        )
    }
    
    companion object {
        fun fromMap(map: Map<String, Any>): UserProfile? {
            return try {
                UserProfile(
                    id = (map["id"] as? Number)?.toLong() ?: 0L,
                    name = map["name"] as? String ?: "",
                    age = (map["age"] as? Number)?.toInt() ?: 25,
                    weight = (map["weight"] as? Number)?.toFloat() ?: 70f,
                    height = (map["height"] as? Number)?.toFloat() ?: 170f,
                    workoutLevel = WorkoutLevel.valueOf(map["workoutLevel"] as? String ?: "BEGINNER"),
                    pocketCounting = map["pocketCounting"] as? Boolean ?: false,
                    voiceCommands = map["voiceCommands"] as? Boolean ?: false,
                    progressPhotos = map["progressPhotos"] as? Boolean ?: false,
                    achievements = map["achievements"] as? Boolean ?: false,
                    healthSyncEnabled = map["healthSyncEnabled"] as? Boolean ?: false,
                    audioCoach = map["audioCoach"] as? Boolean ?: true,
                    workoutReminderEnabled = map["workoutReminderEnabled"] as? Boolean ?: false,
                    workoutReminderTime = map["workoutReminderTime"] as? String ?: "20:00",
                    squatSensitivity = (map["squatSensitivity"] as? Number)?.toFloat() ?: 0.5f,
                    squatThreshold = (map["squatThreshold"] as? Number)?.toFloat() ?: 0.7f,
                    pushupSensitivity = (map["pushupSensitivity"] as? Number)?.toFloat() ?: 0.5f,
                    pushupThreshold = (map["pushupThreshold"] as? Number)?.toFloat() ?: 0.7f,
                    pullupSensitivity = (map["pullupSensitivity"] as? Number)?.toFloat() ?: 0.5f,
                    pullupThreshold = (map["pullupThreshold"] as? Number)?.toFloat() ?: 0.7f,
                    plankSensitivity = (map["plankSensitivity"] as? Number)?.toFloat() ?: 0.5f,
                    plankThreshold = (map["plankThreshold"] as? Number)?.toFloat() ?: 0.7f,
                    deadbugSensitivity = (map["deadbugSensitivity"] as? Number)?.toFloat() ?: 0.5f,
                    deadbugThreshold = (map["deadbugThreshold"] as? Number)?.toFloat() ?: 0.7f,
                    currentStreak = (map["currentStreak"] as? Number)?.toInt() ?: 0,
                    longestStreak = (map["longestStreak"] as? Number)?.toInt() ?: 0,
                    totalWorkouts = (map["totalWorkouts"] as? Number)?.toInt() ?: 0,
                    totalWorkoutTime = (map["totalWorkoutTime"] as? Number)?.toLong() ?: 0L,
                    isActive = map["isActive"] as? Boolean ?: false,
                    createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    lastUpdated = (map["lastUpdated"] as? Number)?.toLong() ?: System.currentTimeMillis()
                )
            } catch (e: Exception) {
                null
            }
        }
        
        fun createDefault(name: String): UserProfile {
            return UserProfile(
                name = name,
                age = 25,
                weight = 70f,
                height = 170f,
                workoutLevel = WorkoutLevel.BEGINNER,

                isActive = true
            )
        }
    }
}

// Profile comparison data class
data class ProfileComparison(
    val profile1: UserProfile,
    val profile2: UserProfile,
    val ageDifference: Int,
    val weightDifference: Float,
    val heightDifference: Float,
    val streakDifference: Int,
    val workoutDifference: Int
) {
    val isProfile1Older: Boolean get() = ageDifference > 0
    val isProfile1Heavier: Boolean get() = weightDifference > 0
    val isProfile1Taller: Boolean get() = heightDifference > 0
    val isProfile1MoreActive: Boolean get() = streakDifference > 0
    val isProfile1MoreExperienced: Boolean get() = workoutDifference > 0
}

// Workout Level Enum
enum class WorkoutLevel(val displayName: String, val description: String) {
    BEGINNER("Beginner", "New to fitness, learning basic exercises"),
    INTERMEDIATE("Intermediate", "Regular exerciser, building strength"),
    ADVANCED("Advanced", "Experienced athlete, pushing limits"),
    EXPERT("Expert", "Elite level, mastering complex movements")
}
