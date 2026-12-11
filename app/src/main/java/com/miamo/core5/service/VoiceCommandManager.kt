package com.miamo.core5.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * Manager für Sprachbefehle in der Core5 App (Android SpeechRecognizer API).
 */
class VoiceCommandManager(private val context: Context) {

    companion object {
        private const val TAG = "VoiceCommandManager"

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
            "zähler zurücksetzen" to "reset_counter",
        )
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isListening = false
    private var shouldContinueListening = false

    fun isListening(): Boolean = isListening

    var onVoiceCommand: ((String, String) -> Unit)? = null

    fun initialize() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            setupSpeechRecognizer()
            Log.d(TAG, "Voice Command Manager initialisiert")
        } else {
            Log.e(TAG, "Spracherkennung ist auf diesem Gerät nicht verfügbar")
        }
    }

    fun startListening() {
        if (isListening) return

        if (!checkMicrophonePermission()) {
            Log.e(TAG, "Mikrofon-Berechtigung fehlt")
            return
        }

        shouldContinueListening = true
        mainHandler.removeCallbacksAndMessages(null)
        startRecognizerInternal()
    }

    private fun startRecognizerInternal() {
        if (isListening || !shouldContinueListening) return

        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().language)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            speechRecognizer?.startListening(intent)
            isListening = true
            Log.d(TAG, "Zuhören gestartet")
        } catch (e: Exception) {
            isListening = false
            Log.e(TAG, "Fehler beim Starten der Spracherkennung: ${e.message}")
        }
    }

    fun stopListening() {
        shouldContinueListening = false
        mainHandler.removeCallbacksAndMessages(null)
        if (isListening) {
            speechRecognizer?.stopListening()
            isListening = false
            Log.d(TAG, "Zuhören gestoppt")
        }
    }

    fun checkMicrophonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun setupSpeechRecognizer() {
        speechRecognizer?.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    isListening = false
                }

                override fun onError(error: Int) {
                    isListening = false
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> restartListeningAfterDelay()
                        else -> Log.e(TAG, "Spracherkennungsfehler: $error")
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        processVoiceCommand(matches[0].lowercase())
                    }
                    restartListeningAfterDelay()
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            }
        )
    }

    private fun processVoiceCommand(recognizedText: String) {
        for ((command, action) in AVAILABLE_COMMANDS) {
            if (recognizedText.contains(command, ignoreCase = true)) {
                Log.d(TAG, "Voice Command erkannt: $command -> $action")
                onVoiceCommand?.invoke(command, action)
                return
            }
        }

        val bestMatch = findBestMatch(recognizedText)
        if (bestMatch != null) {
            Log.d(TAG, "Fuzzy Match gefunden: $recognizedText -> ${bestMatch.second}")
            onVoiceCommand?.invoke(recognizedText, bestMatch.second)
        }
    }

    private fun findBestMatch(recognizedText: String): Pair<String, String>? {
        var bestMatch: Pair<String, String>? = null
        var bestScore = 0.0

        for ((command, action) in AVAILABLE_COMMANDS) {
            val score = calculateSimilarity(recognizedText, command)
            if (score > bestScore && score > 0.7) {
                bestScore = score
                bestMatch = command to action
            }
        }

        return bestMatch
    }

    private fun calculateSimilarity(str1: String, str2: String): Double {
        val longer = if (str1.length > str2.length) str1 else str2
        val shorter = if (str1.length > str2.length) str2 else str1
        if (longer.isEmpty()) return 1.0
        val editDistance = levenshteinDistance(longer, shorter)
        return (longer.length - editDistance) / longer.length.toDouble()
    }

    private fun levenshteinDistance(str1: String, str2: String): Int {
        val matrix = Array(str1.length + 1) { IntArray(str2.length + 1) }
        for (i in 0..str1.length) matrix[i][0] = i
        for (j in 0..str2.length) matrix[0][j] = j

        for (i in 1..str1.length) {
            for (j in 1..str2.length) {
                val cost = if (str1[i - 1] == str2[j - 1]) 0 else 1
                matrix[i][j] = minOf(
                    matrix[i - 1][j] + 1,
                    matrix[i][j - 1] + 1,
                    matrix[i - 1][j - 1] + cost
                )
            }
        }
        return matrix[str1.length][str2.length]
    }

    private fun restartListeningAfterDelay() {
        if (shouldContinueListening) {
            mainHandler.postDelayed({ startRecognizerInternal() }, 1000L)
        }
    }

    fun cleanup() {
        stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
    }
}
