package com.miamo.core5.service

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

/**
 * Low-latency acoustic feedback for workout rep counting and timer cues.
 * Uses a single reusable [ToneGenerator] on [AudioManager.STREAM_MUSIC] to avoid
 * per-tap MediaPlayer allocations and respect media volume / Bluetooth headphones.
 */
class WorkoutSoundPlayer {

    companion object {
        private const val TAG = "WorkoutSoundPlayer"
        private const val REP_TONE_DURATION_MS = 120
        private const val TARGET_TONE_DURATION_MS = 300
        private const val GO_TONE_DURATION_MS = 250
    }

    private var toneGenerator: ToneGenerator? = null

    private fun getOrCreateToneGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = try {
                ToneGenerator(AudioManager.STREAM_MUSIC, ToneGenerator.MAX_VOLUME)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to initialize ToneGenerator: ${e.message}")
                null
            }
        }
        return toneGenerator
    }

    /** Crisp short beep played on every counted repetition (touch, +, pocket, or voice). */
    fun playRepSound() {
        playTone(ToneGenerator.TONE_PROP_BEEP, REP_TONE_DURATION_MS)
    }

    /** Distinct confirmation chime played when a set's target rep count is reached. */
    fun playTargetReachedSound() {
        playTone(ToneGenerator.TONE_PROP_ACK, TARGET_TONE_DURATION_MS)
    }

    /** Signal tone played when a countdown or rest period finishes. */
    fun playGoSound() {
        playTone(ToneGenerator.TONE_PROP_BEEP2, GO_TONE_DURATION_MS)
    }

    @Synchronized
    private fun playTone(toneType: Int, durationMs: Int) {
        try {
            val generator = getOrCreateToneGenerator() ?: return
            generator.stopTone()
            generator.startTone(toneType, durationMs)
        } catch (e: Exception) {
            Log.w(TAG, "Error playing tone $toneType: ${e.message}")
            release()
        }
    }

    @Synchronized
    fun release() {
        try {
            toneGenerator?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing ToneGenerator: ${e.message}")
        } finally {
            toneGenerator = null
        }
    }
}
