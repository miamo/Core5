package com.miamo.core5.ui

import android.media.MediaPlayer
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class WorkoutFragment : Fragment() {
    private val viewModel: WorkoutViewModel by viewModels()
    private var exerciseList: List<com.miamo.core5.model.Exercise> = emptyList()
    private var selectedExercise: com.miamo.core5.model.Exercise? = null
    private var lastTimerValue: Int = 60

    private var beepPlayer: MediaPlayer? = null
    private var finalBeepPlayer: MediaPlayer? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_workout, container, false)
        val dropdown = view.findViewById<AutoCompleteTextView>(R.id.exercise_dropdown)
        val pictogram = view.findViewById<ImageView>(R.id.image_pictogram)
        val name = view.findViewById<TextView>(R.id.text_exercise_name)
        val timerCounter = view.findViewById<TextView>(R.id.text_timer_counter)
        val buttonStart = view.findViewById<MaterialButton>(R.id.button_start)
        val buttonPause = view.findViewById<MaterialButton>(R.id.button_pause)
        val buttonReset = view.findViewById<MaterialButton>(R.id.button_reset)
        val buttonIncrement = view.findViewById<MaterialButton>(R.id.button_increment)
        val buttonDecrement = view.findViewById<MaterialButton>(R.id.button_decrement)
        val buttonLog = view.findViewById<MaterialButton>(R.id.button_log_workout)
        val layoutCounter = view.findViewById<LinearLayout>(R.id.layout_counter)
        val workoutTimer = view.findViewById<TextView>(R.id.text_workout_timer)
        val touchIndicator = view.findViewById<TextView>(R.id.text_touch_indicator)
        val buttonWorkoutMode = view.findViewById<MaterialButton>(R.id.button_workout_mode)
        val buttonNextExercise = view.findViewById<MaterialButton>(R.id.button_next_exercise)
        val progressBar = view.findViewById<com.google.android.material.progressindicator.LinearProgressIndicator>(R.id.progress_workout)
        val textWorkoutProgress = view.findViewById<TextView>(R.id.text_workout_progress)
        val layoutWorkoutProgress = view.findViewById<LinearLayout>(R.id.layout_workout_progress)

        // TODO: Add audio files to res/raw/ directory
        // beepPlayer = MediaPlayer.create(requireContext(), R.raw.beep)
        // finalBeepPlayer = MediaPlayer.create(requireContext(), R.raw.final_beep)

        // Add touch-to-count functionality for push-ups
        layoutCounter.setOnClickListener {
            if (selectedExercise?.name?.lowercase() == "push-ups" && selectedExercise?.type == "rep") {
                viewModel.incrementRep()
                // Add haptic feedback
                layoutCounter.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
            }
        }

        // Workout mode button
        buttonWorkoutMode.setOnClickListener {
            if (viewModel.isWorkoutMode.value) {
                viewModel.endWorkoutMode()
            } else {
                viewModel.startWorkoutMode()
            }
        }

        // Next exercise button
        buttonNextExercise.setOnClickListener {
            android.util.Log.d("WorkoutFragment", "Next Exercise button clicked")
            viewModel.nextExercise()
        }

        // Show/hide increment/decrement for rep exercises
        fun updateCounterButtons() {
            if (selectedExercise?.type == "rep") {
                buttonIncrement.visibility = View.VISIBLE
                buttonDecrement.visibility = View.VISIBLE
                workoutTimer.visibility = View.VISIBLE
                
                // Enable touch-to-count for push-ups, disable for other exercises
                if (selectedExercise?.name?.lowercase() == "push-ups") {
                    layoutCounter.isClickable = true
                    layoutCounter.isFocusable = true
                    layoutCounter.background = android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
                    touchIndicator.visibility = View.VISIBLE
                    touchIndicator.text = "Tap to count push-ups"
                } else {
                    layoutCounter.isClickable = false
                    layoutCounter.isFocusable = false
                    layoutCounter.background = null
                    touchIndicator.visibility = View.GONE
                }
            } else {
                buttonIncrement.visibility = View.GONE
                buttonDecrement.visibility = View.GONE
                workoutTimer.visibility = View.GONE
                layoutCounter.isClickable = false
                layoutCounter.isFocusable = false
                layoutCounter.background = null
                touchIndicator.visibility = View.GONE
            }
        }

        // Helper to update UI on exercise selection
        fun selectExercise(
            exercise: com.miamo.core5.model.Exercise,
            pictogram: ImageView,
            name: TextView,
            buttonIncrement: MaterialButton,
            buttonDecrement: MaterialButton,
            timerCounter: TextView,
            workoutTimer: TextView
        ) {
            android.util.Log.d("WorkoutFragment", "selectExercise called for: ${exercise.name}")
            selectedExercise = exercise
            name.text = exercise.name
            val pictogramRes = when (exercise.name.lowercase()) {
                "pull-ups" -> R.drawable.ic_pullup
                "push-ups" -> R.drawable.ic_pushup
                "squats" -> R.drawable.ic_squat
                "handstand" -> R.drawable.ic_handstand
                "plank" -> R.drawable.ic_plank
                else -> R.drawable.ic_exercise_placeholder
            }
            pictogram.setImageResource(pictogramRes)
            updateCounterButtons()
            if (exercise.type == "timed") {
                timerCounter.text = "00:00"
                lastTimerValue = 0
            } else {
                timerCounter.text = "0"
                workoutTimer.text = "00:00"
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.exercises.collectLatest { exercises ->
                    exerciseList = exercises
                    val names = exercises.map { it.name }
                    val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, names)
                    dropdown.setAdapter(adapter)
                    if (exercises.isNotEmpty()) {
                        dropdown.setText(exercises[0].name, false)
                        selectExercise(exercises[0], pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
                    }
                }
            }
        }
        dropdown.setOnItemClickListener { _, _, position, _ ->
            val selected = exerciseList[position]
            selectExercise(selected, pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
            viewModel.selectExercise(selected)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.selectedExercise.collectLatest { exercise ->
                    selectedExercise = exercise
                    // Update UI when exercise changes (especially in workout mode)
                    exercise?.let { 
                        selectExercise(it, pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
                        android.util.Log.d("WorkoutFragment", "Exercise changed to: ${it.name}")
                    }
                }
            }
        }
        // Timer/counter observers
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.timerSeconds.collectLatest { seconds ->
                    if (selectedExercise?.type == "timed") {
                        timerCounter.text = String.format("%02d:%02d", seconds / 60, seconds % 60)
                        lastTimerValue = seconds
                    }
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.repCount.collectLatest { reps ->
                    if (selectedExercise?.type == "rep") {
                        timerCounter.text = reps.toString()
                    }
                }
            }
        }
        // Timer for rep exercises
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.timerSeconds.collectLatest { seconds ->
                    if (selectedExercise?.type == "rep") {
                        workoutTimer.text = String.format("%02d:%02d", seconds / 60, seconds % 60)
                    }
                }
            }
        }
        // Button listeners
        buttonStart.setOnClickListener {
            viewModel.startTimer()
        }
        buttonPause.setOnClickListener {
            viewModel.pauseTimer()
        }
        buttonReset.setOnClickListener {
            viewModel.reset()
            lastTimerValue = 0
        }
        buttonIncrement.setOnClickListener {
            if (selectedExercise?.type == "rep") viewModel.incrementRep()
        }
        buttonDecrement.setOnClickListener {
            if (selectedExercise?.type == "rep") viewModel.decrementRep()
        }
        buttonLog.setOnClickListener {
            viewModel.logWorkout()
        }
        // Observe log success and show confirmation
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.logSuccess.collectLatest { success ->
                    if (success) {
                        Snackbar.make(view, "Workout logged!", Snackbar.LENGTH_SHORT).show()
                    }
                }
            }
        }

        // Observe workout mode state
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.isWorkoutMode.collectLatest { isWorkoutMode ->
                    android.util.Log.d("WorkoutFragment", "Workout mode changed: $isWorkoutMode")
                    if (isWorkoutMode) {
                        buttonWorkoutMode.text = "End Workout"
                        buttonNextExercise.visibility = View.VISIBLE
                        layoutWorkoutProgress.visibility = View.VISIBLE
                        dropdown.isEnabled = false
                    } else {
                        buttonWorkoutMode.text = "Start Full Workout"
                        buttonNextExercise.visibility = View.GONE
                        layoutWorkoutProgress.visibility = View.GONE
                        dropdown.isEnabled = true
                    }
                }
            }
        }

        // Observe workout progress
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.workoutProgress.collectLatest { progress ->
                    android.util.Log.d("WorkoutFragment", "Progress updated: $progress")
                    progressBar.progress = (progress * 100).toInt()
                    val currentIndex = viewModel.currentExerciseIndex.value
                    val totalExercises = exerciseList.size
                    textWorkoutProgress.text = "Exercise ${currentIndex + 1} of $totalExercises"
                    android.util.Log.d("WorkoutFragment", "Exercise counter: ${currentIndex + 1} of $totalExercises")
                }
            }
        }

        viewModel.loadExercises()
        return view
    }

    override fun onDestroyView() {
        super.onDestroyView()
        beepPlayer?.release()
        finalBeepPlayer?.release()
    }
}
