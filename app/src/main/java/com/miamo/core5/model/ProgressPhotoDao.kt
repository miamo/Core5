package com.miamo.core5.model

import androidx.room.*

@Dao
interface ProgressPhotoDao {
    @Query("SELECT * FROM progress_photos ORDER BY date DESC")
    suspend fun getAll(): List<ProgressPhoto>

    @Query("SELECT * FROM progress_photos WHERE profileId = :profileId OR profileId = 0 ORDER BY date DESC")
    suspend fun getForProfile(profileId: Long): List<ProgressPhoto>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(photo: ProgressPhoto): Long

    @Update
    suspend fun update(photo: ProgressPhoto)

    @Delete
    suspend fun delete(photo: ProgressPhoto)
}
