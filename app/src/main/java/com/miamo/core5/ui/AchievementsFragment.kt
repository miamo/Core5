package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.model.Achievement
import com.miamo.core5.model.AchievementCategory
import com.miamo.core5.service.AchievementService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@AndroidEntryPoint
class AchievementsFragment : BaseFragment() {
    
    private val viewModel: AchievementsViewModel by viewModels()
    private val userProfileViewModel: UserProfileViewModel by activityViewModels()
    
    @Inject
    lateinit var achievementService: AchievementService
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val achievements by viewModel.achievements.collectAsState()
                val stats by viewModel.achievementStats.collectAsState()
                val isLoading by viewModel.isLoading.collectAsState()
                val error by viewModel.error.collectAsState()

                AchievementsScreen(
                    achievements = achievements,
                    stats = stats,
                    isLoading = isLoading,
                    error = error,
                    onBackClick = { findNavController().navigateUp() },
                    onCategorySelected = { category ->
                        loadAchievements(category)
                    },
                    onAchievementClick = { achievement ->
                        showAchievementDetails(achievement)
                    }
                )
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Observe active profile and load achievements
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                userProfileViewModel.activeProfile.collect { profile ->
                    if (profile != null) {
                        loadAchievements(null)
                    }
                }
            }
        }
    }
    
    private fun loadAchievements(category: AchievementCategory?) {
        val userId = userProfileViewModel.activeProfile.value?.id ?: return
        if (category != null) {
            viewModel.loadAchievementsByCategory(userId, category)
        } else {
            viewModel.loadAllAchievements(userId)
        }
    }
    
    private fun showAchievementDetails(achievement: Achievement) {
        val message = buildString {
            appendLine(achievement.name)
            appendLine(achievement.description)
            appendLine()
            appendLine("Kategorie: ${getCategoryDisplayName(achievement.category)}")
            appendLine("Level: ${achievement.level.displayName}")
            appendLine("Punkte: ${achievement.points}")
            appendLine("Ziel: ${achievement.targetValue} ${achievement.unit}")
            
            if (achievement.isCompleted) {
                appendLine()
                appendLine("✅ Abgeschlossen!")
                achievement.completedAt?.let { date ->
                    appendLine("Abgeschlossen am: ${formatDate(date)}")
                }
            } else {
                appendLine()
                appendLine("Fortschritt: ${achievement.progress}/${achievement.targetValue} ${achievement.unit}")
            }
        }
        
        Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show()
    }
    
    private fun getCategoryDisplayName(category: AchievementCategory): String {
        return when (category) {
            AchievementCategory.MILESTONE -> "Meilensteine"
            AchievementCategory.STREAK -> "Streaks"
            AchievementCategory.CHALLENGE -> "Herausforderungen"
            AchievementCategory.LEVEL -> "Level"
            AchievementCategory.SOCIAL -> "Sozial"
        }
    }
    
    private fun formatDate(date: Date): String {
        return java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.GERMAN).format(date)
    }
}
