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
import com.miamo.core5.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class StatisticsFragment : Fragment() {
    private val viewModel: StatisticsViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_statistics, container, false)
        val statsLayout = view.findViewById<LinearLayout>(R.id.layout_stats)
        val achievementsLayout = view.findViewById<LinearLayout>(R.id.layout_achievements)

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

                        val desc = TextView(requireContext())
                        desc.text = stat.exercise.description
                        desc.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2)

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
                        cardLayout.addView(desc)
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
                            else -> R.drawable.ic_exercise_placeholder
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
        return view
    }
}
