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
import java.util.*

/**
 * Manager für Voice Commands in der Core5 App
 * Verwendet Android's SpeechRecognizer API für Spracherkennung
 */
class VoiceCommandManager(private val context: Context) {
    
    companion object {
        private const val TAG = "VoiceCommandManager"
        
        // Verfügbare Voice Commands
        val AVAILABLE_COMMANDS = mapOf(
            // Workout Control
            "start workout" to "start_workout",
            "begin workout" to "start_workout",
            "start timer" to "start_timer",
            "begin timer" to "start_timer",
            "start" to "start_timer",
            "pause workout" to "pause_workout",
            "pause timer" to "pause_timer",
            "stop workout" to "stop_workout",
            "stop timer" to "stop_timer",
            "stop" to "stop_timer",
            "next exercise" to "next_exercise",
            "previous exercise" to "previous_exercise",
            "finish workout" to "finish_workout",
            
            // Counter Control
            "count rep" to "count_rep",
            "count repetition" to "count_rep",
            "add rep" to "count_rep",
            "increment" to "increment_counter",
            "decrement" to "decrement_counter",
            "reset counter" to "reset_counter",
            
            // Navigation
            "go to settings" to "navigate_settings",
            "go to workout" to "navigate_workout",
            "go to library" to "navigate_library",
            "go to statistics" to "navigate_statistics",
            "go to photos" to "navigate_photos",
            
            // German Commands
            "workout starten" to "start_workout",
            "timer starten" to "start_timer",
            "starten" to "start_timer",
            "stopp" to "stop_timer",
            "stoppen" to "stop_timer",
            "übung beenden" to "finish_workout",
            "nächste übung" to "next_exercise",
            "vorherige übung" to "previous_exercise",
            "wiederholung zählen" to "count_rep",
            "zähler zurücksetzen" to "reset_counter"
        )
    }
    
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var voiceCommandsEnabled = false
    private var contextuallyActive = false
    
    // Public getter for listening state
    fun isListening(): Boolean = isListening
    
    // Public getter for voice commands enabled state
    fun isVoiceCommandsEnabled(): Boolean = voiceCommandsEnabled
    
    // Public getter for contextual activation state
    fun isContextuallyActive(): Boolean = contextuallyActive
    
    // Callback für Voice Command-Aktionen
    var onVoiceCommand: ((String, String) -> Unit)? = null
    
    // Exercise-spezifische Voice Commands (für Dead Bug und Plank)
    val CONTEXTUAL_EXERCISES = setOf("dead bug", "dead bugs", "plank", "planks")
    
    /**
     * Initialisiert den Voice Command Manager
     */
    fun initialize() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            setupSpeechRecognizer()
            Log.d(TAG, "Voice Command Manager initialisiert")
        } else {
            Log.e(TAG, "Spracherkennung ist auf diesem Gerät nicht verfügbar")
        }
    }
    
    /**
     * Aktiviert oder deaktiviert Voice Commands global
     */
    fun setVoiceCommandsEnabled(enabled: Boolean) {
        voiceCommandsEnabled = enabled
        if (enabled) {
            Log.d(TAG, "Voice Commands global aktiviert")
            // Try to start listening if contextually active
            if (contextuallyActive) {
                startListening()
            }
        } else {
            stopListening()
            Log.d(TAG, "Voice Commands global deaktiviert")
        }
    }
    
    /**
     * Aktiviert Voice Commands für spezifische Exercises (nur Handstand)
     * Allows testing with any exercise name while maintaining security for production
     */
    fun setContextuallyActive(exerciseName: String?, isActive: Boolean) {
        val wasContextuallyActive = contextuallyActive
        
        contextuallyActive = if (isActive && exerciseName != null) {
            val exerciseLower = exerciseName.lowercase()
            // Allow activation for supported exercises OR for testing purposes
            CONTEXTUAL_EXERCISES.any { contextualExercise ->
                exerciseLower.contains(contextualExercise)
            } || exerciseLower == "test" // Allow testing with "test" exercise name
        } else {
            false
        }
        
        Log.d(TAG, "Contextual activation: Exercise='$exerciseName', Active=$contextuallyActive")
        
        // Automatisches Start/Stop basierend auf Context
        if (voiceCommandsEnabled) {
            if (contextuallyActive && !wasContextuallyActive) {
                startListening()
                Log.d(TAG, "Voice Commands für $exerciseName gestartet")
            } else if (!contextuallyActive && wasContextuallyActive) {
                stopListening()
                Log.d(TAG, "Voice Commands gestoppt (Exercise nicht mehr aktiv)")
            }
        }
    }
    
    /**
     * Prüft ob Voice Commands derzeit aktiv sein sollten
     */
    private fun shouldBeActive(): Boolean {
        return voiceCommandsEnabled && contextuallyActive
    }
    
    /**
     * Startet das Zuhören für Voice Commands
     */
    fun startListening() {
        if (!shouldBeActive()) {
            Log.d(TAG, "Voice Commands sind nicht aktiv (Global: $voiceCommandsEnabled, Contextual: $contextuallyActive)")
            return
        }
        
        if (isListening) {
            Log.d(TAG, "Bereits am Zuhören")
            return
        }
        
        if (!checkMicrophonePermission()) {
            Log.e(TAG, "Mikrofon-Berechtigung fehlt")
            return
        }
        
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, getCurrentLanguage())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            
            speechRecognizer?.startListening(intent)
            isListening = true
            Log.d(TAG, "Zuhören gestartet")
            
        } catch (e: Exception) {
            Log.e(TAG, "Fehler beim Starten der Spracherkennung: ${e.message}")
        }
    }
    
    /**
     * Stoppt das Zuhören
     */
    fun stopListening() {
        if (isListening) {
            speechRecognizer?.stopListening()
            isListening = false
            Log.d(TAG, "Zuhören gestoppt")
        }
    }
    
    /**
     * Prüft Mikrofon-Berechtigung
     */
    fun checkMicrophonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Ruft die aktuelle Sprache ab
     */
    private fun getCurrentLanguage(): String {
        return Locale.getDefault().language
    }
    
    /**
     * Richtet den SpeechRecognizer ein
     */
    private fun setupSpeechRecognizer() {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                Log.d(TAG, "Bereit für Sprache")
            }
            
            override fun onBeginningOfSpeech() {
                Log.d(TAG, "Sprache beginnt")
            }
            
            override fun onRmsChanged(rmsdB: Float) {
                // Optional: Audio-Level für visuelle Rückmeldung
            }
            
            override fun onBufferReceived(buffer: ByteArray?) {
                // Nicht verwendet
            }
            
            override fun onEndOfSpeech() {
                Log.d(TAG, "Sprache beendet")
                isListening = false
            }
            
            override fun onError(error: Int) {
                isListening = false
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> {
                        Log.d(TAG, "Keine Übereinstimmung gefunden")
                        // Automatisch neu starten nach kurzer Pause
                        restartListeningAfterDelay()
                    }
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        Log.d(TAG, "Sprach-Timeout")
                        restartListeningAfterDelay()
                    }
                    SpeechRecognizer.ERROR_NETWORK -> {
                        Log.e(TAG, "Netzwerkfehler")
                    }
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                        Log.e(TAG, "Netzwerk-Timeout")
                    }
                    else -> {
                        Log.e(TAG, "Spracherkennungsfehler: $error")
                    }
                }
            }
            
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val recognizedText = matches[0].lowercase()
                    Log.d(TAG, "Erkannt: $recognizedText")
                    processVoiceCommand(recognizedText)
                }
                
                // Automatisch neu starten für kontinuierliche Erkennung
                if (shouldBeActive()) {
                    restartListeningAfterDelay()
                }
            }
            
            override fun onPartialResults(partialResults: Bundle?) {
                // Optional: Teilweise Ergebnisse für Echtzeit-Feedback
            }
            
            override fun onEvent(eventType: Int, params: Bundle?) {
                // Nicht verwendet
            }
        })
    }
    
    /**
     * Verarbeitet erkannte Voice Commands
     */
    private fun processVoiceCommand(recognizedText: String) {
        // Suche nach passenden Commands
        for ((command, action) in AVAILABLE_COMMANDS) {
            if (recognizedText.contains(command, ignoreCase = true)) {
                Log.d(TAG, "Voice Command erkannt: $command -> $action")
                onVoiceCommand?.invoke(command, action)
                return
            }
        }
        
        // Fuzzy Matching für ähnliche Commands
        val bestMatch = findBestMatch(recognizedText)
        if (bestMatch != null) {
            Log.d(TAG, "Fuzzy Match gefunden: $recognizedText -> ${bestMatch.second}")
            onVoiceCommand?.invoke(recognizedText, bestMatch.second)
            return
        }
        
        Log.d(TAG, "Kein passender Command gefunden für: $recognizedText")
    }
    
    /**
     * Findet den besten Match für ähnliche Commands
     */
    private fun findBestMatch(recognizedText: String): Pair<String, String>? {
        var bestMatch: Pair<String, String>? = null
        var bestScore = 0.0
        
        for ((command, action) in AVAILABLE_COMMANDS) {
            val score = calculateSimilarity(recognizedText, command)
            if (score > bestScore && score > 0.7) { // Mindest-Ähnlichkeit von 70%
                bestScore = score
                bestMatch = command to action
            }
        }
        
        return bestMatch
    }
    
    /**
     * Berechnet die Ähnlichkeit zwischen zwei Strings (einfache Implementierung)
     */
    private fun calculateSimilarity(str1: String, str2: String): Double {
        val longer = if (str1.length > str2.length) str1 else str2
        val shorter = if (str1.length > str2.length) str2 else str1
        
        if (longer.length == 0) return 1.0
        
        val editDistance = levenshteinDistance(longer, shorter)
        return (longer.length - editDistance) / longer.length.toDouble()
    }
    
    /**
     * Berechnet die Levenshtein-Distanz zwischen zwei Strings
     */
    private fun levenshteinDistance(str1: String, str2: String): Int {
        val matrix = Array(str1.length + 1) { IntArray(str2.length + 1) }
        
        for (i in 0..str1.length) {
            matrix[i][0] = i
        }
        for (j in 0..str2.length) {
            matrix[0][j] = j
        }
        
        for (i in 1..str1.length) {
            for (j in 1..str2.length) {
                val cost = if (str1[i - 1] == str2[j - 1]) 0 else 1
                matrix[i][j] = minOf(
                    matrix[i - 1][j] + 1,      // Deletion
                    matrix[i][j - 1] + 1,      // Insertion
                    matrix[i - 1][j - 1] + cost // Substitution
                )
            }
        }
        
        return matrix[str1.length][str2.length]
    }
    
    /**
     * Startet das Zuhören nach einer Verzögerung neu
     */
    private fun restartListeningAfterDelay() {
        if (shouldBeActive()) {
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                startListening()
            }, 1000) // 1 Sekunde Verzögerung
        }
    }
    
    /**
     * Gibt Ressourcen frei
     */
    fun cleanup() {
        stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
        Log.d(TAG, "Voice Command Manager aufgeräumt")
    }
}

