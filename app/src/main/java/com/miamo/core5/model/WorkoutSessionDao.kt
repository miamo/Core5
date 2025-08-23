package com.miamo.core5.model

import androidx.room.*

@Dao
interface WorkoutSessionDao {
    @Query("SELECT * FROM workout_sessions ORDER BY timestamp DESC")
    suspend fun getAll(): List<WorkoutSession>

    @Query("SELECT * FROM workout_sessions WHERE profileId = :profileId ORDER BY timestamp DESC")
    suspend fun getSessionsForProfile(profileId: Long): List<WorkoutSession>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: WorkoutSession): Long

    @Delete
    suspend fun delete(session: WorkoutSession)

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAll()

    // --- Statistics Queries ---
    @Query("SELECT SUM(reps) FROM workout_sessions WHERE exerciseId = :exerciseId AND reps IS NOT NULL")
    suspend fun getTotalRepsForExercise(exerciseId: Int): Int?

    @Query("SELECT SUM(durationSeconds) FROM workout_sessions WHERE exerciseId = :exerciseId AND durationSeconds IS NOT NULL")
    suspend fun getTotalDurationForExercise(exerciseId: Int): Int?

    @Query("SELECT MAX(reps) FROM workout_sessions WHERE exerciseId = :exerciseId AND reps IS NOT NULL")
    suspend fun getMaxRepsForExercise(exerciseId: Int): Int?

    @Query("SELECT MAX(durationSeconds) FROM workout_sessions WHERE exerciseId = :exerciseId AND durationSeconds IS NOT NULL")
    suspend fun getMaxDurationForExercise(exerciseId: Int): Int?

    @Query("SELECT DISTINCT date(datetime(timestamp / 1000, 'unixepoch')) as day FROM workout_sessions ORDER BY day DESC")
    suspend fun getWorkoutDays(): List<String>
}
