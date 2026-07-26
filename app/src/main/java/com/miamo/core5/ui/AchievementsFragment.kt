package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.snackbar.Snackbar
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.miamo.core5.R
import com.miamo.core5.model.*
import com.miamo.core5.service.AchievementService
import com.miamo.core5.service.AchievementStats
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

@AndroidEntryPoint
class AchievementsFragment : BaseFragment() {
    
    private val viewModel: AchievementsViewModel by viewModels()
    
    @Inject
    lateinit var achievementService: AchievementService
    
    private lateinit var achievementsRecyclerView: RecyclerView
    private lateinit var categoryChipGroup: ChipGroup
    private lateinit var statsCard: MaterialCardView
    private lateinit var totalPointsText: TextView
    private lateinit var completedCountText: TextView
    private lateinit var totalCountText: TextView
    private lateinit var progressIndicator: LinearProgressIndicator
    
    private var selectedCategory: AchievementCategory? = null
    private var achievementsAdapter: AchievementsAdapter? = null
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_achievements, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initializeViews(view)
        setupCategoryChips()
        setupRecyclerView()
        observeViewModel()
        loadAchievements()
    }
    
    private fun initializeViews(view: View) {
        achievementsRecyclerView = view.findViewById(R.id.recycler_achievements)
        categoryChipGroup = view.findViewById(R.id.chip_group_categories)
        statsCard = view.findViewById(R.id.card_stats)
        totalPointsText = view.findViewById(R.id.text_total_points)
        completedCountText = view.findViewById(R.id.text_completed_count)
        totalCountText = view.findViewById(R.id.text_total_count)
        progressIndicator = view.findViewById(R.id.progress_achievements)

        // Set up back button
        view.findViewById<MaterialButton>(R.id.button_back).setOnClickListener {
            findNavController().navigateUp()
        }
    }
    
    private fun setupCategoryChips() {
        // Add "All" chip
        val allChip = Chip(requireContext()).apply {
            text = "Alle"
            isCheckable = true
            isChecked = true
            setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    selectedCategory = null
                    loadAchievements()
                }
            }
        }
        categoryChipGroup.addView(allChip)
        
        // Add category chips
        AchievementCategory.values().forEach { category ->
            val chip = Chip(requireContext()).apply {
                text = getCategoryDisplayName(category)
                isCheckable = true
                setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        selectedCategory = category
                        loadAchievements()
                    }
                }
            }
            categoryChipGroup.addView(chip)
        }
    }
    
    private fun setupRecyclerView() {
        achievementsAdapter = AchievementsAdapter(
            onAchievementClick = { achievement ->
                showAchievementDetails(achievement)
            }
        )
        
        achievementsRecyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = achievementsAdapter
        }
    }
    
    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.achievements.collectLatest { achievements ->
                achievementsAdapter?.submitList(achievements)
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.achievementStats.collectLatest { stats ->
                updateStatsDisplay(stats)
            }
        }
    }
    
    private fun loadAchievements() {
        // For now, use a default user ID. In a real app, this would come from user authentication
        val userId = 1L
        
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                if (selectedCategory != null) {
                    viewModel.loadAchievementsByCategory(userId, selectedCategory!!)
                } else {
                    viewModel.loadAllAchievements(userId)
                }
            } catch (e: Exception) {
                showSnackbar("Fehler beim Laden der Achievements: ${e.message}")
            }
        }
    }
    
    private fun updateStatsDisplay(stats: AchievementStats) {
        totalPointsText.text = "${stats.totalPoints} Punkte"
        completedCountText.text = "${stats.completedAchievements}"
        totalCountText.text = "/ ${stats.totalAchievements}"
        
        val progress = if (stats.totalAchievements > 0) {
            (stats.completedAchievements.toFloat() / stats.totalAchievements * 100).toInt()
        } else 0
        
        progressIndicator.progress = progress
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
    
    private fun showSnackbar(message: String) {
        Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
    }
}

/**
 * Adapter for displaying achievements in a RecyclerView
 */
class AchievementsAdapter(
    private val onAchievementClick: (Achievement) -> Unit
) : androidx.recyclerview.widget.ListAdapter<Achievement, AchievementsAdapter.AchievementViewHolder>(AchievementDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AchievementViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_achievement, parent, false)
        return AchievementViewHolder(view, onAchievementClick)
    }
    
    override fun onBindViewHolder(holder: AchievementViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    class AchievementViewHolder(
        itemView: View,
        private val onAchievementClick: (Achievement) -> Unit
    ) : androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView) {
        
        private val nameText: TextView = itemView.findViewById(R.id.text_achievement_name)
        private val descriptionText: TextView = itemView.findViewById(R.id.text_achievement_description)
        private val categoryChip: Chip = itemView.findViewById(R.id.chip_category)
        private val levelChip: Chip = itemView.findViewById(R.id.chip_level)
        private val pointsText: TextView = itemView.findViewById(R.id.text_points)
        private val progressBar: LinearProgressIndicator = itemView.findViewById(R.id.progress_achievement)
        private val progressText: TextView = itemView.findViewById(R.id.text_progress)
        private val statusIcon: TextView = itemView.findViewById(R.id.text_status_icon)
        
        fun bind(achievement: Achievement) {
            nameText.text = achievement.name
            descriptionText.text = achievement.description
            
            // Set category chip
            categoryChip.text = getCategoryShortName(achievement.category)
            categoryChip.chipBackgroundColor = androidx.core.content.ContextCompat.getColorStateList(
                itemView.context,
                getCategoryColor(achievement.category)
            )
            
            // Set level chip
            levelChip.text = achievement.level.displayName
            levelChip.chipBackgroundColor = androidx.core.content.ContextCompat.getColorStateList(
                itemView.context,
                getLevelColor(achievement.level)
            )
            
            // Set points
            pointsText.text = "+${achievement.points}"
            
            // Set progress
            val progress = if (achievement.targetValue > 0) {
                (achievement.progress.toFloat() / achievement.targetValue * 100).toInt()
            } else 0
            
            progressBar.progress = progress
            progressText.text = "${achievement.progress}/${achievement.targetValue} ${achievement.unit}"
            
            // Set status
            if (achievement.isCompleted) {
                statusIcon.text = "✅"
                statusIcon.visibility = View.VISIBLE
                progressBar.setIndicatorColor(androidx.core.content.ContextCompat.getColor(itemView.context, android.R.color.holo_green_light))
            } else {
                statusIcon.visibility = View.GONE
                progressBar.setIndicatorColor(androidx.core.content.ContextCompat.getColor(itemView.context, android.R.color.holo_blue_light))
            }
            
            // Set click listener
            itemView.setOnClickListener {
                onAchievementClick(achievement)
            }
        }
        
        private fun getCategoryShortName(category: AchievementCategory): String {
            return when (category) {
                AchievementCategory.MILESTONE -> "MS"
                AchievementCategory.STREAK -> "ST"
                AchievementCategory.CHALLENGE -> "CH"
                AchievementCategory.LEVEL -> "LV"
                AchievementCategory.SOCIAL -> "SO"
            }
        }
        
        private fun getCategoryColor(category: AchievementCategory): Int {
            return when (category) {
                AchievementCategory.MILESTONE -> R.color.achievement_milestone
                AchievementCategory.STREAK -> R.color.achievement_streak
                AchievementCategory.CHALLENGE -> R.color.achievement_challenge
                AchievementCategory.LEVEL -> R.color.achievement_level
                AchievementCategory.SOCIAL -> R.color.achievement_social
            }
        }
        
        private fun getLevelColor(level: AchievementLevel): Int {
            return when (level) {
                AchievementLevel.BRONZE -> R.color.achievement_bronze
                AchievementLevel.SILVER -> R.color.achievement_silver
                AchievementLevel.GOLD -> R.color.achievement_gold
                AchievementLevel.PLATINUM -> R.color.achievement_platinum
                AchievementLevel.DIAMOND -> R.color.achievement_diamond
            }
        }
    }
}

/**
 * Diff callback for achievements list
 */
class AchievementDiffCallback : androidx.recyclerview.widget.DiffUtil.ItemCallback<Achievement>() {
    override fun areItemsTheSame(oldItem: Achievement, newItem: Achievement): Boolean {
        return oldItem.id == newItem.id
    }
    
    override fun areContentsTheSame(oldItem: Achievement, newItem: Achievement): Boolean {
        return oldItem == newItem
    }
}
