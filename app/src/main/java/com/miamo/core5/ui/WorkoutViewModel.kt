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
    
    private val _currentRound = MutableStateFlow(1)
    val currentRound: StateFlow<Int> = _currentRound
    
    private val _workoutProgress = MutableStateFlow(0f) // 0.0 to 1.0
    val workoutProgress: StateFlow<Float> = _workoutProgress

    // Countdown state
    private val _isCountdownActive = MutableStateFlow(false)
    val isCountdownActive: StateFlow<Boolean> = _isCountdownActive
    
    private val _countdownSeconds = MutableStateFlow(5)
    val countdownSeconds: StateFlow<Int> = _countdownSeconds
    private var countdownJob: Job? = null

    // Regeneration timer state
    private val _isRegenerationActive = MutableStateFlow(false)
    val isRegenerationActive: StateFlow<Boolean> = _isRegenerationActive
    
    private val _regenerationSeconds = MutableStateFlow(120) // 2 minutes
    val regenerationSeconds: StateFlow<Int> = _regenerationSeconds
    private var regenerationJob: Job? = null

    // Workout configuration
    private val totalRounds = 3 // Default to 3 rounds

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

    // Countdown functions
    fun startCountdown() {
        if (_isCountdownActive.value) return
        _isCountdownActive.value = true
        _countdownSeconds.value = 5
        countdownJob = viewModelScope.launch {
            while (_countdownSeconds.value > 0) {
                delay(1000)
                _countdownSeconds.value = _countdownSeconds.value - 1
            }
            _isCountdownActive.value = false
            startTimer()
        }
    }

    // Workout mode functions
    fun startWorkoutMode() {
        val exercises = _exercises.value
        if (exercises.isNotEmpty()) {
            _isWorkoutMode.value = true
            _currentExerciseIndex.value = 0
            _currentRound.value = 1
            _workoutProgress.value = 0f
            selectExercise(exercises[0])
            // Don't automatically start countdown - let user decide when to start
            // startCountdown()
        }
    }

    fun nextExercise() {
        val exercises = _exercises.value
        val currentIndex = _currentExerciseIndex.value
        val currentRound = _currentRound.value
        
        android.util.Log.d("WorkoutViewModel", "nextExercise called - currentIndex: $currentIndex, exercises.size: ${exercises.size}, currentRound: $currentRound")
        
        if (currentIndex < exercises.size - 1) {
            // Log current exercise before moving to next
            android.util.Log.d("WorkoutViewModel", "Logging current exercise and moving to next")
            logWorkout(resetTimer = false)
            
            // Move to next exercise
            _currentExerciseIndex.value = currentIndex + 1
            val nextExercise = exercises[currentIndex + 1]
            android.util.Log.d("WorkoutViewModel", "Moving to next exercise: ${nextExercise.name}")
            selectExercise(nextExercise)
            
            // Update progress
            _workoutProgress.value = (currentIndex + 1).toFloat() / exercises.size
            
            // Don't automatically start countdown - let user decide when to start
            // startCountdown()
        } else {
            // Round complete - start regeneration timer
            android.util.Log.d("WorkoutViewModel", "Round $currentRound complete, starting regeneration timer")
            logWorkout(resetTimer = false)
            startRegenerationTimer()
        }
    }

    private fun startRegenerationTimer() {
        if (_isRegenerationActive.value) return
        _isRegenerationActive.value = true
        _regenerationSeconds.value = 120 // 2 minutes
        regenerationJob = viewModelScope.launch {
            while (_regenerationSeconds.value > 0) {
                delay(1000)
                _regenerationSeconds.value = _regenerationSeconds.value - 1
            }
            _isRegenerationActive.value = false
            
            // Check if we should start next round or end workout
            val currentRound = _currentRound.value
            if (currentRound < totalRounds) {
                // Start next round
                _currentRound.value = currentRound + 1
                _currentExerciseIndex.value = 0
                val exercises = _exercises.value
                if (exercises.isNotEmpty()) {
                    selectExercise(exercises[0])
                    // Don't automatically start countdown - let user decide when to start
                    // startCountdown()
                }
            } else {
                // Workout complete
                android.util.Log.d("WorkoutViewModel", "Workout complete after $totalRounds rounds")
                endWorkoutMode()
            }
        }
    }

    fun endWorkoutMode() {
        _isWorkoutMode.value = false
        _isRegenerationActive.value = false
        pauseTimer()
        _currentExerciseIndex.value = 0
        _currentRound.value = 1
        _workoutProgress.value = 0f
        regenerationJob?.cancel()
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
        if (_isTimerRunning.value) {
            // Timer is running, so pause it
            _isTimerRunning.value = false
            timerJob?.cancel()
        } else {
            // Timer is paused, so resume it
            resumeTimer()
        }
    }

    fun resumeTimer() {
        if (!_isTimerRunning.value) {
            _isTimerRunning.value = true
            timerJob = viewModelScope.launch {
                while (_isTimerRunning.value) {
                    delay(1000)
                    _timerSeconds.value = _timerSeconds.value + 1
                }
            }
        }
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
    fun logWorkout(notes: String? = null, resetTimer: Boolean = false) {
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
            if (resetTimer) {
                reset()
            }
            // Reset log success after a short delay so UI can observe again
            kotlinx.coroutines.delay(500)
            _logSuccess.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        countdownJob?.cancel()
        regenerationJob?.cancel()
    }
}
