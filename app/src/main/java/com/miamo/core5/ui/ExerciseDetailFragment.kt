package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.bumptech.glide.Glide
import com.miamo.core5.R
import com.miamo.core5.MainActivity
import com.miamo.core5.util.ExerciseLocalizer
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ExerciseDetailFragment : Fragment() {
    private val viewModel: ExerciseLibraryViewModel by viewModels()
    private val workoutViewModel: WorkoutViewModel by activityViewModels()
    private val args: ExerciseDetailFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        
        val view = inflater.inflate(R.layout.fragment_exercise_detail, container, false)
        val image = view.findViewById<ImageView>(R.id.image_pictogram)
        val gif = view.findViewById<ImageView>(R.id.image_gif)
        val name = view.findViewById<TextView>(R.id.exerciseNameText)
        val type = view.findViewById<TextView>(R.id.exerciseTypeText)
        val description = view.findViewById<TextView>(R.id.exerciseDescriptionText)
        val tipsLayout = view.findViewById<LinearLayout>(R.id.layout_tips)
        val mistakesLayout = view.findViewById<LinearLayout>(R.id.layout_mistakes)
        val benchmarksLayout = view.findViewById<LinearLayout>(R.id.layout_benchmarks)
        val backButton = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.button_back)
        val startWorkoutButton = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.button_start_workout)

        // Set up back button
        backButton.setOnClickListener {
            findNavController().navigateUp()
        }

        // Set up start workout button
        startWorkoutButton.setOnClickListener {
            // Find the exercise to select it in the shared ViewModel
            viewLifecycleOwner.lifecycleScope.launch {
                val exercises = viewModel.exercises.first()
                val targetExercise = exercises.find { it.id == args.exerciseId }
                targetExercise?.let { 
                    workoutViewModel.selectExercise(it)
                }
                
                // Navigate to workout fragment
                findNavController().navigate(R.id.nav_workout)
            }
        }
        
        // Load exercises if not already loaded
        viewModel.loadExercises()
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                
                viewModel.exercises.collectLatest { exercises ->
                    
                    val exercise = exercises.find { it.id == args.exerciseId }
                    if (exercise != null) {
                        // Debug: Log exercise data
                        
                        
                        // Set the pictogram icon based on exercise name
                        val pictogramResId = when (exercise.name.lowercase()) {
                            "push-ups" -> R.drawable.ic_pushup
                            "pull-ups" -> R.drawable.ic_pullup
                            "squats" -> R.drawable.ic_squat
                            "handstand" -> R.drawable.ic_handstand
                            "plank" -> R.drawable.ic_plank
                            else -> R.drawable.ic_exercise_placeholder
                        }
                        image.setImageDrawable(AppCompatResources.getDrawable(requireContext(), pictogramResId))
                        
                        // Load GIF if available, otherwise use static icon
                        if (exercise.gifResName.isNotEmpty()) {
                            try {
                                val gifResId = resources.getIdentifier(
                                    exercise.gifResName, 
                                    "drawable", 
                                    requireContext().packageName
                                )
                                if (gifResId != 0) {
                                    Glide.with(this@ExerciseDetailFragment)
                                        .asGif()
                                        .load(gifResId)
                                        .placeholder(pictogramResId)
                                        .error(pictogramResId)
                                        .into(gif)
                                } else {
                                    // Fallback to static icon if GIF not found
                                    gif.setImageDrawable(AppCompatResources.getDrawable(requireContext(), pictogramResId))
                                }
                            } catch (e: Exception) {
                                // Fallback to static icon on error
                                gif.setImageDrawable(AppCompatResources.getDrawable(requireContext(), pictogramResId))
                            }
                        } else {
                            // No GIF specified, use static icon
                            gif.setImageDrawable(AppCompatResources.getDrawable(requireContext(), pictogramResId))
                        }
                        name.text = exercise.name
                        type.text = if (exercise.type == "rep") getString(R.string.exercise_type_rep) else getString(R.string.exercise_type_timed)
                        
                        // Use localized description, tips, and mistakes
                        val localizedDescription = ExerciseLocalizer.getLocalizedDescription(requireContext(), exercise.name)
                        val localizedTips = ExerciseLocalizer.getLocalizedTips(requireContext(), exercise.name)
                        val localizedMistakes = ExerciseLocalizer.getLocalizedMistakes(requireContext(), exercise.name)
                        val ageBenchmarks = ExerciseLocalizer.getAgeBenchmarks(requireContext(), exercise.name)
                        
                        description.text = localizedDescription

                        // Populate tips
                        tipsLayout.removeAllViews()
                        
                        localizedTips.forEach { tip ->
                            val tipView = TextView(requireContext())
                            tipView.text = getString(R.string.tip_format, tip)
                            tipView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2)
                            tipView.setTextColor(resources.getColor(R.color.text_secondary, null))
                            tipView.layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).apply {
                                setMargins(0, 8, 0, 8)
                            }
                            tipsLayout.addView(tipView)
                        }
                        
                        // Populate mistakes
                        mistakesLayout.removeAllViews()
                        
                        localizedMistakes.forEach { mistake ->
                            val mistakeView = TextView(requireContext())
                            mistakeView.text = getString(R.string.mistake_format, mistake)
                            mistakeView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2)
                            mistakeView.setTextColor(resources.getColor(R.color.text_secondary, null))
                            mistakeView.layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).apply {
                                setMargins(0, 8, 0, 8)
                            }
                            mistakesLayout.addView(mistakeView)
                        }

                        // Populate benchmarks
                        benchmarksLayout.removeAllViews()
                        
                        ageBenchmarks.forEach { benchmark ->
                            val benchmarkView = TextView(requireContext())
                            benchmarkView.text = benchmark
                            benchmarkView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2)
                            benchmarkView.setTextColor(resources.getColor(R.color.text_secondary, null))
                            benchmarkView.layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).apply {
                                setMargins(0, 8, 0, 8)
                            }
                            benchmarksLayout.addView(benchmarkView)
                        }
                    } else {
                        // Exercise not found - show error message
                        name.text = getString(R.string.exercise_not_found)
                        type.text = ""
                        description.text = getString(R.string.exercise_not_found_description)
                        tipsLayout.removeAllViews()
                        mistakesLayout.removeAllViews()
                        benchmarksLayout.removeAllViews()
                    }
                }
            }
        }
        return view
    }
}
