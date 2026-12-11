package com.miamo.core5.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.repository.StatisticsRepository
import com.miamo.core5.service.BackupService
import com.miamo.core5.util.OverloadSuggestion
import com.miamo.core5.util.PersonalRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val statisticsRepository: StatisticsRepository,
    private val backupService: BackupService,
    @param:ApplicationContext private val context: Context,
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

    private val _personalRecords = MutableStateFlow<List<PersonalRecord>>(emptyList())
    val personalRecords: StateFlow<List<PersonalRecord>> = _personalRecords

    private val _overloadSuggestions = MutableStateFlow<List<OverloadSuggestion>>(emptyList())
    val overloadSuggestions: StateFlow<List<OverloadSuggestion>> = _overloadSuggestions

    private val _backupStatus = MutableStateFlow("Bereit")
    val backupStatus: StateFlow<String> = _backupStatus

    private val _isForceRestoreVisible = MutableStateFlow(false)
    val isForceRestoreVisible: StateFlow<Boolean> = _isForceRestoreVisible

    init {
        refreshBackupState()
    }

    fun refreshBackupState() {
        viewModelScope.launch {
            val hasBackup = withContext(Dispatchers.IO) { backupService.hasBackupData(context) }
            _isForceRestoreVisible.value = hasBackup
            _backupStatus.value = if (hasBackup) "Backup verfügbar" else "Kein Backup vorhanden"
        }
    }

    fun createBackup() {
        viewModelScope.launch {
            _backupStatus.value = "Erstelle Backup..."
            val result = withContext(Dispatchers.IO) { backupService.createBackup(context) }
            result.fold(
                onSuccess = {
                    _backupStatus.value = "Backup erfolgreich erstellt"
                    _isForceRestoreVisible.value = true
                },
                onFailure = { e ->
                    _backupStatus.value = "Backup fehlgeschlagen: ${e.message}"
                },
            )
        }
    }

    fun restoreBackup(profileId: Long?, onRestored: () -> Unit = {}) {
        viewModelScope.launch {
            _backupStatus.value = "Stelle Backup wieder her..."
            val result = withContext(Dispatchers.IO) {
                val latest = backupService.getLatestBackup(context)
                if (latest != null) {
                    backupService.restoreBackup(context, latest)
                } else {
                    Result.failure(Exception("Kein Backup gefunden"))
                }
            }
            result.fold(
                onSuccess = {
                    _backupStatus.value = "Backup erfolgreich wiederhergestellt"
                    profileId?.let { loadStatistics(it) }
                    onRestored()
                },
                onFailure = { e ->
                    _backupStatus.value = "Wiederherstellung fehlgeschlagen: ${e.message}"
                },
            )
        }
    }

    fun forceRestore(profileId: Long?, onRestored: () -> Unit = {}) {
        viewModelScope.launch {
            _backupStatus.value = "Erzwinge Wiederherstellung..."
            val result = withContext(Dispatchers.IO) {
                backupService.forceRestoreFromLatestBackup(context)
            }
            result.fold(
                onSuccess = {
                    _backupStatus.value = "Force-Restore erfolgreich"
                    profileId?.let { loadStatistics(it) }
                    onRestored()
                },
                onFailure = { e ->
                    _backupStatus.value = "Force-Restore fehlgeschlagen: ${e.message}"
                },
            )
        }
    }

    fun createSampleBackup() {
        viewModelScope.launch {
            _backupStatus.value = "Erstelle Beispiel-Backup..."
            val result = withContext(Dispatchers.IO) {
                backupService.createSampleBackup(context)
            }
            result.fold(
                onSuccess = {
                    _backupStatus.value = "Beispiel-Backup erstellt"
                    _isForceRestoreVisible.value = true
                },
                onFailure = { e ->
                    _backupStatus.value = "Fehler: ${e.message}"
                },
            )
        }
    }

    fun loadStatistics(profileId: Long) {
        viewModelScope.launch {
            try {
                clearStatistics()

                coroutineScope {
                    val profileDeferred = async { statisticsRepository.getUserProfileStatistics(profileId) }
                    val streakDeferred = async { statisticsRepository.getProfileStreakData(profileId) }
                    val sessionDeferred = async { statisticsRepository.getWorkoutSessionStatistics(profileId) }
                    val exerciseDeferred = async { statisticsRepository.getExerciseStatistics(profileId) }
                    val individualDeferred = async { statisticsRepository.getIndividualExerciseStatistics(profileId) }
                    val daysDeferred = async { statisticsRepository.getWorkoutDays(profileId) }
                    val prsDeferred = async { statisticsRepository.getPersonalRecords(profileId) }
                    val overloadDeferred = async { statisticsRepository.getOverloadSuggestions(profileId) }

                    _userProfileStats.value = profileDeferred.await()
                    _streakData.value = streakDeferred.await()
                    _workoutSessionStats.value = sessionDeferred.await()
                    _exerciseStats.value = exerciseDeferred.await()
                    _individualExerciseStats.value = individualDeferred.await()
                    _workoutDays.value = daysDeferred.await()
                    _personalRecords.value = prsDeferred.await()
                    _overloadSuggestions.value = overloadDeferred.await()
                }
            } catch (e: Exception) {
                Log.e("StatisticsViewModel", "Failed to load statistics", e)
            }
        }
    }

    private fun clearStatistics() {
        _userProfileStats.value = null
        _streakData.value = StatisticsRepository.StreakData()
        _workoutSessionStats.value = StatisticsRepository.WorkoutSessionStatistics()
        _exerciseStats.value = StatisticsRepository.ExerciseStatistics()
        _individualExerciseStats.value = emptyList()
        _workoutDays.value = emptyList()
        _personalRecords.value = emptyList()
        _overloadSuggestions.value = emptyList()
    }
}
