package com.miamo.core5.service

import android.content.Context
import android.util.Log
import com.miamo.core5.R
import com.miamo.core5.model.*
import com.miamo.core5.repository.ExerciseRepository
import com.miamo.core5.repository.WorkoutPlanRepository
import com.miamo.core5.util.LanguageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class WorkoutGeneratorService @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val exerciseRepository: ExerciseRepository,
    private val workoutPlanRepository: WorkoutPlanRepository
) {
    private val TAG = "WorkoutGeneratorService"

    suspend fun generateAutomaticWorkouts(profile: UserProfile) {
        try {
            Log.d(TAG, "Generating automatic workouts for profile: ${profile.name} (ID: ${profile.id})")

            val localizedContext = LanguageManager.setLocale(
                context,
                LanguageManager.getCurrentLanguage(context)
            )
            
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

            // 2. Generate new plans using localized names & descriptions
            generatePlan(
                profile,
                allExercises,
                localizedContext.getString(R.string.auto_plan_easy_name),
                localizedContext.getString(R.string.auto_plan_easy_desc),
                0.6f,
                2,
                30,
                90
            )
            generatePlan(
                profile,
                allExercises,
                localizedContext.getString(R.string.auto_plan_medium_name),
                localizedContext.getString(R.string.auto_plan_medium_desc),
                1.0f,
                3,
                45,
                90
            )
            generatePlan(
                profile,
                allExercises,
                localizedContext.getString(R.string.auto_plan_hard_name),
                localizedContext.getString(R.string.auto_plan_hard_desc),
                1.5f,
                4,
                30,
                120
            )

            Log.d(TAG, "Successfully generated 3 workout plans for user ${profile.id}")
        } catch (e: Exception) {
            Log.e(TAG, "Error generating workouts: ${e.message}", e)
            throw e
        }
    }

    private suspend fun generatePlan(
        profile: UserProfile,
        exercises: List<Exercise>,
        planName: String,
        description: String,
        multiplier: Float,
        sets: Int,
        restSeconds: Int,
        restBetweenRoundsSeconds: Int = 90
    ) {
        val plan = WorkoutPlan(
            profileId = profile.id,
            name = planName,
            description = description,
            restSeconds = restSeconds,
            restBetweenRoundsSeconds = restBetweenRoundsSeconds
        )
        val planId = workoutPlanRepository.insertWorkoutPlan(plan).toInt()
        Log.d(TAG, "Inserted plan: ${plan.name} with ID: $planId")

        val planExercises = exercises.mapIndexed { index, exercise ->
            val exerciseName = exercise.name.lowercase()
            val baseValue = when {
                exerciseName.contains("push") -> 12 // Standard Push-ups
                exerciseName.contains("squat") -> 20 // Standard Squats
                exerciseName.contains("pull") -> 8  // Increased Pull-ups base
                exerciseName.contains("plank") -> 45 // Seconds base
                exerciseName.contains("dead bug") -> 15 // Reps base for Dead Bug
                else -> 10
            }

            // 1. BMI Factor (Impact of Body Composition)
            // Ideal BMI (18.5-25) gets 100%, higher BMI reduces reps to prevent injury/overload
            val bmiFactor = when {
                profile.bmi < 18.5f -> 0.85f // Underweight: likely less muscle mass
                profile.bmi < 25f -> 1.1f    // Normal: optimal power-to-weight
                profile.bmi < 30f -> 0.9f    // Overweight: more weight to move
                else -> 0.7f                 // Obese: high joint load, reduce reps
            }

            // 2. Age Factor (Physical Peak vs. Recovery)
            val ageFactor = when {
                profile.age < 18 -> 0.9f     // Still growing
                profile.age < 30 -> 1.15f    // Peak physical performance
                profile.age < 45 -> 1.0f     // Maintaining
                profile.age < 60 -> 0.8f     // Slower recovery
                else -> 0.6f                 // Senior: focus on safety
            }

            // 3. Height Factor (Leverage/Biometrics)
            // Taller people (>185cm) have longer levers, making push-ups/planks harder
            val isLeverExercise = exerciseName.contains("push") || exerciseName.contains("plank")
            val heightFactor = if (isLeverExercise && profile.height > 185f) 0.9f else 1.0f

            // 4. Workout Level Bonus
            val levelMultiplier = when (profile.workoutLevel) {
                WorkoutLevel.BEGINNER -> 0.8f
                WorkoutLevel.INTERMEDIATE -> 1.0f
                WorkoutLevel.ADVANCED -> 1.3f
                WorkoutLevel.EXPERT -> 1.6f
            }

            // Final Calculation
            val finalMultiplier = multiplier * bmiFactor * ageFactor * heightFactor * levelMultiplier
            var adjustedValue = (baseValue * finalMultiplier).roundToInt()
            
            // Special rule: Beginners start with 1 Pull-up as requested
            if (exerciseName.contains("pull") && profile.workoutLevel == WorkoutLevel.BEGINNER) {
                adjustedValue = 1
            }
            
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
}
