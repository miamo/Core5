package com.miamo.core5.repository

import com.miamo.core5.model.UserProfile
import com.miamo.core5.model.UserProfileDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class UserProfileRepository @Inject constructor(
    private val userProfileDao: UserProfileDao
) {
    
    // Get all user profiles
    fun getAllUserProfiles(): Flow<List<UserProfile>> = userProfileDao.getAllUserProfiles()
    
    // Get user profile by ID
    suspend fun getUserProfileById(profileId: Long): UserProfile? = 
        userProfileDao.getUserProfileById(profileId)
    
    // Get user profile by name
    suspend fun getUserProfileByName(name: String): UserProfile? = 
        userProfileDao.getUserProfileByName(name)
    
    // Get user profiles by memory profile
    fun getUserProfilesByMemoryProfile(memoryProfile: com.miamo.core5.model.MemoryProfile): Flow<List<UserProfile>> = 
        userProfileDao.getUserProfilesByMemoryProfile(memoryProfile)
    
    // Get user profiles by workout level
    fun getUserProfilesByWorkoutLevel(workoutLevel: com.miamo.core5.model.WorkoutLevel): Flow<List<UserProfile>> = 
        userProfileDao.getUserProfilesByWorkoutLevel(workoutLevel)
    
    // Insert or update user profile
    suspend fun insertUserProfile(userProfile: UserProfile): Long = 
        userProfileDao.insertUserProfile(userProfile)
    
    // Update existing user profile
    suspend fun updateUserProfile(userProfile: UserProfile) = 
        userProfileDao.updateUserProfile(userProfile)
    
    // Delete user profile
    suspend fun deleteUserProfile(userProfile: UserProfile) = 
        userProfileDao.deleteUserProfile(userProfile)
    
    // Delete user profile by ID
    suspend fun deleteUserProfileById(profileId: Long) = 
        userProfileDao.deleteUserProfileById(profileId)
    
    // Get total number of user profiles
    suspend fun getUserProfileCount(): Int = userProfileDao.getUserProfileCount()
    
    // Get user profile with highest streak
    suspend fun getUserProfileWithHighestStreak(): UserProfile? = 
        userProfileDao.getUserProfileWithHighestStreak()
    
    // Get most recently updated user profile
    suspend fun getMostRecentUserProfile(): UserProfile? = 
        userProfileDao.getMostRecentUserProfile()
    
    // Update user streak
    suspend fun updateUserStreak(profileId: Long, newStreak: Int) = 
        userProfileDao.updateUserStreak(profileId, newStreak)
    
    // Update personal records
    suspend fun updatePersonalRecords(profileId: Long, personalRecords: Map<String, Int>) = 
        userProfileDao.updatePersonalRecords(profileId, personalRecords)
    
    // Create a new user profile with custom values
    suspend fun createUserProfile(userProfile: UserProfile): UserProfile {
        val profileId = insertUserProfile(userProfile)
        return userProfile.copy(id = profileId)
    }
    
    // Create a new user profile with default values
    suspend fun createDefaultProfile(name: String): UserProfile {
        val defaultProfile = UserProfile(
            name = name,
            age = 25,
            weight = 70.0f,
            height = 170.0f,
            workoutLevel = com.miamo.core5.model.WorkoutLevel.BEGINNER,
            preferredWorkoutDuration = 30,
            restTimeBetweenExercises = 60,
            targetWorkoutsPerWeek = 3,
            favoriteExercises = emptyList(),
            avoidExercises = emptyList(),
            memoryProfile = com.miamo.core5.model.MemoryProfile.BALANCED,
            personalRecords = emptyMap(),
            weeklyGoal = 3,
            currentStreak = 0
        )
        val profileId = insertUserProfile(defaultProfile)
        return defaultProfile.copy(id = profileId)
    }
    
    // Switch to a different user profile
    suspend fun switchToProfile(profileId: Long): UserProfile? {
        return getUserProfileById(profileId)
    }
    
    // Get active profile (most recent or default)
    suspend fun getActiveProfile(): UserProfile? {
        return getMostRecentUserProfile() ?: getUserProfileById(1)
    }
}
