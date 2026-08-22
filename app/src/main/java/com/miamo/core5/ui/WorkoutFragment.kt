package com.miamo.core5.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.view.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.MainActivity
import com.miamo.core5.R
import com.miamo.core5.model.Exercise
import com.miamo.core5.model.UserProfile
import com.miamo.core5.service.BackupService
import com.miamo.core5.service.TextToSpeechManager
import com.miamo.core5.service.VoiceCommandManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WorkoutFragment : BaseFragment() {
    private val viewModel: WorkoutViewModel by activityViewModels()
    private var userProfileViewModel: UserProfileViewModel? = null
    
    private var wakeLock: PowerManager.WakeLock? = null
    private var screenTimeoutJob: kotlinx.coroutines.Job? = null
    
    private var soundPool: SoundPool? = null
    private var pushupSoundId: Int = 0
    private var squatSoundId: Int = 0
    private var pullupSoundId: Int = 0
    private var whistleSoundId: Int = 0
    
    private var automaticCounter: AutomaticExerciseCounter? = null
    private var isAutomaticCountingEnabled = false
    
    private var voiceCommandManager: VoiceCommandManager? = null
    private var isVoiceCommandsEnabled = false

    private var ttsManager: TextToSpeechManager? = null
    private var isAudioCoachEnabled = true

    @Inject
    lateinit var backupService: BackupService
    
    private fun getUserProfileViewModel(): UserProfileViewModel {
        if (userProfileViewModel == null) {
            userProfileViewModel = (requireActivity() as MainActivity).getSharedUserProfileViewModel()
        }
        return userProfileViewModel!!
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val exercises by viewModel.exercises.collectAsState()
                val selectedExercise by viewModel.selectedExercise.collectAsState()
                val currentRepCount by viewModel.currentRepCount.collectAsState()
                val timerSeconds by viewModel.timerSeconds.collectAsState()
                val isTimerRunning by viewModel.isTimerRunning.collectAsState()
                val isWorkoutMode by viewModel.isWorkoutMode.collectAsState()
                val workoutProgress by viewModel.workoutProgress.collectAsState()
                val currentRound by viewModel.currentRound.collectAsState()
                val currentSet by viewModel.currentSet.collectAsState()
                val totalSets by viewModel.totalSets.collectAsState()
                val targetValue by viewModel.targetValue.collectAsState()
                val currentPlan by viewModel.currentPlan.collectAsState()
                val currentExerciseIndex by viewModel.currentExerciseIndex.collectAsState()
                val isCountdownActive by viewModel.isCountdownActive.collectAsState()
                val countdownSeconds by viewModel.countdownSeconds.collectAsState()
                val isRegenerationActive by viewModel.isRegenerationActive.collectAsState()
                val regenerationSeconds by viewModel.regenerationSeconds.collectAsState()
                
                val isVoiceListening = voiceCommandManager?.isListening() ?: false

                WorkoutScreen(
                    exercises = exercises,
                    selectedExercise = selectedExercise,
                    currentRepCount = currentRepCount,
                    timerSeconds = timerSeconds,
                    isTimerRunning = isTimerRunning,
                    isWorkoutMode = isWorkoutMode,
                    workoutProgress = workoutProgress,
                    currentRound = currentRound,
                    currentSet = currentSet,
                    totalSets = totalSets,
                    targetValue = targetValue,
                    currentPlan = currentPlan,
                    currentExerciseIndex = currentExerciseIndex,
                    isCountdownActive = isCountdownActive,
                    countdownSeconds = countdownSeconds,
                    isRegenerationActive = isRegenerationActive,
                    regenerationSeconds = regenerationSeconds,
                    isAutomaticCountingEnabled = isAutomaticCountingEnabled,
                    isVoiceCommandsEnabled = isVoiceCommandsEnabled,
                    isVoiceListening = isVoiceListening,
                    onExerciseSelected = { viewModel.selectExercise(it) },
                    onStartClick = { extendScreenTimeout(); viewModel.startCountdown() },
                    onPauseClick = { extendScreenTimeout(); viewModel.pauseTimer() },
                    onResetClick = { handleReset() },
                    onIncrementClick = { extendScreenTimeout(); if (selectedExercise?.type == "rep") viewModel.incrementRep() },
                    onDecrementClick = { extendScreenTimeout(); if (selectedExercise?.type == "rep") viewModel.decrementRep() },
                    onLogClick = { handleManualLog() },
                    onToggleWorkoutMode = { 
                        if (viewModel.isWorkoutMode.value) viewModel.endWorkoutMode() 
                        else viewModel.startWorkoutMode() 
                    },
                    onMyPlansClick = { findNavController().navigate(R.id.action_workout_to_planList) },
                    onNextExerciseClick = { viewModel.nextExercise() },
                    onToggleVoiceCommands = { toggleVoiceCommands() },
                    onCounterTouch = { handleCounterTouch() },
                    onSkipRegeneration = { viewModel.skipRegeneration() }
                )
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initializeSoundPool()
        initializeAutomaticCounter()
        initializeTTSManager()
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                getUserProfileViewModel().activeProfile.collectLatest { profile ->
                    profile?.let { 
                        viewModel.setProfileId(it.id)
                        loadSelectedProfile(it) 
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.selectedExercise.collectLatest { exercise ->
                    voiceCommandManager?.setContextuallyActive(exercise?.name, exercise != null)
                }
            }
        }

        observeEvents()
        viewModel.loadExercises()
    }

    private fun initializeTTSManager() {
        ttsManager = TextToSpeechManager(requireContext()).apply {
            initialize()
            setEnabled(true)
        }
    }

    private fun observeEvents() {
        // Audio Coach Announcements
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observe exercise selection
                viewModel.selectedExercise.collectLatest { exercise ->
                    if (isAudioCoachEnabled && exercise != null && viewModel.isWorkoutMode.value) {
                        ttsManager?.announceExerciseStart(
                            exercise.name,
                            viewModel.currentSet.value,
                            viewModel.totalSets.value
                        )
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observe timer for time-based announcements
                viewModel.timerSeconds.collectLatest { seconds ->
                    if (isAudioCoachEnabled && viewModel.selectedExercise.value?.type == "timed" && viewModel.isTimerRunning.value) {
                        val target = viewModel.targetValue.value
                        if (target > 0) {
                            val remaining = target - seconds
                            if (seconds == target / 2) {
                                ttsManager?.announceHalfway()
                            }
                            ttsManager?.announceTimeRemaining(remaining)
                        }
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observe regeneration for rest announcements
                viewModel.isRegenerationActive.collectLatest { isActive ->
                    if (isAudioCoachEnabled && isActive) {
                        ttsManager?.announceRest(viewModel.regenerationSeconds.value)
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.countdownSeconds.collectLatest { seconds ->
                    if (viewModel.isCountdownActive.value && seconds == 0) {
                        playWhistleSound()
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.regenerationSeconds.collectLatest { seconds ->
                    if (viewModel.isRegenerationActive.value && seconds == 0) {
                        playWhistleSound()
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.logSuccess.collectLatest { success ->
                    if (success) {
                        showSnackbar(getString(R.string.workout_logged))
                        backupService.autoBackupAsync(requireContext())
                    }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.workoutCompleted.collectLatest { completed ->
                    if (completed) {
                        val profileId = getUserProfileViewModel().activeProfile.value?.id
                        if (profileId != null) {
                            viewModel.logAllActiveExercises(profileId, "Full workout completed")
                        }
                        playWorkoutCompletionFanfare()
                        
                        // Navigate to summary screen after a short delay to allow fanfare to play
                        delay(2000)
                        findNavController().navigate(R.id.action_workout_to_summary)
                    }
                }
            }
        }
        
        // WakeLock handling
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.isWorkoutMode.collectLatest { isMode ->
                    if (isMode) acquireWakeLock() else releaseWakeLock()
                }
            }
        }
    }

    private fun handleReset() {
        extendScreenTimeout()
        val profileId = getUserProfileViewModel().activeProfile.value?.id
        if (profileId != null) {
            viewModel.logAllActiveExercises(profileId, "Workout reset by user")
        }
        viewModel.reset()
    }

    private fun handleManualLog() {
        extendScreenTimeout()
        val profileId = getUserProfileViewModel().activeProfile.value?.id
        if (profileId != null) {
            viewModel.logCurrentWorkout(profileId, "Manual workout log")
        }
    }

    private fun handleCounterTouch() {
        val selectedExercise = viewModel.selectedExercise.value
        if (selectedExercise?.type == "rep") {
            extendScreenTimeout()
            viewModel.incrementRep()
            view?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            
            when (selectedExercise.name.lowercase()) {
                "push-ups" -> playPushupSound()
                "squats" -> playSquatSound()
                "pull-ups" -> playPullupSound()
            }
        }
    }

    private fun initializeSoundPool() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                soundPool = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    ).build()
            }
        } catch (e: Exception) {
            Log.w("WorkoutFragment", "Failed to initialize sound pool")
        }
    }

    private fun initializeAutomaticCounter() {
        automaticCounter = AutomaticExerciseCounter(
            context = requireContext(),
            onRepDetected = {
                viewModel.incrementRep()
                playRepSound()
            },
            onError = { showSnackbar("Automatic counting disabled: $it") }
        )
    }

    private fun loadSelectedProfile(profile: UserProfile) {
        isAutomaticCountingEnabled = profile.pocketCounting
        isAudioCoachEnabled = profile.audioCoach
        ttsManager?.setEnabled(isAudioCoachEnabled)
        
        if (isAutomaticCountingEnabled) {
            viewModel.selectedExercise.value?.let { exercise ->
                if (exercise.name.lowercase() in listOf("squats", "push-ups", "pull-ups")) {
                    startAutomaticCounting()
                }
            }
        } else {
            stopAutomaticCounting()
        }

        if (profile.voiceCommands) {
            val hasPermission = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                if (voiceCommandManager == null) initializeVoiceCommandManager()
                
                // Update context based on current exercise
                voiceCommandManager?.setContextuallyActive(
                    viewModel.selectedExercise.value?.name,
                    viewModel.selectedExercise.value != null
                )
                
                voiceCommandManager?.setVoiceCommandsEnabled(true)
                isVoiceCommandsEnabled = true
            } else {
                isVoiceCommandsEnabled = false
            }
        } else {
            cleanupVoiceCommandManager()
        }
    }

    private fun startAutomaticCounting() {
        if (isAutomaticCountingEnabled && automaticCounter != null) {
            val profile = getUserProfileViewModel().activeProfile.value
            profile?.let {
                val exerciseName = viewModel.selectedExercise.value?.name?.lowercase() ?: ""
                val (sensitivity, threshold, type) = when {
                    exerciseName.contains("squat") -> Triple(it.squatSensitivity, it.squatThreshold, com.miamo.core5.ml.MLExerciseDetector.ExerciseType.SQUAT)
                    exerciseName.contains("push") -> Triple(it.pushupSensitivity, it.pushupThreshold, com.miamo.core5.ml.MLExerciseDetector.ExerciseType.PUSHUP)
                    exerciseName.contains("pull") -> Triple(it.pullupSensitivity, it.pullupThreshold, com.miamo.core5.ml.MLExerciseDetector.ExerciseType.PULLUP)
                    else -> Triple(0.5f, 0.7f, com.miamo.core5.ml.MLExerciseDetector.ExerciseType.UNKNOWN)
                }
                automaticCounter?.updateSettings(sensitivity, threshold, type)
            }
            automaticCounter?.start()
            showSnackbar("Automatic counting enabled")
        }
    }

    private fun stopAutomaticCounting() {
        automaticCounter?.stop()
    }

    private fun initializeVoiceCommandManager() {
        voiceCommandManager = VoiceCommandManager(requireContext()).apply {
            initialize()
            onVoiceCommand = { command, action -> handleVoiceCommand(command, action) }
        }
    }

    private fun toggleVoiceCommands() {
        voiceCommandManager?.let { vcm ->
            if (vcm.isVoiceCommandsEnabled()) {
                if (vcm.isListening()) {
                    vcm.stopListening()
                    showSnackbar(getString(R.string.voice_commands_inactive))
                } else {
                    vcm.startListening()
                    showSnackbar(getString(R.string.voice_commands_active))
                }
            }
        }
    }

    private fun handleVoiceCommand(command: String, action: String) {
        Log.d("WorkoutFragment", "Handling voice command: $command -> $action")
        when (action) {
            "start_workout", "start_timer" -> {
                viewModel.startCountdown()
            }
            "stop_workout", "stop_timer", "finish_workout" -> {
                viewModel.endWorkoutMode()
            }
            "pause_workout", "pause_timer" -> {
                viewModel.pauseTimer()
            }
            "count_rep", "increment_counter" -> {
                viewModel.incrementRep()
            }
            "decrement_counter" -> {
                viewModel.decrementRep()
            }
            "reset_counter" -> {
                viewModel.reset()
            }
        }
    }

    private fun acquireWakeLock() {
        val powerManager = requireContext().getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Core5:WorkoutWakeLock")
        wakeLock?.acquire(10*60*1000L)
        requireActivity().window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        startScreenTimeoutJob()
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        requireActivity().window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        screenTimeoutJob?.cancel()
    }

    private fun startScreenTimeoutJob() {
        screenTimeoutJob?.cancel()
        screenTimeoutJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(5 * 60 * 1000L)
            requireActivity().window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun extendScreenTimeout() {
        requireActivity().window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        startScreenTimeoutJob()
    }

    private fun playWhistleSound() {
        if (soundPool != null && whistleSoundId != 0) {
            soundPool?.play(whistleSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
        } else createSimpleBeepSound()?.start()
    }

    private fun playPushupSound() {
        if (soundPool != null && pushupSoundId != 0) {
            soundPool?.play(pushupSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
        } else createSimpleBeepSound()?.start()
    }

    private fun playPullupSound() {
        if (soundPool != null && pullupSoundId != 0) {
            soundPool?.play(pullupSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
        } else createSimpleBeepSound()?.start()
    }

    private fun playSquatSound() {
        if (soundPool != null && squatSoundId != 0) {
            soundPool?.play(squatSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
        } else createSimpleBeepSound()?.start()
    }

    private fun playRepSound() {
        playSquatSound() // Fallback
    }

    private fun playWorkoutCompletionFanfare() {
        lifecycleScope.launch {
            playWhistleSound()
            delay(500)
            repeat(3) {
                playSquatSound()
                delay(300)
            }
            delay(200)
            playWhistleSound()
        }
    }

    private fun createSimpleBeepSound(): MediaPlayer? {
        return try {
            MediaPlayer.create(requireContext(), Settings.System.DEFAULT_NOTIFICATION_URI)
        } catch (e: Exception) { null }
    }

    private fun showSnackbar(message: String) {
        view?.let { Snackbar.make(it, message, Snackbar.LENGTH_SHORT).show() }
    }

    private fun cleanupVoiceCommandManager() {
        voiceCommandManager?.stopListening()
        voiceCommandManager?.cleanup()
        voiceCommandManager = null
        isVoiceCommandsEnabled = false
    }

    override fun onDestroyView() {
        super.onDestroyView()
        releaseWakeLock()
        stopAutomaticCounting()
        cleanupVoiceCommandManager()
        ttsManager?.cleanup()
        soundPool?.release()
    }
}
