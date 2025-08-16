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
                // Test if the isActive field is working
                val isActiveFieldWorking = userProfileRepository.testIsActiveField()
                android.util.Log.d("UserProfileViewModel", "isActive field test result: $isActiveFieldWorking")
                
                loadUserProfiles()
                loadActiveProfile()
            }
        } catch (e: Exception) {
            Log.e("UserProfileViewModel", "Error in init: ${e.message}", e)
        }
    }
    
    private fun loadUserProfiles() {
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
    
    private fun loadActiveProfile() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _activeProfile.value = userProfileRepository.getActiveProfile()
                if (_activeProfile.value == null) {
                    android.util.Log.w("UserProfileViewModel", "No active profile loaded, this might be normal for new installations")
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
