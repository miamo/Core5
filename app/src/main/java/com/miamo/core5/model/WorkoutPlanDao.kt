package com.miamo.core5.model

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutPlanDao {
    @Query("SELECT * FROM workout_plans WHERE profileId = :profileId")
    fun getWorkoutPlansForProfile(profileId: Long): Flow<List<WorkoutPlan>>

    @Query("SELECT * FROM workout_plans WHERE id = :planId")
    suspend fun getWorkoutPlanById(planId: Int): WorkoutPlan?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutPlan(plan: WorkoutPlan): Long

    @Update
    suspend fun updateWorkoutPlan(plan: WorkoutPlan)

    @Delete
    suspend fun deleteWorkoutPlan(plan: WorkoutPlan)

    @Query("SELECT * FROM workout_plan_exercises WHERE planId = :planId ORDER BY orderIndex ASC")
    fun getExercisesForPlan(planId: Int): Flow<List<WorkoutPlanExercise>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutPlanExercise(exercise: WorkoutPlanExercise)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutPlanExercises(exercises: List<WorkoutPlanExercise>)

    @Query("DELETE FROM workout_plan_exercises WHERE planId = :planId")
    suspend fun deleteExercisesForPlan(planId: Int)

    @Transaction
    suspend fun updateWorkoutPlanWithExercises(plan: WorkoutPlan, exercises: List<WorkoutPlanExercise>) {
        updateWorkoutPlan(plan)
        deleteExercisesForPlan(plan.id)
        insertWorkoutPlanExercises(exercises.map { it.copy(planId = plan.id) })
    }
}
