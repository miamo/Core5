package com.miamo.core5.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.model.Exercise
import com.miamo.core5.model.WorkoutSession
import com.miamo.core5.repository.ExerciseRepository
import com.miamo.core5.repository.WorkoutSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WorkoutViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val workoutSessionRepository: WorkoutSessionRepository
) : ViewModel() {
    private val _exercises = MutableStateFlow<List<Exercise>>(emptyList())
    val exercises: StateFlow<List<Exercise>> = _exercises

    private val _selectedExercise = MutableStateFlow<Exercise?>(null)
    val selectedExercise: StateFlow<Exercise?> = _selectedExercise

    // Timer/counter state
    private val _timerSeconds = MutableStateFlow(0)
    val timerSeconds: StateFlow<Int> = _timerSeconds
    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning
    private var timerJob: Job? = null

    private val _repCount = MutableStateFlow(0)
    val repCount: StateFlow<Int> = _repCount

    private val _logSuccess = MutableStateFlow(false)
    val logSuccess: StateFlow<Boolean> = _logSuccess

    // Workout mode state
    private val _isWorkoutMode = MutableStateFlow(false)
    val isWorkoutMode: StateFlow<Boolean> = _isWorkoutMode
    
    private val _currentExerciseIndex = MutableStateFlow(0)
    val currentExerciseIndex: StateFlow<Int> = _currentExerciseIndex
    
    private val _workoutProgress = MutableStateFlow(0f) // 0.0 to 1.0
    val workoutProgress: StateFlow<Float> = _workoutProgress

    fun loadExercises() {
        viewModelScope.launch {
            val list = exerciseRepository.getAllExercises()
            _exercises.value = list
            if (list.isNotEmpty() && _selectedExercise.value == null) {
                selectExercise(list[0])
            }
        }
    }

    fun selectExercise(exercise: Exercise) {
        _selectedExercise.value = exercise
        reset()
    }

    // Workout mode functions
    fun startWorkoutMode() {
        val exercises = _exercises.value
        if (exercises.isNotEmpty()) {
            _isWorkoutMode.value = true
            _currentExerciseIndex.value = 0
            _workoutProgress.value = 0f
            selectExercise(exercises[0])
            startTimer()
        }
    }

    fun nextExercise() {
        val exercises = _exercises.value
        val currentIndex = _currentExerciseIndex.value
        
        android.util.Log.d("WorkoutViewModel", "nextExercise called - currentIndex: $currentIndex, exercises.size: ${exercises.size}")
        
        if (currentIndex < exercises.size - 1) {
            // Log current exercise before moving to next
            android.util.Log.d("WorkoutViewModel", "Logging current exercise and moving to next")
            logWorkout()
            
            // Move to next exercise
            _currentExerciseIndex.value = currentIndex + 1
            val nextExercise = exercises[currentIndex + 1]
            android.util.Log.d("WorkoutViewModel", "Moving to next exercise: ${nextExercise.name}")
            selectExercise(nextExercise)
            
            // Update progress
            _workoutProgress.value = (currentIndex + 1).toFloat() / exercises.size
            
            // Start timer for next exercise
            startTimer()
        } else {
            // Workout complete
            android.util.Log.d("WorkoutViewModel", "Workout complete")
            logWorkout()
            endWorkoutMode()
        }
    }

    fun endWorkoutMode() {
        _isWorkoutMode.value = false
        pauseTimer()
        _currentExerciseIndex.value = 0
        _workoutProgress.value = 0f
    }

    // Timer logic
    fun startTimer() {
        if (_isTimerRunning.value) return
        _isTimerRunning.value = true
        timerJob = viewModelScope.launch {
            while (_isTimerRunning.value) {
                delay(1000)
                _timerSeconds.value = _timerSeconds.value + 1
            }
        }
    }

    fun pauseTimer() {
        _isTimerRunning.value = false
        timerJob?.cancel()
    }

    fun reset() {
        pauseTimer()
        _timerSeconds.value = 0
        _repCount.value = 0
    }

    // Counter logic
    fun incrementRep() {
        _repCount.value = _repCount.value + 1
    }
    fun decrementRep() {
        if (_repCount.value > 0) _repCount.value = _repCount.value - 1
    }

    // Workout logging
    fun logWorkout(notes: String? = null) {
        val exercise = _selectedExercise.value ?: return
        val reps = if (exercise.type == "rep") _repCount.value else null
        val duration = if (exercise.type == "timed") _timerSeconds.value else null
        viewModelScope.launch {
            workoutSessionRepository.insertSession(
                WorkoutSession(
                    exerciseId = exercise.id,
                    reps = reps,
                    durationSeconds = duration,
                    timestamp = System.currentTimeMillis(),
                    notes = notes
                )
            )
            _logSuccess.value = true
            reset()
            // Reset log success after a short delay so UI can observe again
            kotlinx.coroutines.delay(500)
            _logSuccess.value = false
        }
    }
}
