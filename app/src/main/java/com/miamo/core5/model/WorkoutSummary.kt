package com.miamo.core5.model

data class WorkoutSummary(
    val planName: String,
    val totalDurationSeconds: Int,
    val totalPoints: Int,
    val exerciseSummaries: List<ExerciseSummary>
)

data class ExerciseSummary(
    val exerciseName: String,
    val exerciseType: String,
    val totalReps: Int?,
    val totalDuration: Int?,
    val setsCompleted: Int,
    val pointsEarned: Int
)
