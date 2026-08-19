package com.miamo.core5.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.model.*
import com.miamo.core5.repository.AchievementRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import com.miamo.core5.service.AchievementStats
import javax.inject.Inject
import kotlinx.coroutines.flow.combine

@HiltViewModel
class AchievementsViewModel @Inject constructor(
    private val achievementRepository: AchievementRepository
) : ViewModel() {
    
    private val _achievements = MutableStateFlow<List<Achievement>>(emptyList())
    val achievements: StateFlow<List<Achievement>> = _achievements.asStateFlow()
    
    private val _achievementStats = MutableStateFlow(AchievementStats(0, 0, 0, emptyMap<String, Int>(), emptyMap()))
    val achievementStats: StateFlow<AchievementStats> = _achievementStats.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    /**
     * Load all achievements for a user
     */
    fun loadAllAchievements(userId: Long) {
        _isLoading.value = true
        _error.value = null
        
        viewModelScope.launch {
            try {
                val achievementsFlow = achievementRepository.getAchievementsForUser(userId)
                val statsFlow = achievementRepository.getAchievementStats(userId)
                
                combine(achievementsFlow, statsFlow) { achievements, stats ->
                    _achievements.value = achievements
                    _achievementStats.value = stats
                    _isLoading.value = false
                }.collect { }
            } catch (e: Exception) {
                _error.value = "Fehler beim Laden der Achievements: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Load achievements by category for a user
     */
    fun loadAchievementsByCategory(userId: Long, category: AchievementCategory) {
        _isLoading.value = true
        _error.value = null
        
        viewModelScope.launch {
            try {
                achievementRepository.getAchievementsByCategoryForUser(userId, category).collect { achievements ->
                    _achievements.value = achievements
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _error.value = "Fehler beim Laden der Achievements: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Load achievements by type for a user
     */
    fun loadAchievementsByType(userId: Long, type: AchievementType) {
        _isLoading.value = true
        _error.value = null
        
        viewModelScope.launch {
            try {
                achievementRepository.getAchievementsByTypeForUser(userId, type).collect { achievements ->
                    _achievements.value = achievements
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _error.value = "Fehler beim Laden der Achievements: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Load achievements for a specific exercise
     */
    fun loadAchievementsForExercise(userId: Long, exerciseName: String) {
        _isLoading.value = true
        _error.value = null
        
        viewModelScope.launch {
            try {
                achievementRepository.getAchievementsForExerciseForUser(userId, exerciseName).collect { achievements ->
                    _achievements.value = achievements
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _error.value = "Fehler beim Laden der Achievements: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Search achievements by query
     */
    fun searchAchievements(userId: Long, query: String) {
        if (query.isBlank()) {
            loadAllAchievements(userId)
            return
        }
        
        _isLoading.value = true
        _error.value = null
        
        viewModelScope.launch {
            try {
                achievementRepository.searchAchievementsForUser(userId, query).collect { achievements ->
                    _achievements.value = achievements
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _error.value = "Fehler bei der Suche: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Get completed achievements for a user
     */
    fun loadCompletedAchievements(userId: Long) {
        _isLoading.value = true
        _error.value = null
        
        viewModelScope.launch {
            try {
                achievementRepository.getCompletedAchievementsForUser(userId).collect { achievements ->
                    _achievements.value = achievements
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _error.value = "Fehler beim Laden der abgeschlossenen Achievements: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Get incomplete achievements for a user
     */
    fun loadIncompleteAchievements(userId: Long) {
        _isLoading.value = true
        _error.value = null
        
        viewModelScope.launch {
            try {
                achievementRepository.getIncompleteAchievementsForUser(userId).collect { achievements ->
                    _achievements.value = achievements
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _error.value = "Fehler beim Laden der unvollständigen Achievements: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Clear error message
     */
    fun clearError() {
        _error.value = null
    }
    
    /**
     * Refresh achievements data
     */
    fun refresh(userId: Long) {
        loadAllAchievements(userId)
    }
}
