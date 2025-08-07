package com.miamo.core5.model

import androidx.room.*

@Dao
interface ProgressPhotoDao {
    @Query("SELECT * FROM progress_photos ORDER BY date DESC")
    suspend fun getAll(): List<ProgressPhoto>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(photo: ProgressPhoto): Long

    @Delete
    suspend fun delete(photo: ProgressPhoto)
}
