package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.bumptech.glide.Glide
import com.miamo.core5.R
import com.miamo.core5.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ExerciseDetailFragment : Fragment() {
    private val viewModel: ExerciseLibraryViewModel by viewModels()
    private val args: ExerciseDetailFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        android.util.Log.d("ExerciseDetail", "onCreateView called")
        val view = inflater.inflate(R.layout.fragment_exercise_detail, container, false)
        val image = view.findViewById<ImageView>(R.id.image_pictogram)
        val gif = view.findViewById<ImageView>(R.id.image_gif)
        val name = view.findViewById<TextView>(R.id.text_name)
        val type = view.findViewById<TextView>(R.id.text_type)
        val description = view.findViewById<TextView>(R.id.text_description)
        val tipsLayout = view.findViewById<LinearLayout>(R.id.layout_tips)
        val mistakesLayout = view.findViewById<LinearLayout>(R.id.layout_mistakes)
        val backButton = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.button_back)
        val startWorkoutButton = view.findViewById<com.google.android.material.button.MaterialButton>(R.id.button_start_workout)

        // Set up back button
        backButton.setOnClickListener {
            findNavController().navigateUp()
        }

        // Set up start workout button
        startWorkoutButton.setOnClickListener {
            // Navigate to workout fragment with the current exercise selected
            val bundle = Bundle().apply {
                putInt("exerciseId", args.exerciseId)
            }
            // Use the activity's navigation controller to navigate to workout
            (requireActivity() as MainActivity).findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottom_navigation).selectedItemId = R.id.nav_workout
            // Also navigate with bundle to pass the exercise ID
            findNavController().navigate(R.id.nav_workout, bundle)
        }
        
        // Load exercises if not already loaded
        viewModel.loadExercises()
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                android.util.Log.d("ExerciseDetail", "Starting to collect exercises")
                viewModel.exercises.collectLatest { exercises ->
                    android.util.Log.d("ExerciseDetail", "Received ${exercises.size} exercises, looking for ID: ${args.exerciseId}")
                    val exercise = exercises.find { it.id == args.exerciseId }
                    if (exercise != null) {
                        // Debug: Log exercise data
                        android.util.Log.d("ExerciseDetail", "Found exercise: ${exercise.name}, description: ${exercise.description}, tips: ${exercise.tips.size}, mistakes: ${exercise.mistakes.size}")
                        android.util.Log.d("ExerciseDetail", "Exercise ID: ${exercise.id}, Args ID: ${args.exerciseId}")
                        // Set the pictogram icon based on exercise name
                        val pictogramResId = when (exercise.name.lowercase()) {
                            "push-ups" -> R.drawable.ic_pushup
                            "pull-ups" -> R.drawable.ic_pullup
                            "squats" -> R.drawable.ic_squat
                            "handstand" -> R.drawable.ic_handstand
                            "plank" -> R.drawable.ic_plank
                            else -> R.drawable.ic_exercise_placeholder
                        }
                        image.setImageResource(pictogramResId)
                        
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
                                    gif.setImageResource(pictogramResId)
                                }
                            } catch (e: Exception) {
                                // Fallback to static icon on error
                                gif.setImageResource(pictogramResId)
                            }
                        } else {
                            // No GIF specified, use static icon
                            gif.setImageResource(pictogramResId)
                        }
                        name.text = exercise.name
                        type.text = if (exercise.type == "rep") "Repetition" else "Timed"
                        description.text = exercise.description
                        android.util.Log.d("ExerciseDetail", "Set description text: ${exercise.description}")

                        // Populate tips
                        tipsLayout.removeAllViews()
                        android.util.Log.d("ExerciseDetail", "Adding ${exercise.tips.size} tips")
                        exercise.tips.forEach { tip ->
                            val tipView = TextView(requireContext())
                            tipView.text = "• $tip"
                            tipView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2)
                            tipsLayout.addView(tipView)
                            android.util.Log.d("ExerciseDetail", "Added tip: $tip")
                        }
                        // Populate mistakes
                        mistakesLayout.removeAllViews()
                        android.util.Log.d("ExerciseDetail", "Adding ${exercise.mistakes.size} mistakes")
                        exercise.mistakes.forEach { mistake ->
                            val mistakeView = TextView(requireContext())
                            mistakeView.text = "• $mistake"
                            mistakeView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2)
                            mistakesLayout.addView(mistakeView)
                            android.util.Log.d("ExerciseDetail", "Added mistake: $mistake")
                        }
                    } else {
                        android.util.Log.d("ExerciseDetail", "Exercise not found for ID: ${args.exerciseId}")
                    }
                }
            }
        }
        return view
    }
}
