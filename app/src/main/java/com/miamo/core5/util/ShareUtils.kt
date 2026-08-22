package com.miamo.core5.util

import android.content.Context
import android.content.Intent
import com.miamo.core5.model.WorkoutSummary
import java.util.Locale

object ShareUtils {

    /**
     * Shares a workout summary as text
     */
    fun shareWorkoutSummary(context: Context, summary: WorkoutSummary) {
        val duration = String.format(Locale.US, "%02d:%02d", summary.totalDurationSeconds / 60, summary.totalDurationSeconds % 60)
        
        val details = summary.exerciseSummaries.joinToString("\n") { 
            val value = if (it.exerciseType == "rep") "${it.totalReps} Reps" else String.format(Locale.US, "%02d:%02d", (it.totalDuration ?: 0) / 60, (it.totalDuration ?: 0) % 60)
            "• ${it.exerciseName}: $value (${it.setsCompleted} Sätze)"
        }

        val shareText = """
            🔥 Workout geschafft mit Core5!
            
            Plan: ${summary.planName}
            Dauer: $duration
            Erreichte XP: +${summary.totalPoints}
            
            Details:
            $details
            
            #Core5 #Fitness #HomeWorkout
        """.trimIndent()

        val sendIntent: Intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }

        val shareIntent = Intent.createChooser(sendIntent, "Workout teilen")
        context.startActivity(shareIntent)
    }

    /**
     * Shares an achievement
     */
    fun shareAchievement(context: Context, achievement: com.miamo.core5.model.Achievement) {
        val shareText = """
            🏆 Neues Achievement freigeschaltet!
            
            Name: ${achievement.name}
            Beschreibung: ${achievement.description}
            
            Ich trainiere mit Core5 – Hol dir die App!
            
            #Core5 #Achievement #FitnessGoals #Workout
        """.trimIndent()

        val sendIntent: Intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }

        val shareIntent = Intent.createChooser(sendIntent, "Erfolg teilen")
        context.startActivity(shareIntent)
    }
}
