package com.miamo.core5.repository

import com.miamo.core5.model.WorkoutPlan
import com.miamo.core5.model.WorkoutPlanDao
import com.miamo.core5.model.WorkoutPlanExercise
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkoutPlanRepository @Inject constructor(
    private val workoutPlanDao: WorkoutPlanDao
) {
    fun getWorkoutPlansForProfile(profileId: Long): Flow<List<WorkoutPlan>> =
        workoutPlanDao.getWorkoutPlansForProfile(profileId)

    suspend fun getWorkoutPlanById(planId: Int): WorkoutPlan? =
        workoutPlanDao.getWorkoutPlanById(planId)

    suspend fun insertWorkoutPlan(plan: WorkoutPlan): Long =
        workoutPlanDao.insertWorkoutPlan(plan)

    suspend fun updateWorkoutPlan(plan: WorkoutPlan) =
        workoutPlanDao.updateWorkoutPlan(plan)

    suspend fun deleteWorkoutPlan(plan: WorkoutPlan) =
        workoutPlanDao.deleteWorkoutPlan(plan)

    fun getExercisesForPlan(planId: Int): Flow<List<WorkoutPlanExercise>> =
        workoutPlanDao.getExercisesForPlan(planId)

    suspend fun insertWorkoutPlanExercise(exercise: WorkoutPlanExercise) =
        workoutPlanDao.insertWorkoutPlanExercise(exercise)

    suspend fun insertWorkoutPlanExercises(exercises: List<WorkoutPlanExercise>) =
        workoutPlanDao.insertWorkoutPlanExercises(exercises)

    suspend fun updateWorkoutPlanWithExercises(plan: WorkoutPlan, exercises: List<WorkoutPlanExercise>) =
        workoutPlanDao.updateWorkoutPlanWithExercises(plan, exercises)
}
