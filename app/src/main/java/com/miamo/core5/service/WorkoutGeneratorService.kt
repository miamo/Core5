package com.miamo.core5.service

import android.util.Log
import com.miamo.core5.model.*
import com.miamo.core5.repository.ExerciseRepository
import com.miamo.core5.repository.WorkoutPlanRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class WorkoutGeneratorService @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val workoutPlanRepository: WorkoutPlanRepository
) {
    private val TAG = "WorkoutGeneratorService"

    suspend fun generateAutomaticWorkouts(profile: UserProfile) {
        try {
            Log.d(TAG, "Generating automatic workouts for profile: ${profile.name} (ID: ${profile.id})")
            
            val exercises = exerciseRepository.getAllExercises()
            if (exercises.isEmpty()) {
                Log.d(TAG, "No exercises found, ensuring defaults...")
                exerciseRepository.ensureDefaultExercises()
            }
            val allExercises = exerciseRepository.getAllExercises()
            Log.d(TAG, "Found ${allExercises.size} exercises to include in plans")

            // 1. Clean up existing auto-generated plans for this profile to avoid duplicates
            val existingPlans = workoutPlanRepository.getWorkoutPlansForProfile(profile.id).first()
            existingPlans.filter { it.name.contains("Workout") }.forEach {
                Log.d(TAG, "Deleting existing plan: ${it.name}")
                workoutPlanRepository.deleteWorkoutPlan(it)
            }

            // 2. Generate new plans
            generatePlan(profile, allExercises, "Leicht", "Ein sanftes Workout zum Einstieg.", 0.6f, 2, 60)
            generatePlan(profile, allExercises, "Mittel", "Ein ausgewogenes Training für Fortgeschrittene.", 1.0f, 3, 45)
            generatePlan(profile, allExercises, "Schwer", "Ein intensives Workout für Profis.", 1.5f, 4, 30)

            Log.d(TAG, "Successfully generated 3 workout plans for user ${profile.id}")
        } catch (e: Exception) {
            Log.e(TAG, "Error generating workouts: ${e.message}", e)
            throw e
        }
    }

    private suspend fun generatePlan(
        profile: UserProfile,
        exercises: List<Exercise>,
        difficultyName: String,
        description: String,
        multiplier: Float,
        sets: Int,
        restSeconds: Int
    ) {
        val plan = WorkoutPlan(
            profileId = profile.id,
            name = "$difficultyName Workout",
            description = description,
            restSeconds = restSeconds
        )
        val planId = workoutPlanRepository.insertWorkoutPlan(plan).toInt()
        Log.d(TAG, "Inserted plan: ${plan.name} with ID: $planId")

        val planExercises = exercises.mapIndexed { index, exercise ->
            val exerciseName = exercise.name.lowercase()
            val baseValue = when {
                exerciseName.contains("push") -> 15
                exerciseName.contains("squat") -> 25
                exerciseName.contains("pull") -> 8
                exerciseName.contains("plank") -> 60
                exerciseName.contains("handstand") -> 20
                else -> 10
            }

            // Adjust based on Age and BMI
            val bmiAdjustment = calculateBmiAdjustment(profile.bmi)
            val ageAdjustment = calculateAgeAdjustment(profile.age)
            
            val adjustedValue = (baseValue * multiplier * bmiAdjustment * ageAdjustment).roundToInt()
            
            WorkoutPlanExercise(
                planId = planId,
                exerciseId = exercise.id,
                sets = sets,
                targetValue = adjustedValue.coerceAtLeast(1),
                orderIndex = index
            )
        }

        Log.d(TAG, "Adding ${planExercises.size} exercises to plan $planId")
        workoutPlanRepository.insertWorkoutPlanExercises(planExercises)
    }

    private fun calculateBmiAdjustment(bmi: Float): Float {
        return when {
            bmi < 18.5f -> 0.9f // Underweight
            bmi < 25f -> 1.1f   // Normal
            bmi < 30f -> 1.0f   // Overweight
            else -> 0.8f        // Obese
        }
    }

    private fun calculateAgeAdjustment(age: Int): Float {
        return when {
            age < 18 -> 0.9f
            age < 35 -> 1.1f
            age < 50 -> 1.0f
            age < 65 -> 0.8f
            else -> 0.6f
        }
    }
}
