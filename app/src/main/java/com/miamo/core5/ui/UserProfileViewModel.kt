package com.miamo.core5.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.model.UserProfile
import com.miamo.core5.model.WorkoutLevel

import com.miamo.core5.repository.UserProfileRepository
import com.miamo.core5.service.AchievementService
import com.miamo.core5.service.WorkoutGeneratorService
import com.miamo.core5.util.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserProfileViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val userProfileRepository: UserProfileRepository,
    private val achievementService: AchievementService,
    private val workoutGeneratorService: WorkoutGeneratorService
) : ViewModel() {
    
    // State Flows
    private val _userProfiles = MutableStateFlow<List<UserProfile>>(emptyList())
    val userProfiles: StateFlow<List<UserProfile>> = _userProfiles.asStateFlow()
    
    private val _activeProfile = MutableStateFlow<UserProfile?>(null)
    val activeProfile: StateFlow<UserProfile?> = _activeProfile.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    init {
        loadUserProfiles()
        loadActiveProfile()
        
        // Create a default profile if none exists
        viewModelScope.launch {
            try {
                val profiles = userProfileRepository.getAllUserProfiles()
                if (profiles.isEmpty()) {
                    android.util.Log.d("UserProfileViewModel", "No profiles found, creating default profile")
                    createDefaultProfile()
                }
            } catch (e: Exception) {
                android.util.Log.e("UserProfileViewModel", "Failed to check/create default profile: ${e.message}", e)
            }
        }
    }
    
    // Create a default profile for new users
    private suspend fun createDefaultProfile() {
        try {
            android.util.Log.d("UserProfileViewModel", "Creating default profile")
            
            val defaultProfile = UserProfile(
                id = 0, // Will be set by Room
                name = "Default User",
                age = 25,
                weight = 70.0f,
                height = 170.0f,
                workoutLevel = WorkoutLevel.BEGINNER,
                isActive = true,
                currentStreak = 0,
                longestStreak = 0,
                totalWorkouts = 0,
                totalWorkoutTime = 0L,
                createdAt = System.currentTimeMillis(),
                lastUpdated = System.currentTimeMillis()
            )
            
            val profileId = userProfileRepository.createUserProfile(defaultProfile)
            android.util.Log.d("UserProfileViewModel", "Created default profile with ID: $profileId")
            
            // Initialize achievements for the new profile
            achievementService.initializeAchievementsForUser(profileId)
            
            // Generate automatic workout plans
            workoutGeneratorService.generateAutomaticWorkouts(defaultProfile.copy(id = profileId))
            
            // Reload profiles and set as active
            loadUserProfiles()
            loadActiveProfile()
            
        } catch (e: Exception) {
            android.util.Log.e("UserProfileViewModel", "Failed to create default profile: ${e.message}", e)
        }
    }
    
    fun loadUserProfiles() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                android.util.Log.d("UserProfileViewModel", "Loading user profiles...")
                
                val profiles = userProfileRepository.getAllUserProfiles()
                android.util.Log.d("UserProfileViewModel", "Loaded ${profiles.size} profiles")
                
                _userProfiles.value = profiles
                
                // Log profile details for debugging
                profiles.forEach { profile ->
                    android.util.Log.d("UserProfileViewModel", "Profile: ${profile.name}, ID: ${profile.id}, Active: ${profile.isActive}")
                }
                
            } catch (e: Exception) {
                android.util.Log.e("UserProfileViewModel", "Failed to load user profiles: ${e.message}", e)
                _errorMessage.value = "Failed to load profiles: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadActiveProfile() {
        viewModelScope.launch {
            try {
                val activeProfile = userProfileRepository.getActiveUserProfile()
                android.util.Log.d("UserProfileViewModel", "Active profile: ${activeProfile?.name}")
                _activeProfile.value = activeProfile

                if (activeProfile != null && activeProfile.workoutReminderEnabled) {
                    ReminderScheduler.scheduleReminder(context, activeProfile.workoutReminderTime)
                } else {
                    ReminderScheduler.cancelReminder(context)
                }
            } catch (e: Exception) {
                android.util.Log.e("UserProfileViewModel", "Failed to load active profile: ${e.message}", e)
            }
        }
    }
    
    fun createProfile(
        name: String,
        age: Int,
        weight: Float,
        height: Float,
        workoutLevel: WorkoutLevel
    ) {
        viewModelScope.launch {
            try {
                android.util.Log.d("UserProfileViewModel", "Creating new profile: $name")
                
                val newProfile = UserProfile(
                    id = 0, // Will be set by Room
                    name = name,
                    age = age,
                    weight = weight,
                    height = height,
                    workoutLevel = workoutLevel,
                    isActive = false,
                    currentStreak = 0,
                    longestStreak = 0,
                    totalWorkouts = 0,
                    totalWorkoutTime = 0L,
                    createdAt = System.currentTimeMillis(),
                    lastUpdated = System.currentTimeMillis()
                )
                
                val profileId = userProfileRepository.createUserProfile(newProfile)
                android.util.Log.d("UserProfileViewModel", "Created profile with ID: $profileId")
                
                // Initialize achievements for the new profile
                achievementService.initializeAchievementsForUser(profileId)

                // Generate automatic workout plans
                workoutGeneratorService.generateAutomaticWorkouts(newProfile.copy(id = profileId))

                // Reload profiles
                loadUserProfiles()
                
                // Show success message
                _errorMessage.value = "Profile '$name' created successfully!"
                
            } catch (e: Exception) {
                android.util.Log.e("UserProfileViewModel", "Failed to create profile: ${e.message}", e)
                _errorMessage.value = "Failed to create profile: ${e.message}"
            }
        }
    }
    
    fun updateProfile(updatedProfile: UserProfile) {
        viewModelScope.launch {
            try {
                android.util.Log.d("UserProfileViewModel", "Updating profile: ${updatedProfile.name}")
                
                userProfileRepository.updateUserProfile(updatedProfile)
                
                if (updatedProfile.isActive) {
                    if (updatedProfile.workoutReminderEnabled) {
                        ReminderScheduler.scheduleReminder(context, updatedProfile.workoutReminderTime)
                    } else {
                        ReminderScheduler.cancelReminder(context)
                    }
                }

                // Reload profiles
                loadUserProfiles()
                
                // Update active profile if this was the active one
                if (updatedProfile.isActive) {
                    _activeProfile.value = updatedProfile
                }
                
                // Show success message
                _errorMessage.value = "Profile '${updatedProfile.name}' updated successfully!"
                
            } catch (e: Exception) {
                android.util.Log.e("UserProfileViewModel", "Failed to update profile: ${e.message}", e)
                _errorMessage.value = "Failed to update profile: ${e.message}"
            }
        }
    }
    
    fun deleteProfile(profile: UserProfile) {
        viewModelScope.launch {
            try {
                android.util.Log.d("UserProfileViewModel", "Deleting profile: ${profile.name}")
                
                userProfileRepository.deleteUserProfile(profile)
                
                // Reload profiles
                loadUserProfiles()
                
                // Clear active profile if this was the active one
                if (profile.isActive) {
                    _activeProfile.value = null
                    ReminderScheduler.cancelReminder(context)
                }
                
                // Show success message
                _errorMessage.value = "Profile '${profile.name}' deleted successfully!"
                
            } catch (e: Exception) {
                android.util.Log.e("UserProfileViewModel", "Failed to delete profile: ${e.message}", e)
                _errorMessage.value = "Failed to delete profile: ${e.message}"
            }
        }
    }
    
    fun switchToProfile(profileId: Long) {
        viewModelScope.launch {
            try {
                android.util.Log.d("UserProfileViewModel", "Switching to profile ID: $profileId")
                
                // Get current profiles
                val allProfiles = _userProfiles.value
                val targetProfile = allProfiles.find { it.id == profileId }
                
                if (targetProfile != null) {
                    // Initialize achievements if they haven't been already (safe to call multiple times)
                    achievementService.initializeAchievementsForUser(profileId)

                    // Deactivate all profiles first
                    allProfiles.forEach { profile ->
                        if (profile.isActive) {
                            val deactivatedProfile = profile.copy(isActive = false)
                            userProfileRepository.updateUserProfile(deactivatedProfile)
                        }
                    }
                    
                    // Activate the selected profile
                    val activatedProfile = targetProfile.copy(isActive = true)
                    userProfileRepository.updateUserProfile(activatedProfile)
                    
                    // Sync reminder scheduling for activated profile
                    if (activatedProfile.workoutReminderEnabled) {
                        ReminderScheduler.scheduleReminder(context, activatedProfile.workoutReminderTime)
                    } else {
                        ReminderScheduler.cancelReminder(context)
                    }

                    // Update the active profile immediately in the ViewModel
                    _activeProfile.value = activatedProfile
                    
                    // Update the profiles list to reflect the new active state
                    val updatedProfiles = allProfiles.map { profile ->
                        if (profile.id == profileId) activatedProfile else profile.copy(isActive = false)
                    }
                    _userProfiles.value = updatedProfiles
                    
                    android.util.Log.d("UserProfileViewModel", "Successfully switched to profile: ${activatedProfile.name} (ID: ${activatedProfile.id})")
                } else {
                    android.util.Log.w("UserProfileViewModel", "Target profile with ID $profileId not found")
                    _errorMessage.value = "Profile not found"
                }
                
            } catch (e: Exception) {
                android.util.Log.e("UserProfileViewModel", "Failed to switch profile: ${e.message}", e)
                _errorMessage.value = "Failed to switch profile: ${e.message}"
            }
        }
    }
    
    fun clearError() {
        _errorMessage.value = null
    }

    fun generateWorkoutsForActiveProfile() {
        viewModelScope.launch {
            val profile = userProfileRepository.getActiveUserProfile() ?: return@launch
            _isLoading.value = true
            try {
                workoutGeneratorService.generateAutomaticWorkouts(profile)
                _errorMessage.value = "Automatische Workouts wurden erfolgreich generiert!"
            } catch (e: Exception) {
                _errorMessage.value = "Fehler bei der Workout-Generierung: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    // Utility functions
    fun getWorkoutLevels(): List<WorkoutLevel> {
        return WorkoutLevel.values().toList()
    }
    

    
    fun getProfileById(profileId: Long): UserProfile? {
        return _userProfiles.value.find { it.id == profileId }
    }
    
    fun getActiveProfileName(): String {
        return _activeProfile.value?.name ?: "No Active Profile"
    }
    
    fun isProfileActive(profileId: Long): Boolean {
        return _activeProfile.value?.id == profileId
    }
    
    fun getProfileCount(): Int {
        return _userProfiles.value.size
    }
    
    fun hasProfiles(): Boolean {
        return _userProfiles.value.isNotEmpty()
    }
    
    fun getProfileStats(profileId: Long): ProfileStats? {
        val profile = getProfileById(profileId) ?: return null
        
        return ProfileStats(
            name = profile.name,
            currentStreak = profile.currentStreak,
            longestStreak = profile.longestStreak,
            totalWorkouts = profile.totalWorkouts,
            totalWorkoutTime = profile.totalWorkoutTime,
            workoutLevel = profile.workoutLevel.name,

        )
    }
    
    data class ProfileStats(
        val name: String,
        val currentStreak: Int,
        val longestStreak: Int,
        val totalWorkouts: Int,
        val totalWorkoutTime: Long,
        val workoutLevel: String,

    )
}
