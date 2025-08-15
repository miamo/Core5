package com.miamo.core5.ui

import android.media.MediaPlayer
import android.media.SoundPool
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
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import com.miamo.core5.service.BackupService
import com.miamo.core5.service.VoiceCommandManager
import com.miamo.core5.ui.UserProfileViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WorkoutFragment : Fragment() {
    private val viewModel: WorkoutViewModel by viewModels()
    private val userProfileViewModel: UserProfileViewModel by viewModels()
    private var exerciseList: List<com.miamo.core5.model.Exercise> = emptyList()
    private var selectedExercise: com.miamo.core5.model.Exercise? = null
    private var lastTimerValue: Int = 60
    private var targetExerciseId: Int = -1

    private var beepPlayer: MediaPlayer? = null
    private var finalBeepPlayer: MediaPlayer? = null
    private var pushupSoundPlayer: MediaPlayer? = null
    private var whistlePlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    
    // Modern audio system using SoundPool to avoid ashmem pinning warnings
    private var soundPool: SoundPool? = null
    private var pushupSoundId: Int = 0
    private var squatSoundId: Int = 0
    private var whistleSoundId: Int = 0
    
    // Automatic exercise counter for pocket detection
    private var automaticCounter: AutomaticExerciseCounter? = null
    private var isAutomaticCountingEnabled = false
    
    // Voice command manager for hands-free workout control
    private var voiceCommandManager: VoiceCommandManager? = null
    private var isVoiceCommandsEnabled = false

    @Inject
    lateinit var backupService: BackupService
    
    private fun initializeSoundPool() {
        try {
            // Only initialize SoundPool on Android Q+ to avoid ashmem pinning warnings
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                soundPool = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_GAME)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .build()
                
                android.util.Log.d("WorkoutFragment", "SoundPool initialized for Android Q+")
            } else {
                android.util.Log.d("WorkoutFragment", "Using MediaPlayer fallback for older Android versions")
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error initializing SoundPool: ${e.message}")
            soundPool = null
        }
    }
    
    private fun initializeAutomaticCounter() {
        try {
            automaticCounter = AutomaticExerciseCounter(
                context = requireContext(),
                onRepDetected = { repCount ->
                    // Update the rep count automatically
                    viewModel.incrementRep()
                    // Play sound feedback
                    playRepSound()
                    // Show visual feedback
                    showRepDetectedFeedback()
                },
                onError = { errorMessage ->
                    android.util.Log.e("WorkoutFragment", "Automatic counter error: $errorMessage")
                    // Fall back to manual counting
                    isAutomaticCountingEnabled = false
                    showSnackbar("Automatic counting disabled: $errorMessage")
                }
            )
            android.util.Log.d("WorkoutFragment", "Automatic counter initialized successfully")
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Failed to initialize automatic counter: ${e.message}")
            isAutomaticCountingEnabled = false
        }
    }
    
    private fun initializeVoiceCommandManager() {
        try {
            voiceCommandManager = VoiceCommandManager(
                context = requireContext(),
                onCommand = { command ->
                    handleVoiceCommand(command)
                },
                onError = { errorMessage ->
                    android.util.Log.e("WorkoutFragment", "Voice command error: $errorMessage")
                    showSnackbar("Voice command error: $errorMessage")
                }
            )
            android.util.Log.d("WorkoutFragment", "Voice command manager initialized successfully")
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Failed to initialize voice command manager: ${e.message}")
            isVoiceCommandsEnabled = false
        }
    }
    
    private fun startAutomaticCounting() {
        if (isAutomaticCountingEnabled && automaticCounter != null) {
            try {
                automaticCounter?.start()
                android.util.Log.d("WorkoutFragment", "Automatic counting started")
                showSnackbar("Automatic counting enabled - Phone in pocket mode active!")
            } catch (e: Exception) {
                android.util.Log.e("WorkoutFragment", "Failed to start automatic counting: ${e.message}")
                isAutomaticCountingEnabled = false
            }
        }
    }
    
    private fun stopAutomaticCounting() {
        try {
            automaticCounter?.stop()
            android.util.Log.d("WorkoutFragment", "Automatic counting stopped")
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Failed to stop automatic counting: ${e.message}")
        }
    }
    
    private fun startVoiceCommands() {
        if (isVoiceCommandsEnabled && voiceCommandManager != null) {
            try {
                voiceCommandManager?.startListening()
                android.util.Log.d("WorkoutFragment", "Voice commands started")
                showSnackbar("Voice commands enabled - Say 'start counting' or 'stop timer'!")
            } catch (e: Exception) {
                android.util.Log.e("WorkoutFragment", "Failed to start voice commands: ${e.message}")
                isVoiceCommandsEnabled = false
            }
        }
    }
    
    private fun stopVoiceCommands() {
        try {
            voiceCommandManager?.stopListening()
            android.util.Log.d("WorkoutFragment", "Voice commands stopped")
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Failed to stop voice commands: ${e.message}")
        }
    }
    
    private fun playRepSound() {
        try {
            if (soundPool != null && squatSoundId != 0) {
                soundPool?.play(squatSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
            } else {
                // Fallback to simple beep
                createSimpleBeepSound()?.start()
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error playing rep sound: ${e.message}")
        }
    }
    
    private fun showRepDetectedFeedback() {
        try {
            // Flash the counter area to show rep was detected
            val counterLayout = view?.findViewById<LinearLayout>(R.id.layout_counter)
            counterLayout?.let { layout ->
                layout.alpha = 0.3f
                layout.postDelayed({
                    layout.alpha = 1.0f
                }, 200)
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error showing rep feedback: ${e.message}")
        }
    }
    
    private fun showSnackbar(message: String) {
        try {
            view?.let { Snackbar.make(it, message, Snackbar.LENGTH_SHORT).show() }
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error showing snackbar: ${e.message}")
        }
    }
    
    private fun handleVoiceCommand(command: VoiceCommandManager.VoiceCommand) {
        try {
            when (command) {
                VoiceCommandManager.VoiceCommand.START_TIMER -> {
                    if (!viewModel.isWorkoutMode.value) {
                        viewModel.startWorkoutMode()
                        acquireWakeLock()
                        showSnackbar("Voice command: Workout started!")
                    }
                }
                VoiceCommandManager.VoiceCommand.STOP_TIMER -> {
                    if (viewModel.isWorkoutMode.value) {
                        viewModel.endWorkoutMode()
                        releaseWakeLock()
                        showSnackbar("Voice command: Workout stopped!")
                    }
                }
                VoiceCommandManager.VoiceCommand.START_COUNTING -> {
                    if (!isAutomaticCountingEnabled) {
                        isAutomaticCountingEnabled = true
                        startAutomaticCounting()
                        showSnackbar("Voice command: Automatic counting started!")
                    }
                }
                VoiceCommandManager.VoiceCommand.STOP_COUNTING -> {
                    if (isAutomaticCountingEnabled) {
                        isAutomaticCountingEnabled = false
                        stopAutomaticCounting()
                        showSnackbar("Voice command: Automatic counting stopped!")
                    }
                }
                VoiceCommandManager.VoiceCommand.PAUSE_WORKOUT -> {
                    // Pause the workout timer
                    showSnackbar("Voice command: Workout paused!")
                }
                VoiceCommandManager.VoiceCommand.RESUME_WORKOUT -> {
                    // Resume the workout timer
                    showSnackbar("Voice command: Workout resumed!")
                }
                VoiceCommandManager.VoiceCommand.NEXT_EXERCISE -> {
                    // Move to next exercise
                    showSnackbar("Voice command: Next exercise!")
                }
                VoiceCommandManager.VoiceCommand.PREVIOUS_EXERCISE -> {
                    // Move to previous exercise
                    showSnackbar("Voice command: Previous exercise!")
                }
                VoiceCommandManager.VoiceCommand.INCREMENT_REP -> {
                    if (selectedExercise?.type == "rep") {
                        viewModel.incrementRep()
                        showSnackbar("Voice command: Rep added!")
                    }
                }
                VoiceCommandManager.VoiceCommand.DECREMENT_REP -> {
                    if (selectedExercise?.type == "rep") {
                        viewModel.decrementRep()
                        showSnackbar("Voice command: Rep removed!")
                    }
                }
                VoiceCommandManager.VoiceCommand.UNKNOWN -> {
                    showSnackbar("Voice command not recognized")
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error handling voice command: ${e.message}")
            showSnackbar("Error executing voice command")
        }
    }
    
    private fun createSimpleBeepSound(): MediaPlayer? {
        return try {
            // Create a simple beep using system notification sound
            val notification = android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
            MediaPlayer.create(requireContext(), notification)
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error creating beep sound: ${e.message}")
            null
        }
    }

    private fun acquireWakeLock() {
        try {
            val powerManager = requireContext().getSystemService(android.content.Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE,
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
            if (soundPool != null && pushupSoundId != 0) {
                soundPool?.play(pushupSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
            } else if (pushupSoundPlayer != null) {
                pushupSoundPlayer?.start()
            } else {
                // Fallback: create a simple beep using MediaPlayer with system sound
                createSimpleBeepSound()?.start()
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error playing pushup sound: ${e.message}")
        }
    }

    private fun playWhistleSound() {
        try {
            if (soundPool != null && whistleSoundId != 0) {
                soundPool?.play(whistleSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
            } else if (whistlePlayer != null) {
                whistlePlayer?.start()
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error playing whistle sound: ${e.message}")
        }
    }

    private fun playSquatSound() {
        try {
            if (soundPool != null && squatSoundId != 0) {
                soundPool?.play(squatSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
            } else if (pushupSoundPlayer != null) {
                pushupSoundPlayer?.start()
            } else {
                // Fallback: create a simple beep using MediaPlayer with system sound
                createSimpleBeepSound()?.start()
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkoutFragment", "Error playing squat sound: ${e.message}")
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
        val automaticStatus = view.findViewById<TextView>(R.id.text_automatic_status)
        val voiceStatus = view.findViewById<TextView>(R.id.text_voice_status)
        val buttonWorkoutMode = view.findViewById<MaterialButton>(R.id.button_workout_mode)
        val buttonAutomaticCounting = view.findViewById<MaterialButton>(R.id.button_automatic_counting)
        val buttonVoiceCommands = view.findViewById<MaterialButton>(R.id.button_voice_commands)
        val buttonCalibrate = view.findViewById<MaterialButton>(R.id.button_calibrate)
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

        // Initialize modern audio system
        initializeSoundPool()
        
        // Initialize automatic counter for pocket detection
        initializeAutomaticCounter()
        
        // Initialize voice command manager for hands-free control
        initializeVoiceCommandManager()
        
        // TODO: Add audio files to res/raw/ directory
        // beepPlayer = MediaPlayer.create(requireContext(), R.raw.beep)
        // finalBeepPlayer = MediaPlayer.create(requireContext(), R.raw/final_beep)

        // Add touch-to-count functionality for push-ups and squats
        layoutCounter.setOnClickListener {
            if (selectedExercise?.type == "rep") {
                when (selectedExercise?.name?.lowercase()) {
                    "push-ups" -> {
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
                    "squats" -> {
                        viewModel.incrementRep()
                        // Add haptic feedback
                        layoutCounter.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                        // Add visual feedback
                        layoutCounter.alpha = 0.7f
                        layoutCounter.postDelayed({
                            layoutCounter.alpha = 1.0f
                        }, 100)
                        // Play sound feedback
                        playSquatSound()
                    }
                }
            }
        }

        // Add touch listener for better sensitivity
        layoutCounter.setOnTouchListener { _, event ->
            if (selectedExercise?.type == "rep") {
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        // Visual feedback on touch down
                        layoutCounter.alpha = 0.8f
                        true
                    }
                    android.view.MotionEvent.ACTION_UP -> {
                        // Increment on touch up based on exercise type
                        when (selectedExercise?.name?.lowercase()) {
                            "push-ups" -> {
                                viewModel.incrementRep()
                                layoutCounter.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                layoutCounter.alpha = 1.0f
                                playPushupSound()
                            }
                            "squats" -> {
                                viewModel.incrementRep()
                                layoutCounter.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                layoutCounter.alpha = 1.0f
                                playSquatSound()
                            }
                        }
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
        
        // Automatic counting button
        buttonAutomaticCounting.setOnClickListener {
            // Check if automatic counting is enabled in profile settings
            userProfileViewModel.activeProfile.value?.let { profile ->
                if (!profile.enableAutoCounting) {
                    showSnackbar("Pocket counting is disabled in profile settings. Enable it in Settings to use this feature.")
                    return@setOnClickListener
                }
            }
            
            if (isAutomaticCountingEnabled) {
                // Disable automatic counting
                isAutomaticCountingEnabled = false
                stopAutomaticCounting()
                buttonAutomaticCounting.text = "Enable Pocket Counting"
                buttonAutomaticCounting.setBackgroundColor(resources.getColor(android.R.color.holo_blue_light, null))
                automaticStatus.text = "Pocket counting disabled"
                automaticStatus.setTextColor(resources.getColor(android.R.color.holo_red_light, null))
                showSnackbar("Automatic counting disabled - Manual mode active")
            } else {
                // Enable automatic counting
                isAutomaticCountingEnabled = true
                startAutomaticCounting()
                buttonAutomaticCounting.text = "Disable Pocket Counting"
                buttonAutomaticCounting.setBackgroundColor(resources.getColor(android.R.color.holo_red_light, null))
                automaticStatus.text = "Pocket counting active - Phone in pocket mode!"
                automaticStatus.setTextColor(resources.getColor(android.R.color.holo_green_light, null))
                showSnackbar("Automatic counting enabled - Phone in pocket mode active!")
            }
        }
        
        // Voice commands button
        buttonVoiceCommands.setOnClickListener {
            // Check if voice commands are enabled in profile settings
            userProfileViewModel.activeProfile.value?.let { profile ->
                if (!profile.enableVoiceCommands) {
                    showSnackbar("Voice commands are disabled in profile settings. Enable it in Settings to use this feature.")
                    return@setOnClickListener
                }
            }
            
            if (isVoiceCommandsEnabled) {
                // Disable voice commands
                isVoiceCommandsEnabled = false
                stopVoiceCommands()
                buttonVoiceCommands.text = "Enable Voice Commands"
                buttonVoiceCommands.setBackgroundColor(resources.getColor(android.R.color.holo_blue_light, null))
                voiceStatus.text = "Voice commands disabled"
                voiceStatus.setTextColor(resources.getColor(android.R.color.holo_red_light, null))
                showSnackbar("Voice commands disabled")
            } else {
                // Enable voice commands
                isVoiceCommandsEnabled = true
                startVoiceCommands()
                buttonVoiceCommands.text = "Disable Voice Commands"
                buttonVoiceCommands.setBackgroundColor(resources.getColor(android.R.color.holo_red_light, null))
                voiceStatus.text = "Voice commands active - Say 'start counting' or 'stop timer'!"
                voiceStatus.setTextColor(resources.getColor(android.R.color.holo_green_light, null))
                showSnackbar("Voice commands enabled - Say 'start counting' or 'stop timer'!")
            }
        }
        
        // Calibration button - temporarily disabled since calibration tab was removed
        buttonCalibrate.setOnClickListener {
            // Show a message that calibration is available in settings
            Snackbar.make(requireView(), "Calibration moved to settings", Snackbar.LENGTH_SHORT).show()
        }
        
        // Next exercise button
        buttonNextExercise.setOnClickListener {
            android.util.Log.d("WorkoutFragment", "Next Exercise button clicked")
            viewModel.nextExercise()
        }

        // Show/hide increment/decrement for rep exercises
        fun updateCounterButtons() {
            android.util.Log.d("WorkoutFragment", "updateCounterButtons called - exercise: ${selectedExercise?.name}, type: ${selectedExercise?.name}, type: ${selectedExercise?.type}")
            if (selectedExercise?.type == "rep") {
                buttonIncrement.visibility = View.VISIBLE
                buttonDecrement.visibility = View.VISIBLE
                
                // Check if exercise supports automatic counting
                val supportsAutomatic = selectedExercise?.name?.lowercase() in listOf("squats", "push-ups", "pull-ups")
                buttonAutomaticCounting.visibility = if (supportsAutomatic) View.VISIBLE else View.GONE
                buttonVoiceCommands.visibility = if (supportsAutomatic) View.VISIBLE else View.GONE
                buttonCalibrate.visibility = if (supportsAutomatic) View.VISIBLE else View.GONE
                
                if (supportsAutomatic) {
                    automaticStatus.visibility = View.VISIBLE
                    voiceStatus.visibility = View.VISIBLE
                } else {
                    automaticStatus.visibility = View.GONE
                    voiceStatus.visibility = View.GONE
                    // Disable automatic counting for unsupported exercises
                    if (isAutomaticCountingEnabled) {
                        isAutomaticCountingEnabled = false
                        stopAutomaticCounting()
                        buttonAutomaticCounting.text = "Enable Pocket Counting"
                        buttonAutomaticCounting.setBackgroundColor(resources.getColor(android.R.color.holo_blue_light, null))
                        automaticStatus.text = "Pocket counting disabled"
                        automaticStatus.setTextColor(resources.getColor(android.R.color.holo_red_light, null))
                    }
                    // Disable voice commands for unsupported exercises
                    if (isVoiceCommandsEnabled) {
                        isVoiceCommandsEnabled = false
                        stopVoiceCommands()
                        buttonVoiceCommands.text = "Enable Voice Commands"
                        buttonVoiceCommands.setBackgroundColor(resources.getColor(android.R.color.holo_blue_light, null))
                        voiceStatus.text = "Voice commands disabled"
                        voiceStatus.setTextColor(resources.getColor(android.R.color.holo_red_light, null))
                    }
                }
                workoutTimer.visibility = View.VISIBLE
                android.util.Log.d("WorkoutFragment", "Made buttons visible for rep exercise")
                
                // Enable touch-to-count for push-ups and squats, disable for other exercises
                when (selectedExercise?.name?.lowercase()) {
                    "push-ups" -> {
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
                    }
                    "squats" -> {
                        layoutCounter.isClickable = true
                        layoutCounter.isFocusable = true
                        layoutCounter.background = requireContext().getDrawable(R.drawable.counter_background)
                        layoutCounter.elevation = 12f
                        // Increase sensitivity by making the area more responsive
                        layoutCounter.isHapticFeedbackEnabled = true
                        layoutCounter.isSoundEffectsEnabled = true
                        touchIndicator.visibility = View.VISIBLE
                        touchIndicator.text = "Tap the circle to count squats"
                        touchIndicator.textSize = 16f
                        android.util.Log.d("WorkoutFragment", "Enabled touch-to-count for squats with increased sensitivity")
                    }
                    else -> {
                        layoutCounter.isClickable = false
                        layoutCounter.isFocusable = false
                        layoutCounter.background = null
                        layoutCounter.elevation = 0f
                        touchIndicator.visibility = View.GONE
                        android.util.Log.d("WorkoutFragment", "Disabled touch-to-count for other exercises")
                    }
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

        // Observe user profile settings for automatic counting and voice commands
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                userProfileViewModel.activeProfile.collectLatest { profile ->
                    profile?.let { userProfile ->
                        // Update automatic counting based on profile setting
                        if (!userProfile.enableAutoCounting && isAutomaticCountingEnabled) {
                            isAutomaticCountingEnabled = false
                            stopAutomaticCounting()
                            buttonAutomaticCounting.text = "Enable Pocket Counting"
                            buttonAutomaticCounting.setBackgroundColor(resources.getColor(android.R.color.holo_blue_light, null))
                            automaticStatus.text = "Pocket counting disabled"
                            automaticStatus.setTextColor(resources.getColor(android.R.color.holo_red_light, null))
                        }
                        
                        // Update voice commands based on profile setting
                        if (!userProfile.enableVoiceCommands && isVoiceCommandsEnabled) {
                            isVoiceCommandsEnabled = false
                            stopVoiceCommands()
                            buttonVoiceCommands.text = "Enable Voice Commands"
                            buttonVoiceCommands.setBackgroundColor(resources.getColor(android.R.color.holo_blue_light, null))
                            voiceStatus.text = "Voice commands disabled"
                            voiceStatus.setTextColor(resources.getColor(android.R.color.holo_red_light, null))
                        }
                        
                        // Update button states based on profile settings
                        buttonAutomaticCounting.isEnabled = userProfile.enableAutoCounting
                        buttonVoiceCommands.isEnabled = userProfile.enableVoiceCommands
                        
                        // Show message if features are disabled in profile
                        if (!userProfile.enableAutoCounting) {
                            automaticStatus.text = "Pocket counting disabled in profile settings"
                            showSnackbar("Go to Settings → Profiles to enable pocket counting")
                        }
                        if (!userProfile.enableVoiceCommands) {
                            voiceStatus.text = "Voice commands disabled in profile settings"
                            showSnackbar("Go to Settings → Profiles to enable voice commands")
                        }
                    }
                }
            }
        }
        
        viewModel.loadExercises()
        return view
    }

    override fun onDestroyView() {
        super.onDestroyView()
        releaseWakeLock()
        
        // Stop automatic counting
        stopAutomaticCounting()
        
        // Stop voice commands
        stopVoiceCommands()
        voiceCommandManager?.release()
        
        // Clean up SoundPool
        soundPool?.let { pool ->
            pool.release()
            soundPool = null
        }
        
        // Clean up MediaPlayer instances
        beepPlayer?.let { player ->
            if (player.isPlaying) {
                player.stop()
            }
            player.release()
            beepPlayer = null
        }
        finalBeepPlayer?.let { player ->
            if (player.isPlaying) {
                player.stop()
            }
            player.release()
            finalBeepPlayer = null
        }
        pushupSoundPlayer?.let { player ->
            if (player.isPlaying) {
                player.stop()
            }
            player.release()
            pushupSoundPlayer = null
        }
        whistlePlayer?.let { player ->
            if (player.isPlaying) {
                player.stop()
            }
            player.release()
            whistlePlayer = null
        }
    }
}
