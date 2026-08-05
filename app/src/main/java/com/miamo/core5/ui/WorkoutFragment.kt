package com.miamo.core5.ui

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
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
import com.miamo.core5.service.TextToSpeechManager
import com.miamo.core5.MainActivity
import com.miamo.core5.model.Exercise
import com.miamo.core5.model.UserProfile
import androidx.appcompat.widget.AppCompatTextView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import javax.inject.Inject
import java.util.Locale
import android.content.Context
import android.util.AttributeSet
import android.os.Build
import android.media.AudioAttributes
import android.provider.Settings
import android.view.WindowManager
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.graphics.Color
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.card.MaterialCardView

/**
 * Custom TextView that properly handles performClick() for accessibility
 * when using setOnTouchListener
 */
class ClickableTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr) {
    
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
    private val viewModel: WorkoutViewModel by activityViewModels()
    private var userProfileViewModel: UserProfileViewModel? = null
    private var exerciseList: List<Exercise> = emptyList()
    private var selectedExercise: Exercise? = null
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
    
    // Text-to-Speech manager for voice announcements
    private var textToSpeechManager: TextToSpeechManager? = null
    private var isTextToSpeechEnabled = false
    
    // Exercise names that support voice commands (only handstand)
    private val VOICE_COMMAND_EXERCISES = setOf("handstand", "handstands")
    
    // UI elements - declared as class properties to avoid duplicate findViewById calls
    private lateinit var timerCounter: ClickableTextView
    private lateinit var voiceCommandButton: MaterialButton
    private lateinit var voiceCommandButtonLayout: LinearLayout
    
    // Flag to track if view is ready for voice command button updates
    private var isViewReady = false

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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                soundPool = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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
            Log.w("WorkoutFragment", "Failed to initialize sound pool: ${e.message}", e)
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
            Log.w("WorkoutFragment", "Failed to initialize automatic counter: ${e.message}", e)
            isAutomaticCountingEnabled = false
        }
    }
    
    private fun initializeVoiceCommandManager() {
        try {
            val hasPermission = voiceCommandManager?.checkMicrophonePermission() == true || 
                                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

            if (voiceCommandManager == null) {
                voiceCommandManager = VoiceCommandManager(requireContext())
                voiceCommandManager?.initialize() // Initialize the speech recognizer etc.
                
                // Set up voice command callback
                voiceCommandManager?.onVoiceCommand = { command, action ->
                    handleVoiceCommand(command, action)
                }
                Log.d("WorkoutFragment", "Voice Command Manager instantiated and initialized.")
            }

            // Only enable voice commands if permission is granted
            if (hasPermission) {
                // Permission exists, but we don't enable voice commands here
                // The loadSelectedProfile method will handle enabling based on profile settings
                Log.d("WorkoutFragment", "Voice Command Manager initialized - microphone permission exists.")
            } else {
                Log.w("WorkoutFragment", "Voice Command Manager initialized, but microphone permission NOT granted. VCM commands disabled.")
                voiceCommandManager?.setVoiceCommandsEnabled(false) // Ensure it's off in VCM
                isVoiceCommandsEnabled = false
            }

        } catch (e: Exception) {
            Log.e("WorkoutFragment", "Error initializing/setting up Voice Command Manager: ${e.message}", e)
            isVoiceCommandsEnabled = false
        }
    }
    
    private fun initializeTextToSpeechManager() {
        try {
            textToSpeechManager = TextToSpeechManager(requireContext())
            textToSpeechManager?.initialize()
            
            // Setze den Initialisierungs-Callback
            textToSpeechManager?.onInitialized = { success ->
                if (success) {
                    Log.d("WorkoutFragment", "Text-to-Speech Manager erfolgreich initialisiert")
                    // Aktiviere Text-to-Speech standardmäßig
                    textToSpeechManager?.setEnabled(true)
                    isTextToSpeechEnabled = true
                } else {
                    Log.e("WorkoutFragment", "Text-to-Speech Manager Initialisierung fehlgeschlagen")
                    isTextToSpeechEnabled = false
                }
            }
            
            Log.d("WorkoutFragment", "Text-to-Speech Manager initialisiert")
        } catch (e: Exception) {
            Log.e("WorkoutFragment", "Fehler bei Text-to-Speech Manager Initialisierung: ${e.message}", e)
            textToSpeechManager = null
            isTextToSpeechEnabled = false
        }
    }
    
    private fun cleanupVoiceCommandManager() {
        try {
            voiceCommandManager?.setContextuallyActive(null, false)
            voiceCommandManager?.stopListening()
            voiceCommandManager?.cleanup()
            voiceCommandManager = null
            isVoiceCommandsEnabled = false
        } catch (e: Exception) {
            Log.w("WorkoutFragment", "Failed to cleanup voice command manager: ${e.message}", e)
        }
    }
    
    private fun cleanupTextToSpeechManager() {
        try {
            textToSpeechManager?.stop()
            textToSpeechManager?.cleanup()
            textToSpeechManager = null
            isTextToSpeechEnabled = false
        } catch (e: Exception) {
            Log.w("WorkoutFragment", "Failed to cleanup text-to-speech manager: ${e.message}", e)
        }
    }
    
    /**
     * Loads the selected profile and manages voice command state based on profile settings and permissions.
     * Note: This fragment doesn't have a testVoiceButton, but manages the VoiceCommandManager state.
     * 
     * @param profile The user profile to load
     */
    private fun loadSelectedProfile(profile: UserProfile) {
        Log.d("WorkoutFragment", "loadSelectedProfile: profile.voiceCommands=${profile.voiceCommands}, pocketCounting=${profile.pocketCounting}")
        
        // Update automatic counting state from profile
        isAutomaticCountingEnabled = profile.pocketCounting
        if (isAutomaticCountingEnabled) {
            // Check if current exercise supports it
            selectedExercise?.let { exercise ->
                if (exercise.name.lowercase() in listOf("squats", "push-ups", "pull-ups")) {
                    startAutomaticCounting()
                }
            }
        } else {
            stopAutomaticCounting()
        }

        if (profile.voiceCommands) {
            // Check permission before enabling voice commands
            val hasPermission = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            Log.d("WorkoutFragment", "loadSelectedProfile: hasPermission=$hasPermission")
            
            if (hasPermission) {
                // Ensure VCM is initialized and ready
                if (voiceCommandManager == null) {
                    Log.d("WorkoutFragment", "loadSelectedProfile: Initializing VoiceCommandManager")
                    initializeVoiceCommandManager()
                }
                
                // Initialize Text-to-Speech Manager
                if (textToSpeechManager == null) {
                    Log.d("WorkoutFragment", "loadSelectedProfile: Initializing TextToSpeechManager")
                    initializeTextToSpeechManager()
                }
                
                // Only enable if VCM is properly initialized and has permission
                if (voiceCommandManager != null) {
                    voiceCommandManager?.setVoiceCommandsEnabled(true)
                    isVoiceCommandsEnabled = true
                    
                    Log.d("WorkoutFragment", "loadSelectedProfile: VoiceCommandManager initialized, voiceCommandsEnabled=$isVoiceCommandsEnabled")
                    
                    // Start voice commands if we have a supported exercise selected
                    selectedExercise?.let { exercise ->
                        if (isExerciseVoiceEnabled(exercise.name)) {
                            Log.d("WorkoutFragment", "loadSelectedProfile: Starting voice commands for exercise: ${exercise.name}")
                            startVoiceCommands()
                        }
                    }
                    Log.d("WorkoutFragment", "Voice Commands enabled - microphone permission exists and profile setting is on.")
                } else {
                    Log.w("WorkoutFragment", "loadSelectedProfile: VoiceCommandManager failed to initialize")
                }
            } else {
                // Permission not granted, even if setting is on.
                // Initialize VCM but keep commands disabled
                if (voiceCommandManager == null) {
                    Log.d("WorkoutFragment", "loadSelectedProfile: Initializing VoiceCommandManager (no permission)")
                    initializeVoiceCommandManager()
                }
                
                // Initialize Text-to-Speech Manager (doesn't need microphone permission)
                if (textToSpeechManager == null) {
                    Log.d("WorkoutFragment", "loadSelectedProfile: Initializing TextToSpeechManager (no permission)")
                    initializeTextToSpeechManager()
                }
                isVoiceCommandsEnabled = false
                Log.w("WorkoutFragment", "Voice Commands disabled - microphone permission not granted despite profile setting being on.")
            }
        } else {
            // Profile setting is off - cleanup and disable
            cleanupVoiceCommandManager()
            cleanupTextToSpeechManager()
            isVoiceCommandsEnabled = false
            Log.d("WorkoutFragment", "Voice Commands disabled - profile setting is off.")
        }
        
        Log.d("WorkoutFragment", "loadSelectedProfile: Final state - isVoiceCommandsEnabled=$isVoiceCommandsEnabled, voiceCommandManager=${voiceCommandManager != null}")
        
        // Update voice command button state after profile changes
        updateVoiceCommandButtonState()
    }
    
    private fun startAutomaticCounting() {
        if (isAutomaticCountingEnabled && automaticCounter != null) {
            try {
                // Apply current exercise settings from profile
                val profile = getUserProfileViewModel().activeProfile.value
                profile?.let {
                    val exerciseName = selectedExercise?.name?.lowercase() ?: ""
                    val (sensitivity, threshold, type) = when {
                        exerciseName.contains("squat") -> Triple(it.squatSensitivity, it.squatThreshold, com.miamo.core5.ml.MLExerciseDetector.ExerciseType.SQUAT)
                        exerciseName.contains("push") -> Triple(it.pushupSensitivity, it.pushupThreshold, com.miamo.core5.ml.MLExerciseDetector.ExerciseType.PUSHUP)
                        exerciseName.contains("pull") -> Triple(it.pullupSensitivity, it.pullupThreshold, com.miamo.core5.ml.MLExerciseDetector.ExerciseType.PULLUP)
                        else -> Triple(0.5f, 0.7f, com.miamo.core5.ml.MLExerciseDetector.ExerciseType.UNKNOWN)
                    }
                    automaticCounter?.updateSettings(sensitivity, threshold, type)
                }

                automaticCounter?.start()
                
                showSnackbar("Automatic counting enabled - Phone in pocket mode active!")
            } catch (e: Exception) {
                // Log automatic counting start errors for debugging
                Log.w("WorkoutFragment", "Failed to start automatic counting: ${e.message}", e)
                isAutomaticCountingEnabled = false
            }
        }
    }
    
    private fun stopAutomaticCounting() {
        try {
            automaticCounter?.stop()
            
        } catch (e: Exception) {
            // Log automatic counting stop errors for debugging
            Log.w("WorkoutFragment", "Failed to stop automatic counting: ${e.message}", e)
        }
    }
    
    private fun updateVoiceCommandContext(exerciseName: String?) {
        currentExerciseName = exerciseName
        val shouldActivate = exerciseName != null && isExerciseVoiceEnabled(exerciseName)
        
        Log.d("WorkoutFragment", "updateVoiceCommandContext: exerciseName=$exerciseName, shouldActivate=$shouldActivate, isVoiceCommandsEnabled=$isVoiceCommandsEnabled")
        
        voiceCommandManager?.setContextuallyActive(exerciseName, shouldActivate)
        
        if (shouldActivate && isVoiceCommandsEnabled) {
            // Voice commands are now only prepared, not automatically activated
            // The user must manually activate them via the button
            Log.d("WorkoutFragment", "Voice commands prepared for $exerciseName - waiting for user activation")
        }
        
        // Update the voice command button state
        updateVoiceCommandButtonState()
    }
    
    private fun isExerciseVoiceEnabled(exerciseName: String): Boolean {
        val exerciseLower = exerciseName.lowercase()
        val result = VOICE_COMMAND_EXERCISES.any { supportedExercise ->
            exerciseLower.contains(supportedExercise)
        }
        Log.d("WorkoutFragment", "isExerciseVoiceEnabled: exerciseName='$exerciseName', exerciseLower='$exerciseLower', result=$result")
        // Only handstand exercises support voice commands
        return result
    }
    
    private fun prepareVoiceCommands() {
        if (isVoiceCommandsEnabled && voiceCommandManager != null) {
            try {
                // Voice Commands werden jetzt kontextuell durch updateVoiceCommandContext() gesteuert
                updateVoiceCommandContext(currentExerciseName)
                
                // Update button state after preparing
                updateVoiceCommandButtonState()
            } catch (e: Exception) {
                // Log voice command preparation errors for debugging
                Log.w("WorkoutFragment", "Failed to prepare voice commands: ${e.message}", e)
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
    
    private fun startVoiceCommands() {
        if (isVoiceCommandsEnabled && voiceCommandManager != null) {
            try {
                // Start listening for voice commands
                voiceCommandManager?.startListening()
                
                showSnackbar("Voice commands aktiviert - Höre auf Befehle")
                
                // Update button state after starting
                updateVoiceCommandButtonState()
            } catch (e: Exception) {
                // Log voice command start errors for debugging
                Log.w("WorkoutFragment", "Failed to start voice commands: ${e.message}", e)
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
            
            // Update button state after stopping
            updateVoiceCommandButtonState()
            
        } catch (e: Exception) {
            Log.w("WorkoutFragment", "Failed to stop voice commands: ${e.message}", e)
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
            // Safety check: ensure we have a selected exercise
            if (selectedExercise == null) {
                showSnackbar("No exercise selected. Please select an exercise first.")
                return
            }
            
            when (action) {
                "start_workout" -> {
                    // For timed exercises (like plank), start the timer
                    if (selectedExercise?.type == "timed") {
                        viewModel.startCountdown()
                        showSnackbar("Voice command: Workout started!")
                    } else if (viewModel.isWorkoutMode.value != true) {
                        // For rep exercises, start workout mode
                        viewModel.startWorkoutMode()
                        acquireWakeLock()
                        showSnackbar("Voice command: Workout started!")
                    }
                }
                "stop_workout" -> {
                    if (viewModel.isWorkoutMode.value == true) {
                        viewModel.endWorkoutMode()
                        releaseWakeLock()
                        showSnackbar("Voice command: Workout stopped!")
                    }
                }
                "start_timer" -> {
                    // For timed exercises, trigger the countdown (safer for Handstand)
                    if (selectedExercise?.type == "timed") {
                        viewModel.startCountdown()
                        showSnackbar("Voice command: Starting timer with countdown...")
                    } else if (viewModel.isWorkoutMode.value != true) {
                        // For rep exercises, start workout mode instead
                        viewModel.startWorkoutMode()
                        acquireWakeLock()
                        showSnackbar("Voice command: Workout started!")
                    }
                }
                "stop_timer" -> {
                    // For timed exercises, pause the timer
                    if (selectedExercise?.type == "timed") {
                        if (viewModel.isTimerRunning.value == true) {
                            viewModel.pauseTimer()
                        }
                        showSnackbar("Voice command: Timer stopped!")
                    } else if (viewModel.isWorkoutMode.value == true) {
                        // For workout mode, end the workout
                        viewModel.endWorkoutMode()
                        releaseWakeLock()
                        showSnackbar("Voice command: Workout stopped!")
                    }
                }

                "pause_timer" -> {
                    // For timed exercises, pause the timer
                    if (selectedExercise?.type == "timed" && viewModel.isTimerRunning.value == true) {
                        viewModel.pauseTimer()
                        showSnackbar("Voice command: Timer paused!")
                    } else {
                        showSnackbar("Voice command: Timer paused!")
                    }
                }

                "finish_workout" -> {
                    if (viewModel.isWorkoutMode.value == true) {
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
            val notification = Settings.System.DEFAULT_NOTIFICATION_URI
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
            val powerManager = requireContext().getSystemService(Context.POWER_SERVICE) as PowerManager
            
            // Acquire CPU wake lock for workout processing
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE,
                "Core5:WorkoutWakeLock"
            )
            wakeLock?.acquire(10*60*1000L) // 10 minutes timeout
            
            // Use modern FLAG_KEEP_SCREEN_ON to keep screen on
            requireActivity().window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            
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
                requireActivity().window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                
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
                        requireActivity().window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        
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
                requireActivity().window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                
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
        val buttonMyPlans = view.findViewById<MaterialButton>(R.id.button_my_plans)

        val buttonNextExercise = view.findViewById<MaterialButton>(R.id.button_next_exercise)
        val progressBar = view.findViewById<LinearProgressIndicator>(R.id.progress_workout)
        val textWorkoutProgress = view.findViewById<TextView>(R.id.text_workout_progress)
        val textRoundProgress = view.findViewById<TextView>(R.id.text_round_progress)
        val textSetProgress = view.findViewById<TextView>(R.id.text_set_progress)
        val layoutWorkoutProgress = view.findViewById<MaterialCardView>(R.id.layout_workout_progress)
        
        // Voice command button
        voiceCommandButton = view.findViewById<MaterialButton>(R.id.button_voice_command)
        voiceCommandButtonLayout = view.findViewById<LinearLayout>(R.id.layout_voice_command_button)
        
        // Mark view as ready for voice command button updates
        isViewReady = true
        
        // Trigger any pending voice command button updates now that view is ready
        if (selectedExercise != null && voiceCommandManager != null) {
            updateVoiceCommandButtonState()
        }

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
        
        // Voice command manager will be initialized in loadSelectedProfile based on profile settings and permissions
        
        // Observe user profile to enable/disable voice commands
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                getUserProfileViewModel().activeProfile.collectLatest { profile ->
                    profile?.let { activeProfile ->
                        loadSelectedProfile(activeProfile)
                    }
                }
            }
        }
        
        // Set the profile ID for workout sessions
        val profileId = getUserProfileViewModel().activeProfile.value?.id
        if (profileId != null) {
            viewModel.setProfileId(profileId)
            Log.d("WorkoutFragment", "Profile ID set to: $profileId")
            
            // Load the current profile to initialize voice commands
            getUserProfileViewModel().activeProfile.value?.let { profile ->
                loadSelectedProfile(profile)
            }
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
                    MotionEvent.ACTION_DOWN -> {
                        // Visual feedback on touch down
                        timerCounter.alpha = 0.8f
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        // Increment on touch up based on exercise type
                        when (selectedExercise?.name?.lowercase()) {
                            "push-ups" -> {
                                extendScreenTimeout() // Extend screen timeout on touch interaction
                                viewModel.incrementRep()
                                timerCounter.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                timerCounter.alpha = 1.0f
                                playPushupSound()
                                // Note: performClick() removed to prevent double counting
                            }
                            "squats" -> {
                                extendScreenTimeout() // Extend screen timeout on touch interaction
                                viewModel.incrementRep()
                                timerCounter.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                timerCounter.alpha = 1.0f
                                playSquatSound()
                                // Note: performClick() removed to prevent double counting
                            }
                            "pull-ups" -> {
                                extendScreenTimeout() // Extend screen timeout on touch interaction
                                viewModel.incrementRep()
                                timerCounter.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                timerCounter.alpha = 1.0f
                                playPullupSound()
                                // Note: performClick() removed to prevent double counting
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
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
            if (viewModel.isWorkoutMode.value == true) {
                // ...
            }
        }

        buttonMyPlans.setOnClickListener {
            findNavController().navigate(R.id.action_workout_to_planList)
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
                val exerciseName = selectedExercise?.name?.lowercase() ?: ""
                val supportsAutomatic = exerciseName in listOf("squats", "push-ups", "pull-ups")
                
                if (supportsAutomatic && isAutomaticCountingEnabled) {
                    // Start automatic counting if supported and enabled in profile
                    startAutomaticCounting()
                    touchIndicator.visibility = View.VISIBLE
                    touchIndicator.text = getString(R.string.pocket_counting_active)
                    touchIndicator.textSize = 16f
                } else {
                    // Stop automatic counting if not supported or disabled in profile
                    stopAutomaticCounting()
                    
                    // Show manual instructions
                    touchIndicator.visibility = View.VISIBLE
                    when (exerciseName) {
                        "push-ups" -> touchIndicator.text = getString(R.string.tap_circle_count_push_ups)
                        "squats" -> touchIndicator.text = getString(R.string.tap_circle_count_squats)
                        "pull-ups" -> touchIndicator.text = getString(R.string.tap_circle_count_pull_ups)
                        else -> touchIndicator.text = getString(R.string.use_buttons_count, selectedExercise?.name ?: "")
                    }
                    touchIndicator.textSize = 16f
                }

                // Update voice command button state
                updateVoiceCommandButtonState()
                
                // Configure touch area
                val isTouchSupported = exerciseName in listOf("push-ups", "squats", "pull-ups")
                if (isTouchSupported) {
                    timerCounter.isClickable = true
                    timerCounter.isFocusable = true
                    timerCounter.background = AppCompatResources.getDrawable(requireContext(), R.drawable.counter_background)
                    timerCounter.elevation = 12f
                    timerCounter.isHapticFeedbackEnabled = true
                    timerCounter.isSoundEffectsEnabled = true
                } else {
                    timerCounter.isClickable = false
                    timerCounter.isFocusable = false
                    timerCounter.background = null
                    timerCounter.elevation = 0f
                }

                workoutTimer.visibility = View.VISIBLE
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
                
                // Hide voice command button for non-rep exercises
                voiceCommandButtonLayout.visibility = View.GONE
            }
        }

        // Helper to update UI on exercise selection
        fun selectExercise(
            exercise: Exercise,
            pictogram: ImageView,
            name: TextView,
            buttonIncrement: MaterialButton,
            buttonDecrement: MaterialButton,
            timerCounter: ClickableTextView,
            workoutTimer: TextView
        ) {
            
            Log.d("WorkoutFragment", "selectExercise: ${exercise.name} (${exercise.type})")
            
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
            val supportsVoiceCommands = isExerciseVoiceEnabled(exercise.name)
            Log.d("WorkoutFragment", "selectExercise: supportsVoiceCommands=$supportsVoiceCommands, isVoiceCommandsEnabled=$isVoiceCommandsEnabled")
            
            if (supportsVoiceCommands && isVoiceCommandsEnabled) {
                Log.d("WorkoutFragment", "selectExercise: Preparing voice commands for ${exercise.name} - user must manually activate")
                prepareVoiceCommands()
                
            } else if (!supportsVoiceCommands && isVoiceCommandsEnabled) {
                Log.d("WorkoutFragment", "selectExercise: Stopping voice commands for ${exercise.name}")
                stopVoiceCommands()
                
            } else if (supportsVoiceCommands && !isVoiceCommandsEnabled) {
                Log.d("WorkoutFragment", "selectExercise: Voice commands supported but not enabled for ${exercise.name}")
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
            
            // Update voice command button state for the new exercise
            updateVoiceCommandButtonState()
            
            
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
                        
                        val currentSelection = viewModel.selectedExercise.value
                        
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
                        } else if (currentSelection != null) {
                            Log.d("WorkoutFragment", "Using existing selection: ${currentSelection.name}")
                            dropdown.setText(currentSelection.name, false)
                            // Note: selectExercise will be called by the selectedExercise observer
                        } else if (!viewModel.isWorkoutMode.value) {
                            Log.d("WorkoutFragment", "No selection and NOT in workout mode. Applying default: ${exercises[0].name}")
                            // Default behavior - select first exercise only if nothing is selected AND not in workout mode
                            dropdown.setText(exercises[0].name, false)
                            selectExercise(exercises[0], pictogram, name, buttonIncrement, buttonDecrement, timerCounter, workoutTimer)
                        } else {
                            Log.d("WorkoutFragment", "In workout mode but no exercise selected yet. Waiting for plan...")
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
                    Log.d("WorkoutFragment", "selectedExercise emission: ${exercise?.name}")
                    exercise?.let { 
                        selectedExercise = it
                        
                        // Update Voice Command context based on selected exercise
                        updateVoiceCommandContext(it.name)
                        
                        // Synchronize dropdown text to avoid "Handstand" being visible if another exercise is active
                        dropdown.setText(it.name, false)
                        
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
                        
                        // Announce plank time at specific intervals
                        if (selectedExercise?.name?.lowercase()?.contains("plank") == true) {
                            textToSpeechManager?.announcePlankTime(seconds)
                        }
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
        
        // Voice command button click listener
        voiceCommandButton.setOnClickListener {
            extendScreenTimeout() // Extend screen timeout on user interaction
            toggleVoiceCommands()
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
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.currentPlan.collectLatest { plan ->
                    if (plan != null) {
                        textRoundProgress.text = plan.name
                        textSetProgress.visibility = View.VISIBLE
                    } else {
                        textSetProgress.visibility = View.GONE
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(viewModel.currentSet, viewModel.totalSets) { set, total ->
                    Pair(set, total)
                }.collectLatest { (set, total) ->
                    textSetProgress.text = getString(R.string.current_set_label, set, total)
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(viewModel.currentRound, viewModel.currentExerciseIndex) { round, index ->
                    Pair(round, index)
                }.collectLatest { (round, index) ->
                    val totalExercises = exerciseList.size
                    if (viewModel.currentPlan.value == null) {
                        textRoundProgress.text = getString(R.string.round_progress_format, round, 3)
                    }
                    textWorkoutProgress.text = getString(R.string.round_exercise_progress, round, index + 1, totalExercises)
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
        // Stop automatic counting when leaving the fragment
        stopAutomaticCounting()
        
        // Stop Voice Commands when fragment is not visible
        voiceCommandManager?.setContextuallyActive(null, false)
        
        // Update voice command button state
        updateVoiceCommandButtonState()
    }
    
    override fun onResume() {
        super.onResume()
        // Re-enable automatic counting if supported and enabled
        val exerciseName = selectedExercise?.name?.lowercase() ?: ""
        if (isAutomaticCountingEnabled && exerciseName in listOf("squats", "push-ups", "pull-ups")) {
            startAutomaticCounting()
        }

        // Reactive Voice Commands for current exercise
        updateVoiceCommandContext(currentExerciseName)
        
        // Update voice command button state
        updateVoiceCommandButtonState()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        releaseWakeLock()
        
        // Stop automatic counting
        stopAutomaticCounting()
        
        // Stop voice commands
        stopVoiceCommands()
        voiceCommandManager?.cleanup()
        
        // Stop text-to-speech
        textToSpeechManager?.stop()
        textToSpeechManager?.cleanup()
        
        // Update voice command button state
        updateVoiceCommandButtonState()
        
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
                                    .setBackgroundTint(Color.parseColor("#4CAF50"))
                .setTextColor(Color.WHITE)
                    .show()
            }
        } catch (e: Exception) {
            Log.w("WorkoutFragment", "Failed to show workout completion message: ${e.message}", e)
        }
    }
    
    private fun toggleVoiceCommands() {
        try {
            if (voiceCommandManager?.isVoiceCommandsEnabled() == true && voiceCommandManager != null) {
                // Toggle voice commands on/off
                if (voiceCommandManager?.isListening() == true) {
                    // Stop listening
                    voiceCommandManager?.stopListening()
                    voiceCommandButton.text = getString(R.string.activate_voice_commands)
                    showSnackbar(getString(R.string.voice_commands_inactive))
                } else {
                    // Start listening
                    voiceCommandManager?.startListening()
                    voiceCommandButton.text = getString(R.string.deactivate_voice_commands)
                    showSnackbar(getString(R.string.voice_commands_active))
                }
                
                // Update button state after toggle
                updateVoiceCommandButtonState()
            } else {
                // Voice commands not available
                val message = if (voiceCommandManager == null) {
                    "Voice command manager not initialized"
                } else if (voiceCommandManager?.isVoiceCommandsEnabled() != true) {
                    "Voice commands not enabled in profile settings"
                } else {
                    "Voice commands not available. Check microphone permission and profile settings."
                }
                showSnackbar(message)
                Log.w("WorkoutFragment", "Voice commands not available: $message")
            }
        } catch (e: Exception) {
            Log.w("WorkoutFragment", "Failed to toggle voice commands: ${e.message}", e)
            showSnackbar("Error toggling voice commands")
        }
    }
    
    private fun updateVoiceCommandButtonState() {
        try {
            // Check if view is ready for updates
            if (!isViewReady) {
                Log.w("WorkoutFragment", "View not ready yet, deferring voice command button update")
                return
            }
            
            val isHandstand = selectedExercise?.name?.lowercase() in listOf("handstand", "handstands")
            val voiceCommandsEnabled = voiceCommandManager?.isVoiceCommandsEnabled() == true
            val voiceManagerInitialized = voiceCommandManager != null
            
            // Log voice command button state update
            Log.d("WorkoutFragment", "updateVoiceCommandButtonState: isHandstand=$isHandstand, voiceCommandsEnabled=$voiceCommandsEnabled, voiceManagerInitialized=$voiceManagerInitialized")
            
            if (isHandstand && voiceCommandsEnabled && voiceManagerInitialized) {
                voiceCommandButtonLayout.visibility = View.VISIBLE
                
                // Update button text based on current listening state
                voiceCommandButton.text = if (voiceCommandManager?.isListening() == true) {
                    getString(R.string.deactivate_voice_commands)
                } else {
                    getString(R.string.activate_voice_commands)
                }
                
                Log.d("WorkoutFragment", "Voice command button visible for handstand exercise")
            } else {
                voiceCommandButtonLayout.visibility = View.GONE
                
                if (isHandstand) {
                    Log.d("WorkoutFragment", "Voice command button hidden for handstand: voiceCommandsEnabled=$voiceCommandsEnabled, voiceManagerInitialized=$voiceManagerInitialized")
                }
            }
        } catch (e: Exception) {
            Log.w("WorkoutFragment", "Failed to update voice command button state: ${e.message}", e)
            if (isViewReady) {
                voiceCommandButtonLayout.visibility = View.GONE
            }
        }
    }
}
