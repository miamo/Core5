package com.miamo.core5.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workout_sessions",
    indices = [
        Index("profileId"),
        Index("exerciseId")
    ]
)
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val profileId: Long, // Add profileId for user isolation
    val exerciseId: Int,
    val reps: Int?,
    val durationSeconds: Int?,
    val timestamp: Long,
    val notes: String?
)
