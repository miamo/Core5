package com.miamo.core5.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.miamo.core5.util.PermissionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.*

class VoiceCommandManager(
    private val context: Context,
    private val onCommand: (VoiceCommand) -> Unit,
    private val onError: (String) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var restartAttempts = 0
    private var lastRestartTime = 0L
    private val maxRestartAttempts = 3
    private val minRestartInterval = 10000L // 10 seconds between restarts
    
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
    
    // Command keywords mapping - Support for both English and German
    private val commandKeywords = mapOf(
        VoiceCommand.START_TIMER to listOf(
            "start timer", "begin timer", "start workout", "begin workout",
            "timer starten", "workout starten", "anfangen", "start"
        ),
        VoiceCommand.STOP_TIMER to listOf(
            "stop timer", "end timer", "stop workout", "end workout", "finish workout",
            "timer stoppen", "workout stoppen", "beenden", "stopp", "ende"
        ),
        VoiceCommand.START_COUNTING to listOf(
            "start counting", "begin counting", "start reps", "begin reps", "count reps",
            "zählen starten", "wiederholungen starten", "zählen", "reps starten"
        ),
        VoiceCommand.STOP_COUNTING to listOf(
            "stop counting", "end counting", "stop reps", "end reps",
            "zählen stoppen", "wiederholungen stoppen", "zählen beenden"
        ),
        VoiceCommand.PAUSE_WORKOUT to listOf(
            "pause", "pause workout", "hold", "wait",
            "pausieren", "anhalten", "warten", "pause"
        ),
        VoiceCommand.RESUME_WORKOUT to listOf(
            "resume", "resume workout", "continue", "go on",
            "fortsetzen", "weiter", "weiter machen", "fortfahren"
        ),
        VoiceCommand.NEXT_EXERCISE to listOf(
            "next", "next exercise", "next set", "skip",
            "nächste", "nächste übung", "nächster satz", "überspringen"
        ),
        VoiceCommand.PREVIOUS_EXERCISE to listOf(
            "previous", "previous exercise", "back", "go back",
            "vorherige", "vorherige übung", "zurück", "rückwärts"
        ),
        VoiceCommand.INCREMENT_REP to listOf(
            "add rep", "plus one", "increment", "count up",
            "wiederholung hinzufügen", "plus eins", "erhöhen", "hochzählen"
        ),
        VoiceCommand.DECREMENT_REP to listOf(
            "remove rep", "minus one", "decrement", "count down",
            "wiederholung entfernen", "minus eins", "verringern", "runterzählen"
        )
    )
    
    init {
        initializeSpeechRecognizer()
    }
    
    private fun initializeSpeechRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer?.setRecognitionListener(createRecognitionListener())
        } else {
            val locale = Locale.getDefault()
            if (locale.language == "de") {
                onError("Spracherkennung ist auf diesem Gerät nicht verfügbar")
            } else {
                onError("Speech recognition not available on this device")
            }
        }
    }
    
    private fun createRecognitionListener(): RecognitionListener {
        return object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
            // Ready for speech
        }
        
        override fun onBeginningOfSpeech() {
            // Beginning of speech
        }
        
        override fun onRmsChanged(rmsdB: Float) {
            // Optional: can be used for visual feedback
        }
        
        override fun onBufferReceived(buffer: ByteArray?) {
            // Not used for our implementation
        }
        
        override fun onEndOfSpeech() {
            // End of speech
        }
            
            override fun onError(error: Int) {
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> {
                        val locale = Locale.getDefault()
                        if (locale.language == "de") {
                            "Keine Sprache erkannt - sprechen Sie deutlicher oder lauter"
                        } else {
                            "No speech detected - try speaking more clearly or louder"
                        }
                        // Don't restart for NO_MATCH - let user try again manually
                    }
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        val locale = Locale.getDefault()
                        if (locale.language == "de") {
                            "Sprach-Timeout - bitte versuchen Sie es erneut"
                        } else {
                            "Speech timeout - please try again"
                        }
                    }
                    SpeechRecognizer.ERROR_NETWORK -> {
                        val locale = Locale.getDefault()
                        if (locale.language == "de") {
                            "Netzwerkfehler - überprüfen Sie Ihre Internetverbindung"
                        } else {
                            "Network error - check your internet connection"
                        }
                    }
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                        val locale = Locale.getDefault()
                        if (locale.language == "de") {
                            "Netzwerk-Timeout - bitte versuchen Sie es erneut"
                        } else {
                            "Network timeout - please try again"
                        }
                    }
                    SpeechRecognizer.ERROR_SERVER -> {
                        val locale = Locale.getDefault()
                        if (locale.language == "de") {
                            "Serverfehler - bitte versuchen Sie es später erneut"
                        } else {
                            "Server error - please try again later"
                        }
                    }
                    SpeechRecognizer.ERROR_CLIENT -> {
                        val locale = Locale.getDefault()
                        if (locale.language == "de") {
                            "Client-Fehler - Spracherkennung wird neu gestartet"
                        } else {
                            "Client error - restarting speech recognition"
                        }
                    }
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        val locale = Locale.getDefault()
                        if (locale.language == "de") {
                            "Mikrofon-Berechtigung erforderlich - bitte überprüfen Sie die App-Einstellungen"
                        } else {
                            "Microphone permission required - please check app settings"
                        }
                    }
                    SpeechRecognizer.ERROR_AUDIO -> {
                        val locale = Locale.getDefault()
                        if (locale.language == "de") {
                            "Audio-Fehler - überprüfen Sie das Mikrofon und versuchen Sie es erneut"
                        } else {
                            "Audio error - check microphone and try again"
                        }
                    }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                        val locale = Locale.getDefault()
                        if (locale.language == "de") {
                            "Erkennung beschäftigt - bitte warten Sie einen Moment"
                        } else {
                            "Recognizer busy - please wait a moment"
                        }
                    }
                    else -> {
                        val locale = Locale.getDefault()
                        if (locale.language == "de") {
                            "Unbekannter Fehler: $error"
                        } else {
                            "Unknown error: $error"
                        }
                    }
                }
                
                onError(errorMessage)
                
                // Intelligent restart logic to prevent excessive restarts
                if (shouldAttemptRestart(error)) {
                    CoroutineScope(Dispatchers.Main).launch {
                        val delayTime = getRestartDelay(error)
                        delay(delayTime)
                        if (isListening && shouldAttemptRestart(error)) {
                            startListening()
                        }
                    }
                }
            }
            
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val spokenText = matches[0].lowercase(Locale.getDefault())
                    
                    val command = parseVoiceCommand(spokenText)
                    if (command != VoiceCommand.UNKNOWN) {
                        onCommand(command)
                            } else {
            val locale = Locale.getDefault()
            if (locale.language == "de") {
                onError("Befehl nicht erkannt: $spokenText")
            } else {
                onError("Command not recognized: $spokenText")
            }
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
            val locale = Locale.getDefault()
            if (locale.language == "de") {
                onError("Spracherkennung nicht initialisiert")
            } else {
                onError("Speech recognizer not initialized")
            }
            return
        }
        
        // Check if we have RECORD_AUDIO permission
        if (!PermissionManager.hasRecordAudioPermission(context)) {
            onError("Microphone permission is required for voice commands. Please grant RECORD_AUDIO permission in app settings.")
            return
        }
        
        // Check if already listening
        if (isListening) {
            stopListening()
        }
        
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                // Use more stable locale handling
                val locale = Locale.getDefault()
                val preferredLocale = when {
                    locale.language == "de" -> Locale.GERMAN
                    else -> Locale.ENGLISH
                }
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, preferredLocale)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, preferredLocale.toString())
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, preferredLocale.toString())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3) // Increased for better recognition
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500) // Slightly longer minimum
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500) // Longer silence wait
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500) // Partial silence detection
                // Add prefer offline to reduce network issues
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            }
            
            speechRecognizer?.startListening(intent)
            isListening = true
        } catch (exception: Exception) {
            onError("Failed to start speech recognition: ${exception.message}")
        }
    }
    
    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            isListening = false
        } catch (exception: Exception) {
            // Log speech recognition stop errors for debugging
            android.util.Log.w("VoiceCommandManager", "Failed to stop speech recognition: ${exception.message}", exception)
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
        } catch (exception: Exception) {
            // Log speech recognizer release errors for debugging
            android.util.Log.w("VoiceCommandManager", "Failed to release speech recognizer: ${exception.message}", exception)
        }
    }
    
    fun getAvailableCommands(): List<String> {
        return commandKeywords.values.flatten().distinct()
    }
    
    fun getCommandHelp(): String {
        return buildString {
            appendLine("Available voice commands:")
            commandKeywords.forEach { (command, keywords) ->
                appendLine("• ${command.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }}: ${keywords.joinToString(", ")}")
            }
        }
    }
    
    private fun shouldAttemptRestart(error: Int): Boolean {
        val currentTime = System.currentTimeMillis()
        
        // Check if we've exceeded max restart attempts
        if (restartAttempts >= maxRestartAttempts) {
            // Reset after a longer period
            if (currentTime - lastRestartTime > 60000L) { // 1 minute
                restartAttempts = 0
                lastRestartTime = currentTime
            } else {
                return false
            }
        }
        
        // Check minimum interval between restarts
        if (currentTime - lastRestartTime < minRestartInterval) {
            return false
        }
        
        // Only restart for specific error types
        return error in listOf(
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
            SpeechRecognizer.ERROR_CLIENT
        )
    }
    
    private fun getRestartDelay(error: Int): Long {
        restartAttempts++
        lastRestartTime = System.currentTimeMillis()
        
        return when (error) {
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 5000L + (restartAttempts * 2000L) // Progressive delay
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> 8000L + (restartAttempts * 3000L)
            SpeechRecognizer.ERROR_CLIENT -> 10000L + (restartAttempts * 5000L)
            else -> 15000L // Default long delay
        }
    }
    
    fun resetRestartAttempts() {
        restartAttempts = 0
        lastRestartTime = 0L
    }
}

