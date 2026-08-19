package com.miamo.core5.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workout_plan_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutPlan::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Exercise::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("planId"),
        Index("exerciseId")
    ]
)
data class WorkoutPlanExercise(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val planId: Int,
    val exerciseId: Int,
    val sets: Int,
    val targetValue: Int, // Reps or Seconds
    val orderIndex: Int
)
