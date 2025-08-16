package com.miamo.core5.model

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    
    @Query("SELECT * FROM user_profiles ORDER BY lastUpdated DESC")
    fun getAllUserProfiles(): Flow<List<UserProfile>>
    
    @Query("SELECT * FROM user_profiles WHERE id = :profileId")
    suspend fun getUserProfileById(profileId: Long): UserProfile?
    
    @Query("SELECT * FROM user_profiles WHERE name = :name LIMIT 1")
    suspend fun getUserProfileByName(name: String): UserProfile?
    
    @Query("SELECT * FROM user_profiles WHERE memoryProfile = :memoryProfile")
    fun getUserProfilesByMemoryProfile(memoryProfile: MemoryProfile): Flow<List<UserProfile>>
    
    @Query("SELECT * FROM user_profiles WHERE workoutLevel = :workoutLevel")
    fun getUserProfilesByWorkoutLevel(workoutLevel: WorkoutLevel): Flow<List<UserProfile>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(userProfile: UserProfile): Long
    
    @Update
    suspend fun updateUserProfile(userProfile: UserProfile)
    
    // Specific update methods for individual settings to ensure profile isolation
    @Query("UPDATE user_profiles SET enableAutoCounting = :enabled, lastUpdated = :timestamp WHERE id = :profileId")
    suspend fun updateAutoCounting(profileId: Long, enabled: Boolean, timestamp: Long)
    
    @Query("UPDATE user_profiles SET enableVoiceCommands = :enabled, lastUpdated = :timestamp WHERE id = :profileId")
    suspend fun updateVoiceCommands(profileId: Long, enabled: Boolean, timestamp: Long)
    
    @Query("UPDATE user_profiles SET enableProgressPhotos = :enabled, lastUpdated = :timestamp WHERE id = :profileId")
    suspend fun updateProgressPhotos(profileId: Long, enabled: Boolean, timestamp: Long)
    
    @Query("UPDATE user_profiles SET enableAchievements = :enabled, lastUpdated = :timestamp WHERE id = :profileId")
    suspend fun updateAchievements(profileId: Long, enabled: Boolean, timestamp: Long)
    
    @Query("UPDATE user_profiles SET isActive = :isActive, lastUpdated = :timestamp WHERE id = :profileId")
    suspend fun updateActiveStatus(profileId: Long, isActive: Boolean, timestamp: Long)
    
    @Delete
    suspend fun deleteUserProfile(userProfile: UserProfile)
    
    @Query("DELETE FROM user_profiles WHERE id = :profileId")
    suspend fun deleteUserProfileById(profileId: Long)
    
    @Query("SELECT COUNT(*) FROM user_profiles")
    suspend fun getUserProfileCount(): Int
    
    @Query("SELECT * FROM user_profiles ORDER BY currentStreak DESC LIMIT 1")
    suspend fun getUserProfileWithHighestStreak(): UserProfile?
    
    @Query("SELECT * FROM user_profiles ORDER BY lastUpdated DESC LIMIT 1")
    suspend fun getMostRecentUserProfile(): UserProfile?
    
    @Query("SELECT * FROM user_profiles WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveProfile(): UserProfile?
    
    @Query("UPDATE user_profiles SET currentStreak = :newStreak WHERE id = :profileId")
    suspend fun updateUserStreak(profileId: Long, newStreak: Int)
    
    @Query("UPDATE user_profiles SET personalRecords = :personalRecords WHERE id = :profileId")
    suspend fun updatePersonalRecords(profileId: Long, personalRecords: Map<String, Int>)
}



