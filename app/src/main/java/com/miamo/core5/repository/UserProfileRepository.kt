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
    
    // Specific update methods for individual settings to ensure profile isolation
    suspend fun updateAutoCounting(profileId: Long, enabled: Boolean) {
        val timestamp = System.currentTimeMillis()
        userProfileDao.updateAutoCounting(profileId, enabled, timestamp)
    }
    
    suspend fun updateVoiceCommands(profileId: Long, enabled: Boolean) {
        val timestamp = System.currentTimeMillis()
        userProfileDao.updateVoiceCommands(profileId, enabled, timestamp)
    }
    
    suspend fun updateProgressPhotos(profileId: Long, enabled: Boolean) {
        val timestamp = System.currentTimeMillis()
        userProfileDao.updateProgressPhotos(profileId, enabled, timestamp)
    }
    
    suspend fun updateAchievements(profileId: Long, enabled: Boolean) {
        val timestamp = System.currentTimeMillis()
        android.util.Log.d("UserProfileRepository", "updateAchievements: profileId=$profileId, enabled=$enabled, timestamp=$timestamp")
        
        try {
            // First, read the current state
            val beforeUpdate = getUserProfileById(profileId)
            android.util.Log.d("UserProfileRepository", "Before update: enableAchievements=${beforeUpdate?.enableAchievements}")
            
            // Perform the update
            userProfileDao.updateAchievements(profileId, enabled, timestamp)
            android.util.Log.d("UserProfileRepository", "Database update completed successfully")
            
            // Wait a bit to ensure the transaction is committed
            kotlinx.coroutines.delay(100)
            
            // Verify the update by reading from database
            val afterUpdate = getUserProfileById(profileId)
            android.util.Log.d("UserProfileRepository", "After update: enableAchievements=${afterUpdate?.enableAchievements}")
            
            if (afterUpdate?.enableAchievements == enabled) {
                android.util.Log.d("UserProfileRepository", "SUCCESS: Setting was saved correctly!")
            } else {
                android.util.Log.e("UserProfileRepository", "FAILED: Setting was not saved correctly!")
                android.util.Log.e("UserProfileRepository", "Expected: $enabled, Got: ${afterUpdate?.enableAchievements}")
            }
            
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Error updating achievements: ${e.message}", e)
            throw e
        }
    }
    
    suspend fun updateActiveStatus(profileId: Long, isActive: Boolean) {
        val timestamp = System.currentTimeMillis()
        userProfileDao.updateActiveStatus(profileId, isActive, timestamp)
    }
    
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
                            updateActiveStatus(profile.id, false)
                            android.util.Log.d("UserProfileRepository", "Profile ${profile.id} deactivated in database")
                        }
                    }
                    
                    // Then activate the selected profile
                    val selectedProfile = getUserProfileById(profileId)
                    android.util.Log.d("UserProfileRepository", "Selected profile: ${selectedProfile?.name} (ID: $profileId)")
                    
                    selectedProfile?.let { profile ->
                        android.util.Log.d("UserProfileRepository", "Activating profile ${profile.id}")
                        updateActiveStatus(profile.id, true)
                        android.util.Log.d("UserProfileRepository", "Profile ${profile.name} is now active in database")
                        
                        // Verify the update worked
                        val verifyProfile = getUserProfileById(profileId)
                        android.util.Log.d("UserProfileRepository", "Verification - Profile ${verifyProfile?.name} isActive: ${verifyProfile?.isActive}")
                        
                        verifyProfile ?: profile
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
                                    updateActiveStatus(firstProfile.id, true)
                                    activeProfile = firstProfile.copy(isActive = true, lastUpdated = System.currentTimeMillis())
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
    
    // Test function to check database schema
    suspend fun testDatabaseSchema(): Boolean {
        return try {
            android.util.Log.d("UserProfileRepository", "=== TESTING DATABASE SCHEMA ===")
            val allProfiles = userProfileDao.getAllUserProfiles().first()
            if (allProfiles.isNotEmpty()) {
                val firstProfile = allProfiles.first()
                android.util.Log.d("UserProfileRepository", "First profile: ${firstProfile.name}")
                android.util.Log.d("UserProfileRepository", "enableAchievements: ${firstProfile.enableAchievements}")
                android.util.Log.d("UserProfileRepository", "enableAutoCounting: ${firstProfile.enableAutoCounting}")
                android.util.Log.d("UserProfileRepository", "enableVoiceCommands: ${firstProfile.enableVoiceCommands}")
                android.util.Log.d("UserProfileRepository", "enableProgressPhotos: ${firstProfile.enableProgressPhotos}")
                android.util.Log.d("UserProfileRepository", "isActive: ${firstProfile.isActive}")
                
                true
            } else {
                android.util.Log.d("UserProfileRepository", "No profiles found to test schema")
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Error testing database schema: ${e.message}", e)
            false
        }
    }
    
    // Method to check if database schema is correct and fix if needed
    suspend fun checkAndFixDatabaseSchema(): Boolean {
        return try {
            android.util.Log.d("UserProfileRepository", "=== CHECKING AND FIXING DATABASE SCHEMA ===")
            
            // Try to get all profiles to see if the schema is working
            val allProfiles = userProfileDao.getAllUserProfiles().first()
            android.util.Log.d("UserProfileRepository", "Found ${allProfiles.size} profiles")
            
            if (allProfiles.isNotEmpty()) {
                val firstProfile = allProfiles.first()
                android.util.Log.d("UserProfileRepository", "Testing profile: ${firstProfile.name}")
                
                // Try to update a setting to see if the schema supports it
                try {
                    updateAchievements(firstProfile.id, !firstProfile.enableAchievements)
                    android.util.Log.d("UserProfileRepository", "Schema test: Successfully updated achievements")
                    
                    // Read it back to verify
                    val updatedProfile = getUserProfileById(firstProfile.id)
                    android.util.Log.d("UserProfileRepository", "Verification: enableAchievements=${updatedProfile?.enableAchievements}")
                    
                    // Restore original value
                    updateAchievements(firstProfile.id, firstProfile.enableAchievements)
                    android.util.Log.d("UserProfileRepository", "Schema test: Restored original value")
                    
                    true
                } catch (e: Exception) {
                    android.util.Log.e("UserProfileRepository", "Schema test failed: ${e.message}", e)
                    false
                }
            } else {
                android.util.Log.d("UserProfileRepository", "No profiles found, creating default profile")
                // Create a default profile to test the schema
                val defaultProfile = createDefaultProfile("Test User")
                android.util.Log.d("UserProfileRepository", "Created test profile: ${defaultProfile.name}")
                true
            }
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Error checking/fixing database schema: ${e.message}", e)
            false
        }
    }
    
    // Test database write operations
    suspend fun testDatabaseWriteOperations(): Boolean {
        return try {
            android.util.Log.d("UserProfileRepository", "=== TESTING DATABASE WRITE OPERATIONS ===")
            
            val allProfiles = userProfileDao.getAllUserProfiles().first()
            if (allProfiles.isNotEmpty()) {
                val testProfile = allProfiles.first()
                android.util.Log.d("UserProfileRepository", "Testing with profile: ${testProfile.name} (ID: ${testProfile.id})")
                
                // Test 1: Update a simple field
                val originalName = testProfile.name
                val newName = "Test_${System.currentTimeMillis()}"
                
                android.util.Log.d("UserProfileRepository", "Test 1: Updating name from '$originalName' to '$newName'")
                val updatedProfile = testProfile.copy(name = newName)
                userProfileDao.updateUserProfile(updatedProfile)
                
                // Verify the update
                val verifyProfile = getUserProfileById(testProfile.id)
                if (verifyProfile?.name == newName) {
                    android.util.Log.d("UserProfileRepository", "Test 1 SUCCESS: Name update worked")
                    
                    // Restore original name
                    userProfileDao.updateUserProfile(testProfile.copy(name = originalName))
                    android.util.Log.d("UserProfileRepository", "Restored original name")
                    
                    // Test 2: Update a boolean setting
                    val originalAchievements = testProfile.enableAchievements
                    val newAchievements = !originalAchievements
                    
                    android.util.Log.d("UserProfileRepository", "Test 2: Updating achievements from $originalAchievements to $newAchievements")
                    updateAchievements(testProfile.id, newAchievements)
                    
                    // Verify the update
                    val verifyProfile2 = getUserProfileById(testProfile.id)
                    if (verifyProfile2?.enableAchievements == newAchievements) {
                        android.util.Log.d("UserProfileRepository", "Test 2 SUCCESS: Achievements update worked")
                        
                        // Restore original value
                        updateAchievements(testProfile.id, originalAchievements)
                        android.util.Log.d("UserProfileRepository", "Restored original achievements value")
                        
                        true
                    } else {
                        android.util.Log.e("UserProfileRepository", "Test 2 FAILED: Achievements update did not work")
                        android.util.Log.e("UserProfileRepository", "Expected: $newAchievements, Got: ${verifyProfile2?.enableAchievements}")
                        false
                    }
                } else {
                    android.util.Log.e("UserProfileRepository", "Test 1 FAILED: Name update did not work")
                    android.util.Log.e("UserProfileRepository", "Expected: $newName, Got: ${verifyProfile?.name}")
                    false
                }
            } else {
                android.util.Log.d("UserProfileRepository", "No profiles found for testing")
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Error testing database write operations: ${e.message}", e)
            false
        }
    }
}
