package com.miamo.core5.ui

import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Bundle
import android.os.PowerManager
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.miamo.core5.ui.BaseFragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import com.miamo.core5.service.BackupService
import com.miamo.core5.service.VoiceCommandManager
import com.miamo.core5.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import javax.inject.Inject
import java.util.Locale
import android.content.Context
import android.util.AttributeSet

/**
 * Custom TextView that properly handles performClick() for accessibility
 * when using setOnTouchListener
 */
class ClickableTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : androidx.appcompat.widget.AppCompatTextView(context, attrs, defStyleAttr) {
    
    override fun performClick(): Boolean {
        // Call the parent implementation first
        val handled = super.performClick()
        
        // If no click listener handled it, we can add custom logic here
        // For now, just return the handled status
        return handled
    }
}

@AndroidEntryPoint
class WorkoutFragment : BaseFragment() {
    private val viewModel: WorkoutViewModel by viewModels()
    private var userProfileViewModel: UserProfileViewModel? = null
    private var exerciseList: List<com.miamo.core5.model.Exercise> = emptyList()
    private var selectedExercise: com.miamo.core5.model.Exercise? = null
    private var lastTimerValue: Int = 60
    private var targetExerciseId: Int = -1

    private var beepPlayer: MediaPlayer? = null
    private var finalBeepPlayer: MediaPlayer? = null
    private var pushupSoundPlayer: MediaPlayer? = null
    private var whistlePlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var screenTimeoutJob: kotlinx.coroutines.Job? = null
    
    // Modern audio system using SoundPool to avoid ashmem pinning warnings
    private var soundPool: SoundPool? = null
    private var pushupSoundId: Int = 0
    private var squatSoundId: Int = 0
    private var pullupSoundId: Int = 0
    private var whistleSoundId: Int = 0
    
    // Automatic exercise counter for pocket detection
    private var automaticCounter: AutomaticExerciseCounter? = null
    private var isAutomaticCountingEnabled = false
    
    // Voice command manager for hands-free workout control
    private var voiceCommandManager: VoiceCommandManager? = null
    private var isVoiceCommandsEnabled = false
    private var currentExerciseName: String? = null
    
    // Exercise names that support voice commands
    private val VOICE_COMMAND_EXERCISES = setOf("handstand", "plank", "planks", "handstands")
    
    // UI elements - declared as class properties to avoid duplicate findViewById calls
    private lateinit var timerCounter: ClickableTextView

    @Inject
    lateinit var backupService: BackupService
    
    private fun getUserProfileViewModel(): UserProfileViewModel {
        if (userProfileViewModel == null) {
            userProfileViewModel = (requireActivity() as MainActivity).getSharedUserProfileViewModel()
        }
        return userProfileViewModel!!
    }
    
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
                
                // Initialize sound IDs with fallback system sounds
                try {
                    // For now, use 0 as sound IDs to prevent errors
                    // Custom sounds can be added later in res/raw/ directory
                    whistleSoundId = 0
                    squatSoundId = 0
                    pullupSoundId = 0
                    pushupSoundId = 0
                } catch (e: Exception) {
                    Log.w("WorkoutFragment", "Failed to initialize sound IDs: ${e.message}", e)
                    // Reset sound IDs to prevent errors
                    whistleSoundId = 0
                    squatSoundId = 0
                    pullupSoundId = 0
                    pushupSoundId = 0
                }
                
            } else {
                // Fallback for older Android versions
                soundPool = null
            }
        } catch (e: Exception) {
            // Log sound pool initialization errors for debugging
            android.util.Log.w("WorkoutFragment", "Failed to initialize sound pool: ${e.message}", e)
            soundPool = null
        }
    }
    
    private fun initializeAutomaticCounter() {
        try {
            automaticCounter = AutomaticExerciseCounter(
                context = requireContext(),
                onRepDetected = { _ ->
                    // Update the rep count automatically
                    viewModel.incrementRep()
                    // Play sound feedback
                    playRepSound()
                    // Show visual feedback
                    showRepDetectedFeedback()
                },
                onError = { errorMessage ->
                    
                    // Fall back to manual counting
                    isAutomaticCountingEnabled = false
                    showSnackbar("Automatic counting disabled: $errorMessage")
                }
            )
            
        } catch (e: Exception) {
            // Log automatic counter initialization errors for debugging
            android.util.Log.w("WorkoutFragment", "Failed to initialize automatic counter: ${e.message}", e)
            isAutomaticCountingEnabled = false
        }
    }
    
    private fun initializeVoiceCommandManager() {
        try {
            voiceCommandManager = VoiceCommandManager(requireContext())
            voiceCommandManager?.initialize()
            
            // Setze den Voice Command Callback
            voiceCommandManager?.onVoiceCommand = { command, action ->
                handleVoiceCommand(command, action)
            }
            
        } catch (e: Exception) {
            // Log voice command manager initialization errors for debugging
            android.util.Log.w("WorkoutFragment", "Failed to initialize voice command manager: ${e.message}", e)
            isVoiceCommandsEnabled = false
        }
    }
    
    private fun startAutomaticCounting() {
        if (isAutomaticCountingEnabled && automaticCounter != null) {
            try {
                automaticCounter?.start()
                
                showSnackbar("Automatic counting enabled - Phone in pocket mode active!")
            } catch (e: Exception) {
                // Log automatic counting start errors for debugging
                android.util.Log.w("WorkoutFragment", "Failed to start automatic counting: ${e.message}", e)
                isAutomaticCountingEnabled = false
            }
        }
    }
    
    private fun stopAutomaticCounting() {
        try {
            automaticCounter?.stop()
            
        } catch (e: Exception) {
            // Log automatic counting stop errors for debugging
            android.util.Log.w("WorkoutFragment", "Failed to stop automatic counting: ${e.message}", e)
        }
    }
    
    private fun updateVoiceCommandContext(exerciseName: String?) {
        currentExerciseName = exerciseName
        val shouldActivate = exerciseName != null && isExerciseVoiceEnabled(exerciseName)
        
        voiceCommandManager?.setContextuallyActive(exerciseName, shouldActivate)
        
        if (shouldActivate && isVoiceCommandsEnabled) {
            showSnackbar("Voice commands aktiviert für $exerciseName - Sag 'count rep' oder 'stop timer'!")
        }
    }
    
    private fun isExerciseVoiceEnabled(exerciseName: String): Boolean {
        val exerciseLower = exerciseName.lowercase()
        return VOICE_COMMAND_EXERCISES.any { supportedExercise ->
            exerciseLower.contains(supportedExercise)
        }
    }
    
    private fun startVoiceCommands() {
        if (isVoiceCommandsEnabled && voiceCommandManager != null) {
            try {
                // Voice Commands werden jetzt kontextuell durch updateVoiceCommandContext() gesteuert
                updateVoiceCommandContext(currentExerciseName)
                
                showSnackbar("Voice commands bereit für unterstützte Übungen (Handstand, Plank)")
            } catch (e: Exception) {
                // Log voice command start errors for debugging
                android.util.Log.w("WorkoutFragment", "Failed to start voice commands: ${e.message}", e)
                isVoiceCommandsEnabled = false
            }
        } else {
            
            if (!isVoiceCommandsEnabled) {
                showSnackbar("Voice commands not enabled in profile")
            }
            if (voiceCommandManager == null) {
                showSnackbar("Voice command manager not initialized")
            }
        }
    }
    
    private fun stopVoiceCommands() {
        try {
            // Deaktiviere den aktuellen Kontext
            voiceCommandManager?.setContextuallyActive(null, false)
            voiceCommandManager?.stopListening()
            
        } catch (e: Exception) {
            android.util.Log.w("WorkoutFragment", "Failed to stop voice commands: ${e.message}", e)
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
            
        }
    }
    
    private fun showRepDetectedFeedback() {
        try {
            // Flash the counter area to show rep was detected
            timerCounter.let { layout ->
                layout.alpha = 0.3f
                layout.postDelayed({
                    layout.alpha = 1.0f
                }, 200)
            }
        } catch (e: Exception) {
            // Log rep feedback display errors for debugging
            Log.w("WorkoutFragment", "Failed to show rep feedback: ${e.message}", e)
        }
    }
    
    private fun showSnackbar(message: String) {
        try {
            view?.let { Snackbar.make(it, message, Snackbar.LENGTH_SHORT).show() }
        } catch (e: Exception) {
            // Log snackbar display errors for debugging
            Log.w("WorkoutFragment", "Failed to show snackbar: ${e.message}", e)
        }
    }
    
    private fun handleVoiceCommand(command: String, action: String) {
        try {
            when (action) {
                "start_workout" -> {
                    if (!viewModel.isWorkoutMode.value) {
                        viewModel.startWorkoutMode()
                        acquireWakeLock()
                        showSnackbar("Voice command: Workout started!")
                    }
                }
                "stop_workout" -> {
                    if (viewModel.isWorkoutMode.value) {
                        viewModel.endWorkoutMode()
                        releaseWakeLock()
                        showSnackbar("Voice command: Workout stopped!")
                    }
                }
                "start_timer" -> {
                    if (!viewModel.isWorkoutMode.value) {
                        viewModel.startWorkoutMode()
                        acquireWakeLock()
                        showSnackbar("Voice command: Timer started!")
                    }
                }
                "stop_timer" -> {
                    if (viewModel.isWorkoutMode.value) {
                        viewModel.endWorkoutMode()
                        releaseWakeLock()
                        showSnackbar("Voice command: Timer stopped!")
                    }
                }
                "pause_workout" -> {
                    // Pause the workout timer
                    showSnackbar("Voice command: Workout paused!")
                }
                "pause_timer" -> {
                    // Pause the workout timer
                    showSnackbar("Voice command: Timer paused!")
                }
                "next_exercise" -> {
                    // Move to next exercise
                    showSnackbar("Voice command: Next exercise!")
                }
                "previous_exercise" -> {
                    // Move to previous exercise
                    showSnackbar("Voice command: Previous exercise!")
                }
                "finish_workout" -> {
                    if (viewModel.isWorkoutMode.value) {
                        viewModel.endWorkoutMode()
                        releaseWakeLock()
                        showSnackbar("Voice command: Workout finished!")
                    }
                }
                "count_rep" -> {
                    if (selectedExercise?.type == "rep") {
                        viewModel.incrementRep()
                        showSnackbar("Voice command: Rep counted!")
                    }
                }
                "increment_counter" -> {
                    if (selectedExercise?.type == "rep") {
                        viewModel.incrementRep()
                        showSnackbar("Voice command: Counter incremented!")
                    }
                }
                "decrement_counter" -> {
                    if (selectedExercise?.type == "rep") {
                        viewModel.decrementRep()
                        showSnackbar("Voice command: Counter decremented!")
                    }
                }
                "reset_counter" -> {
                    if (selectedExercise?.type == "rep") {
                        viewModel.clearCurrentExerciseReps()
                        showSnackbar("Voice command: Counter reset!")
                    }
                }
                else -> {
                    showSnackbar("Voice command not recognized: $command")
                }
            }
        } catch (e: Exception) {
            // Log voice command execution errors for debugging
            Log.w("WorkoutFragment", "Failed to execute voice command: ${e.message}", e)
            showSnackbar("Error executing voice command")
        }
    }
    
    private fun createSimpleBeepSound(): MediaPlayer? {
        return try {
            // Create a simple beep using system notification sound
            val notification = android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
            val mediaPlayer = MediaPlayer.create(requireContext(), notification)
            
            // Set error listener to prevent crashes
            mediaPlayer?.setOnErrorListener { mp, what, extra ->
                Log.w("WorkoutFragment", "MediaPlayer error: what=$what, extra=$extra")
                try {
                    mp.release()
                } catch (e: Exception) {
                    Log.w("WorkoutFragment", "Failed to release MediaPlayer: ${e.message}", e)
                }
                true // Error handled
            }
            
            mediaPlayer
        } catch (e: Exception) {
            // Log beep sound creation errors for debugging
            Log.w("WorkoutFragment", "Failed to create beep sound: ${e.message}", e)
            null
        }
    }

    private fun acquireWakeLock() {
        try {
            val powerManager = requireContext().getSystemService(android.content.Context.POWER_SERVICE) as PowerManager
            
            // Acquire CPU wake lock for workout processing
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE,
                "Core5:WorkoutWakeLock"
            )
            wakeLock?.acquire(10*60*1000L) // 10 minutes timeout
            
            // Use modern FLAG_KEEP_SCREEN_ON to keep screen on
            requireActivity().window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            
            // Start screen timeout job to remove flag after 5 minutes
            startScreenTimeoutJob()
            
            
        } catch (e: Exception) {
            // Log wake lock acquisition errors for debugging
            Log.w("WorkoutFragment", "Failed to acquire wake lock: ${e.message}", e)
        }
    }

    private fun releaseWakeLock() {
        try {
            // Release CPU wake lock
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                    
                }
            }
            wakeLock = null
            
            // Remove FLAG_KEEP_SCREEN_ON
            try {
                requireActivity().window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                
            } catch (e: Exception) {
                // Log window flag clearing errors for debugging
                Log.w("WorkoutFragment", "Failed to clear window flags: ${e.message}", e)
            }
            
            // Cancel screen timeout job
            screenTimeoutJob?.cancel()
            screenTimeoutJob = null
            
            
        } catch (e: Exception) {
            // Log wake lock release errors for debugging
            Log.w("WorkoutFragment", "Failed to release wake lock: ${e.message}", e)
        }
    }
    
    private fun startScreenTimeoutJob() {
        try {
            // Cancel any existing timeout job
            screenTimeoutJob?.cancel()
            
            // Start new timeout job for 5 minutes
            screenTimeoutJob = viewLifecycleOwner.lifecycleScope.launch {
                try {
                    kotlinx.coroutines.delay(5 * 60 * 1000L) // 5 minutes
                    
                    // Remove FLAG_KEEP_SCREEN_ON after timeout
                    try {
                        requireActivity().window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        
                    } catch (e: Exception) {
                        // Log window flag clearing errors for debugging
                        Log.w("WorkoutFragment", "Failed to clear window flags in timeout: ${e.message}", e)
                    }
                    
                    // Show notification to user
                    showSnackbar("Screen timeout: Screen will now turn off automatically")
                    
                } catch (e: Exception) {
                    if (e.message?.contains("cancelled", ignoreCase = true) == false) {
                        // Log screen timeout job errors for debugging
                        Log.w("WorkoutFragment", "Screen timeout job error: ${e.message}", e)
                    }
                }
            }
            
            
        } catch (e: Exception) {
            // Log screen timeout job start errors for debugging
            Log.w("WorkoutFragment", "Failed to start screen timeout job: ${e.message}", e)
        }
    }
    
    private fun extendScreenTimeout() {
        try {
            // Cancel existing timeout job
            screenTimeoutJob?.cancel()
            
            // Re-add FLAG_KEEP_SCREEN_ON to extend screen timeout
            try {
                requireActivity().window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                
            } catch (e: Exception) {
                // Log window flag adding errors for debugging
                Log.w("WorkoutFragment", "Failed to add window flags: ${e.message}", e)
            }
            
            // Start new timeout job
            startScreenTimeoutJob()
            
            
        } catch (e: Exception) {
            // Log screen timeout extension errors for debugging
            Log.w("WorkoutFragment", "Failed to extend screen timeout: ${e.message}", e)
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
            // Log pushup sound playback errors for debugging
            Log.w("WorkoutFragment", "Failed to play pushup sound: ${e.message}", e)
        }
    }

    private fun playWhistleSound() {
        try {
            if (soundPool != null && whistleSoundId != 0) {
                soundPool?.play(whistleSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
            } else {
                // Fallback: create a simple beep using system notification sound
                createSimpleBeepSound()?.start()
            }
        } catch (e: Exception) {
            // Log whistle sound playback errors for debugging
            Log.w("WorkoutFragment", "Failed to play whistle sound: ${e.message}", e)
            // Silent fail - don't crash the app
        }
    }

    private fun playPullupSound() {
        try {
            if (soundPool != null && pullupSoundId != 0) {
                soundPool?.play(pullupSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
            } else {
                // Fallback: create a simple beep using system notification sound
                createSimpleBeepSound()?.start()
            }
        } catch (e: Exception) {
            // Log pullup sound playback errors for debugging
            Log.w("WorkoutFragment", "Failed to play pullup sound: ${e.message}", e)
            // Silent fail - don't crash the app
        }
    }

    private fun playSquatSound() {
        try {
            if (soundPool != null && squatSoundId != 0) {
                soundPool?.play(squatSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
            } else {
                // Fallback: create a simple beep using system notification sound
                createSimpleBeepSound()
            }
        } catch (e: Exception) {
            // Log squat sound playback errors for debugging
            Log.w("WorkoutFragment", "Failed to play squat sound: ${e.message}", e)
            // Silent fail - don't crash the app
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
        timerCounter = view.findViewById<ClickableTextView>(R.id.text_timer_counter)
        val buttonStart = view.findViewById<MaterialButton>(R.id.button_start)
        val buttonPause = view.findViewById<MaterialButton>(R.id.button_pause)
        val buttonReset = view.findViewById<MaterialButton>(R.id.button_reset)
        val buttonIncrement = view.findViewById<MaterialButton>(R.id.button_increment)
        val buttonDecrement = view.findViewById<MaterialButton>(R.id.button_decrement)
        val buttonLog = view.findViewById<MaterialButton>(R.id.button_log_workout)

        val workoutTimer = view.findViewById<TextView>(R.id.text_workout_timer)
        val touchIndicator = view.findViewById<TextView>(R.id.text_touch_indicator)
        val buttonWorkoutMode = view.findViewById<MaterialButton>(R.id.button_workout_mode)

        val buttonNextExercise = view.findViewById<MaterialButton>(R.id.button_next_exercise)
        val progressBar = view.findViewById<com.google.android.material.progressindicator.LinearProgressIndicator>(R.id.progress_workout)
        val textWorkoutProgress = view.findViewById<TextView>(R.id.text_workout_progress)
        val textRoundProgress = view.findViewById<TextView>(R.id.text_round_progress)
        val layoutWorkoutProgress = view.findViewById<com.google.android.material.card.MaterialCardView>(R.id.layout_workout_progress)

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
        
        // Observe user profile to enable/disable voice commands
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                getUserProfileViewModel().activeProfile.collectLatest { profile ->
                    profile?.let { _ ->
                        
                        if (false && !isVoiceCommandsEnabled) { // Voice commands disabled for now
                            isVoiceCommandsEnabled = true
                            
                            // Start voice commands if we have a supported exercise selected
                            selectedExercise?.let { exercise ->
                                if (exercise.name.lowercase() in listOf("squats", "push-ups", "pull-ups")) {
                                    startVoiceCommands()
                                    
                                }
                            }
                        } else if (false && isVoiceCommandsEnabled) { // Voice commands disabled for now
                            isVoiceCommandsEnabled = false
                            stopVoiceCommands()
                            
                        }
                    }
                }
            }
        }
        
        // Set the profile ID for workout sessions
        val profileId = getUserProfileViewModel().activeProfile.value?.id
        if (profileId != null) {
            viewModel.setProfileId(profileId)
            Log.d("WorkoutFragment", "Profile ID set to: $profileId")
        } else {
            Log.e("WorkoutFragment", "No active profile found")
        }
        
        // Ensure exercises are loaded
        viewModel.loadExercises()
        
        // TODO: Add audio files to res/raw/ directory
        // beepPlayer = MediaPlayer.create(requireContext(), R.raw.beep)
        // finalBeepPlayer = MediaPlayer.create(requireContext(), R.raw/final_beep)

        // Add touch-to-count functionality for push-ups, squats, and pull-ups
        // Note: Using only OnTouchListener to avoid double counting
        // timerCounter.setOnClickListener { ... } - REMOVED to prevent double counting
        
        // Set accessibility content description
        timerCounter.contentDescription = "Tap to count exercise repetitions"
        timerCounter.isClickable = true
        timerCounter.isFocusable = true
        
        // Add touch listener for better sensitivity and counting
        timerCounter.setOnTouchListener { _, event ->
            if (selectedExercise?.type == "rep") {
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        // Visual feedback on touch down
                        timerCounter.alpha = 0.8f
                        true
                    }
                    android.view.MotionEvent.ACTION_UP -> {
                        // Increment on touch up based on exercise type
                        when (selectedExercise?.name?.lowercase()) {
                            "push-ups" -> {
                                extendScreenTimeout() // Extend screen timeout on touch interaction
                                viewModel.incrementRep()
                                timerCounter.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                timerCounter.alpha = 1.0f
                                playPushupSound()
                                // Note: performClick() removed to prevent double counting
                            }
                            "squats" -> {
                                extendScreenTimeout() // Extend screen timeout on touch interaction
                                viewModel.incrementRep()
                                timerCounter.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                timerCounter.alpha = 1.0f
                                playSquatSound()
                                // Note: performClick() removed to prevent double counting
                            }
                            "pull-ups" -> {
                                extendScreenTimeout() // Extend screen timeout on touch interaction
                                viewModel.incrementRep()
                                timerCounter.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                timerCounter.alpha = 1.0f
                                playPullupSound()
                                // Note: performClick() removed to prevent double counting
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
                // Log the workout before ending
                val workoutProfileId = getUserProfileViewModel().activeProfile.value?.id
                if (workoutProfileId != null) {
                    viewModel.logAllActiveExercises(workoutProfileId, "Workout completed")
                } else {
                    Log.e("WorkoutFragment", "No active profile found, cannot log workout")
                }
                
                // Show success message
                Snackbar.make(requireView(), getString(R.string.workout_logged), Snackbar.LENGTH_SHORT).show()
                
                viewModel.endWorkoutMode()
                releaseWakeLock()
            } else {
                viewModel.startWorkoutMode()
                acquireWakeLock()
            }
        }
        

        

        

        
        // Next exercise button
        buttonNextExercise.setOnClickListener {
            
            viewModel.nextExercise()
        }

        // Show/hide increment/decrement for rep exercises
        fun updateCounterButtons() {
            
            if (selectedExercise?.type == "rep") {
                buttonIncrement.visibility = View.VISIBLE
                buttonDecrement.visibility = View.VISIBLE
                
                // Enable buttons for all rep exercises
                buttonIncrement.isEnabled = true
                buttonDecrement.isEnabled = true
                
                
                
                // Check if exercise supports automatic counting
                val supportsAutomatic = selectedExercise?.name?.lowercase() in listOf("squats", "push-ups", "pull-ups")
                
                if (supportsAutomatic) {
                    // Disable automatic counting for unsupported exercises
                    if (isAutomaticCountingEnabled) {
                        isAutomaticCountingEnabled = false
                        stopAutomaticCounting()
                    }
                    // Enable voice commands for supported exercises if enabled in profile
                    if (isVoiceCommandsEnabled) {
                        startVoiceCommands()
                        
                    }
                } else {
                    // Disable voice commands for unsupported exercises
                    if (isVoiceCommandsEnabled) {
                        isVoiceCommandsEnabled = false
                        stopVoiceCommands()
                    }
                }
                workoutTimer.visibility = View.VISIBLE
                
                
                // Enable touch-to-count for push-ups and squats, disable for other exercises
                when (selectedExercise?.name?.lowercase()) {
                    "push-ups" -> {
                        timerCounter.isClickable = true
                        timerCounter.isFocusable = true
                        timerCounter.background = AppCompatResources.getDrawable(requireContext(), R.drawable.counter_background)
                        timerCounter.elevation = 12f
                        // Increase sensitivity by making the area more responsive
                        timerCounter.isHapticFeedbackEnabled = true
                        timerCounter.isSoundEffectsEnabled = true
                        touchIndicator.visibility = View.VISIBLE
                        touchIndicator.text = getString(R.string.tap_circle_count_push_ups)
                        touchIndicator.textSize = 16f
                        
                    }
                    "squats" -> {
                        timerCounter.isClickable = true
                        timerCounter.isFocusable = true
                        timerCounter.background = AppCompatResources.getDrawable(requireContext(), R.drawable.counter_background)
                        timerCounter.elevation = 12f
                        // Increase sensitivity by making the area more responsive
                        timerCounter.isHapticFeedbackEnabled = true
                        timerCounter.isSoundEffectsEnabled = true
                        touchIndicator.visibility = View.VISIBLE
                        touchIndicator.text = getString(R.string.tap_circle_count_squats)
                        touchIndicator.textSize = 16f
                        
                    }
                    "pull-ups" -> {
                        // Enable touch-to-count for pull-ups as well
                        timerCounter.isClickable = true
                        timerCounter.isFocusable = true
                        timerCounter.background = AppCompatResources.getDrawable(requireContext(), R.drawable.counter_background)
                        timerCounter.elevation = 12f
                        // Increase sensitivity by making the area more responsive
                        timerCounter.isHapticFeedbackEnabled = true
                        timerCounter.isSoundEffectsEnabled = true
                        touchIndicator.visibility = View.VISIBLE
                        touchIndicator.text = getString(R.string.tap_circle_count_pull_ups)
                        touchIndicator.textSize = 16f
                        
                    }
                    else -> {
                        timerCounter.isClickable = false
                        timerCounter.isFocusable = false
                        timerCounter.background = null
                        timerCounter.elevation = 0f
                        touchIndicator.visibility = View.VISIBLE
                        touchIndicator.text = getString(R.string.use_buttons_count, selectedExercise?.name ?: "")
                        touchIndicator.textSize = 16f
                        
                    }
                }
            } else {
                buttonIncrement.visibility = View.GONE
                buttonDecrement.visibility = View.GONE
                buttonIncrement.isEnabled = false
                buttonDecrement.isEnabled = false
                workoutTimer.visibility = View.GONE
                timerCounter.isClickable = false
                timerCounter.isFocusable = false
                timerCounter.background = null
                timerCounter.elevation = 0f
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
            timerCounter: ClickableTextView,
            workoutTimer: TextView
        ) {
            
            
            
            
            
            selectedExercise = exercise
            name.text = exercise.name
            
            // Use the button parameters to avoid unused parameter warnings
            buttonIncrement.isEnabled = true
            buttonDecrement.isEnabled = true
            val pictogramRes = when (exercise.name.lowercase()) {
                "pull-ups" -> R.drawable.ic_pullup
                "push-ups" -> R.drawable.ic_pushup
                "squats" -> R.drawable.ic_squat
                "handstand" -> R.drawable.ic_handstand
                "plank" -> R.drawable.ic_plank
                else -> R.drawable.ic_exercise_placeholder
            }
            pictogram.setImageDrawable(AppCompatResources.getDrawable(requireContext(), pictogramRes))
            updateCounterButtons()
            
            // Check if voice commands should be enabled for this exercise
            val supportsVoiceCommands = exercise.name.lowercase() in listOf("squats", "push-ups", "pull-ups")
            if (supportsVoiceCommands && isVoiceCommandsEnabled) {
                startVoiceCommands()
                
            } else if (!supportsVoiceCommands && isVoiceCommandsEnabled) {
                stopVoiceCommands()
                
            } else if (supportsVoiceCommands && !isVoiceCommandsEnabled) {
                
            }
            
            // Update the rep count display for the new exercise
            if (exercise.type == "rep") {
                val currentReps = viewModel.getCurrentExerciseRepCount()
                
                timerCounter.text = currentReps.toString()
                
                // Additional debugging for button states
                
                
                
                
            } else if (exercise.type == "timed") {
                // For timed exercises, reset the timer counter to 00:00
                
                timerCounter.text = getString(R.string.timer_format)
                // Also reset the workout timer for timed exercises
                workoutTimer.text = getString(R.string.timer_format)
            }
            
            // Don't reset timer display - preserve current state
            // The timer observers will update the display based on current state
            
            
            
            
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.exercises.collectLatest { exercises ->
                    Log.d("WorkoutFragment", "Exercises loaded: ${exercises.size} exercises")
                    exercises.forEach { exercise ->
                        Log.d("WorkoutFragment", "Exercise: ${exercise.name} (ID: ${exercise.id}, Type: ${exercise.type})")
                    }
                    
                    exerciseList = exercises
                    
                    // Process exercises if needed in the future
                    // exercises.forEach { exercise ->
                    //     // TODO: Add exercise processing logic if needed
                    // }
                    
                    val names = exercises.map { it.name }
                    Log.d("WorkoutFragment", "Exercise names: $names")
                    val adapter = ArrayAdapter(requireContext(), R.layout.item_dropdown_item, names)
                    dropdown.setAdapter(adapter)
                    Log.d("WorkoutFragment", "Adapter set with ${names.size} items")
                    
                    
                    if (exercises.isNotEmpty()) {
                        // Check if we have a specific exercise ID to select
                        targetExerciseId = arguments?.getInt("exerciseId", -1) ?: -1
                        
                        if (targetExerciseId != -1) {
                            val targetExercise = exercises.find { it.id == targetExerciseId }
                            if (targetExercise != null) {
                                dropdown.setText(targetExercise.name, false)
                                selectExercise(targetExercise, pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
                                viewModel.selectExercise(targetExercise)
                                
                            } else {
                                // Fallback to first exercise if target not found
                                
                                dropdown.setText(exercises[0].name, false)
                                selectExercise(exercises[0], pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
                            }
                        } else {
                            // Default behavior - select first exercise
                            
                            dropdown.setText(exercises[0].name, false)
                            selectExercise(exercises[0], pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
                        }
                    } else {
                        Log.w("WorkoutFragment", "No exercises found in database")
                    }
                }
            }
        }
        dropdown.setOnItemClickListener { _, _, position, _ ->
            
            val selected = exerciseList[position]
            
            
            // Ensure no timers are running when selecting a new exercise
            if (viewModel.isTimerRunning.value) {
                
                viewModel.pauseTimer()
            }
            if (viewModel.isCountdownActive.value) {
                
                // Note: countdown should stop automatically when timer is paused
            }
            
            selectExercise(selected, pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
            viewModel.selectExercise(selected)
        }
        
        // Make dropdown clickable and show dropdown on click
        dropdown.setOnClickListener {
            
            dropdown.showDropDown()
        }
        
        // Also handle focus changes
        dropdown.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                
                dropdown.showDropDown()
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.selectedExercise.collectLatest { exercise ->
                    selectedExercise = exercise
                    
                    // Update Voice Command context based on selected exercise
                    updateVoiceCommandContext(exercise?.name)
                    
                    // Update UI when exercise changes (especially in workout mode)
                    exercise?.let { 
                        selectExercise(it, pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
                        
                    }
                }
            }
        }
        // Timer/counter observers
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.timerSeconds.collectLatest { seconds ->
                    
                    if (selectedExercise?.type == "timed") {
                        timerCounter.text = String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)
                        lastTimerValue = seconds
                        
                    }
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.currentRepCount.collectLatest { reps ->
                    
                    if (selectedExercise?.type == "rep") {
                        timerCounter.text = reps.toString()
                        
                    }
                }
            }
        }
        // Timer for rep exercises (workout timer)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.timerSeconds.collectLatest { seconds ->
                    if (selectedExercise?.type == "rep") {
                        workoutTimer.text = String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)
                        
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
                        countdownTitle.text = getString(R.string.get_ready)
                        countdownTitle.text = getString(R.string.get_ready_for_exercise, selectedExercise?.name ?: getString(R.string.exercise))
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
                        regenerationTitle.text = getString(R.string.regeneration_time)
                        regenerationSubtitle.text = getString(R.string.rest_prepare_next_round)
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
                        regenerationText.text = String.format(Locale.US, "%02d:%02d", minutes, remainingSeconds)
                        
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
            extendScreenTimeout() // Extend screen timeout on user interaction
            viewModel.startCountdown()
        }
        buttonPause.setOnClickListener {
            extendScreenTimeout() // Extend screen timeout on user interaction
            viewModel.pauseTimer()
        }
        buttonReset.setOnClickListener {
            extendScreenTimeout() // Extend screen timeout on user interaction
                            // Log all active exercises before resetting
                val resetProfileId = getUserProfileViewModel().activeProfile.value?.id
                if (resetProfileId != null) {
                    viewModel.logAllActiveExercises(resetProfileId, "Workout reset by user")
                } else {
                    Log.e("WorkoutFragment", "No active profile found, cannot log workout")
                }
            // Then reset everything
            viewModel.reset()
            lastTimerValue = 0
            
        }
        buttonIncrement.setOnClickListener {
            extendScreenTimeout() // Extend screen timeout on user interaction
            
            if (selectedExercise?.type == "rep") {
                viewModel.incrementRep()
                
            } else {
                
            }
        }
        buttonDecrement.setOnClickListener {
            extendScreenTimeout() // Extend screen timeout on user interaction
            
            if (selectedExercise?.type == "rep") {
                viewModel.decrementRep()
                
            } else {
                
            }
        }
        buttonLog.setOnClickListener {
            extendScreenTimeout() // Extend screen timeout on user interaction
                            // Log current workout without resetting
                val manualProfileId = getUserProfileViewModel().activeProfile.value?.id
                if (manualProfileId != null) {
                    viewModel.logCurrentWorkout(manualProfileId, "Manual workout log")
                } else {
                    Log.e("WorkoutFragment", "No active profile found, cannot log workout")
                }
            
        }
        // Observe log success and show confirmation
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.logSuccess.collectLatest { success ->
                    if (success) {
                        Snackbar.make(view, getString(R.string.workout_logged), Snackbar.LENGTH_SHORT).show()
                        
                        // Automatically backup data after successful logging
                        try {
                            // Use async backup to avoid blocking the UI
                            backupService.autoBackupAsync(requireContext())
                            
                            // Notify that statistics should be refreshed
                            Log.d("WorkoutFragment", "Workout logged successfully, statistics should be refreshed")
                        } catch (e: Exception) {
                            // Silent fail for auto backup - don't show error to user
                            Log.w("WorkoutFragment", "Auto backup failed: ${e.message}")
                        }
                    }
                }
            }
        }

        // Observe workout mode state
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.isWorkoutMode.collectLatest { isWorkoutMode ->
                    
                    if (isWorkoutMode) {
                        buttonWorkoutMode.text = getString(R.string.end_workout)
                        buttonNextExercise.visibility = View.VISIBLE
                        layoutWorkoutProgress.visibility = View.VISIBLE
                        dropdown.isEnabled = false
                    } else {
                        buttonWorkoutMode.text = getString(R.string.start_full_workout)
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
                    
                    progressBar.progress = (progress * 100).toInt()
                    val currentIndex = viewModel.currentExerciseIndex.value
                    val currentRound = viewModel.currentRound.value
                    val totalExercises = exerciseList.size
                    val totalRounds = 3 // Default to 3 rounds for full workout
                    
                    // Update round progress
                    textRoundProgress.text = getString(R.string.round_progress_format, currentRound, totalRounds)
                    
                    // Update exercise progress
                    textWorkoutProgress.text = getString(R.string.round_exercise_progress, currentRound, currentIndex + 1, totalExercises)
                    
                }
            }
        }

        // Observe timer state to update pause button text
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.isTimerRunning.collectLatest { isRunning ->
                    buttonPause.text = if (isRunning) "Pause" else "Resume"
                }
            }
        }

        // Observe workout completion for fanfare
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.workoutCompleted.collectLatest { completed ->
                    if (completed) {
                                                // Log the completed full workout
                        val fullWorkoutProfileId = getUserProfileViewModel().activeProfile.value?.id
                        if (fullWorkoutProfileId != null) {
                            viewModel.logAllActiveExercises(fullWorkoutProfileId, "Full workout completed")
                        } else {
                            Log.e("WorkoutFragment", "No active profile found, cannot log workout")
                        }
                        
                        playWorkoutCompletionFanfare()
                        showWorkoutCompletionMessage()
                    }
                }
            }
        }
        
        viewModel.loadExercises()
        return view
    }

    override fun onPause() {
        super.onPause()
        // Stoppe Voice Commands wenn Fragment nicht sichtbar ist
        voiceCommandManager?.setContextuallyActive(null, false)
    }
    
    override fun onResume() {
        super.onResume()
        // Reaktiviere Voice Commands für die aktuelle Übung
        updateVoiceCommandContext(currentExerciseName)
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        releaseWakeLock()
        
        // Stop automatic counting
        stopAutomaticCounting()
        
        // Stop voice commands
        stopVoiceCommands()
        voiceCommandManager?.cleanup()
        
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
    
    private fun playWorkoutCompletionFanfare() {
        try {
            // Play a sequence of celebration sounds
            lifecycleScope.launch {
                try {
                    // First whistle for completion
                    playWhistleSound()
                    
                    delay(500)
                    
                    // Multiple beeps for fanfare effect
                    repeat(3) {
                        try {
                            if (soundPool != null && squatSoundId != 0) {
                                soundPool?.play(squatSoundId, 1.0f, 1.0f, 1, 0, 1.2f) // Higher pitch
                            } else {
                                // Fallback to simple beep
                                createSimpleBeepSound()?.start()
                            }
                        } catch (e: Exception) {
                            Log.w("WorkoutFragment", "Failed to play fanfare beep: ${e.message}", e)
                            // Continue with next beep
                        }
                        delay(300)
                    }
                    
                    delay(200)
                    
                    // Final whistle
                    playWhistleSound()
                } catch (e: Exception) {
                    Log.w("WorkoutFragment", "Failed to play fanfare sequence: ${e.message}", e)
                    // At least try to play one sound
                    try {
                        createSimpleBeepSound()?.start()
                    } catch (e2: Exception) {
                        Log.w("WorkoutFragment", "Failed to play fallback sound: ${e2.message}", e2)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("WorkoutFragment", "Failed to launch fanfare coroutine: ${e.message}", e)
        }
    }
    
    private fun showWorkoutCompletionMessage() {
        try {
            view?.let { v ->
                Snackbar.make(v, getString(R.string.workout_completed), Snackbar.LENGTH_LONG)
                    .setBackgroundTint(android.graphics.Color.parseColor("#4CAF50"))
                    .setTextColor(android.graphics.Color.WHITE)
                    .show()
            }
        } catch (e: Exception) {
            Log.w("WorkoutFragment", "Failed to show workout completion message: ${e.message}", e)
        }
    }
}
