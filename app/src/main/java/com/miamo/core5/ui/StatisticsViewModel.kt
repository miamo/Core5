package com.miamo.core5.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.repository.ExerciseStats
import com.miamo.core5.repository.StatisticsRepository
import com.miamo.core5.model.Achievement
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val statisticsRepository: StatisticsRepository
) : ViewModel() {
    private val _stats = MutableStateFlow<List<ExerciseStats>>(emptyList())
    val stats: StateFlow<List<ExerciseStats>> = _stats

    private val _streak = MutableStateFlow(0)
    val streak: StateFlow<Int> = _streak

    private val _achievements = MutableStateFlow<List<Achievement>>(emptyList())
    val achievements: StateFlow<List<Achievement>> = _achievements

    fun loadStatistics() {
        viewModelScope.launch {
            _stats.value = statisticsRepository.getStatistics()
            _streak.value = statisticsRepository.getWorkoutStreak()
            _achievements.value = statisticsRepository.getAchievements()
        }
    }
}
