package com.miamo.core5.model

import androidx.room.*

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY displayOrder ASC")
    suspend fun getAll(): List<Exercise>

    @Query("SELECT * FROM exercises WHERE name = :name LIMIT 1")
    suspend fun getExerciseByName(name: String): Exercise?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(exercise: Exercise): Long

    @Delete
    suspend fun delete(exercise: Exercise)
    
    @Query("DELETE FROM exercises")
    suspend fun deleteAll()
}
