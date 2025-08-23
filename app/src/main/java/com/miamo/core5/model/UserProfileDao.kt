package com.miamo.core5.model

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for UserProfile entities
 */
@Dao
interface UserProfileDao {
    
    // Basic CRUD operations
    @Query("SELECT * FROM user_profiles ORDER BY name ASC")
    fun getAllUserProfiles(): List<UserProfile>
    
    @Query("SELECT * FROM user_profiles WHERE id = :profileId")
    suspend fun getUserProfileById(profileId: Long): UserProfile?
    
    @Query("SELECT * FROM user_profiles WHERE name = :name LIMIT 1")
    suspend fun getUserProfileByName(name: String): UserProfile?
    
    @Query("SELECT * FROM user_profiles WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveUserProfile(): UserProfile?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(userProfile: UserProfile): Long
    
    @Update
    suspend fun updateUserProfile(userProfile: UserProfile)
    
    @Delete
    suspend fun deleteUserProfile(userProfile: UserProfile)
    
    @Query("DELETE FROM user_profiles WHERE id = :profileId")
    suspend fun deleteUserProfileById(profileId: Long)
    
    // Profile management
    @Query("SELECT COUNT(*) FROM user_profiles")
    suspend fun getProfilesCount(): Int
    
    @Query("SELECT * FROM user_profiles WHERE name LIKE :query ORDER BY name ASC")
    suspend fun searchProfilesByName(query: String): List<UserProfile>
    
    @Query("SELECT * FROM user_profiles WHERE workoutLevel = :workoutLevel ORDER BY name ASC")
    suspend fun getProfilesByWorkoutLevel(workoutLevel: WorkoutLevel): List<UserProfile>
    

    
    // Statistics and analytics
    @Query("SELECT * FROM user_profiles ORDER BY currentStreak DESC LIMIT 1")
    suspend fun getUserProfileWithHighestStreak(): UserProfile?
    
    @Query("SELECT * FROM user_profiles ORDER BY totalWorkouts DESC LIMIT 1")
    suspend fun getUserProfileWithMostWorkouts(): UserProfile?
    
    @Query("SELECT * FROM user_profiles ORDER BY lastUpdated DESC LIMIT 1")
    suspend fun getMostRecentUserProfile(): UserProfile?
    
    @Query("SELECT * FROM user_profiles ORDER BY createdAt ASC LIMIT 1")
    suspend fun getOldestUserProfile(): UserProfile?
    
    // Profile switching
    @Transaction
    suspend fun switchToProfile(profileId: Long) {
        // Deactivate all profiles
        deactivateAllProfiles()
        
        // Activate the target profile
        activateProfile(profileId)
    }
    
    @Query("UPDATE user_profiles SET isActive = 0")
    suspend fun deactivateAllProfiles()
    
    @Query("UPDATE user_profiles SET isActive = 1 WHERE id = :profileId")
    suspend fun activateProfile(profileId: Long)
    
    // Specific field updates
    @Query("UPDATE user_profiles SET currentStreak = :newStreak, lastUpdated = :timestamp WHERE id = :profileId")
    suspend fun updateUserStreak(profileId: Long, newStreak: Int, timestamp: Long = System.currentTimeMillis())
    
    @Query("UPDATE user_profiles SET longestStreak = :newLongestStreak, lastUpdated = :timestamp WHERE id = :profileId")
    suspend fun updateLongestStreak(profileId: Long, newLongestStreak: Int, timestamp: Long = System.currentTimeMillis())
    
    @Query("UPDATE user_profiles SET totalWorkouts = :newTotal, lastUpdated = :timestamp WHERE id = :profileId")
    suspend fun updateTotalWorkouts(profileId: Long, newTotal: Int, timestamp: Long = System.currentTimeMillis())
    
    @Query("UPDATE user_profiles SET totalWorkoutTime = :newTotalTime, lastUpdated = :timestamp WHERE id = :profileId")
    suspend fun updateTotalWorkoutTime(profileId: Long, newTotalTime: Long, timestamp: Long = System.currentTimeMillis())
    
    @Query("UPDATE user_profiles SET workoutLevel = :newLevel, lastUpdated = :timestamp WHERE id = :profileId")
    suspend fun updateWorkoutLevel(profileId: Long, newLevel: WorkoutLevel, timestamp: Long = System.currentTimeMillis())
    

    
    // Bulk operations
    @Query("UPDATE user_profiles SET isActive = 0 WHERE id != :activeProfileId")
    suspend fun deactivateOtherProfiles(activeProfileId: Long)
    
    @Query("UPDATE user_profiles SET lastUpdated = :timestamp")
    suspend fun updateAllProfilesTimestamp(timestamp: Long = System.currentTimeMillis())
    
    // Data validation and cleanup
    @Query("SELECT COUNT(*) FROM user_profiles WHERE name IS NULL OR name = ''")
    suspend fun getInvalidProfileCount(): Int
    
    @Query("DELETE FROM user_profiles WHERE name IS NULL OR name = ''")
    suspend fun deleteInvalidProfiles()
    
    @Query("SELECT COUNT(*) FROM user_profiles WHERE age < 0 OR age > 150")
    suspend fun getInvalidAgeProfileCount(): Int
    
    @Query("UPDATE user_profiles SET age = 25 WHERE age < 0 OR age > 150")
    suspend fun fixInvalidAges()
    
    // Performance optimization queries
    @Query("SELECT id, name, isActive FROM user_profiles ORDER BY name ASC")
    suspend fun getProfileBasicInfo(): List<ProfileBasicInfo>
    
    @Query("SELECT id, name, currentStreak, longestStreak, totalWorkouts FROM user_profiles ORDER BY currentStreak DESC")
    suspend fun getProfileStats(): List<ProfileStats>
    
    // Data classes for optimized queries
    data class ProfileBasicInfo(
        val id: Long,
        val name: String,
        val isActive: Boolean
    )
    
    data class ProfileStats(
        val id: Long,
        val name: String,
        val currentStreak: Int,
        val longestStreak: Int,
        val totalWorkouts: Int
    )
}



