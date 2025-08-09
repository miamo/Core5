package com.miamo.core5.ui

import android.media.MediaPlayer
import android.os.Bundle
import android.os.PowerManager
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
import com.miamo.core5.service.BackupService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WorkoutFragment : Fragment() {
    private val viewModel: WorkoutViewModel by viewModels()
    private var exerciseList: List<com.miamo.core5.model.Exercise> = emptyList()
    private var selectedExercise: com.miamo.core5.model.Exercise? = null
    private var lastTimerValue: Int = 60
    private var targetExerciseId: Int = -1

    private var beepPlayer: MediaPlayer? = null
    private var finalBeepPlayer: MediaPlayer? = null
    private var pushupSoundPlayer: MediaPlayer? = null
    private var whistlePlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    @Inject
    lateinit var backupService: BackupService

    private fun acquireWakeLock() {
        try {
            val powerManager = requireContext().getSystemService(android.content.Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "Core5:WorkoutWakeLock"
            )
            wakeLock?.acquire(10*60*1000L) // 10 minutes timeout
            android.util.Log.d("WorkoutFragment", "Wake lock acquired")
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error acquiring wake lock: ${e.message}")
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                    android.util.Log.d("WorkoutFragment", "Wake lock released")
                }
            }
            wakeLock = null
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error releasing wake lock: ${e.message}")
        }
    }

    private fun playPushupSound() {
        try {
            if (pushupSoundPlayer == null) {
                // Create a louder beep sound using ToneGenerator with higher volume
                val toneGen = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 200)
                toneGen.startTone(android.media.ToneGenerator.TONE_PROP_BEEP2, 150)
                toneGen.release()
            } else {
                pushupSoundPlayer?.start()
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error playing pushup sound: ${e.message}")
        }
    }

    private fun playWhistleSound() {
        try {
            if (whistlePlayer == null) {
                // Create a whistle-like sound using ToneGenerator
                val toneGen = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 200)
                toneGen.startTone(android.media.ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 500)
                toneGen.release()
            } else {
                whistlePlayer?.start()
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error playing whistle sound: ${e.message}")
        }
    }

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

        // Countdown overlay elements
        val countdownOverlay = view.findViewById<LinearLayout>(R.id.countdown_overlay)
        val countdownText = view.findViewById<TextView>(R.id.countdown_text)
        val countdownTitle = view.findViewById<TextView>(R.id.countdown_title)

        // Regeneration overlay elements
        val regenerationOverlay = view.findViewById<LinearLayout>(R.id.regeneration_overlay)
        val regenerationText = view.findViewById<TextView>(R.id.regeneration_text)
        val regenerationTitle = view.findViewById<TextView>(R.id.regeneration_title)
        val regenerationSubtitle = view.findViewById<TextView>(R.id.regeneration_subtitle)

        // TODO: Add audio files to res/raw/ directory
        // beepPlayer = MediaPlayer.create(requireContext(), R.raw.beep)
        // finalBeepPlayer = MediaPlayer.create(requireContext(), R.raw.final_beep)

        // Add touch-to-count functionality for push-ups
        layoutCounter.setOnClickListener {
            if (selectedExercise?.name?.lowercase() == "push-ups" && selectedExercise?.type == "rep") {
                viewModel.incrementRep()
                // Add haptic feedback
                layoutCounter.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                // Add visual feedback
                layoutCounter.alpha = 0.7f
                layoutCounter.postDelayed({
                    layoutCounter.alpha = 1.0f
                }, 100)
                // Play sound feedback
                playPushupSound()
            }
        }

        // Add touch listener for better sensitivity
        layoutCounter.setOnTouchListener { _, event ->
            if (selectedExercise?.name?.lowercase() == "push-ups" && selectedExercise?.type == "rep") {
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        // Visual feedback on touch down
                        layoutCounter.alpha = 0.8f
                        true
                    }
                    android.view.MotionEvent.ACTION_UP -> {
                        // Increment on touch up
                        viewModel.incrementRep()
                        layoutCounter.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                        layoutCounter.alpha = 1.0f
                        // Play sound feedback
                        playPushupSound()
                        true
                    }
                    android.view.MotionEvent.ACTION_MOVE -> {
                        // Continue to track movement for better sensitivity
                        true
                    }
                    else -> false
                }
            } else {
                false
            }
        }

        // Workout mode button
        buttonWorkoutMode.setOnClickListener {
            if (viewModel.isWorkoutMode.value) {
                viewModel.endWorkoutMode()
                releaseWakeLock()
            } else {
                viewModel.startWorkoutMode()
                acquireWakeLock()
            }
        }

        // Next exercise button
        buttonNextExercise.setOnClickListener {
            android.util.Log.d("WorkoutFragment", "Next Exercise button clicked")
            viewModel.nextExercise()
        }

        // Show/hide increment/decrement for rep exercises
        fun updateCounterButtons() {
            android.util.Log.d("WorkoutFragment", "updateCounterButtons called - exercise: ${selectedExercise?.name}, type: ${selectedExercise?.type}")
            if (selectedExercise?.type == "rep") {
                buttonIncrement.visibility = View.VISIBLE
                buttonDecrement.visibility = View.VISIBLE
                workoutTimer.visibility = View.VISIBLE
                android.util.Log.d("WorkoutFragment", "Made buttons visible for rep exercise")
                
                // Enable touch-to-count for push-ups, disable for other exercises
                if (selectedExercise?.name?.lowercase() == "push-ups") {
                    layoutCounter.isClickable = true
                    layoutCounter.isFocusable = true
                    layoutCounter.background = requireContext().getDrawable(R.drawable.counter_background)
                    layoutCounter.elevation = 12f
                    // Increase sensitivity by making the area more responsive
                    layoutCounter.isHapticFeedbackEnabled = true
                    layoutCounter.isSoundEffectsEnabled = true
                    touchIndicator.visibility = View.VISIBLE
                    touchIndicator.text = "Tap the circle to count push-ups"
                    touchIndicator.textSize = 16f
                    android.util.Log.d("WorkoutFragment", "Enabled touch-to-count for push-ups with increased sensitivity")
                } else {
                    layoutCounter.isClickable = false
                    layoutCounter.isFocusable = false
                    layoutCounter.background = null
                    layoutCounter.elevation = 0f
                    touchIndicator.visibility = View.GONE
                    android.util.Log.d("WorkoutFragment", "Disabled touch-to-count for other exercises")
                }
            } else {
                buttonIncrement.visibility = View.GONE
                buttonDecrement.visibility = View.GONE
                workoutTimer.visibility = View.GONE
                layoutCounter.isClickable = false
                layoutCounter.isFocusable = false
                layoutCounter.background = null
                layoutCounter.elevation = 0f
                touchIndicator.visibility = View.GONE
                android.util.Log.d("WorkoutFragment", "Made buttons invisible for non-rep exercise")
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
                        // Check if we have a specific exercise ID to select
                        targetExerciseId = arguments?.getInt("exerciseId", -1) ?: -1
                        android.util.Log.d("WorkoutFragment", "Target exercise ID: $targetExerciseId")
                        if (targetExerciseId != -1) {
                            val targetExercise = exercises.find { it.id == targetExerciseId }
                            if (targetExercise != null) {
                                dropdown.setText(targetExercise.name, false)
                                selectExercise(targetExercise, pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
                                viewModel.selectExercise(targetExercise)
                                android.util.Log.d("WorkoutFragment", "Selected specific exercise: ${targetExercise.name}")
                            } else {
                                // Fallback to first exercise if target not found
                                android.util.Log.d("WorkoutFragment", "Target exercise not found, falling back to first exercise")
                                dropdown.setText(exercises[0].name, false)
                                selectExercise(exercises[0], pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
                            }
                        } else {
                            // Default behavior - select first exercise
                            android.util.Log.d("WorkoutFragment", "No target exercise ID, selecting first exercise")
                            dropdown.setText(exercises[0].name, false)
                            selectExercise(exercises[0], pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
                        }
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
                    android.util.Log.d("WorkoutFragment", "Rep count updated: $reps, selectedExercise: ${selectedExercise?.name}, type: ${selectedExercise?.type}")
                    if (selectedExercise?.type == "rep") {
                        timerCounter.text = reps.toString()
                        android.util.Log.d("WorkoutFragment", "Updated timer counter to: ${reps}")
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

        // Countdown observers
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.isCountdownActive.collectLatest { isActive ->
                    if (isActive) {
                        countdownOverlay.visibility = View.VISIBLE
                        countdownTitle.text = "Get Ready!"
                        countdownTitle.text = "Get Ready for ${selectedExercise?.name ?: "Exercise"}!"
                    } else {
                        countdownOverlay.visibility = View.GONE
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.countdownSeconds.collectLatest { seconds ->
                    if (viewModel.isCountdownActive.value) {
                        countdownText.text = seconds.toString()
                        
                        // Play whistle sound when countdown reaches 0
                        if (seconds == 0) {
                            playWhistleSound()
                        }
                    }
                }
            }
        }

        // Regeneration timer observers
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.isRegenerationActive.collectLatest { isActive ->
                    if (isActive) {
                        regenerationOverlay.visibility = View.VISIBLE
                        regenerationTitle.text = "Regeneration Time!"
                        regenerationSubtitle.text = "Rest and prepare for the next round"
                        // Reset overlay alpha to normal
                        regenerationOverlay.alpha = 0.5f
                    } else {
                        regenerationOverlay.visibility = View.GONE
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.regenerationSeconds.collectLatest { seconds ->
                    if (viewModel.isRegenerationActive.value) {
                        val minutes = seconds / 60
                        val remainingSeconds = seconds % 60
                        regenerationText.text = String.format("%02d:%02d", minutes, remainingSeconds)
                        
                        // Play whistle sound when regeneration timer ends
                        if (seconds == 0) {
                            playWhistleSound()
                        }
                    }
                }
            }
        }
        // Button listeners
        buttonStart.setOnClickListener {
            viewModel.startCountdown()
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
                        
                        // Automatically backup data after successful logging
                        try {
                            backupService.autoBackup(requireContext())
                        } catch (e: Exception) {
                            // Silent fail for auto backup - don't show error to user
                            android.util.Log.e("WorkoutFragment", "Auto backup failed: ${e.message}")
                        }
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
                    val currentRound = viewModel.currentRound.value
                    val totalExercises = exerciseList.size
                    textWorkoutProgress.text = "Round $currentRound - Exercise ${currentIndex + 1} of $totalExercises"
                    android.util.Log.d("WorkoutFragment", "Round $currentRound - Exercise ${currentIndex + 1} of $totalExercises")
                }
            }
        }

        viewModel.loadExercises()
        return view
    }

    override fun onDestroyView() {
        super.onDestroyView()
        releaseWakeLock()
        beepPlayer?.release()
        finalBeepPlayer?.release()
        whistlePlayer?.release()
    }
}
