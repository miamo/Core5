package com.miamo.core5.ui

import android.os.Bundle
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
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.google.android.material.card.MaterialCardView
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import com.miamo.core5.service.BackupService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class StatisticsFragment : Fragment() {
    private val viewModel: StatisticsViewModel by viewModels()

    @Inject
    lateinit var backupService: BackupService

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_statistics, container, false)
        val statsLayout = view.findViewById<LinearLayout>(R.id.layout_stats)
        val achievementsLayout = view.findViewById<LinearLayout>(R.id.layout_achievements)

        // Setup backup/restore buttons
        val buttonBackup = view.findViewById<MaterialButton>(R.id.button_backup)
        val buttonRestore = view.findViewById<MaterialButton>(R.id.button_restore)
        val textBackupStatus = view.findViewById<TextView>(R.id.text_backup_status)

        // Check and display backup status
        updateBackupStatus(textBackupStatus)

        buttonBackup.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    android.util.Log.d("StatisticsFragment", "Manual backup requested")
                    
                    // Log current database state before backup
                    backupService.logCurrentDatabaseState()
                    
                    val result = backupService.createBackup(requireContext())
                    result.fold(
                        onSuccess = { backupPath ->
                            android.util.Log.d("StatisticsFragment", "Manual backup created: $backupPath")
                            Snackbar.make(
                                view,
                                "Backup created successfully!",
                                Snackbar.LENGTH_LONG
                            ).show()
                            // Update backup status
                            updateBackupStatus(textBackupStatus)
                        },
                        onFailure = { exception ->
                            android.util.Log.e("StatisticsFragment", "Manual backup failed: ${exception.message}")
                            Snackbar.make(
                                view,
                                "Failed to create backup: ${exception.message}",
                                Snackbar.LENGTH_LONG
                            ).show()
                        }
                    )
                } catch (e: Exception) {
                    android.util.Log.e("StatisticsFragment", "Manual backup error: ${e.message}")
                    Snackbar.make(
                        view,
                        "Error creating backup: ${e.message}",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }

        buttonRestore.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    android.util.Log.d("StatisticsFragment", "Manual restore requested")
                    
                    // Check if BackupService is properly injected
                    android.util.Log.d("StatisticsFragment", "BackupService injected: ${::backupService.isInitialized}")
                    
                    // Log current database state before restore
                    android.util.Log.d("StatisticsFragment", "About to log database state before restore")
                    try {
                        backupService.logCurrentDatabaseState()
                        android.util.Log.d("StatisticsFragment", "Successfully called logCurrentDatabaseState")
                    } catch (e: Exception) {
                        android.util.Log.e("StatisticsFragment", "Error calling logCurrentDatabaseState: ${e.message}")
                    }
                    
                    val latestBackup = backupService.getLatestBackup(requireContext())
                    if (latestBackup != null) {
                        android.util.Log.d("StatisticsFragment", "Found backup: $latestBackup")
                        val result = backupService.restoreBackup(requireContext(), latestBackup)
                        result.fold(
                            onSuccess = {
                                android.util.Log.d("StatisticsFragment", "Restore completed successfully")
                                
                                // Log database state after restore
                                android.util.Log.d("StatisticsFragment", "About to log database state after restore")
                                try {
                                    backupService.logCurrentDatabaseState()
                                    android.util.Log.d("StatisticsFragment", "Successfully called logCurrentDatabaseState after restore")
                                } catch (e: Exception) {
                                    android.util.Log.e("StatisticsFragment", "Error calling logCurrentDatabaseState after restore: ${e.message}")
                                }
                                
                                Snackbar.make(
                                    view,
                                    "Backup restored successfully!",
                                    Snackbar.LENGTH_LONG
                                ).show()
                                
                                // Force reload statistics after restore
                                android.util.Log.d("StatisticsFragment", "Reloading statistics...")
                                
                                // Add a small delay to ensure database operations complete
                                kotlinx.coroutines.delay(500)
                                
                                viewModel.loadStatistics()
                                
                                // Update backup status
                                updateBackupStatus(textBackupStatus)
                            },
                            onFailure = { exception ->
                                android.util.Log.e("StatisticsFragment", "Restore failed: ${exception.message}")
                                Snackbar.make(
                                    view,
                                    "Failed to restore backup: ${exception.message}",
                                    Snackbar.LENGTH_LONG
                                ).show()
                            }
                        )
                    } else {
                        android.util.Log.d("StatisticsFragment", "No backup found")
                        Snackbar.make(
                            view,
                            "No backup found to restore",
                            Snackbar.LENGTH_LONG
                        ).show()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("StatisticsFragment", "Restore error: ${e.message}")
                    Snackbar.make(
                        view,
                        "Error restoring backup: ${e.message}",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }

        // Stats cards
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.stats.collectLatest { statsList ->
                    statsLayout.removeAllViews()
                    statsList.forEach { stat ->
                        val card = MaterialCardView(requireContext())
                        card.layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { setMargins(0, 0, 0, 24) }
                        card.radius = 16f
                        card.cardElevation = 4f
                        card.setPadding(32)

                        val title = TextView(requireContext())
                        title.text = stat.exercise.name
                        title.textSize = 20f
                        title.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Headline6)

                        // Removed description from statistics page

                        val total = TextView(requireContext())
                        total.text = when {
                            stat.exercise.type == "rep" -> "Total reps: ${stat.totalReps}"
                            stat.exercise.type == "timed" -> "Total time: ${stat.totalTime} sec"
                            else -> ""
                        }
                        total.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body1)

                        val record = TextView(requireContext())
                        record.text = when {
                            stat.exercise.type == "rep" -> "Personal best: ${stat.maxReps} reps"
                            stat.exercise.type == "timed" -> "Personal best: ${stat.maxTime} sec"
                            else -> ""
                        }
                        record.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body1)

                        val cardLayout = LinearLayout(requireContext())
                        cardLayout.orientation = LinearLayout.VERTICAL
                        cardLayout.addView(title)
                        cardLayout.addView(total)
                        cardLayout.addView(record)
                        card.addView(cardLayout)
                        statsLayout.addView(card)
                    }
                }
            }
        }
        // Achievements cards
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.achievements.collectLatest { achievements ->
                    achievementsLayout.removeAllViews()
                    achievements.forEach { achievement ->
                        val card = MaterialCardView(requireContext())
                        card.layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { setMargins(0, 0, 0, 24) }
                        card.radius = 16f
                        card.cardElevation = 4f
                        card.setPadding(32)
                        card.strokeWidth = if (achievement.isEarned) 6 else 0
                        card.strokeColor = if (achievement.isEarned)
                            ContextCompat.getColor(requireContext(), com.google.android.material.R.color.design_default_color_secondary)
                        else 0

                        val icon = ImageView(requireContext())
                        val iconRes = when (achievement.iconResName) {
                            "ic_achievement_first_workout" -> R.drawable.ic_achievement_first_workout
                            "ic_achievement_streak_7" -> R.drawable.ic_achievement_streak_7
                            "ic_achievement_streak_30" -> R.drawable.ic_achievement_streak_30
                            "ic_achievement_pushups_100" -> R.drawable.ic_achievement_pushups_100
                            "ic_achievement_plank_10" -> R.drawable.ic_achievement_plank_10
                            "ic_achievement_pushups_50_in_one" -> R.drawable.ic_achievement_pushups_50_in_one
                            "ic_achievement_full_workout" -> R.drawable.ic_achievement_full_workout
                            "ic_achievement_weekly_streak" -> R.drawable.ic_achievement_weekly_streak
                            "ic_achievement_plank_30s" -> R.drawable.ic_achievement_plank_30s
                            "ic_achievement_plank_1min" -> R.drawable.ic_achievement_plank_1min
                            "ic_achievement_plank_3min" -> R.drawable.ic_achievement_plank_3min
                            "ic_achievement_pushup_first" -> R.drawable.ic_achievement_pushup_first
                            "ic_achievement_pushup_10" -> R.drawable.ic_achievement_pushup_10
                            "ic_achievement_pullup_first" -> R.drawable.ic_achievement_pullup_first
                            "ic_achievement_pullup_5" -> R.drawable.ic_achievement_pullup_5
                            "ic_achievement_squat_20" -> R.drawable.ic_achievement_squat_20
                            "ic_achievement_squat_50" -> R.drawable.ic_achievement_squat_50
                            "ic_achievement_handstand_10s" -> R.drawable.ic_achievement_handstand_10s
                            "ic_achievement_handstand_30s" -> R.drawable.ic_achievement_handstand_30s
                            "ic_achievement_personal_record" -> R.drawable.ic_achievement_personal_record
                            else -> R.drawable.ic_achievement_first_workout
                        }
                        icon.setImageResource(iconRes)
                        icon.layoutParams = LinearLayout.LayoutParams(96, 96)
                        icon.alpha = if (achievement.isEarned) 1.0f else 0.3f

                        val title = TextView(requireContext())
                        title.text = achievement.name
                        title.textSize = 18f
                        title.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Headline6)
                        title.alpha = if (achievement.isEarned) 1.0f else 0.5f

                        val desc = TextView(requireContext())
                        desc.text = achievement.description
                        desc.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2)
                        desc.alpha = if (achievement.isEarned) 1.0f else 0.5f

                        val cardLayout = LinearLayout(requireContext())
                        cardLayout.orientation = LinearLayout.VERTICAL
                        cardLayout.addView(icon)
                        cardLayout.addView(title)
                        cardLayout.addView(desc)
                        card.addView(cardLayout)
                        achievementsLayout.addView(card)
                    }
                }
            }
        }
        viewModel.loadStatistics()
        
        // Create a backup automatically when statistics page is loaded
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = backupService.autoBackup(requireContext())
                result.fold(
                    onSuccess = { backupPath ->
                        android.util.Log.d("StatisticsFragment", "Auto backup created: $backupPath")
                    },
                    onFailure = { exception ->
                        android.util.Log.e("StatisticsFragment", "Auto backup failed: ${exception.message}")
                    }
                )
            } catch (e: Exception) {
                android.util.Log.e("StatisticsFragment", "Auto backup error: ${e.message}")
            }
        }
        
        // Add debug logging for statistics
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.stats.collectLatest { statsList ->
                    android.util.Log.d("StatisticsFragment", "Statistics updated: ${statsList.size} exercises")
                    statsList.forEach { stat ->
                        android.util.Log.d("StatisticsFragment", "  - ${stat.exercise.name}: totalReps=${stat.totalReps}, totalTime=${stat.totalTime}, maxReps=${stat.maxReps}, maxTime=${stat.maxTime}")
                    }
                }
            }
        }
        
        return view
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
                    textView.text = "Latest backup: $backupDate"
                } else {
                    textView.text = "No backup found"
                }
            } catch (e: Exception) {
                textView.text = "Error checking backup status"
                android.util.Log.e("StatisticsFragment", "Error checking backup status: ${e.message}")
            }
        }
    }
}
