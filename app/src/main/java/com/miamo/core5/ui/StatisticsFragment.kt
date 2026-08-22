package com.miamo.core5.ui

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import com.miamo.core5.service.BackupService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class StatisticsFragment : BaseFragment() {
    private val viewModel: StatisticsViewModel by viewModels()
    private val userProfileViewModel: UserProfileViewModel by viewModels()
    private var backupHelpShown = false

    @Inject
    lateinit var backupService: BackupService
    
    private val backupStatus = MutableStateFlow("Checking backup status...")
    private val isForceRestoreVisible = MutableStateFlow(false)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val activeProfile by userProfileViewModel.activeProfile.collectAsState()
                val userProfileStats by viewModel.userProfileStats.collectAsState()
                val workoutSessionStats by viewModel.workoutSessionStats.collectAsState()
                val exerciseStats by viewModel.exerciseStats.collectAsState()
                val individualExerciseStats by viewModel.individualExerciseStats.collectAsState()
                val workoutDays by viewModel.workoutDays.collectAsState()
                val streakData by viewModel.streakData.collectAsState()
                val status by backupStatus.collectAsState()
                val forceVisible by isForceRestoreVisible.collectAsState()

                StatisticsScreen(
                    activeProfile = activeProfile,
                    userProfileStats = userProfileStats,
                    workoutSessionStats = workoutSessionStats,
                    exerciseStats = exerciseStats,
                    individualExerciseStats = individualExerciseStats,
                    workoutDays = workoutDays,
                    streakData = streakData,
                    backupStatus = status,
                    isForceRestoreVisible = forceVisible,
                    onViewAchievements = { findNavController().navigate(R.id.action_statistics_to_achievements) },
                    onCreateBackup = { createBackup() },
                    onRestoreBackup = { restoreBackup() },
                    onForceRestore = { forceRestore() },
                    onCreateSampleBackup = { createSampleBackup() }
                )
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        updateBackupStatus()
        checkForceRestoreVisibility()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                userProfileViewModel.activeProfile.collect { profile ->
                    profile?.let { viewModel.loadStatistics(it.id) }
                }
            }
        }
        
        backupService.autoBackupAsync(requireContext())
    }

    private fun updateBackupStatus() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val hasBackup = backupService.hasBackupData(requireContext())
                val latestBackup = if (hasBackup) backupService.getLatestBackup(requireContext()) else null
                
                if (hasBackup && latestBackup != null) {
                    val backupDate = if (latestBackup.startsWith("content://")) {
                        "Available (MediaStore)"
                    } else {
                        val file = java.io.File(latestBackup)
                        if (file.exists()) {
                            java.text.SimpleDateFormat("MMM dd, yyyy HH:mm", java.util.Locale.getDefault())
                                .format(java.util.Date(file.lastModified()))
                        } else "Available"
                    }
                    backupStatus.value = "Latest backup: $backupDate"
                } else {
                    backupStatus.value = "No backup found"
                }
            } catch (e: Exception) {
                backupStatus.value = "Error checking backup"
            }
        }
    }
    
    private fun checkForceRestoreVisibility() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val hasBackup = backupService.hasBackupData(requireContext())
                val hasCurrentData = backupService.hasCurrentData()
                isForceRestoreVisible.value = hasBackup && !hasCurrentData
            } catch (e: Exception) {
                isForceRestoreVisible.value = false
            }
        }
    }

    private fun createBackup() {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = backupService.createBackup(requireContext())
            result.fold(
                onSuccess = { 
                    Snackbar.make(requireView(), R.string.backup_created_success, Snackbar.LENGTH_LONG).show()
                    updateBackupStatus()
                },
                onFailure = { e -> Snackbar.make(requireView(), "Backup failed: ${e.message}", Snackbar.LENGTH_LONG).show() }
            )
        }
    }

    private fun restoreBackup() {
        viewLifecycleOwner.lifecycleScope.launch {
            val latestBackup = backupService.getLatestBackup(requireContext())
            if (latestBackup != null) {
                val result = backupService.restoreBackup(requireContext(), latestBackup)
                result.fold(
                    onSuccess = {
                        Snackbar.make(requireView(), "Restored successfully!", Snackbar.LENGTH_LONG).show()
                        userProfileViewModel.activeProfile.value?.let { viewModel.loadStatistics(it.id) }
                    },
                    onFailure = { e -> Snackbar.make(requireView(), "Restore failed: ${e.message}", Snackbar.LENGTH_LONG).show() }
                )
            }
        }
    }

    private fun forceRestore() {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = backupService.forceRestoreFromLatestBackup(requireContext())
            result.fold(
                onSuccess = {
                    Snackbar.make(requireView(), "Force restored successfully!", Snackbar.LENGTH_LONG).show()
                    userProfileViewModel.activeProfile.value?.let { viewModel.loadStatistics(it.id) }
                },
                onFailure = { e -> Snackbar.make(requireView(), "Force restore failed: ${e.message}", Snackbar.LENGTH_LONG).show() }
            )
        }
    }

    private fun createSampleBackup() {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = backupService.createSampleBackup(requireContext())
            result.fold(
                onSuccess = { Snackbar.make(requireView(), "Sample backup created!", Snackbar.LENGTH_LONG).show() },
                onFailure = { e -> Snackbar.make(requireView(), "Failed: ${e.message}", Snackbar.LENGTH_LONG).show() }
            )
        }
    }
}
