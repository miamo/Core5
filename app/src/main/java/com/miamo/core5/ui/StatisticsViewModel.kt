package com.miamo.core5.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.repository.StatisticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val statisticsRepository: StatisticsRepository
) : ViewModel() {
    
    private val _userProfileStats = MutableStateFlow<StatisticsRepository.UserProfileStatistics?>(null)
    val userProfileStats: StateFlow<StatisticsRepository.UserProfileStatistics?> = _userProfileStats
    
    private val _streakData = MutableStateFlow(StatisticsRepository.StreakData())
    val streakData: StateFlow<StatisticsRepository.StreakData> = _streakData
    
    private val _workoutSessionStats = MutableStateFlow(StatisticsRepository.WorkoutSessionStatistics())
    val workoutSessionStats: StateFlow<StatisticsRepository.WorkoutSessionStatistics> = _workoutSessionStats
    
    private val _exerciseStats = MutableStateFlow(StatisticsRepository.ExerciseStatistics())
    val exerciseStats: StateFlow<StatisticsRepository.ExerciseStatistics> = _exerciseStats
    
    private val _individualExerciseStats = MutableStateFlow<List<StatisticsRepository.IndividualExerciseStats>>(emptyList())
    val individualExerciseStats: StateFlow<List<StatisticsRepository.IndividualExerciseStats>> = _individualExerciseStats
    
    private val _workoutDays = MutableStateFlow<List<String>>(emptyList())
    val workoutDays: StateFlow<List<String>> = _workoutDays
    
    private val _progressData = MutableStateFlow<StatisticsRepository.ProgressData?>(null)
    val progressData: StateFlow<StatisticsRepository.ProgressData?> = _progressData
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage
    
    fun loadStatistics(profileId: Long) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null
                
                Log.d("StatisticsViewModel", "Loading statistics for profile ID: $profileId")
                
                // Clear existing data first to avoid showing stale data
                clearStatistics()
                
                // Load all statistics in parallel
                val userProfileStats = statisticsRepository.getUserProfileStatistics(profileId)
                val streakData = statisticsRepository.getProfileStreakData(profileId)
                val workoutSessionStats = statisticsRepository.getWorkoutSessionStatistics(profileId)
                val exerciseStats = statisticsRepository.getExerciseStatistics(profileId)
                val individualExerciseStats = statisticsRepository.getIndividualExerciseStatistics(profileId)
                val workoutDays = statisticsRepository.getWorkoutDays(profileId)
                
                Log.d("StatisticsViewModel", "Statistics loaded: profile=$userProfileStats, streak=$streakData, workout=$workoutSessionStats, exercise=$exerciseStats, individual=${individualExerciseStats.size}, days=${workoutDays.size}")
                
                _userProfileStats.value = userProfileStats
                _streakData.value = streakData
                _workoutSessionStats.value = workoutSessionStats
                _exerciseStats.value = exerciseStats
                _individualExerciseStats.value = individualExerciseStats
                _workoutDays.value = workoutDays
                
            } catch (e: Exception) {
                Log.e("StatisticsViewModel", "Failed to load statistics", e)
                _errorMessage.value = "Failed to load statistics: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    // Clear all statistics data
    private fun clearStatistics() {
        _userProfileStats.value = null
        _streakData.value = StatisticsRepository.StreakData()
        _workoutSessionStats.value = StatisticsRepository.WorkoutSessionStatistics()
        _exerciseStats.value = StatisticsRepository.ExerciseStatistics()
        _individualExerciseStats.value = emptyList()
        _progressData.value = null
        
        Log.d("StatisticsViewModel", "Cleared all statistics data")
    }
    
    // Public method to clear statistics (useful for profile switching)
    fun clearAllStatistics() {
        clearStatistics()
        Log.d("StatisticsViewModel", "Public clear statistics called")
    }
    
    // Check if statistics are loaded for a specific profile
    fun isStatisticsLoadedForProfile(profileId: Long): Boolean {
        val hasStats = _userProfileStats.value != null && _individualExerciseStats.value.isNotEmpty()
        Log.d("StatisticsViewModel", "Statistics loaded for profile $profileId: $hasStats")
        return hasStats
    }
    
    fun loadProgressData(profileId: Long, metric: String, days: Int = 30) {
        viewModelScope.launch {
            try {
                _errorMessage.value = null
                val progressData = statisticsRepository.getProgressData(profileId, metric, days)
                _progressData.value = progressData
            } catch (e: Exception) {
                _errorMessage.value = "Failed to load progress data: ${e.message}"
            }
        }
    }
    
    fun clearError() {
        _errorMessage.value = null
    }
    
    fun refreshStatistics(profileId: Long) {
        loadStatistics(profileId)
    }
    
    // Helper functions for testing (temporary)
    suspend fun getPlankExercise(): com.miamo.core5.model.Exercise? {
        return try {
            // Get all exercises and find plank
            val exercises = statisticsRepository.getAllExercises()
            exercises.find { it.name.lowercase() == "plank" }
        } catch (e: Exception) {
            Log.e("StatisticsViewModel", "Failed to get plank exercise: ${e.message}", e)
            null
        }
    }
    
    suspend fun insertTestSession(session: com.miamo.core5.model.WorkoutSession) {
        try {
            statisticsRepository.insertTestSession(session)
        } catch (e: Exception) {
            Log.e("StatisticsViewModel", "Failed to insert test session: ${e.message}", e)
        }
    }
}
