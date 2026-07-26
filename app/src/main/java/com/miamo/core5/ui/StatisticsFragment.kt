package com.miamo.core5.ui

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.setPadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.miamo.core5.ui.BaseFragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.google.android.material.card.MaterialCardView
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import com.miamo.core5.service.BackupService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class StatisticsFragment : BaseFragment() {
    private val viewModel: StatisticsViewModel by viewModels()
    private val userProfileViewModel: UserProfileViewModel by viewModels()
    private var backupHelpShown = false

    @Inject
    lateinit var backupService: BackupService
    
    // UI Components
    private lateinit var profileIndicatorCard: com.google.android.material.card.MaterialCardView
    private lateinit var currentProfileName: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_statistics, container, false)
        val statsLayout = view.findViewById<LinearLayout>(R.id.layout_stats)
        
        // Initialize UI components
        profileIndicatorCard = view.findViewById(R.id.profileIndicatorCard)
        currentProfileName = view.findViewById(R.id.currentProfileName)
        
        // Check if views are properly initialized
        checkProfileIndicatorViews()
        
        // Immediately update profile indicator with current active profile
        val initialProfile = userProfileViewModel.activeProfile.value
        if (initialProfile != null) {
            Log.d("StatisticsFragment", "Immediately updating profile indicator for: ${initialProfile.name}")
            updateProfileIndicator(initialProfile)
        }

        // Setup backup/restore buttons
        val buttonBackup = view.findViewById<MaterialButton>(R.id.button_backup)
        val buttonRestore = view.findViewById<MaterialButton>(R.id.button_restore)
        val buttonForceRestore = view.findViewById<MaterialButton>(R.id.button_force_restore)
        val textBackupStatus = view.findViewById<TextView>(R.id.text_backup_status)
        val buttonViewAchievements = view.findViewById<MaterialButton>(R.id.button_view_achievements)

        buttonViewAchievements?.setOnClickListener {
            try {
                findNavController().navigate(R.id.action_statistics_to_achievements)
            } catch (e: Exception) {
                Log.e("StatisticsFragment", "Failed to navigate to achievements", e)
                Snackbar.make(view, "Achievements screen not available", Snackbar.LENGTH_SHORT).show()
            }
        }

        // Check and display backup status
        updateBackupStatus(textBackupStatus)
        
        // Check if force restore button should be visible
        checkForceRestoreVisibility(buttonForceRestore)

        buttonBackup.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    
                    
                    // Log current database state before backup
                    backupService.logCurrentDatabaseState()
                    
                    val result = backupService.createBackup(requireContext())
                    result.fold(
                        onSuccess = { _ ->
                            
                                                         Snackbar.make(
                                 view,
                                 getString(R.string.backup_created_success),
                                 Snackbar.LENGTH_LONG
                             ).show()
                            // Update backup status
                            updateBackupStatus(textBackupStatus)
                            // Also check force restore visibility
                            checkForceRestoreVisibility(buttonForceRestore)
                        },
                        onFailure = { exception ->
                            
                            Snackbar.make(
                                view,
                                "Failed to create backup: ${exception.message}",
                                Snackbar.LENGTH_LONG
                            ).show()
                        }
                    )
                } catch (e: Exception) {
                    
                    Snackbar.make(
                        view,
                        "Error creating backup: ${e.message}",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }

        // Add sample backup button for testing
        val buttonSampleBackup = view.findViewById<MaterialButton>(R.id.button_sample_backup)
        buttonSampleBackup?.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    Log.d("StatisticsFragment", "Creating sample backup...")
                    val result = backupService.createSampleBackup(requireContext())
                    result.fold(
                        onSuccess = { backupPath ->
                            Snackbar.make(
                                view,
                                "Sample backup created successfully! Path: $backupPath",
                                Snackbar.LENGTH_LONG
                            ).show()
                            // Update backup status
                            updateBackupStatus(textBackupStatus)
                            // Also check force restore visibility
                            checkForceRestoreVisibility(buttonForceRestore)
                        },
                        onFailure = { exception ->
                            Snackbar.make(
                                view,
                                "Failed to create sample backup: ${exception.message}",
                                Snackbar.LENGTH_LONG
                            ).show()
                        }
                    )
                } catch (e: Exception) {
                    Snackbar.make(
                        view,
                        "Error creating sample backup: ${e.message}",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }

        // Add test plank data button (temporary for debugging)
        buttonSampleBackup?.text = "Test Plank Data"
        buttonSampleBackup?.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    Log.d("StatisticsFragment", "Creating test plank data...")
                    createTestPlankData()
                    Snackbar.make(
                        view,
                        "Test plank data created! Check statistics.",
                        Snackbar.LENGTH_LONG
                    ).show()
                } catch (e: Exception) {
                    Snackbar.make(
                        view,
                        "Error creating test plank data: ${e.message}",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }

        buttonRestore.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    
                    
                    // Check if BackupService is properly injected
                    
                    
                    // Log current database state before restore
                    
                    try {
                        backupService.logCurrentDatabaseState()
                        
                    } catch (e: Exception) {
                        // Log database logging errors for debugging
                        Log.w("StatisticsFragment", "Failed to log database state: ${e.message}", e)
                    }
                    
                    val latestBackup = backupService.getLatestBackup(requireContext())
                    if (latestBackup != null) {
                        
                        val result = backupService.restoreBackup(requireContext(), latestBackup)
                        result.fold(
                            onSuccess = {
                                
                                
                                // Log database state after restore
                                
                                try {
                                    backupService.logCurrentDatabaseState()
                                    
                                } catch (e: Exception) {
                                    // Log database logging errors for debugging
                                    Log.w("StatisticsFragment", "Failed to log database state after restore: ${e.message}", e)
                                }
                                
                                Snackbar.make(
                                    view,
                                    "Backup restored successfully!",
                                    Snackbar.LENGTH_LONG
                                ).show()
                                
                                // Force reload statistics after restore
                                
                                
                                // Add a small delay to ensure database operations complete
                                kotlinx.coroutines.delay(500)
                                
                                // Get active profile ID and load statistics
                                val activeProfile = userProfileViewModel.activeProfile.value
                                val profileId = activeProfile?.id ?: 0L
                                viewModel.loadStatistics(profileId)
                                
                                // Update backup status
                                updateBackupStatus(textBackupStatus)
                                // Also check force restore visibility
                                checkForceRestoreVisibility(buttonForceRestore)
                            },
                            onFailure = { exception ->
                                
                                Snackbar.make(
                                    view,
                                    "Failed to restore backup: ${exception.message}",
                                    Snackbar.LENGTH_LONG
                                ).show()
                            }
                        )
                    } else {
                        
                        Snackbar.make(
                            view,
                            "No backup found to restore",
                            Snackbar.LENGTH_LONG
                        ).show()
                    }
                } catch (e: Exception) {
                    
                    Snackbar.make(
                        view,
                        "Error restoring backup: ${e.message}",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }

        // Force restore button for reinstallation scenarios
        buttonForceRestore.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    Snackbar.make(
                        view,
                        "Attempting to force restore from backup...",
                        Snackbar.LENGTH_SHORT
                    ).show()
                    
                    val result = backupService.forceRestoreFromLatestBackup(requireContext())
                    result.fold(
                        onSuccess = {
                            Snackbar.make(
                                view,
                                "Backup force restored successfully!",
                                Snackbar.LENGTH_LONG
                            ).show()
                            
                            // Force reload statistics after restore
                            kotlinx.coroutines.delay(500)
                            val activeProfile = userProfileViewModel.activeProfile.value
                            val profileId = activeProfile?.id ?: 0L
                            viewModel.loadStatistics(profileId)
                            
                            // Update backup status
                            updateBackupStatus(textBackupStatus)
                            // Also check force restore visibility
                            checkForceRestoreVisibility(buttonForceRestore)
                        },
                        onFailure = { exception ->
                            Snackbar.make(
                                view,
                                "Force restore failed: ${exception.message}",
                                Snackbar.LENGTH_LONG
                            ).show()
                        }
                    )
                } catch (e: Exception) {
                    Snackbar.make(
                        view,
                        "Error in force restore: ${e.message}",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }

        // Load statistics for the active profile
        val initialActiveProfile = userProfileViewModel.activeProfile.value
        val profileId = initialActiveProfile?.id ?: 0L
        viewModel.loadStatistics(profileId)
        
        // Also refresh statistics when fragment becomes visible
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Get current active profile ID
                val currentProfileId = userProfileViewModel.activeProfile.value?.id ?: 0L
                
                // Refresh profile indicator when fragment becomes visible
                refreshProfileIndicator()
                
                // Refresh statistics every time the fragment becomes visible
                viewModel.refreshStatistics(currentProfileId)
                
                // Also refresh when returning from background
                Log.d("StatisticsFragment", "Fragment became visible, refreshing statistics for profile: $currentProfileId")
                
                // Refresh statistics every 30 seconds while fragment is visible
                while (true) {
                    kotlinx.coroutines.delay(30000) // 30 seconds
                    val periodicProfileId = userProfileViewModel.activeProfile.value?.id ?: 0L
                    Log.d("StatisticsFragment", "Periodic statistics refresh for profile: $periodicProfileId")
                    viewModel.refreshStatistics(periodicProfileId)
                }
            }
        }
        
        // Observe active profile changes and reload statistics
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                Log.d("StatisticsFragment", "Starting to observe active profile changes")
                userProfileViewModel.activeProfile.collectLatest { profile ->
                    if (profile != null) {
                        Log.d("StatisticsFragment", "Active profile changed to: ${profile.name} (ID: ${profile.id}), updating UI and loading statistics")
                        
                        // Update profile indicator immediately
                        updateProfileIndicator(profile)
                        
                        // Clear existing statistics before loading new ones
                        viewModel.clearAllStatistics()
                        
                        // Load new statistics for the new profile
                        viewModel.loadStatistics(profile.id)
                        
                        // Force a UI refresh
                        refreshProfileIndicator()
                        
                        Log.d("StatisticsFragment", "Profile change processing completed for: ${profile.name}")
                    } else {
                        Log.d("StatisticsFragment", "No active profile found in observation, hiding profile indicator and displaying no profile message")
                        hideProfileIndicator()
                        // Display message that no profile exists
                        displayNoProfileMessage(statsLayout)
                    }
                }
            }
        }
        
        // Check if we have an active profile, if not show message
        val currentActiveProfile = userProfileViewModel.activeProfile.value
        if (currentActiveProfile == null) {
            Log.d("StatisticsFragment", "No active profile found, displaying no profile message")
            hideProfileIndicator()
            displayNoProfileMessage(statsLayout)
        } else {
            // Get current active profile ID and load statistics
            val currentProfileId = currentActiveProfile.id
            Log.d("StatisticsFragment", "Active profile found: ${currentActiveProfile.name} (ID: $currentProfileId), loading statistics")
            updateProfileIndicator(currentActiveProfile)
            viewModel.loadStatistics(currentProfileId)
        }
        
        // Observe statistics data
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.userProfileStats.collectLatest { stats ->
                    Log.d("StatisticsFragment", "Received user profile stats: $stats")
                    stats?.let { displayUserProfileStats(it, statsLayout) }
                }
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.workoutSessionStats.collectLatest { stats ->
                    Log.d("StatisticsFragment", "Received workout session stats: $stats")
                    displayWorkoutSessionStats(stats, statsLayout)
                }
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.exerciseStats.collectLatest { stats ->
                    Log.d("StatisticsFragment", "Received exercise stats: $stats")
                    displayExerciseStats(stats, statsLayout)
                }
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.individualExerciseStats.collectLatest { stats ->
                    Log.d("StatisticsFragment", "Received individual exercise stats: ${stats.size} exercises")
                    displayIndividualExerciseStats(stats, statsLayout)
                    
                    // Only refresh profile indicator if we have an active profile
                    val profileForRefresh = userProfileViewModel.activeProfile.value
                    if (profileForRefresh != null) {
                        forceRefreshProfileIndicator()
                    }
                }
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.streakData.collectLatest { streakData ->
                    Log.d("StatisticsFragment", "Received streak data: $streakData")
                    displayStreakData(streakData, statsLayout)
                }
            }
        }
        
        // Observe error messages
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.errorMessage.collectLatest { errorMessage ->
                    errorMessage?.let { error ->
                        Log.e("StatisticsFragment", "Statistics error: $error")
                        Snackbar.make(view, error, Snackbar.LENGTH_LONG).show()
                        viewModel.clearError()
                    }
                }
            }
        }
        
        // Observe loading state
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.isLoading.collectLatest { isLoading ->
                    Log.d("StatisticsFragment", "Loading state: $isLoading")
                    // You can add a progress indicator here if needed
                }
            }
        }
        
        // Create a backup automatically when statistics page is loaded
        // Use async version to avoid lifecycle cancellation issues
        backupService.autoBackupAsync(requireContext())
        
        // Add debug logging for statistics
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Statistics logging simplified
                android.util.Log.d("StatisticsFragment", "Statistics page loaded")
            }
        }
        
        return view
    }

    override fun onResume() {
        super.onResume()
        Log.d("StatisticsFragment", "onResume called, refreshing profile indicator")
        refreshProfileIndicator()
    }

    private fun updateBackupStatus(textView: TextView) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val hasBackup = backupService.hasBackupData(requireContext())
                val latestBackup = if (hasBackup) backupService.getLatestBackup(requireContext()) else null
                
                if (hasBackup && latestBackup != null) {
                    // For MediaStore URIs, we can't easily get the modification time
                    // For file paths, we can try to get it
                    val backupDate = if (latestBackup.startsWith("content://")) {
                        "Available (MediaStore)"
                    } else {
                        try {
                            val file = java.io.File(latestBackup)
                            if (file.exists()) {
                                java.text.SimpleDateFormat("MMM dd, yyyy HH:mm", java.util.Locale.getDefault())
                                    .format(java.util.Date(file.lastModified()))
                            } else {
                                "Available"
                            }
                        } catch (e: Exception) {
                            "Available"
                        }
                    }
                    textView.text = getString(R.string.latest_backup, backupDate)
                } else {
                    textView.text = getString(R.string.no_backup_found)
                    
                    // Show helpful message for users who might have lost data
                    val hasCurrentData = backupService.hasCurrentData()
                    if (!hasCurrentData) {
                        // Show a more helpful message for users with no data
                        textView.text = "No backup found. Create a backup now to protect your data."
                        
                        // Show a one-time dialog with helpful information
                        showBackupHelpDialog()
                    }
                }
            } catch (e: Exception) {
                textView.text = getString(R.string.error_checking_backup)
                
            }
        }
    }
    
    private fun showBackupHelpDialog() {
        // Show this dialog only once per session
        if (!backupHelpShown) {
            backupHelpShown = true
            
            val dialog = androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Backup Your Data")
                .setMessage("No backup data found. To protect your workout history:\n\n" +
                    "• Create regular backups using the 'Create Backup' button\n" +
                    "• Backups are saved to multiple locations for safety\n" +
                    "• Before reinstalling the app, always create a backup first\n\n" +
                    "Would you like to create a backup now?")
                .setPositiveButton("Create Backup") { _, _ ->
                    // Trigger backup creation
                    viewLifecycleOwner.lifecycleScope.launch {
                        try {
                            val result = backupService.createBackup(requireContext())
                            result.fold(
                                onSuccess = { _ ->
                                    Snackbar.make(
                                        requireView(),
                                        "Backup created successfully!",
                                        Snackbar.LENGTH_LONG
                                    ).show()
                                    
                                    // Update backup status
                                    val textBackupStatus = requireView().findViewById<TextView>(R.id.text_backup_status)
                                    updateBackupStatus(textBackupStatus)
                                },
                                onFailure = { exception ->
                                    Snackbar.make(
                                        requireView(),
                                        "Failed to create backup: ${exception.message}",
                                        Snackbar.LENGTH_LONG
                                    ).show()
                                }
                            )
                        } catch (e: Exception) {
                            Snackbar.make(
                                requireView(),
                                "Error creating backup: ${e.message}",
                                Snackbar.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                .setNegativeButton("Later") { _, _ -> }
                .create()
            dialog.show()
        }
    }
    
    private fun checkForceRestoreVisibility(buttonForceRestore: MaterialButton) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val hasBackup = backupService.hasBackupData(requireContext())
                val hasCurrentData = backupService.hasCurrentData()
                
                // Show force restore button when there's backup data but no current data
                // This is typically the case after app reinstallation
                if (hasBackup && !hasCurrentData) {
                    buttonForceRestore.visibility = View.VISIBLE
                    Log.d("StatisticsFragment", "Force restore button made visible - backup available but no current data")
                } else {
                    buttonForceRestore.visibility = View.GONE
                    Log.d("StatisticsFragment", "Force restore button hidden - hasBackup: $hasBackup, hasCurrentData: $hasCurrentData")
                }
            } catch (e: Exception) {
                Log.e("StatisticsFragment", "Error checking force restore visibility", e)
                buttonForceRestore.visibility = View.GONE
            }
        }
    }
    
    private fun displayNoProfileMessage(layout: LinearLayout) {
        try {
            // Clear existing content
            layout.removeAllViews()
            
            // Create a card with message
            val messageCard = createStatsCard(
                "No Profile Found",
                listOf(
                    "Please create a user profile to see your workout statistics.",
                    "Go to the Profile tab to create your first profile."
                )
            )
            layout.addView(messageCard)
            
        } catch (e: Exception) {
            Log.w("StatisticsFragment", "Failed to display no profile message: ${e.message}", e)
        }
    }
    
    private fun updateProfileIndicator(profile: com.miamo.core5.model.UserProfile) {
        try {
            Log.d("StatisticsFragment", "Updating profile indicator for: ${profile.name} (ID: ${profile.id})")
            
            // Ensure we're on the main thread
            if (isAdded && activity != null) {
                profileIndicatorCard.visibility = View.VISIBLE
                currentProfileName.text = profile.name
                Log.d("StatisticsFragment", "Profile indicator updated successfully: ${profile.name}")
            } else {
                Log.w("StatisticsFragment", "Fragment not attached or activity null, cannot update profile indicator")
            }
        } catch (e: Exception) {
            Log.e("StatisticsFragment", "Failed to update profile indicator: ${e.message}", e)
        }
    }
    
    private fun hideProfileIndicator() {
        try {
            profileIndicatorCard.visibility = View.GONE
            Log.d("StatisticsFragment", "Hidden profile indicator")
        } catch (e: Exception) {
            Log.w("StatisticsFragment", "Failed to hide profile indicator: ${e.message}", e)
        }
    }

    private fun refreshProfileIndicator() {
        viewLifecycleOwner.lifecycleScope.launch {
            val profile = userProfileViewModel.activeProfile.value
            if (profile != null) {
                Log.d("StatisticsFragment", "Refreshing profile indicator for: ${profile.name}")
                updateProfileIndicator(profile)
            } else {
                Log.d("StatisticsFragment", "No active profile found, hiding profile indicator")
                hideProfileIndicator()
            }
        }
    }
    
    private fun forceRefreshProfileIndicator() {
        try {
            Log.d("StatisticsFragment", "Force refreshing profile indicator")
            val profile = userProfileViewModel.activeProfile.value
            if (profile != null && isAdded && activity != null) {
                // Update UI immediately on main thread
                profileIndicatorCard.visibility = View.VISIBLE
                currentProfileName.text = profile.name
                Log.d("StatisticsFragment", "Force refreshed profile indicator: ${profile.name}")
            } else {
                Log.d("StatisticsFragment", "Skipping profile indicator refresh - profile: $profile, isAdded: $isAdded, activity: ${activity != null}")
            }
        } catch (e: Exception) {
            Log.e("StatisticsFragment", "Failed to force refresh profile indicator: ${e.message}", e)
        }
    }
    
    private fun checkProfileIndicatorViews() {
        try {
            Log.d("StatisticsFragment", "Checking profile indicator views:")
            Log.d("StatisticsFragment", "profileIndicatorCard initialized: ${::profileIndicatorCard.isInitialized}")
            Log.d("StatisticsFragment", "currentProfileName initialized: ${::currentProfileName.isInitialized}")
            
            if (::profileIndicatorCard.isInitialized && ::currentProfileName.isInitialized) {
                Log.d("StatisticsFragment", "Profile indicator views are properly initialized")
            } else {
                Log.w("StatisticsFragment", "Profile indicator views are NOT properly initialized")
            }
        } catch (e: Exception) {
            Log.e("StatisticsFragment", "Error checking profile indicator views: ${e.message}", e)
        }
    }
    
    private fun displayUserProfileStats(stats: com.miamo.core5.repository.StatisticsRepository.UserProfileStatistics, layout: LinearLayout) {
        try {
            // Clear existing stats cards
            layout.removeAllViews()
            
            // User Profile Stats Card
            val profileCard = createStatsCard(
                "Profile Statistics",
                listOf(
                    "Total Workouts: ${stats.totalWorkouts}",
                    "Current Streak: ${stats.currentStreak}",
                    "Longest Streak: ${stats.longestStreak}",
                    "Total Workout Time: ${formatDuration(stats.totalWorkoutTime, isMilliseconds = true)}"
                )
            )
            layout.addView(profileCard)
            
        } catch (e: Exception) {
            Log.w("StatisticsFragment", "Failed to display user profile stats: ${e.message}", e)
        }
    }
    
    private fun displayWorkoutSessionStats(stats: com.miamo.core5.repository.StatisticsRepository.WorkoutSessionStatistics, layout: LinearLayout) {
        try {
            Log.d("StatisticsFragment", "Displaying workout session stats: $stats")
            
            // Workout Session Stats Card
            val sessionCard = createStatsCard(
                "Workout Sessions",
                listOf(
                    "Total Sessions: ${stats.totalSessions}",
                    "Total Duration: ${formatDuration(stats.totalDuration, isMilliseconds = false)}",
                    "Average Duration: ${formatDuration(stats.averageDuration, isMilliseconds = false)}",
                    "Sessions per Day: ${String.format("%.1f", stats.sessionsPerDay)}",
                    "Most Active Day: ${stats.mostActiveDay}"
                )
            )
            layout.addView(sessionCard)
            
        } catch (e: Exception) {
            Log.w("StatisticsFragment", "Failed to display workout session stats: ${e.message}", e)
        }
    }
    
    private fun displayExerciseStats(stats: com.miamo.core5.repository.StatisticsRepository.ExerciseStatistics, layout: LinearLayout) {
        try {
            // Exercise Stats Card
            val exerciseCard = createStatsCard(
                "Exercise Statistics",
                listOf(
                    "Total Exercises: ${stats.totalExercises}",
                    "Total Sets: ${stats.totalSets}",
                    "Total Reps: ${stats.totalReps}",
                    "Most Used: ${stats.mostUsedExercise}",
                    "Least Used: ${stats.leastUsedExercise}",
                    "Avg Sets/Session: ${String.format("%.1f", stats.averageSetsPerSession)}"
                )
            )
            layout.addView(exerciseCard)
            
        } catch (e: Exception) {
            Log.w("StatisticsFragment", "Failed to display exercise stats: ${e.message}", e)
        }
    }
    
    private fun displayIndividualExerciseStats(stats: List<com.miamo.core5.repository.StatisticsRepository.IndividualExerciseStats>, layout: LinearLayout) {
        try {
            if (stats.isEmpty()) {
                // Show message if no exercises have been done
                val noExercisesCard = createStatsCard(
                    "Exercise Statistics",
                    listOf("No exercises completed yet. Start working out to see your progress!")
                )
                layout.addView(noExercisesCard)
                return
            }
            
            // Create a card for each exercise with detailed statistics
            stats.forEach { exerciseStat ->
                val exerciseCard = createIndividualExerciseCard(exerciseStat)
                layout.addView(exerciseCard)
            }
            
        } catch (e: Exception) {
            Log.w("StatisticsFragment", "Failed to display individual exercise stats: ${e.message}", e)
        }
    }
    
    private fun createIndividualExerciseCard(exerciseStat: com.miamo.core5.repository.StatisticsRepository.IndividualExerciseStats): MaterialCardView {
        val card = MaterialCardView(requireContext())
        card.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 0, 0, 16) }
        card.radius = 16f
        card.cardElevation = 6f
        card.setPadding(24)
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.white))
        
        val cardLayout = LinearLayout(requireContext())
        cardLayout.orientation = LinearLayout.VERTICAL
        
        // Exercise name header with icon
        val headerLayout = LinearLayout(requireContext())
        headerLayout.orientation = LinearLayout.HORIZONTAL
        headerLayout.gravity = android.view.Gravity.CENTER_VERTICAL
        headerLayout.setPadding(0, 0, 0, 16)
        
        // Exercise icon based on type
        val iconView = ImageView(requireContext())
        val iconRes = when (exerciseStat.exerciseName.lowercase()) {
            "push-ups" -> R.drawable.ic_pushup
            "squats" -> R.drawable.ic_squat
            "pull-ups" -> R.drawable.ic_pullup
            "plank" -> R.drawable.ic_plank
            "handstand" -> R.drawable.ic_handstand
            else -> R.drawable.ic_exercise_placeholder
        }
        iconView.setImageResource(iconRes)
        iconView.layoutParams = LinearLayout.LayoutParams(32, 32)
        iconView.setColorFilter(ContextCompat.getColor(requireContext(), R.color.workout_primary))
        
        val titleLayout = LinearLayout(requireContext())
        titleLayout.orientation = LinearLayout.VERTICAL
        titleLayout.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        titleLayout.setPadding(16, 0, 0, 0)
        
        val titleView = TextView(requireContext())
        titleView.text = exerciseStat.exerciseName
        titleView.textSize = 20f
        titleView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Headline6)
        titleView.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
        titleView.setPadding(0, 0, 0, 4)
        
        val typeView = TextView(requireContext())
        typeView.text = if (exerciseStat.exerciseType.lowercase() == "timed") {
            "Timed Exercise"
        } else {
            exerciseStat.exerciseType.replaceFirstChar { it.uppercase() }
        }
        typeView.textSize = 12f
        typeView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Caption)
        typeView.setTextColor(ContextCompat.getColor(requireContext(), R.color.workout_accent))
        typeView.setPadding(0, 0, 0, 0)
        
        titleLayout.addView(titleView)
        titleLayout.addView(typeView)
        
        headerLayout.addView(iconView)
        headerLayout.addView(titleLayout)
        
        // Statistics grid with better visual design
        val statsGrid = LinearLayout(requireContext())
        statsGrid.orientation = LinearLayout.HORIZONTAL
        statsGrid.weightSum = 2f
        statsGrid.setPadding(0, 8, 0, 16)
        
        // Left column - Sessions and Primary metric (Reps for rep exercises, Duration for timed exercises)
        val leftColumn = LinearLayout(requireContext())
        leftColumn.orientation = LinearLayout.VERTICAL
        leftColumn.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        leftColumn.setPadding(0, 0, 16, 0)
        
        val sessionsView = createStatRow("Sessions", "${exerciseStat.totalSessions}", R.color.workout_primary)
        
        // Show appropriate primary metric based on exercise type
        if (exerciseStat.exerciseType.lowercase() == "timed") {
            // For timed exercises (like planks), show total duration prominently
            val totalDurationView = createStatRow("Total Duration", formatDuration(exerciseStat.totalDuration, isMilliseconds = false), R.color.workout_accent)
            leftColumn.addView(sessionsView)
            leftColumn.addView(totalDurationView)
        } else {
            // For rep exercises, show total reps
            val repsView = createStatRow("Total Reps", "${exerciseStat.totalReps}", R.color.workout_accent)
            leftColumn.addView(sessionsView)
            leftColumn.addView(repsView)
        }
        
        // Right column - Duration (for rep exercises) and Average metric
        val rightColumn = LinearLayout(requireContext())
        rightColumn.orientation = LinearLayout.VERTICAL
        rightColumn.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        
        if (exerciseStat.exerciseType.lowercase() == "timed") {
            // For timed exercises, show average duration instead of average reps
            val avgDurationView = createStatRow("Avg Duration", formatDuration(exerciseStat.averageDuration.toLong(), isMilliseconds = false), R.color.text_secondary)
            rightColumn.addView(avgDurationView)
            
            // Add a spacer for consistent layout
            val spacerView = TextView(requireContext())
            spacerView.text = ""
            spacerView.textSize = 14f
            spacerView.setPadding(0, 0, 0, 12)
            rightColumn.addView(spacerView)
        } else {
            // For rep exercises, show duration and average reps as before
            val durationView = createStatRow("Duration", formatDuration(exerciseStat.totalDuration, isMilliseconds = false), R.color.text_secondary)
            val avgRepsView = createStatRow("Avg Reps", String.format("%.1f", exerciseStat.averageReps), R.color.text_secondary)
            rightColumn.addView(durationView)
            rightColumn.addView(avgRepsView)
        }
        
        statsGrid.addView(leftColumn)
        statsGrid.addView(rightColumn)
        
        // Progress indicator
        val progressLayout = LinearLayout(requireContext())
        progressLayout.orientation = LinearLayout.VERTICAL
        progressLayout.setPadding(0, 8, 0, 16)
        
        val progressLabel = TextView(requireContext())
        progressLabel.text = "Progress"
        progressLabel.textSize = 12f
        progressLabel.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Caption)
        progressLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        progressLabel.setPadding(0, 0, 0, 8)
        
        val progressBar = com.google.android.material.progressindicator.LinearProgressIndicator(requireContext())
        progressBar.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        progressBar.progress = if (exerciseStat.totalSessions > 0) 100 else 0
        progressBar.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.workout_primary))
        progressBar.trackColor = ContextCompat.getColor(requireContext(), R.color.surface_light)
        
        progressLayout.addView(progressLabel)
        progressLayout.addView(progressBar)
        
        // Last workout date
        val lastWorkoutView = TextView(requireContext())
        if (exerciseStat.lastWorkoutDate > 0) {
            val date = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                .format(java.util.Date(exerciseStat.lastWorkoutDate))
            lastWorkoutView.text = "Last workout: $date"
        } else {
            lastWorkoutView.text = "No workouts yet"
        }
        lastWorkoutView.textSize = 12f
        lastWorkoutView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Caption)
        lastWorkoutView.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        lastWorkoutView.setPadding(0, 8, 0, 0)
        lastWorkoutView.gravity = android.view.Gravity.CENTER
        
        // Add all views to card
        cardLayout.addView(headerLayout)
        cardLayout.addView(statsGrid)
        cardLayout.addView(progressLayout)
        cardLayout.addView(lastWorkoutView)
        
        card.addView(cardLayout)
        return card
    }
    
    private fun createStatRow(label: String, value: String, colorRes: Int): TextView {
        val textView = TextView(requireContext())
        textView.text = "$label: $value"
        textView.textSize = 14f
        textView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2)
        textView.setTextColor(ContextCompat.getColor(requireContext(), colorRes))
        textView.setPadding(0, 0, 0, 12)
        textView.setTypeface(null, android.graphics.Typeface.BOLD)
        return textView
    }
    
    private fun displayStreakData(streakData: com.miamo.core5.repository.StatisticsRepository.StreakData, layout: LinearLayout) {
        try {
            // Streak Data Card
            val streakCard = createStatsCard(
                "Streak Information",
                listOf(
                    "Current Streak: ${streakData.currentStreak}",
                    "Longest Streak: ${streakData.longestStreak}",
                    "Total Workouts: ${streakData.totalWorkouts}",
                    "Weekly Workouts: ${streakData.weeklyWorkouts}",
                    "On Fire: ${if (streakData.isOnFire) "🔥" else "❄️"}"
                )
            )
            layout.addView(streakCard)
            
        } catch (e: Exception) {
            Log.w("StatisticsFragment", "Failed to display streak data: ${e.message}", e)
        }
    }
    
    private fun createStatsCard(title: String, stats: List<String>): MaterialCardView {
        val card = MaterialCardView(requireContext())
        card.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 0, 0, 24) }
        card.radius = 16f
        card.cardElevation = 4f
        card.setPadding(32)
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.white))
        
        val titleView = TextView(requireContext())
        titleView.text = title
        titleView.textSize = 20f
        titleView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Headline6)
        titleView.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
        titleView.setPadding(0, 0, 0, 16)
        
        val cardLayout = LinearLayout(requireContext())
        cardLayout.orientation = LinearLayout.VERTICAL
        cardLayout.addView(titleView)
        
        stats.forEach { stat ->
            val statView = TextView(requireContext())
            statView.text = stat
            statView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body1)
            statView.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            statView.setPadding(0, 0, 0, 8)
            cardLayout.addView(statView)
        }
        
        card.addView(cardLayout)
        return card
    }
    
    private fun formatDuration(timeValue: Long, isMilliseconds: Boolean = false): String {
        val seconds = if (isMilliseconds) timeValue / 1000 else timeValue
        val minutes = seconds / 60
        val hours = minutes / 60
        
        return when {
            hours > 0 -> "${hours}h ${minutes % 60}m"
            minutes > 0 -> "${minutes}m ${seconds % 60}s"
            else -> "${seconds}s"
        }
    }
    
    private suspend fun createTestPlankData() {
        try {
            Log.d("StatisticsFragment", "Creating test plank data...")
            
            // Get the current active profile
            val activeProfile = userProfileViewModel.activeProfile.value
            if (activeProfile == null) {
                Log.e("StatisticsFragment", "No active profile found")
                return
            }
            
            // Get plank exercise
            val plankExercise = viewModel.getPlankExercise()
            if (plankExercise == null) {
                Log.e("StatisticsFragment", "Plank exercise not found")
                return
            }
            
            Log.d("StatisticsFragment", "Found plank exercise: ID=${plankExercise.id}, name=${plankExercise.name}, type=${plankExercise.type}")
            
            // Create test plank sessions
            val currentTime = System.currentTimeMillis()
            val testSessions = listOf(
                com.miamo.core5.model.WorkoutSession(
                    profileId = activeProfile.id,
                    exerciseId = plankExercise.id,
                    reps = null,
                    durationSeconds = 60, // 1 minute plank
                    timestamp = currentTime - 86400000, // 1 day ago
                    notes = "Test plank session 1"
                ),
                com.miamo.core5.model.WorkoutSession(
                    profileId = activeProfile.id,
                    exerciseId = plankExercise.id,
                    reps = null,
                    durationSeconds = 90, // 1.5 minute plank
                    timestamp = currentTime - 172800000, // 2 days ago
                    notes = "Test plank session 2"
                ),
                com.miamo.core5.model.WorkoutSession(
                    profileId = activeProfile.id,
                    exerciseId = plankExercise.id,
                    reps = null,
                    durationSeconds = 45, // 45 second plank
                    timestamp = currentTime - 259200000, // 3 days ago
                    notes = "Test plank session 3"
                )
            )
            
            // Insert test sessions
            testSessions.forEach { session ->
                viewModel.insertTestSession(session)
                Log.d("StatisticsFragment", "Inserted test plank session: duration=${session.durationSeconds}s")
            }
            
            Log.d("StatisticsFragment", "Created ${testSessions.size} test plank sessions")
            
            // Refresh statistics
            viewModel.loadStatistics(activeProfile.id)
            
        } catch (e: Exception) {
            Log.e("StatisticsFragment", "Error creating test plank data: ${e.message}", e)
        }
    }
}
