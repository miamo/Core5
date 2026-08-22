package com.miamo.core5.ui

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.colorResource
import androidx.fragment.app.activityViewModels
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import com.miamo.core5.ml.MLExerciseDetector
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale

@AndroidEntryPoint
class CalibrationFragment : BaseFragment() {
    
    private val userProfileViewModel: UserProfileViewModel by activityViewModels()
    private var mlDetector: MLExerciseDetector? = null
    
    // State handled in Compose
    private var currentExercise by mutableStateOf(MLExerciseDetector.ExerciseType.SQUAT)
    private var sensitivity by mutableStateOf(0.5f)
    private var threshold by mutableStateOf(0.7f)
    private var isCalibrating by mutableStateOf(false)
    private var statusText by mutableStateOf("")
    private var statusColor by mutableStateOf(Color.Gray)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        initializeMLDetector()
        
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val profile by userProfileViewModel.activeProfile.collectAsState()
                
                val warningColor = colorResource(id = R.color.workout_warning)
                val successColor = colorResource(id = R.color.workout_success)
                val primaryColor = colorResource(id = R.color.workout_primary)

                // Initialize values from profile when profile loads or exercise changes
                LaunchedEffect(profile, currentExercise) {
                    profile?.let {
                        val (s, t) = when (currentExercise) {
                            MLExerciseDetector.ExerciseType.SQUAT -> it.squatSensitivity to it.squatThreshold
                            MLExerciseDetector.ExerciseType.PUSHUP -> it.pushupSensitivity to it.pushupThreshold
                            MLExerciseDetector.ExerciseType.PULLUP -> it.pullupSensitivity to it.pullupThreshold
                            MLExerciseDetector.ExerciseType.PLANK -> it.plankSensitivity to it.plankThreshold
                            MLExerciseDetector.ExerciseType.DEADBUG -> it.deadbugSensitivity to it.deadbugThreshold
                            else -> 0.5f to 0.7f
                        }
                        if (!isCalibrating) {
                            sensitivity = s
                            threshold = t
                            updateStatus(successColor, warningColor)
                        }
                    }
                }

                CalibrationScreen(
                    currentExercise = currentExercise,
                    sensitivity = sensitivity,
                    threshold = threshold,
                    isCalibrating = isCalibrating,
                    statusText = statusText,
                    statusColor = statusColor,
                    onBackClick = { parentFragmentManager.popBackStack() },
                    onExerciseSelected = { 
                        currentExercise = it 
                        showSnackbar("Selected: ${it.name.lowercase().replaceFirstChar { name -> name.uppercase() }}")
                    },
                    onSensitivityChange = { 
                        sensitivity = it 
                        if (isCalibrating) provideCalibrationFeedback(primaryColor)
                    },
                    onThresholdChange = { 
                        threshold = it 
                        if (isCalibrating) provideCalibrationFeedback(primaryColor)
                    },
                    onCalibrateClick = {
                        if (isCalibrating) stopCalibration() else startCalibration(primaryColor)
                    },
                    onResetClick = { resetCurrentCalibration(successColor, warningColor) }
                )
            }
        }
    }

    private fun initializeMLDetector() {
        mlDetector = MLExerciseDetector(
            context = requireContext(),
            onModelLoaded = { success ->
                if (success) {
                    Log.d("Calibration", "ML Detector loaded successfully")
                }
            },
            onError = { Log.e("Calibration", "ML Error: $it") }
        )
    }

    private fun updateStatus(successColor: Color, warningColor: Color) {
        val detector = mlDetector ?: return
        val isCalibrated = detector.isCalibrated(currentExercise)
        val calibrationData = detector.getCalibrationData(currentExercise)

        if (isCalibrated && calibrationData != null) {
            statusText = getString(R.string.calibrated_exercise, 
                currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }) +
                "\nSensitivity: ${String.format(Locale.US, "%.2f", calibrationData.sensitivity)}\n" +
                "Threshold: ${String.format(Locale.US, "%.2f", calibrationData.threshold)}"
            statusColor = successColor
        } else {
            statusText = getString(R.string.not_calibrated_exercise, 
                currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }) +
                "\nUse the sliders to adjust sensitivity and threshold"
            statusColor = warningColor
        }
    }

    private fun startCalibration(primaryColor: Color) {
        isCalibrating = true
        statusText = getString(R.string.calibrating_exercise, 
            currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }) +
            "\nPerform the exercise while adjusting sliders for best detection"
        statusColor = primaryColor
        startRealTimeFeedback(primaryColor)
    }

    private fun stopCalibration() {
        isCalibrating = false
        calibrateCurrentExercise()
    }

    private fun startRealTimeFeedback(primaryColor: Color) {
        view?.postDelayed({
            if (isCalibrating) {
                provideCalibrationFeedback(primaryColor)
                startRealTimeFeedback(primaryColor)
            }
        }, 1000)
    }

    private fun provideCalibrationFeedback(primaryColor: Color) {
        val feedback = when {
            sensitivity < 0.3f -> "Sensitivity might be too low - try increasing"
            sensitivity > 0.8f -> "Sensitivity might be too high - try decreasing"
            threshold < 0.5f -> "Threshold might be too low - try increasing"
            threshold > 0.9f -> "Threshold might be too high - try decreasing"
            else -> "Settings look good - test the exercise"
        }
        
        statusText = getString(R.string.calibrating_exercise, 
            currentExercise.name.lowercase().replaceFirstChar { it.uppercase() }) +
            "\n$feedback\n" +
            "Sensitivity: ${String.format(Locale.US, "%.2f", sensitivity)}\n" +
            "Threshold: ${String.format(Locale.US, "%.2f", threshold)}"
        statusColor = primaryColor
    }

    private fun calibrateCurrentExercise() {
        mlDetector?.calibrateExercise(currentExercise, sensitivity, threshold)
        
        val profile = userProfileViewModel.activeProfile.value
        profile?.let {
            val updatedProfile = when (currentExercise) {
                MLExerciseDetector.ExerciseType.SQUAT -> it.copy(squatSensitivity = sensitivity, squatThreshold = threshold)
                MLExerciseDetector.ExerciseType.PUSHUP -> it.copy(pushupSensitivity = sensitivity, pushupThreshold = threshold)
                MLExerciseDetector.ExerciseType.PULLUP -> it.copy(pullupSensitivity = sensitivity, pullupThreshold = threshold)
                MLExerciseDetector.ExerciseType.PLANK -> it.copy(plankSensitivity = sensitivity, plankThreshold = threshold)
                MLExerciseDetector.ExerciseType.DEADBUG -> it.copy(deadbugSensitivity = sensitivity, deadbugThreshold = threshold)
                else -> it
            }
            userProfileViewModel.updateProfile(updatedProfile)
        }
        showSnackbar("Exercise calibrated successfully!")
        // Status will be updated by LaunchedEffect on currentExercise or profile change
    }

    private fun resetCurrentCalibration(successColor: Color, warningColor: Color) {
        mlDetector?.resetCalibration(currentExercise)
        sensitivity = 0.5f
        threshold = 0.7f
        
        val profile = userProfileViewModel.activeProfile.value
        profile?.let {
            val updatedProfile = when (currentExercise) {
                MLExerciseDetector.ExerciseType.SQUAT -> it.copy(squatSensitivity = 0.5f, squatThreshold = 0.7f)
                MLExerciseDetector.ExerciseType.PUSHUP -> it.copy(pushupSensitivity = 0.5f, pushupThreshold = 0.7f)
                MLExerciseDetector.ExerciseType.PULLUP -> it.copy(pullupSensitivity = 0.5f, pullupThreshold = 0.7f)
                MLExerciseDetector.ExerciseType.PLANK -> it.copy(plankSensitivity = 0.5f, plankThreshold = 0.7f)
                MLExerciseDetector.ExerciseType.DEADBUG -> it.copy(deadbugSensitivity = 0.5f, deadbugThreshold = 0.7f)
                else -> it
            }
            userProfileViewModel.updateProfile(updatedProfile)
        }
        showSnackbar("Calibration reset")
        updateStatus(successColor, warningColor)
    }

    private fun showSnackbar(message: String) {
        view?.let { Snackbar.make(it, message, Snackbar.LENGTH_SHORT).show() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        isCalibrating = false
        mlDetector?.release()
    }
}
