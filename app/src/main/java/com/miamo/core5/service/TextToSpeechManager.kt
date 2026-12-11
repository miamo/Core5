package com.miamo.core5.service

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

/**
 * Manager für Text-to-Speech Funktionalität (Audio-Coach).
 */
class TextToSpeechManager(private val context: Context) {

    companion object {
        private const val TAG = "TextToSpeechManager"
        val PLANK_ANNOUNCEMENT_TIMES = setOf(30, 40, 50, 60)
    }

    private var textToSpeech: TextToSpeech? = null
    private var isInitialized = false
    private var isEnabled = false

    fun initialize() {
        try {
            textToSpeech = TextToSpeech(context) { status ->
                isInitialized = status == TextToSpeech.SUCCESS
                if (isInitialized) {
                    setupTextToSpeech()
                    Log.d(TAG, "Text-to-Speech erfolgreich initialisiert")
                } else {
                    Log.e(TAG, "Text-to-Speech Initialisierung fehlgeschlagen")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fehler bei Text-to-Speech Initialisierung: ${e.message}", e)
            isInitialized = false
        }
    }

    private fun setupTextToSpeech() {
        textToSpeech?.let { tts ->
            val result = tts.setLanguage(Locale.GERMAN)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "Deutsche Sprache nicht verfügbar, verwende Standard")
                tts.language = Locale.getDefault()
            }

            tts.setSpeechRate(0.8f)
            tts.setPitch(1.0f)

            tts.setOnUtteranceProgressListener(
                object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        Log.d(TAG, "Sprachausgabe gestartet: $utteranceId")
                    }

                    override fun onDone(utteranceId: String?) {
                        Log.d(TAG, "Sprachausgabe beendet: $utteranceId")
                    }

                    @Deprecated("Deprecated in Android API")
                    override fun onError(utteranceId: String?) {
                        Log.e(TAG, "Fehler bei Sprachausgabe: $utteranceId")
                    }
                }
            )
        }
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        Log.d(TAG, "Text-to-Speech ${if (enabled) "aktiviert" else "deaktiviert"}")
    }

    fun isAvailable(): Boolean = isInitialized && isEnabled

    fun announcePlankTime(seconds: Int) {
        if (!isAvailable() || seconds !in PLANK_ANNOUNCEMENT_TIMES) return

        val announcement = when (seconds) {
            30 -> "Dreißig Sekunden"
            40 -> "Vierzig Sekunden"
            50 -> "Fünfzig Sekunden"
            60 -> "Sechzig Sekunden"
            else -> "$seconds Sekunden"
        }
        speak(announcement, "plank_time_$seconds")
    }

    fun announceExerciseStart(exerciseName: String, set: Int, totalSets: Int) {
        speak("Bereit für $exerciseName? Satz $set von $totalSets.", "exercise_start")
    }

    fun announceHalfway() {
        speak("Halbzeit geschafft! Bleib dran.", "halfway")
    }

    fun announceTimeRemaining(seconds: Int) {
        when {
            seconds == 10 -> speak("Noch zehn Sekunden.", "time_remaining_10")
            seconds in 1..5 -> speak(seconds.toString(), "countdown_$seconds")
        }
    }

    fun announceRest(seconds: Int) {
        speak("Pause für $seconds Sekunden. Lockere deine Muskeln.", "rest_start")
    }

    fun announceExerciseFinished(exerciseName: String) {
        speak("$exerciseName beendet. Gut gemacht!", "exercise_finished")
    }

    fun speak(text: String, utteranceId: String = "default") {
        if (!isAvailable()) return
        try {
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        } catch (e: Exception) {
            Log.e(TAG, "Fehler bei Sprachausgabe: ${e.message}", e)
        }
    }

    fun stop() {
        try {
            textToSpeech?.stop()
        } catch (e: Exception) {
            Log.e(TAG, "Fehler beim Stoppen der Sprachausgaben: ${e.message}", e)
        }
    }

    fun cleanup() {
        try {
            stop()
            textToSpeech?.shutdown()
            textToSpeech = null
            isInitialized = false
        } catch (e: Exception) {
            Log.e(TAG, "Fehler bei Text-to-Speech Bereinigung: ${e.message}", e)
        }
    }
}
