package com.miamo.core5.ml

import android.content.Context
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

class MLExerciseDetector(
    private val context: Context,
    private val onModelLoaded: (Boolean) -> Unit,
    private val onError: (String) -> Unit
) {
    private var interpreter: Interpreter? = null
    private var isModelLoaded = false
    
    // Model configuration
    private val INPUT_SIZE = 150 // 3 seconds of data at 50Hz
    private val FEATURE_COUNT = 6 // accel_x, accel_y, accel_z, gyro_x, gyro_y, gyro_z
    private val OUTPUT_SIZE = 3 // squat, pushup, pullup probabilities
    
    // Exercise types
    enum class ExerciseType {
        SQUAT, PUSHUP, PULLUP, PLANK, DEADBUG, UNKNOWN
    }
    
    // Calibration data
    private var userCalibrationData = mutableMapOf<ExerciseType, CalibrationData>()
    
    init {
        loadModel()
    }
    
    private fun loadModel() {
        try {
            // For now, we'll create a simple model file
            // In production, you'd train this with real exercise data
            createSimpleModel()
            
            val modelFile = File(context.filesDir, "exercise_model.tflite")
            if (modelFile.exists()) {
                interpreter = Interpreter(modelFile)
                isModelLoaded = true
                onModelLoaded(true)
                Log.d("MLDetector", "Model loaded successfully")
            } else {
                onError("Model file not found")
            }
        } catch (e: Exception) {
            Log.e("MLDetector", "Failed to load model: ${e.message}")
            onError("Failed to load ML model: ${e.message}")
        }
    }
    
    private fun createSimpleModel() {
        // This is a placeholder - in production you'd use a pre-trained model
        // For now, we'll create a simple file to avoid crashes
        val modelFile = File(context.filesDir, "exercise_model.tflite")
        if (!modelFile.exists()) {
            modelFile.writeBytes(ByteArray(1024)) // Placeholder
        }
    }
    
    fun detectExercise(
        accelerometerData: List<Float>,
        gyroscopeData: List<Float>
    ): ExerciseDetectionResult {
        if (!isModelLoaded || interpreter == null) {
            return ExerciseDetectionResult(ExerciseType.UNKNOWN, 0.0, "ML model not loaded")
        }
        
        try {
            // Prepare input data
            val inputData = prepareInputData(accelerometerData, gyroscopeData)
            
            // Run inference
            val outputBuffer = ByteBuffer.allocateDirect(OUTPUT_SIZE * 4) // 4 bytes per float
            outputBuffer.order(ByteOrder.nativeOrder())
            interpreter?.run(inputData, outputBuffer)
            
            // Process output
            outputBuffer.rewind()
            val probabilities = FloatArray(OUTPUT_SIZE)
            for (i in 0 until OUTPUT_SIZE) {
                probabilities[i] = outputBuffer.float
            }
            
            val exerciseType = getExerciseType(probabilities)
            val confidence = getConfidence(probabilities)
            
            // Apply user calibration
            val calibratedConfidence = applyUserCalibration(exerciseType, confidence)
            
            return ExerciseDetectionResult(
                exerciseType = exerciseType,
                confidence = calibratedConfidence,
                message = "Detected: ${exerciseType.name.lowercase().replaceFirstChar { it.uppercase() }}"
            )
            
        } catch (e: Exception) {
            Log.e("MLDetector", "Inference error: ${e.message}")
            return ExerciseDetectionResult(ExerciseType.UNKNOWN, 0.0, "Detection failed: ${e.message}")
        }
    }
    
    private fun prepareInputData(
        accelerometerData: List<Float>,
        gyroscopeData: List<Float>
    ): ByteBuffer {
        val inputBuffer = ByteBuffer.allocateDirect(INPUT_SIZE * FEATURE_COUNT * 4) // 4 bytes per float
        inputBuffer.order(ByteOrder.nativeOrder())
        
        // Pad or truncate data to INPUT_SIZE
        val paddedAccel = padOrTruncate(accelerometerData, INPUT_SIZE)
        val paddedGyro = padOrTruncate(gyroscopeData, INPUT_SIZE)
        
        for (i in 0 until INPUT_SIZE) {
            // Normalize and add accelerometer data
            inputBuffer.putFloat(normalizeAcceleration(paddedAccel[i]))
            inputBuffer.putFloat(normalizeAcceleration(paddedAccel[i]))
            inputBuffer.putFloat(normalizeAcceleration(paddedAccel[i]))
            
            // Normalize and add gyroscope data
            inputBuffer.putFloat(normalizeGyroscope(paddedGyro[i]))
            inputBuffer.putFloat(normalizeGyroscope(paddedGyro[i]))
            inputBuffer.putFloat(normalizeGyroscope(paddedGyro[i]))
        }
        
        inputBuffer.rewind()
        return inputBuffer
    }
    
    private fun padOrTruncate(data: List<Float>, targetSize: Int): List<Float> {
        return when {
            data.size == targetSize -> data
            data.size > targetSize -> data.takeLast(targetSize)
            else -> data + List(targetSize - data.size) { 0.0f }
        }
    }
    
    private fun normalizeAcceleration(value: Float): Float {
        // Normalize to [-1, 1] range
        return (value - 9.8f) / 20.0f // Assuming typical range of -10 to +30 m/s²
    }
    
    private fun normalizeGyroscope(value: Float): Float {
        // Normalize to [-1, 1] range
        return value / 10.0f // Assuming typical range of -10 to +10 rad/s
    }
    
    private fun getExerciseType(probabilities: FloatArray): ExerciseType {
        val maxIndex = probabilities.indices.maxByOrNull { probabilities[it] } ?: 0
        return when (maxIndex) {
            0 -> ExerciseType.SQUAT
            1 -> ExerciseType.PUSHUP
            2 -> ExerciseType.PULLUP
            else -> ExerciseType.UNKNOWN
        }
    }
    
    private fun getConfidence(probabilities: FloatArray): Double {
        val maxProb = probabilities.maxOrNull() ?: 0.0f
        return maxProb.toDouble()
    }
    
    private fun applyUserCalibration(exerciseType: ExerciseType, baseConfidence: Double): Double {
        val calibration = userCalibrationData[exerciseType]
        return if (calibration != null) {
            // Apply user's sensitivity adjustment
            (baseConfidence * calibration.sensitivity).coerceIn(0.0, 1.0)
        } else {
            baseConfidence
        }
    }
    
    // User calibration methods
    fun calibrateExercise(
        exerciseType: ExerciseType,
        sensitivity: Float,
        threshold: Float
    ) {
        userCalibrationData[exerciseType] = CalibrationData(
            sensitivity = sensitivity,
            threshold = threshold,
            timestamp = System.currentTimeMillis()
        )
        Log.d("MLDetector", "Calibrated $exerciseType: sensitivity=$sensitivity, threshold=$threshold")
    }
    
    fun getCalibrationData(exerciseType: ExerciseType): CalibrationData? {
        return userCalibrationData[exerciseType]
    }
    
    fun resetCalibration(exerciseType: ExerciseType) {
        userCalibrationData.remove(exerciseType)
        Log.d("MLDetector", "Reset calibration for $exerciseType")
    }
    
    fun isCalibrated(exerciseType: ExerciseType): Boolean {
        return userCalibrationData.containsKey(exerciseType)
    }

    /**
     * Checks if the ML model is correctly loaded and ready for inference.
     */
    fun isModelValid(): Boolean {
        return isModelLoaded && interpreter != null
    }
    
    fun release() {
        interpreter?.close()
        interpreter = null
        isModelLoaded = false
    }
    
    data class ExerciseDetectionResult(
        val exerciseType: ExerciseType,
        val confidence: Double,
        val message: String
    )
    
    data class CalibrationData(
        val sensitivity: Float, // 0.5 = less sensitive, 2.0 = more sensitive
        val threshold: Float,   // Minimum confidence threshold
        val timestamp: Long
    )
}

