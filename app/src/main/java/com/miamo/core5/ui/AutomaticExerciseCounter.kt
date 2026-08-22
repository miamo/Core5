package com.miamo.core5.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.*
import kotlin.math.*
import com.miamo.core5.ml.MLExerciseDetector

class AutomaticExerciseCounter(
    private val context: Context,
    private val onRepDetected: (Int) -> Unit,
    private val onError: (String) -> Unit
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var isActive = false
    private var audioJob: Job? = null
    
    // ML Exercise Detector
    private var mlDetector: MLExerciseDetector? = null
    
    // Sensor data buffers
    private val accelerometerBuffer = mutableListOf<Float>()
    private val gyroscopeBuffer = mutableListOf<Float>()
    private val audioBuffer = mutableListOf<Float>()
    
    // Detection parameters
    private var lastRepTime = 0L
    private var repCount = 0
    private var confidence = 0.0
    
    // Exercise-specific configuration
    private var currentExerciseType = MLExerciseDetector.ExerciseType.UNKNOWN
    private var minRepInterval = 800L
    
    // Thresholds for detection (base values)
    private val BASE_ACCELERATION_THRESHOLD = 2.0f
    private val BASE_GYROSCOPE_THRESHOLD = 0.5f
    private val BASE_AUDIO_THRESHOLD = 100.0f
    
    // Effective thresholds (calculated from sensitivity)
    private var minAccelerationThreshold = BASE_ACCELERATION_THRESHOLD
    private var minGyroscopeThreshold = BASE_GYROSCOPE_THRESHOLD
    private var minAudioThreshold = BASE_AUDIO_THRESHOLD
    private var minConfidenceThreshold = 0.7
    
    // State machine for rep detection
    private enum class RepState {
        IDLE, DOWN, BOTTOM, UP
    }
    private var currentRepState = RepState.IDLE
    private var stateEntryTime = 0L
    
    /**
     * Updates the detection sensitivity and threshold
     * sensitivity: 0.0 to 1.0 (Higher = more sensitive, lower thresholds)
     * threshold: 0.0 to 1.0 (Higher = stricter ML confidence required)
     */
    fun updateSettings(sensitivity: Float, threshold: Float, exerciseType: MLExerciseDetector.ExerciseType) {
        this.currentExerciseType = exerciseType
        
        // Exercise-specific intervals to prevent double counting
        minRepInterval = when (exerciseType) {
            MLExerciseDetector.ExerciseType.SQUAT -> 1800L // Squats are slow
            MLExerciseDetector.ExerciseType.PULLUP -> 2000L // Pull-ups take time
            MLExerciseDetector.ExerciseType.PUSHUP -> 1200L // Standard push-up speed
            else -> 1000L
        }
        
        // Sensitivity affects the fallback sensor thresholds
        // 0.5 is default. Higher sensitivity = lower thresholds.
        val factor = 1.0f / (sensitivity * 2.0f).coerceAtLeast(0.1f)
        minAccelerationThreshold = BASE_ACCELERATION_THRESHOLD * factor
        minGyroscopeThreshold = BASE_GYROSCOPE_THRESHOLD * factor
        minAudioThreshold = BASE_AUDIO_THRESHOLD * factor
        
        // Threshold affects the ML confidence requirement
        minConfidenceThreshold = threshold.toDouble().coerceIn(0.1, 0.95)
        
        // Reset state when switching exercises
        currentRepState = RepState.IDLE
        
        // Update ML detector internal calibration if it exists
        mlDetector?.calibrateExercise(exerciseType, sensitivity, threshold)
        
        Log.d("AutomaticCounter", "Settings updated for $exerciseType: sensitivity=$sensitivity (factor=$factor), interval=$minRepInterval")
    }

    // Kalman filter for sensor fusion
    private var kalmanFilter = KalmanFilter()
    
    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (!isActive) return
            
            event?.let { sensorEvent ->
                when (sensorEvent.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        val magnitude = sqrt(
                            sensorEvent.values[0].pow(2) + 
                            sensorEvent.values[1].pow(2) + 
                            sensorEvent.values[2].pow(2)
                        )
                        accelerometerBuffer.add(magnitude)
                        if (accelerometerBuffer.size > 50) accelerometerBuffer.removeAt(0)
                    }
                    Sensor.TYPE_GYROSCOPE -> {
                        val magnitude = sqrt(
                            sensorEvent.values[0].pow(2) + 
                            sensorEvent.values[1].pow(2) + 
                            sensorEvent.values[2].pow(2)
                        )
                        gyroscopeBuffer.add(magnitude)
                        if (gyroscopeBuffer.size > 50) gyroscopeBuffer.removeAt(0)
                    }
                }
                
                // Analyze sensor data for rep detection
                analyzeSensorData()
            }
        }
        
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
            when (accuracy) {
                SensorManager.SENSOR_STATUS_ACCURACY_LOW -> {
                    Log.w("AutomaticCounter", "Sensor accuracy is low - ${sensor?.name ?: "Unknown"}")
                }
                SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> {
                    Log.d("AutomaticCounter", "Sensor accuracy is medium - ${sensor?.name ?: "Unknown"}")
                }
                SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> {
                    Log.d("AutomaticCounter", "Sensor accuracy is high - ${sensor?.name ?: "Unknown"}")
                }
                SensorManager.SENSOR_STATUS_UNRELIABLE -> {
                    Log.w("AutomaticCounter", "Sensor accuracy is unreliable - ${sensor?.name ?: "Unknown"}")
                }
            }
        }
    }
    
    fun start() {
        if (isActive) return
        
        try {
            // Initialize ML detector
            initializeMLDetector()
            
            // Start sensors
            accelerometer?.let { sensor ->
                sensorManager.registerListener(
                    sensorListener, 
                    sensor, 
                    SensorManager.SENSOR_DELAY_GAME
                )
            }
            
            gyroscope?.let { sensor ->
                sensorManager.registerListener(
                    sensorListener, 
                    sensor, 
                    SensorManager.SENSOR_DELAY_GAME
                )
            }
            
            // Start audio recording
            startAudioRecording()
            
            isActive = true
            Log.d("AutomaticCounter", "Started automatic exercise counting")
            
        } catch (e: SecurityException) {
            onError("Sensor permission denied: ${e.message}")
        } catch (e: IllegalArgumentException) {
            onError("Invalid sensor configuration: ${e.message}")
        } catch (e: Exception) {
            onError("Unexpected error starting sensors: ${e.message}")
        }
    }
    
    fun stop() {
        if (!isActive) return
        
        try {
            // Stop sensors
            sensorManager.unregisterListener(sensorListener)
            
            // Stop audio recording
            stopAudioRecording()
            
            // Release ML detector
            mlDetector?.release()
            mlDetector = null
            
            isActive = false
            Log.d("AutomaticCounter", "Stopped automatic exercise counting")
            
        } catch (e: SecurityException) {
            Log.e("AutomaticCounter", "Security error stopping sensors: ${e.message}")
            onError("Security error stopping sensors: ${e.message}")
        } catch (e: Exception) {
            Log.e("AutomaticCounter", "Failed to stop sensors: ${e.message}")
            onError("Failed to stop sensors: ${e.message}")
        }
    }
    
    private fun initializeMLDetector() {
        try {
            mlDetector = MLExerciseDetector(
                context = context,
                onModelLoaded = { success ->
                    if (success) {
                        Log.d("AutomaticCounter", "ML model loaded successfully")
                    } else {
                        Log.w("AutomaticCounter", "ML model failed to load")
                    }
                },
                onError = { error ->
                    Log.e("AutomaticCounter", "ML detector error: $error")
                }
            )
        } catch (e: Exception) {
            Log.e("AutomaticCounter", "Failed to initialize ML detector: ${e.message}")
        }
    }
    
    private fun startAudioRecording() {
        try {
            val bufferSize = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
            
            audioRecord?.startRecording()
            isRecording = true
            
            // Start audio processing with proper job management
            audioJob = CoroutineScope(Dispatchers.IO).launch {
                processAudioData()
            }
            
        } catch (e: SecurityException) {
            Log.e("AutomaticCounter", "Microphone permission denied: ${e.message}")
            onError("Microphone permission denied: ${e.message}")
        } catch (e: IllegalArgumentException) {
            Log.e("AutomaticCounter", "Invalid audio configuration: ${e.message}")
            onError("Invalid audio configuration: ${e.message}")
        } catch (e: Exception) {
            Log.e("AutomaticCounter", "Failed to start audio recording: ${e.message}")
            onError("Failed to start audio recording: ${e.message}")
        }
    }
    
    private fun stopAudioRecording() {
        try {
            isRecording = false
            audioJob?.cancel() // Cancel the coroutine
            audioRecord?.stop()
            audioRecord?.release()
            audioRecord = null
        } catch (e: SecurityException) {
            Log.e("AutomaticCounter", "Security error stopping audio: ${e.message}")
        } catch (e: IllegalStateException) {
            Log.e("AutomaticCounter", "Audio not in recording state: ${e.message}")
        } catch (e: Exception) {
            Log.e("AutomaticCounter", "Failed to stop audio recording: ${e.message}")
        }
    }
    
    private suspend fun processAudioData() {
        val buffer = ShortArray(BUFFER_SIZE)
        
        while (isRecording && isActive) {
            val readSize = audioRecord?.read(buffer, 0, BUFFER_SIZE) ?: 0
            
            if (readSize > 0) {
                // Calculate audio amplitude from short values
                val amplitude = buffer.take(readSize).map { abs(it.toFloat()) }.average().toFloat()
                audioBuffer.add(amplitude)
                
                if (audioBuffer.size > 100) audioBuffer.removeAt(0)
                
                // Analyze audio for movement patterns
                analyzeAudioData()
            }
            
            delay(50) // Process every 50ms
        }
    }
    
    private fun analyzeSensorData() {
        if (accelerometerBuffer.size < 20 || gyroscopeBuffer.size < 20) return
        
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastRepTime < minRepInterval) return
        
        // Use ML detection as priority (if a real model is loaded)
        if (mlDetector != null && mlDetector!!.isModelValid()) {
            val mlResult = mlDetector!!.detectExercise(accelerometerBuffer, gyroscopeBuffer)
            
            if (mlResult.confidence > minConfidenceThreshold) {
                confidence = mlResult.confidence
                if (mlResult.confidence > (minConfidenceThreshold + 0.1).coerceAtMost(1.0)) {
                    detectRep()
                    return
                }
            }
        }
        
        // Fallback to advanced traditional detection
        val smoothedMagnitude = accelerometerBuffer.takeLast(10).average().toFloat()
        
        when (currentExerciseType) {
            MLExerciseDetector.ExerciseType.SQUAT -> analyzeSquatState(smoothedMagnitude, currentTime)
            MLExerciseDetector.ExerciseType.PUSHUP -> analyzePushupState(smoothedMagnitude, currentTime)
            MLExerciseDetector.ExerciseType.PULLUP -> analyzePullupState(smoothedMagnitude, currentTime)
            else -> analyzeGenericState(currentTime)
        }
    }

    private fun analyzePushupState(magnitude: Float, currentTime: Long) {
        val GRAVITY = 9.8f
        // Push-ups have smaller vertical displacement in the pocket than squats
        val threshold = minAccelerationThreshold * 0.4f 

        when (currentRepState) {
            RepState.IDLE -> {
                if (magnitude < GRAVITY - threshold) {
                    currentRepState = RepState.DOWN
                    stateEntryTime = currentTime
                }
            }
            RepState.DOWN -> {
                if (magnitude > GRAVITY + threshold) {
                    currentRepState = RepState.BOTTOM
                    stateEntryTime = currentTime
                }
                if (currentTime - stateEntryTime > 1500) currentRepState = RepState.IDLE
            }
            RepState.BOTTOM -> {
                if (magnitude < GRAVITY + (threshold * 0.5f)) {
                    currentRepState = RepState.UP
                    stateEntryTime = currentTime
                }
                if (currentTime - stateEntryTime > 1000) currentRepState = RepState.IDLE
            }
            RepState.UP -> {
                if (magnitude in (GRAVITY - 0.8f)..(GRAVITY + 0.8f)) {
                    confidence = 0.85
                    detectRep()
                    currentRepState = RepState.IDLE
                }
                if (currentTime - stateEntryTime > 1500) currentRepState = RepState.IDLE
            }
        }
    }

    private fun analyzePullupState(magnitude: Float, currentTime: Long) {
        val GRAVITY = 9.8f
        // Pull-ups: Body goes UP first, then DOWN
        val threshold = minAccelerationThreshold * 0.5f

        when (currentRepState) {
            RepState.IDLE -> {
                // Body pulls up (Acceleration increases as you pull against gravity)
                if (magnitude > GRAVITY + threshold) {
                    currentRepState = RepState.UP
                    stateEntryTime = currentTime
                }
            }
            RepState.UP -> {
                // Top of pull-up (Acceleration drops as you slow down/reach peak)
                if (magnitude < GRAVITY - threshold) {
                    currentRepState = RepState.BOTTOM
                    stateEntryTime = currentTime
                }
                if (currentTime - stateEntryTime > 2000) currentRepState = RepState.IDLE
            }
            RepState.BOTTOM -> {
                // Descent complete, returning to normal gravity
                if (magnitude in (GRAVITY - 1f)..(GRAVITY + 1f)) {
                    confidence = 0.9
                    detectRep()
                    currentRepState = RepState.IDLE
                }
                if (currentTime - stateEntryTime > 2000) currentRepState = RepState.IDLE
            }
            else -> currentRepState = RepState.IDLE
        }
    }

    private fun analyzeSquatState(magnitude: Float, currentTime: Long) {
        val GRAVITY = 9.8f
        
        when (currentRepState) {
            RepState.IDLE -> {
                // Look for start of descent (Magnitude drops below gravity as you start to fall)
                if (magnitude < GRAVITY - (minAccelerationThreshold * 0.5f)) {
                    currentRepState = RepState.DOWN
                    stateEntryTime = currentTime
                }
            }
            RepState.DOWN -> {
                // Look for bottom (Magnitude increases above gravity as you decelerate at the bottom)
                if (magnitude > GRAVITY + (minAccelerationThreshold * 0.8f)) {
                    currentRepState = RepState.BOTTOM
                    stateEntryTime = currentTime
                }
                // Timeout descent if it takes too long without hitting bottom
                if (currentTime - stateEntryTime > 2000) currentRepState = RepState.IDLE
            }
            RepState.BOTTOM -> {
                // Look for start of ascent
                if (magnitude > GRAVITY + (minAccelerationThreshold * 0.4f)) {
                    currentRepState = RepState.UP
                    stateEntryTime = currentTime
                }
                // Timeout bottom state
                if (currentTime - stateEntryTime > 1500) currentRepState = RepState.IDLE
            }
            RepState.UP -> {
                // Rep is complete when magnitude returns to normal range
                if (magnitude in (GRAVITY - 1f)..(GRAVITY + 1f)) {
                    confidence = 0.9
                    detectRep()
                    currentRepState = RepState.IDLE
                }
                // Timeout ascent
                if (currentTime - stateEntryTime > 2000) currentRepState = RepState.IDLE
            }
        }
    }

    private fun analyzeGenericState(currentTime: Long) {
        val accelVariance = calculateVariance(accelerometerBuffer)
        val gyroVariance = calculateVariance(gyroscopeBuffer)
        
        // Only trigger generic detection if there's significant movement
        if (accelVariance > minAccelerationThreshold * 2f && gyroVariance > minGyroscopeThreshold * 2f) {
            confidence = 0.65
            detectRep()
        }
    }
    
    private fun analyzeAudioData() {
        if (audioBuffer.size < 50) return
        
        // Calculate audio variance (indicates movement sounds)
        val audioVariance = calculateVariance(audioBuffer)
        
        // If we have medium confidence from sensors and audio confirms movement
        if (confidence > 0.5 && audioVariance > minAudioThreshold) {
            confidence = 0.8
            detectRep()
        }
    }
    
    private fun detectSquatPattern(accelData: List<Float>, gyroData: List<Float>): Boolean {
        if (accelData.size < 30 || gyroData.size < 30) return false
        
        // Look for characteristic squat pattern: down (decreasing acceleration) then up (increasing acceleration)
        val recentAccel = accelData.takeLast(30)
        val midPoint = recentAccel.size / 2
        
        val firstHalf = recentAccel.take(midPoint)
        val secondHalf = recentAccel.takeLast(midPoint)
        
        val firstHalfAvg = firstHalf.average()
        val secondHalfAvg = secondHalf.average()
        
        // Down then up pattern
        return firstHalfAvg < secondHalfAvg && (secondHalfAvg - firstHalfAvg) > 1.0
    }
    
    private fun calculateVariance(data: List<Float>): Float {
        if (data.isEmpty()) return 0f
        
        val mean = data.average()
        val variance = data.map { (it - mean).pow(2) }.average()
        return variance.toFloat()
    }
    
    private fun detectRep() {
        val currentTime = System.currentTimeMillis()
        
        // Apply Kalman filter to reduce false positives
        val filteredConfidence = kalmanFilter.update(confidence)
        
        if (filteredConfidence > 0.7) {
            repCount++
            lastRepTime = currentTime
            confidence = 0.0
            
            // Notify UI on main thread
            Handler(Looper.getMainLooper()).post {
                onRepDetected(repCount)
            }
            
            Log.d("AutomaticCounter", "Rep detected! Total: $repCount, Confidence: $filteredConfidence")
        }
    }
    
    fun reset() {
        repCount = 0
        confidence = 0.0
        lastRepTime = 0L
        accelerometerBuffer.clear()
        gyroscopeBuffer.clear()
        audioBuffer.clear()
        kalmanFilter.reset()
        
        // Cancel any running audio job
        audioJob?.cancel()
        audioJob = null
    }
    
    fun getCurrentCount(): Int = repCount
    
    fun getConfidence(): Double = confidence
    
    companion object {
        private const val SAMPLE_RATE = 22050  // Lower sample rate for better performance
        private const val BUFFER_SIZE = 512    // Smaller buffer for faster processing
    }
    
    // Simple Kalman filter for sensor fusion
    private inner class KalmanFilter {
        private var estimate = 0.0
        private var errorCovariance = 1.0
        private val processNoise = 0.01
        private val measurementNoise = 0.1
        
        fun update(measurement: Double): Double {
            // Prediction step
            val predictionErrorCovariance = errorCovariance + processNoise
            
            // Update step
            val kalmanGain = predictionErrorCovariance / (predictionErrorCovariance + measurementNoise)
            estimate = estimate + kalmanGain * (measurement - estimate)
            errorCovariance = (1 - kalmanGain) * predictionErrorCovariance
            
            return estimate
        }
        
        fun reset() {
            estimate = 0.0
            errorCovariance = 1.0
        }
    }
}
