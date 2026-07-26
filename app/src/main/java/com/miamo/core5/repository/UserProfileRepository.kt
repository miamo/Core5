package com.miamo.core5.repository

import com.miamo.core5.model.UserProfile
import com.miamo.core5.model.WorkoutLevel

import com.miamo.core5.model.Core5Database
import com.miamo.core5.model.UserProfileDao
import com.miamo.core5.model.WorkoutSessionDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserProfileRepository @Inject constructor(
    private val database: Core5Database
) {
    
    private val userProfileDao: UserProfileDao = database.userProfileDao()
    private val workoutSessionDao: WorkoutSessionDao = database.workoutSessionDao()
    
    suspend fun getAllUserProfiles(): List<UserProfile> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Fetching all user profiles from database")
            val profiles = userProfileDao.getAllUserProfiles()
            android.util.Log.d("UserProfileRepository", "Retrieved ${profiles.size} profiles from database")
            profiles
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to fetch user profiles: ${e.message}", e)
            emptyList()
        }
    }
    
    suspend fun getUserProfileById(profileId: Long): UserProfile? = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Fetching user profile with ID: $profileId")
            val profile = userProfileDao.getUserProfileById(profileId)
            if (profile != null) {
                android.util.Log.d("UserProfileRepository", "Retrieved profile: ${profile.name}")
            } else {
                android.util.Log.w("UserProfileRepository", "Profile with ID $profileId not found")
            }
            profile
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to fetch user profile $profileId: ${e.message}", e)
            null
        }
    }
    
    suspend fun getActiveUserProfile(): UserProfile? = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Fetching active user profile")
            val activeProfile = userProfileDao.getActiveUserProfile()
            if (activeProfile != null) {
                android.util.Log.d("UserProfileRepository", "Active profile: ${activeProfile.name}")
            } else {
                android.util.Log.d("UserProfileRepository", "No active profile found")
            }
            activeProfile
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to fetch active user profile: ${e.message}", e)
            null
        }
    }
    
    suspend fun createUserProfile(userProfile: UserProfile): Long = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Creating new user profile: ${userProfile.name}")
            
            // If this is the first profile, make it active
            val existingProfiles = userProfileDao.getAllUserProfiles()
            val isFirstProfile = existingProfiles.isEmpty()
            
            val profileToCreate = if (isFirstProfile) {
                userProfile.copy(isActive = true)
            } else {
                userProfile
            }
            
            val profileId = userProfileDao.insertUserProfile(profileToCreate)
            android.util.Log.d("UserProfileRepository", "Created profile with ID: $profileId")
            
            profileId
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to create user profile: ${e.message}", e)
            throw e
        }
    }
    
    suspend fun updateUserProfile(userProfile: UserProfile) = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Updating user profile: ${userProfile.name}")
            userProfileDao.updateUserProfile(userProfile)
            android.util.Log.d("UserProfileRepository", "Profile updated successfully")
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to update user profile: ${e.message}", e)
            throw e
        }
    }
    
    suspend fun deleteUserProfile(userProfile: UserProfile) = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Deleting user profile: ${userProfile.name}")
            
            // If we're deleting the active profile, activate another one
            if (userProfile.isActive) {
                val remainingProfiles = userProfileDao.getAllUserProfiles().filter { it.id != userProfile.id }
                if (remainingProfiles.isNotEmpty()) {
                    val newActiveProfile = remainingProfiles.first().copy(isActive = true)
                    userProfileDao.updateUserProfile(newActiveProfile)
                    android.util.Log.d("UserProfileRepository", "Activated new profile: ${newActiveProfile.name}")
                }
            }
            
            userProfileDao.deleteUserProfile(userProfile)
            android.util.Log.d("UserProfileRepository", "Profile deleted successfully")
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to delete user profile: ${e.message}", e)
            throw e
        }
    }
    
    suspend fun switchToProfile(profileId: Long): UserProfile? = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Switching to profile ID: $profileId")
            
            // Deactivate all profiles
            val allProfiles = userProfileDao.getAllUserProfiles()
            allProfiles.forEach { profile ->
                if (profile.isActive) {
                    val deactivatedProfile = profile.copy(isActive = false)
                    userProfileDao.updateUserProfile(deactivatedProfile)
                    android.util.Log.d("UserProfileRepository", "Deactivated profile: ${profile.name}")
                }
            }
            
            // Activate the target profile
            val targetProfile = allProfiles.find { it.id == profileId }
            targetProfile?.let { profile ->
                val activatedProfile = profile.copy(isActive = true)
                userProfileDao.updateUserProfile(activatedProfile)
                android.util.Log.d("UserProfileRepository", "Activated profile: ${profile.name}")
            }
            
            targetProfile
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to switch profile: ${e.message}", e)
            null
        }
    }
    
    suspend fun getProfilesCount(): Int = withContext(Dispatchers.IO) {
        try {
            userProfileDao.getProfilesCount()
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to get profiles count: ${e.message}", e)
            0
        }
    }
    
    suspend fun searchProfilesByName(query: String): List<UserProfile> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Searching profiles with query: $query")
            val results = userProfileDao.searchProfilesByName("%$query%")
            android.util.Log.d("UserProfileRepository", "Found ${results.size} matching profiles")
            results
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to search profiles: ${e.message}", e)
            emptyList()
        }
    }
    
    suspend fun getProfilesByWorkoutLevel(workoutLevel: WorkoutLevel): List<UserProfile> = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Fetching profiles with workout level: ${workoutLevel.name}")
            val profiles = userProfileDao.getProfilesByWorkoutLevel(workoutLevel)
            android.util.Log.d("UserProfileRepository", "Found ${profiles.size} profiles with level ${workoutLevel.name}")
            profiles
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to fetch profiles by workout level: ${e.message}", e)
            emptyList()
        }
    }
    

    
    suspend fun updateProfileStreak(profileId: Long, newStreak: Int) = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Updating streak for profile $profileId to $newStreak")
            val profile = userProfileDao.getUserProfileById(profileId)
            profile?.let {
                val updatedProfile = it.copy(
                    currentStreak = newStreak,
                    longestStreak = maxOf(it.longestStreak, newStreak),
                    lastUpdated = System.currentTimeMillis()
                )
                userProfileDao.updateUserProfile(updatedProfile)
                android.util.Log.d("UserProfileRepository", "Streak updated successfully")
            }
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to update streak: ${e.message}", e)
            throw e
        }
    }
    
    suspend fun updateProfileWorkoutStats(profileId: Long, workoutTime: Long) = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Updating workout stats for profile $profileId")
            val profile = userProfileDao.getUserProfileById(profileId)
            profile?.let {
                val updatedProfile = it.copy(
                    totalWorkouts = it.totalWorkouts + 1,
                    totalWorkoutTime = it.totalWorkoutTime + workoutTime,
                    lastUpdated = System.currentTimeMillis()
                )
                userProfileDao.updateUserProfile(updatedProfile)
                android.util.Log.d("UserProfileRepository", "Workout stats updated successfully")
            }
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to update workout stats: ${e.message}", e)
            throw e
        }
    }

    suspend fun calculateAndUpdateStreak(profileId: Long): Int = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("UserProfileRepository", "Calculating streak for profile $profileId")
            
            // Get distinct workout days for the profile
            val workoutDays = workoutSessionDao.getWorkoutDaysForProfile(profileId)
            
            if (workoutDays.isEmpty()) {
                updateProfileStreak(profileId, 0)
                return@withContext 0
            }
            
            val today = LocalDate.now()
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            
            val parsedDates = workoutDays.map { LocalDate.parse(it, formatter) }
            
            // The most recent workout day
            val lastWorkoutDay = parsedDates.first()
            
            // Check if the user has worked out either today or yesterday
            val daysSinceLastWorkout = ChronoUnit.DAYS.between(lastWorkoutDay, today)
            
            var calculatedStreak = 1
            if (daysSinceLastWorkout > 1) {
                // User missed more than one day, streak reset
                android.util.Log.d("UserProfileRepository", "Streak reset for profile $profileId. Last workout was $daysSinceLastWorkout days ago.")
            } else {
                // Calculate consecutive days
                for (i in 0 until parsedDates.size - 1) {
                    val current = parsedDates[i]
                    val next = parsedDates[i + 1]
                    
                    if (ChronoUnit.DAYS.between(next, current) == 1L) {
                        calculatedStreak++
                    } else {
                        break
                    }
                }
            }
            
            android.util.Log.d("UserProfileRepository", "Calculated streak for profile $profileId: $calculatedStreak")
            updateProfileStreak(profileId, calculatedStreak)
            return@withContext calculatedStreak
            
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to calculate streak: ${e.message}", e)
            return@withContext 0
        }
    }
    
    suspend fun getProfileStatistics(profileId: Long): ProfileStatistics? = withContext(Dispatchers.IO) {
        try {
            val profile = userProfileDao.getUserProfileById(profileId)
            if (profile == null) return@withContext null
            
            ProfileStatistics(
                name = profile.name,
                currentStreak = profile.currentStreak,
                longestStreak = profile.longestStreak,
                totalWorkouts = profile.totalWorkouts,
                totalWorkoutTime = profile.totalWorkoutTime,
                workoutLevel = profile.workoutLevel.name,

                createdAt = profile.createdAt,
                lastUpdated = profile.lastUpdated
            )
        } catch (e: Exception) {
            android.util.Log.e("UserProfileRepository", "Failed to get profile statistics: ${e.message}", e)
            null
        }
    }
    
    data class ProfileStatistics(
        val name: String,
        val currentStreak: Int,
        val longestStreak: Int,
        val totalWorkouts: Int,
        val totalWorkoutTime: Long,
        val workoutLevel: String,

        val createdAt: Long,
        val lastUpdated: Long
    )
}
