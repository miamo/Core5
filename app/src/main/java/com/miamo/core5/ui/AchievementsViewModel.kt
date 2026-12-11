package com.miamo.core5.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.model.Achievement
import com.miamo.core5.model.AchievementCategory
import com.miamo.core5.repository.AchievementRepository
import com.miamo.core5.service.AchievementStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AchievementsViewModel @Inject constructor(
    private val achievementRepository: AchievementRepository,
) : ViewModel() {

    private var loadJob: Job? = null

    private val _achievements = MutableStateFlow<List<Achievement>>(emptyList())
    val achievements: StateFlow<List<Achievement>> = _achievements.asStateFlow()

    private val _achievementStats = MutableStateFlow(AchievementStats(0, 0, 0, emptyMap(), emptyMap()))
    val achievementStats: StateFlow<AchievementStats> = _achievementStats.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun loadAllAchievements(userId: Long) {
        observeAchievements(
            userId = userId,
            achievementsFlow = achievementRepository.getAchievementsForUser(userId),
        )
    }

    fun loadAchievementsByCategory(userId: Long, category: AchievementCategory) {
        observeAchievements(
            userId = userId,
            achievementsFlow = achievementRepository.getAchievementsByCategoryForUser(userId, category),
        )
    }

    private fun observeAchievements(
        userId: Long,
        achievementsFlow: kotlinx.coroutines.flow.Flow<List<Achievement>>,
    ) {
        _isLoading.value = true
        _error.value = null
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            try {
                combine(
                    achievementsFlow,
                    achievementRepository.getAchievementStats(userId),
                ) { achievements, stats ->
                    _achievements.value = achievements
                    _achievementStats.value = stats
                    _isLoading.value = false
                }.collect { }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "Fehler beim Laden der Achievements: ${e.message}"
                _isLoading.value = false
            }
        }
    }
}
