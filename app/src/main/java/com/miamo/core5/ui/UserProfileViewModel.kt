package com.miamo.core5.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.model.*
import com.miamo.core5.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserProfileViewModel @Inject constructor(
    private val userProfileRepository: UserProfileRepository
) : ViewModel() {
    
    private val _userProfiles = MutableStateFlow<List<UserProfile>>(emptyList())
    val userProfiles: StateFlow<List<UserProfile>> = _userProfiles.asStateFlow()
    
    private val _activeProfile = MutableStateFlow<UserProfile?>(null)
    val activeProfile: StateFlow<UserProfile?> = _activeProfile.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    // Fallback: in-memory active profile ID
    private var lastSelectedProfileId: Long? = null
    
    init {
        try {
            // Use viewModelScope.launch to ensure operations run on background thread
            viewModelScope.launch {
                // Check and fix database schema if needed
                val schemaFixed = userProfileRepository.checkAndFixDatabaseSchema()
                android.util.Log.d("UserProfileViewModel", "Database schema check result: $schemaFixed")
                
                // Test if the isActive field is working
                val isActiveFieldWorking = userProfileRepository.testIsActiveField()
                android.util.Log.d("UserProfileViewModel", "isActive field test result: $isActiveFieldWorking")
                
                // Test database schema
                val schemaTestResult = userProfileRepository.testDatabaseSchema()
                android.util.Log.d("UserProfileViewModel", "Database schema test result: $schemaTestResult")
                
                loadUserProfiles()
                loadActiveProfile()
            }
        } catch (e: Exception) {
            Log.e("UserProfileViewModel", "Error in init: ${e.message}", e)
        }
    }
    
    fun loadUserProfiles() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                userProfileRepository.getAllUserProfiles().collect { profiles ->
                    _userProfiles.value = profiles
                }
            } catch (e: Exception) {
                // Only log actual errors, not cancellation
                if (e.message?.contains("cancelled", ignoreCase = true) != true) {
                    Log.e("UserProfileViewModel", "Error loading user profiles: ${e.message}", e)
                    _errorMessage.value = "Failed to load user profiles: ${e.message}"
                }
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadActiveProfile() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _activeProfile.value = userProfileRepository.getActiveProfile()
                if (_activeProfile.value == null) {
                    android.util.Log.w("UserProfileViewModel", "No active profile loaded, this might be normal for new installations")
                    
                    // Check if we have any profiles at all
                    val allProfiles = userProfileRepository.getAllUserProfiles().first()
                    if (allProfiles.isEmpty()) {
                        android.util.Log.d("UserProfileViewModel", "No profiles exist, creating default profile")
                        createDefaultProfile()
                    }
                }
            } catch (e: Exception) {
                // Only log actual errors, not cancellation
                if (e.message?.contains("cancelled", ignoreCase = true) != true) {
                    Log.e("UserProfileViewModel", "Error loading active profile: ${e.message}", e)
                    _errorMessage.value = "Failed to load active profile: ${e.message}"
                }
                // Don't crash the app, just log the error
            } finally {
                _isLoading.value = false
            }
        }
    }
    

    
    private fun createDefaultProfile() {
        viewModelScope.launch {
            try {
                android.util.Log.d("UserProfileViewModel", "Creating default profile for new user")
                
                val defaultProfile = UserProfile(
                    name = "Default User",
                    age = 25,
                    weight = 70.0f,
                    height = 170.0f,
                    workoutLevel = WorkoutLevel.BEGINNER,
                    preferredWorkoutDuration = 30,
                    restTimeBetweenExercises = 60,
                    targetWorkoutsPerWeek = 3,
                    favoriteExercises = emptyList(),
                    avoidExercises = emptyList(),
                    memoryProfile = MemoryProfile.BALANCED,
                    personalRecords = emptyMap(),
                    weeklyGoal = 3,
                    currentStreak = 0,
                    isActive = true, // Mark as active since it's the only profile
                    enableVoiceCommands = true,
                    enableAutoCounting = true,
                    enableProgressPhotos = true,
                    enableAchievements = true
                )
                
                val createdProfile = userProfileRepository.createUserProfile(defaultProfile)
                _activeProfile.value = createdProfile
                android.util.Log.d("UserProfileViewModel", "Default profile created: ${createdProfile.name}")
                
            } catch (e: Exception) {
                Log.e("UserProfileViewModel", "Error creating default profile: ${e.message}", e)
                _errorMessage.value = "Failed to create default profile: ${e.message}"
            }
        }
    }
    
    fun createProfile(name: String, age: Int, weight: Float, height: Float, workoutLevel: WorkoutLevel, memoryProfile: MemoryProfile) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                
                // Check if this is the first profile
                val existingProfiles = userProfileRepository.getAllUserProfiles().first()
                val isFirstProfile = existingProfiles.isEmpty()
                
                val newProfile = UserProfile(
                    name = name,
                    age = age,
                    weight = weight,
                    height = height,
                    workoutLevel = workoutLevel,
                    preferredWorkoutDuration = 30,
                    restTimeBetweenExercises = 60,
                    targetWorkoutsPerWeek = 3,
                    favoriteExercises = emptyList(),
                    avoidExercises = emptyList(),
                    memoryProfile = memoryProfile,
                    personalRecords = emptyMap(),
                    weeklyGoal = 3,
                    currentStreak = 0,
                    isActive = isFirstProfile // Mark as active if it's the first profile
                )
                
                val createdProfile = userProfileRepository.createUserProfile(newProfile)
                _activeProfile.value = createdProfile
                _errorMessage.value = null
                
                // Refresh the profiles list
                loadUserProfiles()
                
            } catch (e: Exception) {
                Log.e("UserProfileViewModel", "Error creating profile: ${e.message}", e)
                _errorMessage.value = "Failed to create profile: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun updateProfile(userProfile: UserProfile) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                userProfileRepository.updateUserProfile(userProfile)
                _activeProfile.value = userProfile
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = "Failed to update profile: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    // Specific update methods for individual settings to ensure profile isolation
    fun updateAutoCounting(profileId: Long, enabled: Boolean) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                userProfileRepository.updateAutoCounting(profileId, enabled)
                
                // Update the active profile if it's the one being updated
                _activeProfile.value?.let { profile ->
                    if (profile.id == profileId) {
                        _activeProfile.value = profile.copy(
                            enableAutoCounting = enabled,
                            lastUpdated = System.currentTimeMillis()
                        )
                    }
                }
                
                // Refresh the profiles list to ensure all profiles have the latest data
                loadUserProfiles()
                
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = "Failed to update auto counting: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun updateVoiceCommands(profileId: Long, enabled: Boolean) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                userProfileRepository.updateVoiceCommands(profileId, enabled)
                
                // Update the active profile if it's the one being updated
                _activeProfile.value?.let { profile ->
                    if (profile.id == profileId) {
                        _activeProfile.value = profile.copy(
                            enableVoiceCommands = enabled,
                            lastUpdated = System.currentTimeMillis()
                        )
                    }
                }
                
                // Refresh the profiles list to ensure all profiles have the latest data
                loadUserProfiles()
                
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = "Failed to update voice commands: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun updateProgressPhotos(profileId: Long, enabled: Boolean) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                userProfileRepository.updateProgressPhotos(profileId, enabled)
                
                // Update the active profile if it's the one being updated
                _activeProfile.value?.let { profile ->
                    if (profile.id == profileId) {
                        _activeProfile.value = profile.copy(
                            enableProgressPhotos = enabled,
                            lastUpdated = System.currentTimeMillis()
                        )
                    }
                }
                
                // Refresh the profiles list to ensure all profiles have the latest data
                loadUserProfiles()
                
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = "Failed to update progress photos: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun updateAchievements(profileId: Long, enabled: Boolean) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                android.util.Log.d("UserProfileViewModel", "updateAchievements called: profileId=$profileId, enabled=$enabled")
                
                userProfileRepository.updateAchievements(profileId, enabled)
                android.util.Log.d("UserProfileViewModel", "Database update completed for achievements")
                
                // Update the active profile if it's the one being updated
                _activeProfile.value?.let { profile ->
                    if (profile.id == profileId) {
                        android.util.Log.d("UserProfileViewModel", "Updating active profile in memory")
                        _activeProfile.value = profile.copy(
                            enableAchievements = enabled,
                            lastUpdated = System.currentTimeMillis()
                        )
                    }
                }
                
                // Refresh the profiles list to ensure all profiles have the latest data
                loadUserProfiles()
                
                // Verify the update by reading from database
                try {
                    val updatedProfile = userProfileRepository.getUserProfileById(profileId)
                    android.util.Log.d("UserProfileViewModel", "Verification - Profile ${updatedProfile?.name}: enableAchievements=${updatedProfile?.enableAchievements}")
                } catch (e: Exception) {
                    android.util.Log.e("UserProfileViewModel", "Error verifying update: ${e.message}", e)
                }
                
                _errorMessage.value = null
            } catch (e: Exception) {
                android.util.Log.e("UserProfileViewModel", "Failed to update achievements: ${e.message}", e)
                _errorMessage.value = "Failed to update achievements: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun switchToProfile(profileId: Long) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                android.util.Log.d("UserProfileViewModel", "switchToProfile called with ID: $profileId")
                
                // Store the selected profile ID in memory as fallback
                lastSelectedProfileId = profileId
                
                val profile = userProfileRepository.switchToProfile(profileId)
                android.util.Log.d("UserProfileViewModel", "Repository returned profile: ${profile?.name} (ID: ${profile?.id})")
                
                if (profile != null) {
                    _activeProfile.value = profile
                    android.util.Log.d("UserProfileViewModel", "Active profile updated to: ${profile.name}")
                    
                    // Refresh the profiles list to ensure we have the latest data
                    loadUserProfiles()
                    
                    _errorMessage.value = null
                } else {
                    android.util.Log.e("UserProfileViewModel", "Profile not found for ID: $profileId")
                    _errorMessage.value = "Profile not found"
                }
            } catch (e: Exception) {
                android.util.Log.e("UserProfileViewModel", "Failed to switch profile: ${e.message}", e)
                _errorMessage.value = "Failed to switch profile: ${e.message}"
                
                // Fallback: try to get the profile directly and use in-memory selection
                try {
                    val fallbackProfile = userProfileRepository.getUserProfileById(profileId)
                    if (fallbackProfile != null) {
                        _activeProfile.value = fallbackProfile
                        android.util.Log.d("UserProfileViewModel", "Fallback: using profile ${fallbackProfile.name}")
                        
                        // Refresh the profiles list
                        loadUserProfiles()
                    }
                } catch (fallbackError: Exception) {
                    android.util.Log.e("UserProfileViewModel", "Fallback also failed: ${fallbackError.message}", fallbackError)
                }
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun deleteProfile(userProfile: UserProfile) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                userProfileRepository.deleteUserProfile(userProfile)
                
                // If we deleted the active profile, switch to another one
                if (_activeProfile.value?.id == userProfile.id) {
                    val remainingProfiles = _userProfiles.value.filter { it.id != userProfile.id }
                    if (remainingProfiles.isNotEmpty()) {
                        _activeProfile.value = remainingProfiles.first()
                    } else {
                        _activeProfile.value = null
                    }
                }
                
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = "Failed to delete profile: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun updatePersonalRecord(exerciseName: String, newRecord: Int) {
        val currentProfile = _activeProfile.value ?: return
        
        viewModelScope.launch {
            try {
                val currentRecords = currentProfile.personalRecords.toMutableMap()
                val currentRecord = currentRecords[exerciseName] ?: 0
                
                if (newRecord > currentRecord) {
                    currentRecords[exerciseName] = newRecord
                    val updatedProfile = currentProfile.copy(
                        personalRecords = currentRecords,
                        lastUpdated = System.currentTimeMillis()
                    )
                    updateProfile(updatedProfile)
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed to update personal record: ${e.message}"
            }
        }
    }
    
    fun updateStreak(newStreak: Int) {
        val currentProfile = _activeProfile.value ?: return
        
        viewModelScope.launch {
            try {
                val updatedProfile = currentProfile.copy(
                    currentStreak = newStreak,
                    lastUpdated = System.currentTimeMillis()
                )
                updateProfile(updatedProfile)
            } catch (e: Exception) {
                _errorMessage.value = "Failed to update streak: ${e.message}"
            }
        }
    }
    
    fun clearError() {
        _errorMessage.value = null
    }
    
    fun getWorkoutLevels(): List<WorkoutLevel> = WorkoutLevel.values().toList()
    
    fun getMemoryProfiles(): List<MemoryProfile> = MemoryProfile.values().toList()
}
