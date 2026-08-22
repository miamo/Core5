package com.miamo.core5.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workout_plans",
    indices = [Index("profileId")]
)
data class WorkoutPlan(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val profileId: Long,
    val name: String,
    val description: String? = null,
    val restSeconds: Int = 60,
    val restBetweenRoundsSeconds: Int = 90,
    val createdAt: Long = System.currentTimeMillis()
)
