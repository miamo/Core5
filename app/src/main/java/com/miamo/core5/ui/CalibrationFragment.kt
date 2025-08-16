package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.button.MaterialButton
import com.google.android.material.slider.Slider
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import com.miamo.core5.ml.MLExerciseDetector
import com.miamo.core5.ui.WorkoutViewModel
import java.util.Locale

class CalibrationFragment : Fragment() {
    
    private val workoutViewModel: WorkoutViewModel by activityViewModels()
    private var mlDetector: MLExerciseDetector? = null
    
    // UI elements
    private lateinit var sensitivitySlider: Slider
    private lateinit var thresholdSlider: Slider
    private lateinit var sensitivityValue: TextView
    private lateinit var thresholdValue: TextView
    private lateinit var calibrateButton: MaterialButton
    private lateinit var resetButton: MaterialButton
    private lateinit var statusText: TextView
    
    // Current exercise being calibrated
    private var currentExercise: MLExerciseDetector.ExerciseType = MLExerciseDetector.ExerciseType.SQUAT
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_calibration, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initializeViews()
        setupListeners()
        initializeMLDetector()
        updateUI()
    }
    
    private fun initializeViews() {
        sensitivitySlider = view?.findViewById(R.id.slider_sensitivity) ?: return
        thresholdSlider = view?.findViewById(R.id.slider_threshold) ?: return
        sensitivityValue = view?.findViewById(R.id.text_sensitivity_value) ?: return
        thresholdValue = view?.findViewById(R.id.text_threshold_value) ?: return
        calibrateButton = view?.findViewById(R.id.button_calibrate) ?: return
        resetButton = view?.findViewById(R.id.button_reset_calibration) ?: return
        statusText = view?.findViewById(R.id.text_calibration_status) ?: return
        
        // Set initial values (sliders now use 0.0 to 1.0 range)
        // Use post to ensure the view is fully initialized
        view?.post {
            try {
                sensitivitySlider.value = 0.5f  // Default sensitivity
                thresholdSlider.value = 0.7f    // Default threshold
                updateSliderValues()
            } catch (e: Exception) {
                android.util.Log.e("CalibrationFragment", "Error setting initial slider values: ${e.message}")
            }
        }
    }
    
    private fun setupListeners() {
        sensitivitySlider.addOnChangeListener { _, value, _ ->
            updateSliderValues()
        }
        
        thresholdSlider.addOnChangeListener { _, value, _ ->
            updateSliderValues()
        }
        
        calibrateButton.setOnClickListener {
            calibrateCurrentExercise()
        }
        
        resetButton.setOnClickListener {
            resetCurrentCalibration()
        }
        
        // Exercise type selection buttons
        view?.findViewById<MaterialButton>(R.id.button_squat)?.setOnClickListener {
            selectExercise(MLExerciseDetector.ExerciseType.SQUAT)
        }
        
        view?.findViewById<MaterialButton>(R.id.button_pushup)?.setOnClickListener {
            selectExercise(MLExerciseDetector.ExerciseType.PUSHUP)
        }
        
        view?.findViewById<MaterialButton>(R.id.button_pullup)?.setOnClickListener {
            selectExercise(MLExerciseDetector.ExerciseType.PULLUP)
        }
    }
    
    private fun initializeMLDetector() {
        mlDetector = MLExerciseDetector(
            context = requireContext(),
            onModelLoaded = { success ->
                if (success) {
                    showSnackbar("ML model loaded successfully")
                    updateUI()
                } else {
                    showSnackbar("Failed to load ML model")
                }
            },
            onError = { error ->
                showSnackbar("ML Error: $error")
            }
        )
    }
    
    private fun selectExercise(exerciseType: MLExerciseDetector.ExerciseType) {
        currentExercise = exerciseType
        updateUI()
        
        // Update button states
        updateExerciseButtonStates()
        
        showSnackbar("Selected: ${exerciseType.name.lowercase().replaceFirstChar { it.uppercase() }}")
    }
    
    private fun updateExerciseButtonStates() {
        val squatButton = view?.findViewById<MaterialButton>(R.id.button_squat)
        val pushupButton = view?.findViewById<MaterialButton>(R.id.button_pushup)
        val pullupButton = view?.findViewById<MaterialButton>(R.id.button_pullup)
        
        // Reset all buttons
        squatButton?.setBackgroundColor(resources.getColor(android.R.color.darker_gray, null))
        pushupButton?.setBackgroundColor(resources.getColor(android.R.color.darker_gray, null))
        pullupButton?.setBackgroundColor(resources.getColor(android.R.color.darker_gray, null))
        
        // Highlight selected exercise
        when (currentExercise) {
            MLExerciseDetector.ExerciseType.SQUAT -> {
                squatButton?.setBackgroundColor(resources.getColor(android.R.color.holo_blue_light, null))
            }
            MLExerciseDetector.ExerciseType.PUSHUP -> {
                pushupButton?.setBackgroundColor(resources.getColor(android.R.color.holo_blue_light, null))
            }
            MLExerciseDetector.ExerciseType.PULLUP -> {
                pullupButton?.setBackgroundColor(resources.getColor(android.R.color.holo_blue_light, null))
            }
            else -> {}
        }
    }
    
    private fun updateSliderValues() {
        try {
            // Ensure slider values are within bounds (0.0 to 1.0)
            val sensitivityValue = sensitivitySlider.value.coerceIn(0.0f, 1.0f)
            val thresholdValue = thresholdSlider.value.coerceIn(0.0f, 1.0f)
            
            // Display the values directly (they're already in the correct range)
            this.sensitivityValue.text = "Sensitivity: ${String.format(Locale.US, "%.2f", sensitivityValue)}"
            this.thresholdValue.text = "Threshold: ${String.format(Locale.US, "%.2f", thresholdValue)}"
        } catch (e: Exception) {
            android.util.Log.e("CalibrationFragment", "Error updating slider values: ${e.message}")
        }
    }
    
    private fun updateUI() {
        mlDetector?.let { detector ->
            val isCalibrated = detector.isCalibrated(currentExercise)
            val calibrationData = detector.getCalibrationData(currentExercise)
            
            if (isCalibrated && calibrationData != null) {
                // Load existing calibration values (already in 0.0 to 1.0 range)
                // Ensure values are within slider bounds
                val sensitivityValue = calibrationData.sensitivity.coerceIn(0.0f, 1.0f)
                val thresholdValue = calibrationData.threshold.coerceIn(0.0f, 1.0f)
                
                try {
                    sensitivitySlider.value = sensitivityValue
                    thresholdSlider.value = thresholdValue
                    updateSliderValues()
                } catch (e: Exception) {
                    android.util.Log.e("CalibrationFragment", "Error setting calibration slider values: ${e.message}")
                    // Fallback to default values
                    sensitivitySlider.value = 0.5f
                    thresholdSlider.value = 0.7f
                    updateSliderValues()
                }
                
                statusText.text = "Calibrated: ${currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }}\n" +
                    "Sensitivity: ${String.format(Locale.US, "%.2f", calibrationData.sensitivity)}\n" +
                    "Threshold: ${String.format(Locale.US, "%.2f", calibrationData.threshold)}"
                statusText.setTextColor(resources.getColor(android.R.color.holo_green_light, null))
                
                calibrateButton.text = "Update Calibration"
            } else {
                statusText.text = "Not calibrated: ${currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }}\n" +
                    "Use the sliders to adjust sensitivity and threshold"
                statusText.setTextColor(resources.getColor(android.R.color.holo_orange_light, null))
                
                calibrateButton.text = "Calibrate"
            }
        }
        
        updateExerciseButtonStates()
    }
    
    private fun calibrateCurrentExercise() {
        try {
            // Ensure slider values are within bounds (0.0 to 1.0)
            val sensitivity = sensitivitySlider.value.coerceIn(0.0f, 1.0f)
            val threshold = thresholdSlider.value.coerceIn(0.0f, 1.0f)
            
            // Values are already in the correct range for ML detector
            mlDetector?.calibrateExercise(currentExercise, sensitivity, threshold)
            
            showSnackbar("${currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }} calibrated successfully!")
            updateUI()
        } catch (e: Exception) {
            android.util.Log.e("CalibrationFragment", "Error during calibration: ${e.message}")
            showSnackbar("Calibration failed: ${e.message}")
        }
    }
    
    private fun resetCurrentCalibration() {
        mlDetector?.resetCalibration(currentExercise)
        showSnackbar("${currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }} calibration reset")
        updateUI()
    }
    
    private fun showSnackbar(message: String) {
        view?.let { Snackbar.make(it, message, Snackbar.LENGTH_SHORT).show() }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        mlDetector?.release()
    }
}
