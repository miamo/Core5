package com.miamo.core5.ml

import android.content.Context
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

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
            // 1. Try loading a real bundled model from assets/exercise_model.tflite
            val assetBuffer = loadModelFromAssets("exercise_model.tflite")
            if (assetBuffer != null) {
                interpreter = Interpreter(assetBuffer)
                isModelLoaded = true
                onModelLoaded(true)
                Log.d("MLDetector", "Bundled asset model loaded successfully")
                return
            }

            // 2. Fallback: check app internal filesDir for a valid downloaded/custom model
            val modelFile = File(context.filesDir, "exercise_model.tflite")
            if (modelFile.exists()) {
                if (isValidTfliteFile(modelFile)) {
                    interpreter = Interpreter(modelFile)
                    isModelLoaded = true
                    onModelLoaded(true)
                    Log.d("MLDetector", "Local model loaded successfully")
                    return
                } else {
                    // Remove legacy invalid/dummy placeholder file
                    Log.w("MLDetector", "Removing invalid or placeholder TFLite file")
                    modelFile.delete()
                }
            }

            // No valid TFLite model installed — fall back cleanly to sensor-fusion algorithm
            isModelLoaded = false
            onModelLoaded(false)
            Log.i("MLDetector", "No valid TFLite model found; using sensor-based fallback detection")
        } catch (e: Exception) {
            isModelLoaded = false
            Log.e("MLDetector", "Failed to load model: ${e.message}")
            onModelLoaded(false)
            onError("Failed to load ML model: ${e.message}")
        }
    }

    private fun loadModelFromAssets(assetName: String): ByteBuffer? {
        return try {
            context.assets.openFd(assetName).use { fd ->
                FileInputStream(fd.fileDescriptor).use { inputStream ->
                    val channel = inputStream.channel
                    val buffer = channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
                    if (isValidTfliteBuffer(buffer)) buffer else null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun isValidTfliteFile(file: File): Boolean {
        if (!file.exists() || file.length() < 16) return false
        return try {
            val header = ByteArray(8)
            FileInputStream(file).use { it.read(header) }
            header[4] == 'T'.code.toByte() &&
                header[5] == 'F'.code.toByte() &&
                header[6] == 'L'.code.toByte() &&
                header[7] == '3'.code.toByte()
        } catch (_: Exception) {
            false
        }
    }

    private fun isValidTfliteBuffer(buffer: ByteBuffer): Boolean {
        if (buffer.remaining() < 16) return false
        return buffer.get(4) == 'T'.code.toByte() &&
            buffer.get(5) == 'F'.code.toByte() &&
            buffer.get(6) == 'L'.code.toByte() &&
            buffer.get(7) == '3'.code.toByte()
    }

    fun detectExercise3Axis(
        accelerometerData: List<FloatArray>,
        gyroscopeData: List<FloatArray>
    ): ExerciseDetectionResult {
        if (!isModelLoaded || interpreter == null) {
            return ExerciseDetectionResult(ExerciseType.UNKNOWN, 0.0, "ML model not loaded")
        }

        try {
            val inputData = prepareInputData3Axis(accelerometerData, gyroscopeData)
            return runInference(inputData)
        } catch (e: Exception) {
            Log.e("MLDetector", "Inference error: ${e.message}")
            return ExerciseDetectionResult(ExerciseType.UNKNOWN, 0.0, "Detection failed: ${e.message}")
        }
    }

    fun detectExercise(
        accelerometerData: List<Float>,
        gyroscopeData: List<Float>
    ): ExerciseDetectionResult {
        val accelTriples = accelerometerData.map { floatArrayOf(0f, it, 0f) }
        val gyroTriples = gyroscopeData.map { floatArrayOf(0f, it, 0f) }
        return detectExercise3Axis(accelTriples, gyroTriples)
    }

    private fun runInference(inputData: ByteBuffer): ExerciseDetectionResult {
        val outputBuffer = ByteBuffer.allocateDirect(OUTPUT_SIZE * 4)
        outputBuffer.order(ByteOrder.nativeOrder())
        interpreter?.run(inputData, outputBuffer)

        outputBuffer.rewind()
        val probabilities = FloatArray(OUTPUT_SIZE)
        for (i in 0 until OUTPUT_SIZE) {
            probabilities[i] = outputBuffer.float
        }

        val exerciseType = getExerciseType(probabilities)
        val confidence = getConfidence(probabilities)
        val calibratedConfidence = applyUserCalibration(exerciseType, confidence)

        return ExerciseDetectionResult(
            exerciseType = exerciseType,
            confidence = calibratedConfidence,
            message = "Detected: ${exerciseType.name.lowercase().replaceFirstChar { it.uppercase() }}"
        )
    }

    private fun prepareInputData3Axis(
        accelerometerData: List<FloatArray>,
        gyroscopeData: List<FloatArray>
    ): ByteBuffer {
        val inputBuffer = ByteBuffer.allocateDirect(INPUT_SIZE * FEATURE_COUNT * 4)
        inputBuffer.order(ByteOrder.nativeOrder())

        val paddedAccel = padOrTruncate3Axis(accelerometerData, INPUT_SIZE)
        val paddedGyro = padOrTruncate3Axis(gyroscopeData, INPUT_SIZE)

        for (i in 0 until INPUT_SIZE) {
            val accel = paddedAccel[i]
            val gyro = paddedGyro[i]

            inputBuffer.putFloat(normalizeAcceleration(accel.getOrElse(0) { 0f }))
            inputBuffer.putFloat(normalizeAcceleration(accel.getOrElse(1) { 0f }))
            inputBuffer.putFloat(normalizeAcceleration(accel.getOrElse(2) { 0f }))

            inputBuffer.putFloat(normalizeGyroscope(gyro.getOrElse(0) { 0f }))
            inputBuffer.putFloat(normalizeGyroscope(gyro.getOrElse(1) { 0f }))
            inputBuffer.putFloat(normalizeGyroscope(gyro.getOrElse(2) { 0f }))
        }

        inputBuffer.rewind()
        return inputBuffer
    }

    private fun padOrTruncate3Axis(data: List<FloatArray>, targetSize: Int): List<FloatArray> {
        return when {
            data.size == targetSize -> data
            data.size > targetSize -> data.takeLast(targetSize)
            else -> data + List(targetSize - data.size) { FloatArray(3) }
        }
    }

    private fun normalizeAcceleration(value: Float): Float {
        return (value / 20.0f).coerceIn(-1.0f, 1.0f)
    }

    private fun normalizeGyroscope(value: Float): Float {
        return (value / 10.0f).coerceIn(-1.0f, 1.0f)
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
            (baseConfidence * calibration.sensitivity).coerceIn(0.0, 1.0)
        } else {
            baseConfidence
        }
    }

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
        val sensitivity: Float,
        val threshold: Float,
        val timestamp: Long
    )
}
