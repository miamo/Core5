package com.miamo.core5.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.model.Exercise
import com.miamo.core5.model.WorkoutSession
import com.miamo.core5.model.WorkoutPlan
import com.miamo.core5.model.WorkoutPlanExercise
import com.miamo.core5.repository.ExerciseRepository
import com.miamo.core5.repository.UserProfileRepository
import com.miamo.core5.repository.WorkoutSessionRepository
import com.miamo.core5.repository.WorkoutPlanRepository
import com.miamo.core5.util.HealthConnectManager
import com.miamo.core5.service.AchievementService
import com.miamo.core5.util.NotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WorkoutViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val userProfileRepository: UserProfileRepository,
    private val workoutPlanRepository: WorkoutPlanRepository,
    private val healthConnectManager: HealthConnectManager,
    private val achievementService: AchievementService,
    @param:ApplicationContext private val context: Context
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

    // Exercise-specific rep counts
    private val _exerciseRepCounts = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val exerciseRepCounts: StateFlow<Map<Int, Int>> = _exerciseRepCounts
    
    // Current rep count for the selected exercise
    private val _currentRepCount = MutableStateFlow(0)
    val currentRepCount: StateFlow<Int> = _currentRepCount
    
    init {
        loadExercises()
        viewModelScope.launch {
            combine(_selectedExercise, _exerciseRepCounts) { exercise, repCounts ->
                exercise?.let { repCounts[it.id] ?: 0 } ?: 0
            }.collect { count ->
                _currentRepCount.value = count
            }
        }
    }

    private val _logSuccess = MutableStateFlow(false)
    val logSuccess: StateFlow<Boolean> = _logSuccess
    
    // Workout completion event for fanfare
    private val _workoutCompleted = MutableStateFlow(false)
    val workoutCompleted: StateFlow<Boolean> = _workoutCompleted

    // Workout mode state
    private val _isWorkoutMode = MutableStateFlow(false)
    val isWorkoutMode: StateFlow<Boolean> = _isWorkoutMode
    
    private val _currentExerciseIndex = MutableStateFlow(0)
    val currentExerciseIndex: StateFlow<Int> = _currentExerciseIndex
    
    private val _currentRound = MutableStateFlow(1)
    val currentRound: StateFlow<Int> = _currentRound

    private val _currentSet = MutableStateFlow(1)
    val currentSet: StateFlow<Int> = _currentSet

    private val _totalSets = MutableStateFlow(1)
    val totalSets: StateFlow<Int> = _totalSets

    private val _targetValue = MutableStateFlow(0)
    val targetValue: StateFlow<Int> = _targetValue

    private val _currentPlan = MutableStateFlow<WorkoutPlan?>(null)
    val currentPlan: StateFlow<WorkoutPlan?> = _currentPlan

    private val _planExercises = MutableStateFlow<List<WorkoutPlanExercise>>(emptyList())
    val planExercises: StateFlow<List<WorkoutPlanExercise>> = _planExercises
    
    private val _workoutProgress = MutableStateFlow(0f) // 0.0 to 1.0
    val workoutProgress: StateFlow<Float> = _workoutProgress
    
    // Profile ID for workout sessions
    private val _currentProfileId = MutableStateFlow<Long?>(null)
    val currentProfileId: StateFlow<Long?> = _currentProfileId
    
    // Set the profile ID for workout sessions
    fun setProfileId(profileId: Long) {
        _currentProfileId.value = profileId
        Log.d("WorkoutViewModel", "Profile ID set to: $profileId")
    }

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
            Log.d("WorkoutViewModel", "Ensuring default exercises exist...")
            exerciseRepository.ensureDefaultExercises()

            Log.d("WorkoutViewModel", "Loading exercises from repository...")
            val list = exerciseRepository.getAllExercises()
            Log.d("WorkoutViewModel", "Retrieved ${list.size} exercises from repository")
            list.forEach { exercise ->
                Log.d("WorkoutViewModel", "Exercise: ${exercise.name} (ID: ${exercise.id}, Type: ${exercise.type})")
            }
            _exercises.value = list
        }
    }

    fun selectExercise(exercise: Exercise) {
        val currentSelection = _selectedExercise.value
        if (currentSelection?.id == exercise.id) {
            Log.d("WorkoutViewModel", "Exercise ${exercise.name} already selected. Skipping.")
            return
        }

        Log.d("WorkoutViewModel", "Selecting exercise: ${exercise.name} (ID: ${exercise.id})")
        
        // Log the previous exercise if it exists and has data
        val previousExercise = _selectedExercise.value
        if (previousExercise != null && previousExercise.id != exercise.id) {
            // Check if the previous exercise has meaningful data to log
            val shouldLog = when (previousExercise.type) {
                "rep" -> {
                    val repCount = _exerciseRepCounts.value[previousExercise.id] ?: 0
                    repCount > 0 // Only log if there are reps
                }
                "timed" -> {
                    _timerSeconds.value > 0 // Only log if timer was running
                }
                else -> false
            }
            
            if (shouldLog) {
                // For timed exercises, capture the timer value before resetting
                if (previousExercise.type == "timed") {
                    val timerValue = _timerSeconds.value
                    Log.d("WorkoutViewModel", "Logging timed exercise ${previousExercise.name} with ${timerValue}s duration")
                    
                    // Temporarily set the timer to the captured value for logging
                    val originalTimer = _timerSeconds.value
                    _timerSeconds.value = timerValue
                    
                    // Log the workout with the correct timer value
                    logWorkoutInternal(resetTimer = false)
                    
                    // Restore the original timer value (which will be reset below anyway)
                    _timerSeconds.value = originalTimer
                } else {
                    logWorkoutInternal(resetTimer = false)
                }
            } else {
                
            }
        }
        
        _selectedExercise.value = exercise
        
        // Initialize rep count for new exercise if it doesn't exist
        if (!_exerciseRepCounts.value.containsKey(exercise.id)) {
            _exerciseRepCounts.value = _exerciseRepCounts.value.toMutableMap().apply {
                this[exercise.id] = 0
            }
            
        } else {
            // Current reps are already initialized for this exercise
            // val currentReps = _exerciseRepCounts.value[exercise.id] ?: 0
        }
        
        // For timed exercises, reset the timer to 0
        if (exercise.type == "timed") {
            
            _timerSeconds.value = 0
        }
        
        // Don't reset timer automatically - let user decide when to start/stop
        // reset()
        
        
        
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
    fun startWorkoutMode(plan: WorkoutPlan? = null) {
        // SET SYNCHRONOUSLY to prevent UI race conditions during fragment transition
        _isWorkoutMode.value = true
        _selectedExercise.value = null
        
        viewModelScope.launch {
            // Ensure exercises are loaded before starting
            if (_exercises.value.isEmpty()) {
                loadExercises()
                _exercises.filter { it.isNotEmpty() }.first()
            }

            _currentExerciseIndex.value = 0
            _currentRound.value = 1
            _currentSet.value = 1
            _workoutProgress.value = 0f
            
            // Reset timer and counters for new workout
            _timerSeconds.value = 0
            _currentRepCount.value = 0
            _exerciseRepCounts.value = emptyMap()

            if (plan != null) {
                _currentPlan.value = plan
                val planExercises = workoutPlanRepository.getExercisesForPlan(plan.id).first()
                _planExercises.value = planExercises
                if (planExercises.isNotEmpty()) {
                    setupExerciseFromPlan(planExercises[0])
                }
            } else {
                _currentPlan.value = null
                _planExercises.value = emptyList()
                val exercises = _exercises.value
                if (exercises.isNotEmpty()) {
                    // Start from the currently selected exercise if possible
                    val currentSelected = _selectedExercise.value
                    val startIndex = if (currentSelected != null) {
                        exercises.indexOfFirst { it.id == currentSelected.id }.coerceAtLeast(0)
                    } else {
                        0
                    }
                    
                    _currentExerciseIndex.value = startIndex
                    _totalSets.value = 1
                    _targetValue.value = 0
                    selectExercise(exercises[startIndex])
                }
            }
        }
    }

    private fun setupExerciseFromPlan(planExercise: WorkoutPlanExercise) {
        val exercise = _exercises.value.find { it.id == planExercise.exerciseId }
        if (exercise != null) {
            _totalSets.value = planExercise.sets
            _targetValue.value = planExercise.targetValue
            _currentSet.value = 1
            selectExercise(exercise)
        }
    }

    fun nextExercise() {
        val currentPlan = _currentPlan.value
        if (currentPlan != null) {
            handlePlanNextStep()
            return
        }

        val exercises = _exercises.value
        val currentIndex = _currentExerciseIndex.value
        
        if (currentIndex < exercises.size - 1) {
            // Log current exercise before moving to next
            logWorkoutInternal(resetTimer = false)
            
            // Move to next exercise
            _currentExerciseIndex.value = currentIndex + 1
            val nextExercise = exercises[currentIndex + 1]
            
            _totalSets.value = 1
            _currentSet.value = 1
            selectExercise(nextExercise)
            
            // Update progress
            _workoutProgress.value = (currentIndex + 1).toFloat() / exercises.size
        } else {
            // Round complete
            logWorkoutInternal(resetTimer = false)
            
            val currentRound = _currentRound.value
            if (currentRound >= totalRounds) {
                endWorkoutMode()
            } else {
                startRegenerationTimer()
            }
        }
    }

    private fun handlePlanNextStep() {
        val planExercises = _planExercises.value
        val currentIndex = _currentExerciseIndex.value
        val currentSet = _currentSet.value
        val totalSets = _totalSets.value

        logWorkoutInternal(resetTimer = false)

        if (currentSet < totalSets) {
            // Move to next set of same exercise
            _currentSet.value = currentSet + 1
            _timerSeconds.value = 0
            _exerciseRepCounts.value = _exerciseRepCounts.value.toMutableMap().apply {
                _selectedExercise.value?.id?.let { this[it] = 0 }
            }
            // Use plan rest time
            startRegenerationTimer(restTimeSeconds = _currentPlan.value?.restSeconds ?: 60)
        } else if (currentIndex < planExercises.size - 1) {
            // Move to next exercise in plan
            _currentExerciseIndex.value = currentIndex + 1
            setupExerciseFromPlan(planExercises[currentIndex + 1])
            _workoutProgress.value = (currentIndex + 1).toFloat() / planExercises.size
            // Use plan rest time
            startRegenerationTimer(restTimeSeconds = _currentPlan.value?.restSeconds ?: 90)
        } else {
            // Plan complete
            endWorkoutMode()
        }
    }

    private fun startRegenerationTimer(restTimeSeconds: Int = 120) {
        if (_isRegenerationActive.value) return
        _isRegenerationActive.value = true
        _regenerationSeconds.value = restTimeSeconds
        regenerationJob = viewModelScope.launch {
            while (_regenerationSeconds.value > 0) {
                delay(1000)
                _regenerationSeconds.value = _regenerationSeconds.value - 1
            }
            _isRegenerationActive.value = false
            
            // Automatic start after rest
            if (_isWorkoutMode.value) {
                if (_selectedExercise.value?.type == "timed") {
                    startTimer()
                }
                // For rep exercises, user just needs to start counting, 
                // but the UI should show the exercise is active.
            }
            
            if (_currentPlan.value == null) {
                // Default workout round handling
                val currentRound = _currentRound.value
                if (currentRound < totalRounds) {
                    _currentRound.value = currentRound + 1
                    _currentExerciseIndex.value = 0
                    
                    _timerSeconds.value = 0
                    _currentRepCount.value = 0
                    _exerciseRepCounts.value = emptyMap()
                    
                    val exercises = _exercises.value
                    if (exercises.isNotEmpty()) {
                        selectExercise(exercises[0])
                    }
                } else {
                    endWorkoutMode()
                }
            }
        }
    }

    fun endWorkoutMode() {
        // Trigger workout completion event for fanfare
        _workoutCompleted.value = true
        
        _isWorkoutMode.value = false
        _isRegenerationActive.value = false
        pauseTimer()
        _currentExerciseIndex.value = 0
        _currentRound.value = 1
        _workoutProgress.value = 0f
        regenerationJob?.cancel()
        
        // Reset workout completion event after a delay
        viewModelScope.launch {
            kotlinx.coroutines.delay(3000) // Reset after 3 seconds
            _workoutCompleted.value = false
        }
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
                    
                    // Auto-next for timed exercises in workout mode
                    if (_isWorkoutMode.value && _selectedExercise.value?.type == "timed") {
                        val target = _targetValue.value
                        if (target > 0 && _timerSeconds.value >= target) {
                            _isTimerRunning.value = false
                            nextExercise()
                        }
                    }
                }
            }
        }
    }

    fun reset() {
        
        
        
        
        pauseTimer()
        _timerSeconds.value = 0
        
        // Clear rep count for current exercise only
        val exerciseId = _selectedExercise.value?.id
        if (exerciseId != null) {
            _exerciseRepCounts.value = _exerciseRepCounts.value.toMutableMap().apply {
                this[exerciseId] = 0
            }
        }
        
        // Ensure countdown is also stopped
        if (_isCountdownActive.value) {
            
            _isCountdownActive.value = false
            countdownJob?.cancel()
        }
        
        
        
    }

    // Counter logic
    fun incrementRep() {
        val exerciseId = _selectedExercise.value?.id ?: return
        _exerciseRepCounts.value = _exerciseRepCounts.value.toMutableMap().apply {
            this[exerciseId] = (_exerciseRepCounts.value[exerciseId] ?: 0) + 1
        }
    }
    
    fun decrementRep() {
        val exerciseId = _selectedExercise.value?.id ?: return
        val currentCount = _exerciseRepCounts.value[exerciseId] ?: 0
        if (currentCount > 0) {
            _exerciseRepCounts.value = _exerciseRepCounts.value.toMutableMap().apply {
                this[exerciseId] = currentCount - 1
            }
        }
    }
    
    fun clearCurrentExerciseReps() {
        val exerciseId = _selectedExercise.value?.id ?: return
        _exerciseRepCounts.value = _exerciseRepCounts.value.toMutableMap().apply {
            this[exerciseId] = 0
        }
    }
    
    fun clearAllReps() {
        _exerciseRepCounts.value = emptyMap()
    }
    
    fun getCurrentExerciseRepCount(): Int {
        val exerciseId = _selectedExercise.value?.id ?: return 0
        return _exerciseRepCounts.value[exerciseId] ?: 0
    }

    // Internal workout logging (uses stored profileId)
    private fun logWorkoutInternal(notes: String? = null, resetTimer: Boolean = false) {
        val profileId = _currentProfileId.value
        if (profileId == null) {
            Log.e("WorkoutViewModel", "No profile ID set, cannot log workout")
            return
        }
        logWorkout(profileId, notes, resetTimer)
    }
    
    // Workout logging
    fun logWorkout(profileId: Long, notes: String? = null, resetTimer: Boolean = false) {
        val exercise = _selectedExercise.value ?: return
        val reps = if (exercise.type == "rep") _exerciseRepCounts.value[exercise.id] else null
        val duration = if (exercise.type == "timed") _timerSeconds.value else null
        
        Log.d("WorkoutViewModel", "Logging workout: exercise=${exercise.name} (type=${exercise.type}), reps=$reps, duration=$duration seconds, notes=$notes, profileId=$profileId")
        
        // Additional debug logging for plank exercises
        if (exercise.name.lowercase() == "plank") {
            Log.d("WorkoutViewModel", "PLANK LOGGING: timerSeconds=${_timerSeconds.value}, exerciseId=${exercise.id}, type=${exercise.type}")
        }
        
        viewModelScope.launch {
            try {
                val session = WorkoutSession(
                    profileId = profileId,
                    exerciseId = exercise.id,
                    reps = reps,
                    durationSeconds = duration,
                    timestamp = System.currentTimeMillis(),
                    notes = notes
                )
                
                Log.d("WorkoutViewModel", "Created workout session: $session")
                workoutSessionRepository.insertSession(session)
                
                // Get old streak for notification check
                val profile = userProfileRepository.getUserProfileById(profileId)
                val oldStreak = profile?.currentStreak ?: 0
                val userName = profile?.name ?: "User"

                // Update streak for the profile
                val newStreak = userProfileRepository.calculateAndUpdateStreak(profileId)
                
                // Show notification if streak started, restarted, or increased
                if (newStreak > oldStreak || (newStreak == 1 && oldStreak != 1)) {
                    NotificationHelper(context).showStreakNotification(userName, newStreak)
                }

                // Check achievement progress
                achievementService.checkStreakAchievements(profileId, newStreak)
                achievementService.checkAchievementProgress(
                    profileId,
                    exercise.name,
                    reps ?: duration ?: 0,
                    if (exercise.type == "rep") "reps" else "seconds"
                )

                // Sync to Health Connect if enabled
                if (profile?.healthSyncEnabled == true) {
                    healthConnectManager.writeWorkoutSession(session, exercise)
                }
                
                Log.d("WorkoutViewModel", "Workout session saved successfully")
                _logSuccess.value = true
                
                if (resetTimer) {
                    reset()
                }
                
                // Reset log success after a short delay so UI can observe again
                kotlinx.coroutines.delay(500)
                _logSuccess.value = false
            } catch (e: Exception) {
                Log.e("WorkoutViewModel", "Failed to save workout session", e)
                _logSuccess.value = false
            }
        }
    }
    
    // Log current workout without resetting timer
    fun logCurrentWorkout(profileId: Long, notes: String? = null) {
        logWorkout(profileId, notes, resetTimer = false)
    }
    
    // Log and reset current workout
    fun logAndResetWorkout(profileId: Long, notes: String? = null) {
        logWorkout(profileId, notes, resetTimer = true)
    }
    
    // Log all active exercises and reset everything
    fun logAllActiveExercises(profileId: Long, notes: String? = null) {
        viewModelScope.launch {
            try {
                Log.d("WorkoutViewModel", "Logging all active exercises for profile: $profileId")
                
                val exercisesToLog = mutableListOf<WorkoutSession>()
                val currentTime = System.currentTimeMillis()
                
                // Log all exercises that have data
                _exerciseRepCounts.value.forEach { (exerciseId, repCount) ->
                    if (repCount > 0) {
                        val exercise = _exercises.value.find { it.id == exerciseId }
                        if (exercise != null) {
                            Log.d("WorkoutViewModel", "Adding exercise: ${exercise.name} with $repCount reps")
                            exercisesToLog.add(
                                WorkoutSession(
                                    profileId = profileId,
                                    exerciseId = exerciseId,
                                    reps = repCount,
                                    durationSeconds = null,
                                    timestamp = currentTime,
                                    notes = notes
                                )
                            )
                        }
                    }
                }
            
                // Log current timed exercise if it has duration
                val currentExercise = _selectedExercise.value
                if (currentExercise?.type == "timed" && _timerSeconds.value > 0) {
                    Log.d("WorkoutViewModel", "Adding timed exercise: ${currentExercise.name} (ID: ${currentExercise.id}) with ${_timerSeconds.value}s duration")
                    
                    // Additional debug for plank exercises
                    if (currentExercise.name.lowercase() == "plank") {
                        Log.d("WorkoutViewModel", "BATCH PLANK LOGGING: timerSeconds=${_timerSeconds.value}, exerciseId=${currentExercise.id}")
                    }
                    
                    exercisesToLog.add(
                        WorkoutSession(
                            profileId = profileId,
                            exerciseId = currentExercise.id,
                            reps = null,
                            durationSeconds = _timerSeconds.value,
                            timestamp = currentTime,
                            notes = notes
                        )
                    )
                } else if (currentExercise?.type == "timed") {
                    Log.d("WorkoutViewModel", "Skipping timed exercise: ${currentExercise.name} - no duration (${_timerSeconds.value}s)")
                    
                    // Additional debug for plank exercises
                    if (currentExercise.name.lowercase() == "plank") {
                        Log.d("WorkoutViewModel", "BATCH PLANK SKIPPED: timerSeconds=${_timerSeconds.value}, exerciseId=${currentExercise.id}")
                    }
                }
                
                Log.d("WorkoutViewModel", "Logging ${exercisesToLog.size} exercises total")
                
                // Insert all sessions
                exercisesToLog.forEach { session ->
                    workoutSessionRepository.insertSession(session)
                }
                
                if (exercisesToLog.isNotEmpty()) {
                    // Get old streak for notification check
                    val profile = userProfileRepository.getUserProfileById(profileId)
                    val oldStreak = profile?.currentStreak ?: 0
                    val userName = profile?.name ?: "User"

                    // Update streak for the profile
                    val newStreak = userProfileRepository.calculateAndUpdateStreak(profileId)
                    
                    // Show notification if streak started, restarted, or increased
                    if (newStreak > oldStreak || (newStreak == 1 && oldStreak != 1)) {
                        NotificationHelper(context).showStreakNotification(userName, newStreak)
                    }

                    // Check streak achievements
                    achievementService.checkStreakAchievements(profileId, newStreak)

                    // Sync to Health Connect if enabled
                    if (profile?.healthSyncEnabled == true) {
                        exercisesToLog.forEach { session ->
                            val exercise = _exercises.value.find { it.id == session.exerciseId }
                            if (exercise != null) {
                                healthConnectManager.writeWorkoutSession(session, exercise)
                            }
                        }
                    }
                    
                    Log.d("WorkoutViewModel", "All exercises logged successfully")
                    _logSuccess.value = true
                    
                    // Reset log success after a short delay
                    kotlinx.coroutines.delay(500)
                    _logSuccess.value = false
                } else {
                    Log.w("WorkoutViewModel", "No exercises to log")
                }
            } catch (e: Exception) {
                Log.e("WorkoutViewModel", "Failed to log all active exercises", e)
                _logSuccess.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        countdownJob?.cancel()
        regenerationJob?.cancel()
    }
}
