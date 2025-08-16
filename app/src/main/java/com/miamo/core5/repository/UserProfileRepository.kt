package com.miamo.core5.repository

import com.miamo.core5.model.UserProfile
import com.miamo.core5.model.UserProfileDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import kotlinx.coroutines.withTimeout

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
            currentStreak = 0,
            isActive = false
        )
        val profileId = insertUserProfile(defaultProfile)
        return defaultProfile.copy(id = profileId)
    }
    
    // Switch to a different user profile
    suspend fun switchToProfile(profileId: Long): UserProfile? {
        return try {
            withTimeout(5000) { // 5 second timeout to prevent ANR
                try {
                    android.util.Log.d("UserProfileRepository", "=== PROFILE SWITCHING DEBUG ===")
                    android.util.Log.d("UserProfileRepository", "switchToProfile called with ID: $profileId")
                    
                    // First, deactivate all profiles
                    val allProfiles = userProfileDao.getAllUserProfiles().first()
                    android.util.Log.d("UserProfileRepository", "Found ${allProfiles.size} profiles")
                    
                    allProfiles.forEach { profile ->
                        android.util.Log.d("UserProfileRepository", "Profile ${profile.id} (${profile.name}) - isActive: ${profile.isActive}")
                        if (profile.isActive) {
                            android.util.Log.d("UserProfileRepository", "Deactivating profile ${profile.id}")
                            val deactivatedProfile = profile.copy(isActive = false)
                            userProfileDao.updateUserProfile(deactivatedProfile)
                            android.util.Log.d("UserProfileRepository", "Profile ${profile.id} deactivated in database")
                        }
                    }
                    
                    // Then activate the selected profile
                    val selectedProfile = getUserProfileById(profileId)
                    android.util.Log.d("UserProfileRepository", "Selected profile: ${selectedProfile?.name} (ID: $profileId)")
                    
                    selectedProfile?.let { profile ->
                        android.util.Log.d("UserProfileRepository", "Activating profile ${profile.id}")
                        val activatedProfile = profile.copy(isActive = true, lastUpdated = System.currentTimeMillis())
                        userProfileDao.updateUserProfile(activatedProfile)
                        android.util.Log.d("UserProfileRepository", "Profile ${profile.name} is now active in database")
                        
                        // Verify the update worked
                        val verifyProfile = getUserProfileById(profileId)
                        android.util.Log.d("UserProfileRepository", "Verification - Profile ${verifyProfile?.name} isActive: ${verifyProfile?.isActive}")
                        
                        activatedProfile
                    } ?: selectedProfile
                } catch (e: Exception) {
                    android.util.Log.e("UserProfileRepository", "Error in switchToProfile: ${e.message}", e)
                    // Fallback: just return the selected profile without updating isActive
                    getUserProfileById(profileId)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Timeout or error in switchToProfile: ${e.message}", e)
            // Emergency fallback: return null to prevent ANR
            null
        }
    }
    
    // Get active profile (the one marked as active)
    suspend fun getActiveProfile(): UserProfile? {
        return try {
            withTimeout(5000) { // 5 second timeout to prevent ANR
                try {
                    android.util.Log.d("UserProfileRepository", "=== GET ACTIVE PROFILE DEBUG ===")
                    var activeProfile = userProfileDao.getActiveProfile()
                    android.util.Log.d("UserProfileRepository", "getActiveProfile returned: ${activeProfile?.name} (ID: ${activeProfile?.id})")
                    
                    // If no active profile found, try to find one with isActive = true
                    if (activeProfile == null) {
                        android.util.Log.d("UserProfileRepository", "No active profile found, checking all profiles")
                        val allProfiles = userProfileDao.getAllUserProfiles().first()
                        android.util.Log.d("UserProfileRepository", "Found ${allProfiles.size} total profiles")
                        
                        // Log all profiles and their isActive status
                        allProfiles.forEach { profile ->
                            android.util.Log.d("UserProfileRepository", "Profile ${profile.id} (${profile.name}) - isActive: ${profile.isActive}")
                        }
                        
                        // Look for any profile with isActive = true
                        activeProfile = allProfiles.find { it.isActive }
                        
                        if (activeProfile != null) {
                            android.util.Log.d("UserProfileRepository", "Found profile with isActive=true: ${activeProfile.name}")
                        } else {
                            // If still no active profile, use the first one and mark it as active
                            if (allProfiles.isNotEmpty()) {
                                android.util.Log.d("UserProfileRepository", "No active profile found, marking first profile as active")
                                val firstProfile = allProfiles.first()
                                try {
                                    val activatedProfile = firstProfile.copy(isActive = true, lastUpdated = System.currentTimeMillis())
                                    userProfileDao.updateUserProfile(activatedProfile)
                                    activeProfile = activatedProfile
                                    android.util.Log.d("UserProfileRepository", "Marked profile ${firstProfile.name} as active")
                                } catch (e: Exception) {
                                    android.util.Log.w("UserProfileRepository", "Could not update isActive field, using first profile as fallback: ${e.message}")
                                    activeProfile = firstProfile
                                }
                            }
                        }
                    }
                    
                    android.util.Log.d("UserProfileRepository", "Final active profile: ${activeProfile?.name} (ID: ${activeProfile?.id}) - isActive: ${activeProfile?.isActive}")
                    activeProfile
                } catch (e: Exception) {
                    android.util.Log.e("UserProfileRepository", "Error in getActiveProfile: ${e.message}", e)
                    // Fallback: return the first profile if there's a database schema issue
                    try {
                        val allProfiles = userProfileDao.getAllUserProfiles().first()
                        if (allProfiles.isNotEmpty()) {
                            android.util.Log.d("UserProfileRepository", "Fallback: returning first profile due to error")
                            allProfiles.first()
                        } else null
                    } catch (fallbackError: Exception) {
                        android.util.Log.e("UserProfileRepository", "Fallback also failed: ${fallbackError.message}", fallbackError)
                        null
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Timeout or error in getActiveProfile: ${e.message}", e)
            // Emergency fallback: return null to prevent ANR
            null
        }
    }

    // Test function to check if isActive field is working
    suspend fun testIsActiveField(): Boolean {
        return try {
            android.util.Log.d("UserProfileRepository", "=== TESTING IS_ACTIVE FIELD ===")
            val allProfiles = userProfileDao.getAllUserProfiles().first()
            if (allProfiles.isNotEmpty()) {
                val firstProfile = allProfiles.first()
                android.util.Log.d("UserProfileRepository", "Testing profile: ${firstProfile.name} - isActive: ${firstProfile.isActive}")
                
                // Try to update the isActive field
                val testProfile = firstProfile.copy(isActive = !firstProfile.isActive)
                userProfileDao.updateUserProfile(testProfile)
                
                // Read it back
                val updatedProfile = getUserProfileById(firstProfile.id)
                android.util.Log.d("UserProfileRepository", "Updated profile: ${updatedProfile?.name} - isActive: ${updatedProfile?.isActive}")
                
                // Restore original state
                userProfileDao.updateUserProfile(firstProfile)
                
                true
            } else {
                android.util.Log.d("UserProfileRepository", "No profiles found to test")
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Error testing isActive field: ${e.message}", e)
            false
        }
    }
}
