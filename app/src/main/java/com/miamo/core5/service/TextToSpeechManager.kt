package com.miamo.core5.service

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.miamo.core5.util.LanguageManager
import java.util.Locale

/**
 * Manager für Text-to-Speech Funktionalität (Audio-Coach).
 */
class TextToSpeechManager(private val context: Context) {

    companion object {
        private const val TAG = "TextToSpeechManager"
        const val PLANK_FIRST_ANNOUNCEMENT_SECONDS = 30
        const val PLANK_ANNOUNCEMENT_INTERVAL_SECONDS = 10

        fun shouldAnnouncePlankTime(seconds: Int): Boolean {
            return seconds >= PLANK_FIRST_ANNOUNCEMENT_SECONDS &&
                seconds % PLANK_ANNOUNCEMENT_INTERVAL_SECONDS == 0
        }

        fun formatPlankAnnouncement(seconds: Int, isGerman: Boolean): String {
            if (seconds < 60) {
                return if (isGerman) "$seconds Sekunden" else "$seconds seconds"
            }
            val minutes = seconds / 60
            val remainingSeconds = seconds % 60
            return if (isGerman) {
                val minutePart = if (minutes == 1) "Eine Minute" else "$minutes Minuten"
                if (remainingSeconds == 0) minutePart else "$minutePart $remainingSeconds"
            } else {
                val minutePart = if (minutes == 1) "One minute" else "$minutes minutes"
                if (remainingSeconds == 0) minutePart else "$minutePart $remainingSeconds"
            }
        }
    }

    private var textToSpeech: TextToSpeech? = null
    private var isInitialized = false
    private var isEnabled = false
    private var activeLocale: Locale? = null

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

    private fun isGerman(): Boolean = LanguageManager.getCurrentLanguage(context) == "de"

    private fun ensureLocale() {
        val tts = textToSpeech ?: return
        val desiredLocale = if (isGerman()) Locale.GERMAN else Locale.ENGLISH
        if (activeLocale == desiredLocale) return

        val result = tts.setLanguage(desiredLocale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "Sprache $desiredLocale nicht verfügbar, verwende Standard")
            tts.language = Locale.getDefault()
        }
        activeLocale = desiredLocale
    }

    private fun setupTextToSpeech() {
        textToSpeech?.let { tts ->
            ensureLocale()
            tts.setSpeechRate(0.85f)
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
        if (!isAvailable() || !shouldAnnouncePlankTime(seconds)) return

        val announcement = formatPlankAnnouncement(seconds, isGerman())
        speak(announcement, "plank_time_$seconds")
    }

    fun announceExerciseStart(exerciseName: String, set: Int, totalSets: Int) {
        val text = if (isGerman()) {
            "Bereit für $exerciseName? Satz $set von $totalSets."
        } else {
            "Ready for $exerciseName? Set $set of $totalSets."
        }
        speak(text, "exercise_start")
    }

    fun announceHalfway() {
        val text = if (isGerman()) "Halbzeit geschafft! Bleib dran." else "Halfway there! Keep going."
        speak(text, "halfway")
    }

    fun announceTimeRemaining(seconds: Int) {
        when {
            seconds == 10 -> speak(
                if (isGerman()) "Noch zehn Sekunden." else "Ten seconds left.",
                "time_remaining_10"
            )
            seconds in 1..5 -> speak(seconds.toString(), "countdown_$seconds")
        }
    }

    fun announceRest(seconds: Int) {
        val text = if (isGerman()) {
            "Pause für $seconds Sekunden. Lockere deine Muskeln."
        } else {
            "Rest for $seconds seconds."
        }
        speak(text, "rest_start")
    }

    fun announceExerciseFinished(exerciseName: String) {
        val text = if (isGerman()) {
            "$exerciseName beendet. Gut gemacht!"
        } else {
            "$exerciseName finished. Great job!"
        }
        speak(text, "exercise_finished")
    }

    fun speak(text: String, utteranceId: String = "default") {
        if (!isAvailable()) return
        try {
            ensureLocale()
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
