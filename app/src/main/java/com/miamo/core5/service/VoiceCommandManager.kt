package com.miamo.core5.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import com.miamo.core5.util.PermissionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.*

class VoiceCommandManager(
    private val context: Context,
    private val onCommand: (VoiceCommand) -> Unit,
    private val onError: (String) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    
    // Voice command types
    enum class VoiceCommand {
        START_TIMER,
        STOP_TIMER,
        START_COUNTING,
        STOP_COUNTING,
        PAUSE_WORKOUT,
        RESUME_WORKOUT,
        NEXT_EXERCISE,
        PREVIOUS_EXERCISE,
        INCREMENT_REP,
        DECREMENT_REP,
        UNKNOWN
    }
    
    // Command keywords mapping
    private val commandKeywords = mapOf(
        VoiceCommand.START_TIMER to listOf("start timer", "begin timer", "start workout", "begin workout"),
        VoiceCommand.STOP_TIMER to listOf("stop timer", "end timer", "stop workout", "end workout", "finish workout"),
        VoiceCommand.START_COUNTING to listOf("start counting", "begin counting", "start reps", "begin reps", "count reps"),
        VoiceCommand.STOP_COUNTING to listOf("stop counting", "end counting", "stop reps", "end reps"),
        VoiceCommand.PAUSE_WORKOUT to listOf("pause", "pause workout", "hold", "wait"),
        VoiceCommand.RESUME_WORKOUT to listOf("resume", "resume workout", "continue", "go on"),
        VoiceCommand.NEXT_EXERCISE to listOf("next", "next exercise", "next set", "skip"),
        VoiceCommand.PREVIOUS_EXERCISE to listOf("previous", "previous exercise", "back", "go back"),
        VoiceCommand.INCREMENT_REP to listOf("add rep", "plus one", "increment", "count up"),
        VoiceCommand.DECREMENT_REP to listOf("remove rep", "minus one", "decrement", "count down")
    )
    
    init {
        initializeSpeechRecognizer()
    }
    
    private fun initializeSpeechRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer?.setRecognitionListener(createRecognitionListener())
        } else {
            onError("Speech recognition not available on this device")
        }
    }
    
    private fun createRecognitionListener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                Log.d("VoiceCommand", "Ready for speech")
            }
            
            override fun onBeginningOfSpeech() {
                Log.d("VoiceCommand", "Beginning of speech")
            }
            
            override fun onRmsChanged(rmsdB: Float) {
                // Optional: can be used for visual feedback
            }
            
            override fun onBufferReceived(buffer: ByteArray?) {
                // Not used for our implementation
            }
            
            override fun onEndOfSpeech() {
                Log.d("VoiceCommand", "End of speech")
            }
            
            override fun onError(error: Int) {
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_SERVER -> "Server error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                    SpeechRecognizer.ERROR_AUDIO -> "Audio error"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
                    else -> "Unknown error: $error"
                }
                
                Log.e("VoiceCommand", "Recognition error: $errorMessage")
                onError(errorMessage)
                
                // Restart listening after a short delay if it was a temporary error
                if (error in listOf(
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                )) {
                    CoroutineScope(Dispatchers.Main).launch {
                        kotlinx.coroutines.delay(1000)
                        if (isListening) {
                            startListening()
                        }
                    }
                }
            }
            
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val spokenText = matches[0].lowercase(Locale.getDefault())
                    Log.d("VoiceCommand", "Recognized: $spokenText")
                    
                    val command = parseVoiceCommand(spokenText)
                    if (command != VoiceCommand.UNKNOWN) {
                        onCommand(command)
                    } else {
                        onError("Command not recognized: $spokenText")
                    }
                }
                
                // Restart listening for continuous operation
                if (isListening) {
                    startListening()
                }
            }
            
            override fun onPartialResults(partialResults: Bundle?) {
                // Not used for our implementation
            }
            
            override fun onEvent(eventType: Int, params: Bundle?) {
                // Not used for our implementation
            }
        }
    }
    
    private fun parseVoiceCommand(spokenText: String): VoiceCommand {
        for ((command, keywords) in commandKeywords) {
            if (keywords.any { keyword -> spokenText.contains(keyword) }) {
                return command
            }
        }
        return VoiceCommand.UNKNOWN
    }
    
    fun startListening() {
        if (speechRecognizer == null) {
            onError("Speech recognizer not initialized")
            return
        }
        
        // Check if we have RECORD_AUDIO permission
        if (!PermissionManager.hasRecordAudioPermission(context)) {
            onError("Microphone permission is required for voice commands. Please grant RECORD_AUDIO permission in app settings.")
            return
        }
        
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }
            
            speechRecognizer?.startListening(intent)
            isListening = true
            Log.d("VoiceCommand", "Started listening for voice commands")
        } catch (e: Exception) {
            Log.e("VoiceCommand", "Error starting speech recognition", e)
            onError("Failed to start speech recognition: ${e.message}")
        }
    }
    
    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            isListening = false
            Log.d("VoiceCommand", "Stopped listening for voice commands")
        } catch (e: Exception) {
            Log.e("VoiceCommand", "Error stopping speech recognition", e)
        }
    }
    
    fun isListening(): Boolean = isListening
    
    fun hasRequiredPermissions(): Boolean {
        return PermissionManager.hasRecordAudioPermission(context)
    }
    
    fun release() {
        try {
            stopListening()
            speechRecognizer?.destroy()
            speechRecognizer = null
            Log.d("VoiceCommand", "Released speech recognizer")
        } catch (e: Exception) {
            Log.e("VoiceCommand", "Error releasing speech recognizer", e)
        }
    }
}

