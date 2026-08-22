package com.miamo.core5.service

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.*

/**
 * Manager für Text-to-Speech Funktionalität
 * Verwendet Android's TextToSpeech API für Sprachausgaben
 */
class TextToSpeechManager(private val context: Context) {
    
    companion object {
        private const val TAG = "TextToSpeechManager"
        
        // Zeitpunkte für Plank-Ankündigungen (in Sekunden)
        val PLANK_ANNOUNCEMENT_TIMES = setOf(30, 40, 50, 60)
    }
    
    private var textToSpeech: TextToSpeech? = null
    private var isInitialized = false
    private var isEnabled = false
    
    // Callback für Initialisierung
    var onInitialized: ((Boolean) -> Unit)? = null
    
    /**
     * Initialisiert Text-to-Speech
     */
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
                onInitialized?.invoke(isInitialized)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fehler bei Text-to-Speech Initialisierung: ${e.message}", e)
            isInitialized = false
            onInitialized?.invoke(false)
        }
    }
    
    /**
     * Konfiguriert Text-to-Speech Einstellungen
     */
    private fun setupTextToSpeech() {
        textToSpeech?.let { tts ->
            // Sprache auf Deutsch setzen
            val locale = Locale.GERMAN
            val result = tts.setLanguage(locale)
            
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "Deutsche Sprache nicht verfügbar, verwende Standard")
                tts.setLanguage(Locale.getDefault())
            }
            
            // Sprechgeschwindigkeit und Tonhöhe anpassen
            tts.setSpeechRate(0.8f) // Etwas langsamer für bessere Verständlichkeit
            tts.setPitch(1.0f) // Normale Tonhöhe
            
            // Utterance Progress Listener für Feedback
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                @Deprecated("This method overrides a deprecated member", ReplaceWith("onStart(utteranceId: String?)"))
                override fun onStart(utteranceId: String?) {
                    Log.d(TAG, "Sprachausgabe gestartet: $utteranceId")
                }
                
                @Deprecated("This method overrides a deprecated member", ReplaceWith("onDone(utteranceId: String?)"))
                override fun onDone(utteranceId: String?) {
                    Log.d(TAG, "Sprachausgabe beendet: $utteranceId")
                }
                
                @Deprecated("This method overrides a deprecated member", ReplaceWith("onError(utteranceId: String?)"))
                override fun onError(utteranceId: String?) {
                    Log.e(TAG, "Fehler bei Sprachausgabe: $utteranceId")
                }
            })
        }
    }
    
    /**
     * Aktiviert oder deaktiviert Text-to-Speech
     */
    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        Log.d(TAG, "Text-to-Speech ${if (enabled) "aktiviert" else "deaktiviert"}")
    }
    
    /**
     * Prüft ob Text-to-Speech verfügbar ist
     */
    fun isAvailable(): Boolean {
        return isInitialized && isEnabled
    }
    
    /**
     * Sagt die Zeit für Plank-Übungen an
     */
    fun announcePlankTime(seconds: Int) {
        if (!isAvailable()) {
            Log.d(TAG, "Text-to-Speech nicht verfügbar, überspringe Ankündigung")
            return
        }
        
        // Prüfe ob es ein Ankündigungszeitpunkt ist
        if (seconds in PLANK_ANNOUNCEMENT_TIMES) {
            val announcement = when (seconds) {
                30 -> "Dreißig Sekunden"
                40 -> "Vierzig Sekunden"
                50 -> "Fünfzig Sekunden"
                60 -> "Sechzig Sekunden"
                else -> "${seconds} Sekunden"
            }
            
            speak(announcement, "plank_time_$seconds")
            Log.d(TAG, "Plank-Zeit angesagt: $announcement")
        }
    }
    
    /**
     * Announces the start of an exercise
     */
    fun announceExerciseStart(exerciseName: String, set: Int, totalSets: Int) {
        val text = "Bereit für $exerciseName? Satz $set von $totalSets."
        speak(text, "exercise_start")
    }

    /**
     * Announces halfway point for timed exercises
     */
    fun announceHalfway() {
        speak("Halbzeit geschafft! Bleib dran.", "halfway")
    }

    /**
     * Announces time remaining for timed exercises
     */
    fun announceTimeRemaining(seconds: Int) {
        if (seconds == 10) {
            speak("Noch zehn Sekunden.", "time_remaining_10")
        } else if (seconds in 1..5) {
            speak("$seconds", "countdown_$seconds")
        }
    }

    /**
     * Announces rest period
     */
    fun announceRest(seconds: Int) {
        speak("Pause für $seconds Sekunden. Lockere deine Muskeln.", "rest_start")
    }

    /**
     * Announces exercise completion
     */
    fun announceExerciseFinished(exerciseName: String) {
        speak("$exerciseName beendet. Gut gemacht!", "exercise_finished")
    }

    /**
     * Sagt einen beliebigen Text an
     */
    fun speak(text: String, utteranceId: String = "default") {
        if (!isAvailable()) {
            Log.d(TAG, "Text-to-Speech nicht verfügbar, kann nicht sprechen: $text")
            return
        }
        
        try {
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            Log.d(TAG, "Sprachausgabe gestartet: $text")
        } catch (e: Exception) {
            Log.e(TAG, "Fehler bei Sprachausgabe: ${e.message}", e)
        }
    }
    
    /**
     * Stoppt alle laufenden Sprachausgaben
     */
    fun stop() {
        try {
            textToSpeech?.stop()
            Log.d(TAG, "Alle Sprachausgaben gestoppt")
        } catch (e: Exception) {
            Log.e(TAG, "Fehler beim Stoppen der Sprachausgaben: ${e.message}", e)
        }
    }
    
    /**
     * Bereinigt Ressourcen
     */
    fun cleanup() {
        try {
            stop()
            textToSpeech?.shutdown()
            textToSpeech = null
            isInitialized = false
            Log.d(TAG, "Text-to-Speech bereinigt")
        } catch (e: Exception) {
            Log.e(TAG, "Fehler bei Text-to-Speech Bereinigung: ${e.message}", e)
        }
    }
}
