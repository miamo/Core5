package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.miamo.core5.ui.BaseFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.slider.Slider
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import com.miamo.core5.ml.MLExerciseDetector
import com.miamo.core5.ui.WorkoutViewModel
import com.miamo.core5.ui.UserProfileViewModel
import java.util.Locale
import android.util.Log
import androidx.core.content.ContextCompat

class CalibrationFragment : BaseFragment() {
    
    companion object {
        private const val TAG = "CalibrationFragment"
    }
    
    private val workoutViewModel: WorkoutViewModel by activityViewModels()
    private val userProfileViewModel: UserProfileViewModel by activityViewModels()
    private var mlDetector: MLExerciseDetector? = null
    
    // UI elements
    private lateinit var sensitivitySlider: Slider
    private lateinit var thresholdSlider: Slider
    private lateinit var sensitivityValue: TextView
    private lateinit var thresholdValue: TextView
    private lateinit var calibrateButton: MaterialButton
    private lateinit var resetButton: MaterialButton
    private lateinit var statusText: TextView
    
    // Exercise selection buttons
    private lateinit var squatButton: MaterialButton
    private lateinit var pushupButton: MaterialButton
    private lateinit var pullupButton: MaterialButton
    
    // Current exercise being calibrated
    private var currentExercise: MLExerciseDetector.ExerciseType = MLExerciseDetector.ExerciseType.SQUAT
    
    // Calibration state
    private var isCalibrating = false
    private var calibrationStartTime: Long = 0L
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_calibration, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        try {
            initializeViews()
            setupListeners()
            initializeMLDetector()
            updateUI()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize CalibrationFragment: ${e.message}", e)
            showSnackbar("Failed to initialize calibration: ${e.message}")
        }
    }
    
    private fun initializeViews() {
        try {
            // Initialize all UI elements with proper error handling
            sensitivitySlider = view?.findViewById(R.id.slider_sensitivity) 
                ?: throw IllegalStateException("sensitivitySlider not found in layout")
            thresholdSlider = view?.findViewById(R.id.slider_threshold) 
                ?: throw IllegalStateException("thresholdSlider not found in layout")
            sensitivityValue = view?.findViewById(R.id.text_sensitivity_value) 
                ?: throw IllegalStateException("sensitivityValue not found in layout")
            thresholdValue = view?.findViewById(R.id.text_threshold_value) 
                ?: throw IllegalStateException("thresholdValue not found in layout")
            calibrateButton = view?.findViewById(R.id.button_calibrate) 
                ?: throw IllegalStateException("calibrateButton not found in layout")
            resetButton = view?.findViewById(R.id.button_reset_calibration) 
                ?: throw IllegalStateException("resetButton not found in layout")
            statusText = view?.findViewById(R.id.text_calibration_status) 
                ?: throw IllegalStateException("statusText not found in layout")
            
            // Exercise selection buttons
            squatButton = view?.findViewById(R.id.button_squat) 
                ?: throw IllegalStateException("squatButton not found in layout")
            pushupButton = view?.findViewById(R.id.button_push_up) 
                ?: throw IllegalStateException("pushupButton not found in layout")
            pullupButton = view?.findViewById(R.id.button_pull_up) 
                ?: throw IllegalStateException("pullupButton not found in layout")
            
            Log.d(TAG, "All UI elements initialized successfully")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize views: ${e.message}", e)
            throw IllegalStateException("Failed to initialize calibration views: ${e.message}")
        }
        
        // Load initial values from profile
        view?.post {
            loadCalibrationFromProfile()
        }
    }

    private fun loadCalibrationFromProfile() {
        try {
            val profile = userProfileViewModel.activeProfile.value ?: return
            val (sensitivity, threshold) = when (currentExercise) {
                MLExerciseDetector.ExerciseType.SQUAT -> profile.squatSensitivity to profile.squatThreshold
                MLExerciseDetector.ExerciseType.PUSHUP -> profile.pushupSensitivity to profile.pushupThreshold
                MLExerciseDetector.ExerciseType.PULLUP -> profile.pullupSensitivity to profile.pullupThreshold
                else -> 0.5f to 0.7f
            }
            
            sensitivitySlider.value = sensitivity
            thresholdSlider.value = threshold
            updateSliderValues()
            Log.d(TAG, "Calibration values loaded from profile for $currentExercise")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load calibration values: ${e.message}", e)
        }
    }
    
    private fun setupListeners() {
        try {
            // Slider listeners
            sensitivitySlider.addOnChangeListener { _, _, fromUser ->
                if (fromUser) {
                    updateSliderValues()
                    // Provide real-time feedback during calibration
                    if (isCalibrating) {
                        provideCalibrationFeedback()
                    }
                }
            }
            
            thresholdSlider.addOnChangeListener { _, _, fromUser ->
                if (fromUser) {
                    updateSliderValues()
                    // Provide real-time feedback during calibration
                    if (isCalibrating) {
                        provideCalibrationFeedback()
                    }
                }
            }
            
            // Button listeners
            calibrateButton.setOnClickListener {
                if (isCalibrating) {
                    stopCalibration()
                } else {
                    startCalibration()
                }
            }
            
            resetButton.setOnClickListener {
                resetCurrentCalibration()
            }
            
            // Exercise type selection buttons
            squatButton.setOnClickListener {
                selectExercise(MLExerciseDetector.ExerciseType.SQUAT)
            }
            
            pushupButton.setOnClickListener {
                selectExercise(MLExerciseDetector.ExerciseType.PUSHUP)
            }
            
            pullupButton.setOnClickListener {
                selectExercise(MLExerciseDetector.ExerciseType.PULLUP)
            }
            
            Log.d(TAG, "All listeners set up successfully")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to setup listeners: ${e.message}", e)
            showSnackbar("Failed to setup calibration controls")
        }
    }
    
    private fun initializeMLDetector() {
        try {
            mlDetector = MLExerciseDetector(
                context = requireContext(),
                onModelLoaded = { success ->
                    if (success) {
                        Log.d(TAG, "ML model loaded successfully")
                        showSnackbar("ML model loaded successfully")
                        updateUI()
                    } else {
                        Log.e(TAG, "Failed to load ML model")
                        showSnackbar("Failed to load ML model")
                    }
                },
                onError = { error ->
                    Log.e(TAG, "ML Error: $error")
                    showSnackbar("ML Error: $error")
                }
            )
            Log.d(TAG, "ML detector initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize ML detector: ${e.message}", e)
            showSnackbar("Failed to initialize ML detector: ${e.message}")
        }
    }
    
    private fun selectExercise(exerciseType: MLExerciseDetector.ExerciseType) {
        try {
            currentExercise = exerciseType
            Log.d(TAG, "Exercise selected: $exerciseType")
            
            loadCalibrationFromProfile()
            updateExerciseButtonStates()
            
            showSnackbar("Selected: ${exerciseType.name.lowercase().replaceFirstChar { it.uppercase() }}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to select exercise: ${e.message}", e)
            showSnackbar("Failed to select exercise")
        }
    }
    
    private fun updateExerciseButtonStates() {
        try {
            // Reset all buttons to default state
            squatButton.apply {
                setStrokeColorResource(R.color.surface_medium)
                setStrokeWidthResource(R.dimen.button_stroke_width)
                setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.surface_light))
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
            }
            
            pushupButton.apply {
                setStrokeColorResource(R.color.surface_medium)
                setStrokeWidthResource(R.dimen.button_stroke_width)
                setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.surface_light))
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
            }
            
            pullupButton.apply {
                setStrokeColorResource(R.color.surface_medium)
                setStrokeWidthResource(R.dimen.button_stroke_width)
                setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.surface_light))
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
            }
            
            // Highlight selected exercise with Material Design patterns
            when (currentExercise) {
                MLExerciseDetector.ExerciseType.SQUAT -> {
                    squatButton.apply {
                        setStrokeColorResource(R.color.workout_primary)
                        setStrokeWidthResource(R.dimen.button_stroke_width_active)
                        setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.workout_primary))
                        setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
                    }
                }
                MLExerciseDetector.ExerciseType.PUSHUP -> {
                    pushupButton.apply {
                        setStrokeColorResource(R.color.workout_primary)
                        setStrokeWidthResource(R.dimen.button_stroke_width_active)
                        setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.workout_primary))
                        setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
                    }
                }
                MLExerciseDetector.ExerciseType.PULLUP -> {
                    pullupButton.apply {
                        setStrokeColorResource(R.color.workout_primary)
                        setStrokeWidthResource(R.dimen.button_stroke_width_active)
                        setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.workout_primary))
                        setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
                    }
                }
                else -> {}
            }
            
            Log.d(TAG, "Exercise button states updated successfully")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update exercise button states: ${e.message}", e)
        }
    }
    
    private fun updateSliderValues() {
        try {
            // Ensure slider values are within bounds (0.0 to 1.0)
            val sensitivityValue = sensitivitySlider.value.coerceIn(0.0f, 1.0f)
            val thresholdValue = thresholdSlider.value.coerceIn(0.0f, 1.0f)
            
            // Display the values with proper formatting
            this.sensitivityValue.text = getString(R.string.sensitivity_format, sensitivityValue)
            this.thresholdValue.text = getString(R.string.threshold_format, thresholdValue)
            
            Log.d(TAG, "Slider values updated: sensitivity=$sensitivityValue, threshold=$thresholdValue")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update slider values: ${e.message}", e)
            showSnackbar("Failed to update slider values")
        }
    }
    
    private fun startCalibration() {
        try {
            isCalibrating = true
            calibrationStartTime = System.currentTimeMillis()
            
            // Update UI for calibration mode
            calibrateButton.text = getString(R.string.stop_calibration)
            calibrateButton.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.workout_error))
            
            statusText.text = getString(R.string.calibrating_exercise, 
                currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }) +
                "\nPerform the exercise while adjusting sliders for best detection"
            statusText.setTextColor(ContextCompat.getColor(requireContext(), R.color.workout_primary))
            
            // Start real-time feedback
            startRealTimeFeedback()
            
            showSnackbar("Calibration started - perform the exercise and adjust sliders")
            Log.d(TAG, "Calibration started for $currentExercise")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start calibration: ${e.message}", e)
            showSnackbar("Failed to start calibration")
            isCalibrating = false
        }
    }
    
    private fun stopCalibration() {
        try {
            isCalibrating = false
            
            // Update UI for normal mode
            calibrateButton.text = getString(R.string.calibrate)
            calibrateButton.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.workout_primary))
            
            // Save calibration values
            calibrateCurrentExercise()
            
            // Stop real-time feedback
            stopRealTimeFeedback()
            
            Log.d(TAG, "Calibration stopped for $currentExercise")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop calibration: ${e.message}", e)
            showSnackbar("Failed to stop calibration")
        }
    }
    
    private fun startRealTimeFeedback() {
        // This would integrate with MLExerciseDetector to provide real-time feedback
        // For now, we'll simulate feedback with periodic updates
        view?.postDelayed({
            if (isCalibrating) {
                provideCalibrationFeedback()
                startRealTimeFeedback() // Continue feedback loop
            }
        }, 1000) // Update every second
    }
    
    private fun stopRealTimeFeedback() {
        // Stop the feedback loop
        isCalibrating = false
    }
    
    private fun provideCalibrationFeedback() {
        try {
            // Get current slider values
            val sensitivity = sensitivitySlider.value
            val threshold = thresholdSlider.value
            
            // This is where you'd integrate with MLExerciseDetector
            // to get real-time detection feedback and suggest adjustments
            
            // For now, provide basic feedback based on slider positions
            val feedback = when {
                sensitivity < 0.3f -> "Sensitivity might be too low - try increasing"
                sensitivity > 0.8f -> "Sensitivity might be too high - try decreasing"
                threshold < 0.5f -> "Threshold might be too low - try increasing"
                threshold > 0.9f -> "Threshold might be too high - try decreasing"
                else -> "Settings look good - test the exercise"
            }
            
            // Update status with real-time feedback
            if (isCalibrating) {
                statusText.text = getString(R.string.calibrating_exercise, 
                    currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }) +
                    "\n$feedback\n" +
                    "Sensitivity: ${String.format(Locale.US, "%.2f", sensitivity)}\n" +
                    "Threshold: ${String.format(Locale.US, "%.2f", threshold)}"
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to provide calibration feedback: ${e.message}", e)
        }
    }
    
    private fun updateUI() {
        try {
            mlDetector?.let { detector ->
                val isCalibrated = detector.isCalibrated(currentExercise)
                val calibrationData = detector.getCalibrationData(currentExercise)
                
                if (isCalibrated && calibrationData != null) {
                    // Load existing calibration values
                    val sensitivityValue = calibrationData.sensitivity.coerceIn(0.0f, 1.0f)
                    val thresholdValue = calibrationData.threshold.coerceIn(0.0f, 1.0f)
                    
                    try {
                        sensitivitySlider.value = sensitivityValue
                        thresholdSlider.value = thresholdValue
                        updateSliderValues()
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to load calibration values, using defaults: ${e.message}")
                        // Fallback to default values
                        sensitivitySlider.value = 0.5f
                        thresholdSlider.value = 0.7f
                        updateSliderValues()
                    }
                    
                    statusText.text = getString(R.string.calibrated_exercise, 
                        currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }) +
                        "\nSensitivity: ${String.format(Locale.US, "%.2f", calibrationData.sensitivity)}\n" +
                        "Threshold: ${String.format(Locale.US, "%.2f", calibrationData.threshold)}"
                    statusText.setTextColor(ContextCompat.getColor(requireContext(), R.color.workout_success))
                    
                    calibrateButton.text = getString(R.string.update_calibration)
                } else {
                    statusText.text = getString(R.string.not_calibrated_exercise, 
                        currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }) +
                        "\nUse the sliders to adjust sensitivity and threshold"
                    statusText.setTextColor(ContextCompat.getColor(requireContext(), R.color.workout_warning))
                    
                    calibrateButton.text = getString(R.string.calibrate)
                }
            }
            
            updateExerciseButtonStates()
            Log.d(TAG, "UI updated successfully")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update UI: ${e.message}", e)
            showSnackbar("Failed to update calibration UI")
        }
    }
    
    private fun calibrateCurrentExercise() {
        try {
            // Ensure slider values are within bounds
            val sensitivity = sensitivitySlider.value.coerceIn(0.0f, 1.0f)
            val threshold = thresholdSlider.value.coerceIn(0.0f, 1.0f)
            
            // Save to ML detector (memory)
            mlDetector?.calibrateExercise(currentExercise, sensitivity, threshold)
            
            // Save to User Profile (database)
            val profile = userProfileViewModel.activeProfile.value
            profile?.let {
                val updatedProfile = when (currentExercise) {
                    MLExerciseDetector.ExerciseType.SQUAT -> it.copy(squatSensitivity = sensitivity, squatThreshold = threshold)
                    MLExerciseDetector.ExerciseType.PUSHUP -> it.copy(pushupSensitivity = sensitivity, pushupThreshold = threshold)
                    MLExerciseDetector.ExerciseType.PULLUP -> it.copy(pullupSensitivity = sensitivity, pullupThreshold = threshold)
                    else -> it
                }
                userProfileViewModel.updateProfile(updatedProfile)
            }

            showSnackbar("${currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }} calibrated successfully!")
            updateUI()
            
            Log.d(TAG, "Exercise calibrated successfully: $currentExercise, sensitivity=$sensitivity, threshold=$threshold")
            
        } catch (e: Exception) {
            Log.e(TAG, "Calibration failed: ${e.message}", e)
            showSnackbar("Calibration failed: ${e.message}")
        }
    }
    
    private fun resetCurrentCalibration() {
        try {
            mlDetector?.resetCalibration(currentExercise)
            
            // Reset in User Profile
            val profile = userProfileViewModel.activeProfile.value
            profile?.let {
                val updatedProfile = when (currentExercise) {
                    MLExerciseDetector.ExerciseType.SQUAT -> it.copy(squatSensitivity = 0.5f, squatThreshold = 0.7f)
                    MLExerciseDetector.ExerciseType.PUSHUP -> it.copy(pushupSensitivity = 0.5f, pushupThreshold = 0.7f)
                    MLExerciseDetector.ExerciseType.PULLUP -> it.copy(pullupSensitivity = 0.5f, pullupThreshold = 0.7f)
                    else -> it
                }
                userProfileViewModel.updateProfile(updatedProfile)
            }

            sensitivitySlider.value = 0.5f
            thresholdSlider.value = 0.7f
            updateSliderValues()
            
            showSnackbar("${currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }} calibration reset")
            updateUI()
            
            Log.d(TAG, "Calibration reset for $currentExercise")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to reset calibration: ${e.message}", e)
            showSnackbar("Failed to reset calibration")
        }
    }
    
    private fun showSnackbar(message: String) {
        try {
            view?.let { Snackbar.make(it, message, Snackbar.LENGTH_SHORT).show() }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show snackbar: ${e.message}", e)
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        try {
            isCalibrating = false
            mlDetector?.release()
            Log.d(TAG, "CalibrationFragment destroyed")
        } catch (e: Exception) {
            Log.e(TAG, "Error during cleanup: ${e.message}", e)
        }
    }
}
