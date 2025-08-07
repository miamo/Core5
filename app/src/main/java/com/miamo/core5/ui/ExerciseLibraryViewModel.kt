package com.miamo.core5.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.model.Exercise
import com.miamo.core5.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    private val repository: ExerciseRepository
) : ViewModel() {
    private val _exercises = MutableStateFlow<List<Exercise>>(emptyList())
    val exercises: StateFlow<List<Exercise>> = _exercises

    fun loadExercises() {
        viewModelScope.launch {
            val exercises = repository.getAllExercises()
            android.util.Log.d("ExerciseLibraryViewModel", "Loaded ${exercises.size} exercises")
            exercises.forEach { exercise ->
                android.util.Log.d("ExerciseLibraryViewModel", "Exercise: ${exercise.name}, ID: ${exercise.id}, Description: ${exercise.description}, Tips: ${exercise.tips.size}, Mistakes: ${exercise.mistakes.size}")
            }
            _exercises.value = exercises
        }
    }
}
