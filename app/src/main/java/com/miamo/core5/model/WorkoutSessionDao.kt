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

    @Query("SELECT DISTINCT date(datetime(timestamp / 1000, 'unixepoch')) as day FROM workout_sessions WHERE profileId = :profileId ORDER BY day DESC")
    suspend fun getWorkoutDaysForProfile(profileId: Long): List<String>

    // Get total reps for a specific exercise and profile since a timestamp
    @Query("SELECT COALESCE(SUM(reps), 0) FROM workout_sessions WHERE profileId = :profileId AND exerciseId = :exerciseId AND timestamp >= :sinceTimestamp AND reps IS NOT NULL")
    suspend fun getTotalRepsForExerciseSince(profileId: Long, exerciseId: Int, sinceTimestamp: Long): Int

    // Get total duration seconds for a specific exercise and profile since a timestamp
    @Query("SELECT COALESCE(SUM(durationSeconds), 0) FROM workout_sessions WHERE profileId = :profileId AND exerciseId = :exerciseId AND timestamp >= :sinceTimestamp AND durationSeconds IS NOT NULL")
    suspend fun getTotalDurationForExerciseSince(profileId: Long, exerciseId: Int, sinceTimestamp: Long): Int

    // Get Pull-up reps for a profile since a timestamp (uses subquery to find Pull-ups exercise)
    @Query("SELECT COALESCE(SUM(reps), 0) FROM workout_sessions WHERE profileId = :profileId AND exerciseId = (SELECT id FROM exercises WHERE name = 'Pull-ups' LIMIT 1) AND timestamp >= :sinceTimestamp AND reps IS NOT NULL")
    suspend fun getPullUpRepsForProfileSince(profileId: Long, sinceTimestamp: Long): Int
}
