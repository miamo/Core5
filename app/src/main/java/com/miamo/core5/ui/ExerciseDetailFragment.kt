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
import androidx.navigation.fragment.navArgs
import com.bumptech.glide.Glide
import com.miamo.core5.R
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
        val view = inflater.inflate(R.layout.fragment_exercise_detail, container, false)
        val image = view.findViewById<ImageView>(R.id.image_pictogram)
        val gif = view.findViewById<ImageView>(R.id.image_gif)
        val name = view.findViewById<TextView>(R.id.text_name)
        val type = view.findViewById<TextView>(R.id.text_type)
        val description = view.findViewById<TextView>(R.id.text_description)
        val tipsLayout = view.findViewById<LinearLayout>(R.id.layout_tips)
        val mistakesLayout = view.findViewById<LinearLayout>(R.id.layout_mistakes)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.exercises.collectLatest { exercises ->
                    val exercise = exercises.find { it.id == args.exerciseId }
                    if (exercise != null) {
                        image.setImageResource(R.drawable.ic_exercise_placeholder)
                        val gifResId = when (exercise.gifResName.lowercase()) {
                            "pushup_gif", "push-ups_gif" -> R.drawable.ic_pushup // Fallback to static image since GIF not available
                            "pullup_gif", "pull-ups_gif" -> R.drawable.ic_pullup
                            "squat_gif", "squats_gif" -> R.drawable.ic_squat
                            "handstand_gif" -> R.drawable.ic_handstand
                            "plank_gif" -> R.drawable.ic_plank
                            else -> R.drawable.ic_exercise_placeholder
                        }
                        Glide.with(this@ExerciseDetailFragment)
                            .asGif()
                            .load(gifResId)
                            .into(gif)
                        name.text = exercise.name
                        type.text = if (exercise.type == "rep") "Repetition" else "Timed"
                        description.text = exercise.description

                        // Populate tips
                        tipsLayout.removeAllViews()
                        exercise.tips.forEach { tip ->
                            val tipView = TextView(requireContext())
                            tipView.text = "• $tip"
                            tipView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2)
                            tipsLayout.addView(tipView)
                        }
                        // Populate mistakes
                        mistakesLayout.removeAllViews()
                        exercise.mistakes.forEach { mistake ->
                            val mistakeView = TextView(requireContext())
                            mistakeView.text = "• $mistake"
                            mistakeView.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2)
                            mistakesLayout.addView(mistakeView)
                        }
                    }
                }
            }
        }
        return view
    }
}
