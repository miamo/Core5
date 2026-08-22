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
    
    // Editor State
    private val _editingPlanName = MutableStateFlow("")
    val editingPlanName: StateFlow<String> = _editingPlanName

    private val _editingExercises = MutableStateFlow<List<WorkoutPlanExercise>>(emptyList())
    val editingExercises: StateFlow<List<WorkoutPlanExercise>> = _editingExercises

    private var currentPlanId: Int = 0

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

    fun initEditor(planId: Int) {
        currentPlanId = if (planId == -1) 0 else planId
        viewModelScope.launch {
            if (currentPlanId != 0) {
                val plan = repository.getWorkoutPlanById(currentPlanId)
                _editingPlanName.value = plan?.name ?: ""
                _editingExercises.value = repository.getExercisesForPlan(currentPlanId).first()
            } else {
                _editingPlanName.value = ""
                _editingExercises.value = emptyList()
            }
        }
    }

    fun updatePlanName(name: String) {
        _editingPlanName.value = name
    }

    fun addExercise(exerciseId: Int, sets: Int, targetValue: Int) {
        val currentList = _editingExercises.value.toMutableList()
        val newExercise = WorkoutPlanExercise(
            planId = currentPlanId,
            exerciseId = exerciseId,
            sets = sets,
            targetValue = targetValue,
            orderIndex = currentList.size
        )
        currentList.add(newExercise)
        _editingExercises.value = currentList
    }

    fun updateExercise(index: Int, sets: Int, targetValue: Int) {
        val currentList = _editingExercises.value.toMutableList()
        if (index in currentList.indices) {
            currentList[index] = currentList[index].copy(sets = sets, targetValue = targetValue)
            _editingExercises.value = currentList
        }
    }

    fun removeExercise(index: Int) {
        val currentList = _editingExercises.value.toMutableList()
        if (index in currentList.indices) {
            currentList.removeAt(index)
            // Update order indices
            val reordered = currentList.mapIndexed { i, ex -> ex.copy(orderIndex = i) }
            _editingExercises.value = reordered
        }
    }

    fun reorderExercises(fromIndex: Int, toIndex: Int) {
        val currentList = _editingExercises.value.toMutableList()
        if (fromIndex in currentList.indices && toIndex in currentList.indices) {
            val item = currentList.removeAt(fromIndex)
            currentList.add(toIndex, item)
            // Update order indices
            val reordered = currentList.mapIndexed { i, ex -> ex.copy(orderIndex = i) }
            _editingExercises.value = reordered
        }
    }

    fun saveCurrentPlan(onSuccess: () -> Unit) {
        val name = _editingPlanName.value
        val exercises = _editingExercises.value
        val profileId = _currentProfileId.value ?: return

        if (name.isBlank() || exercises.isEmpty()) return

        viewModelScope.launch {
            val plan = WorkoutPlan(id = currentPlanId, profileId = profileId, name = name)
            if (plan.id == 0) {
                val newPlanId = repository.insertWorkoutPlan(plan).toInt()
                exercises.forEach { 
                    repository.insertWorkoutPlanExercise(it.copy(planId = newPlanId))
                }
            } else {
                repository.updateWorkoutPlanWithExercises(plan, exercises)
            }
            onSuccess()
        }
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
