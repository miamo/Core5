package com.miamo.core5.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.model.WorkoutPlan
import com.miamo.core5.model.WorkoutPlanExercise
import com.miamo.core5.repository.WorkoutPlanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkoutPlanViewModel @Inject constructor(
    private val repository: WorkoutPlanRepository
) : ViewModel() {
    
    private val _currentProfileId = MutableStateFlow<Long?>(null)
    private val _refreshTrigger = MutableStateFlow(0)
    
    val workoutPlans: Flow<List<WorkoutPlan>> = combine(_currentProfileId, _refreshTrigger) { profileId, _ ->
        profileId
    }.flatMapLatest { profileId ->
        if (profileId != null) {
            repository.getWorkoutPlansForProfile(profileId)
        } else {
            flowOf(emptyList())
        }
    }

    fun setProfileId(profileId: Long) {
        _currentProfileId.value = profileId
    }

    fun refresh() {
        _refreshTrigger.value += 1
    }

    fun deletePlan(plan: WorkoutPlan) {
        viewModelScope.launch {
            repository.deleteWorkoutPlan(plan)
        }
    }

    suspend fun getPlanById(planId: Int): WorkoutPlan? {
        return repository.getWorkoutPlanById(planId)
    }

    fun getExercisesForPlan(planId: Int): Flow<List<WorkoutPlanExercise>> {
        return repository.getExercisesForPlan(planId)
    }

    fun savePlan(plan: WorkoutPlan, exercises: List<WorkoutPlanExercise>) {
        viewModelScope.launch {
            if (plan.id == 0) {
                val newPlanId = repository.insertWorkoutPlan(plan).toInt()
                exercises.forEach { 
                    repository.insertWorkoutPlanExercise(it.copy(planId = newPlanId))
                }
            } else {
                repository.updateWorkoutPlanWithExercises(plan, exercises)
            }
        }
    }
}
