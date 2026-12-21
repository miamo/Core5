package com.miamo.core5.util

import android.content.Context
import android.content.Intent
import com.miamo.core5.R
import com.miamo.core5.model.Achievement
import com.miamo.core5.model.WorkoutSummary
import java.util.Locale

object ShareUtils {

    /**
     * Shares a workout summary as localized text
     */
    fun shareWorkoutSummary(context: Context, summary: WorkoutSummary) {
        val duration = String.format(
            Locale.US,
            "%02d:%02d",
            summary.totalDurationSeconds / 60,
            summary.totalDurationSeconds % 60
        )

        val details = summary.exerciseSummaries.joinToString("\n") {
            val value = if (it.exerciseType == "rep") {
                context.getString(R.string.share_workout_reps_value, it.totalReps ?: 0)
            } else {
                String.format(
                    Locale.US,
                    "%02d:%02d",
                    (it.totalDuration ?: 0) / 60,
                    (it.totalDuration ?: 0) % 60
                )
            }
            context.getString(
                R.string.share_workout_detail_line,
                it.exerciseName,
                value,
                it.setsCompleted
            )
        }

        val localizedPlanNameRes = LocalizationHelper.autoPlanNameRes(summary.planName)
        val displayPlanName = if (localizedPlanNameRes != null) {
            context.getString(localizedPlanNameRes)
        } else {
            summary.planName
        }

        val shareText = context.getString(
            R.string.share_workout_body,
            displayPlanName,
            duration,
            summary.totalPoints,
            details
        )

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }

        val shareIntent = Intent.createChooser(
            sendIntent,
            context.getString(R.string.share_workout_chooser)
        )
        context.startActivity(shareIntent)
    }

    /**
     * Shares a localized achievement
     */
    fun shareAchievement(context: Context, achievement: Achievement) {
        val displayName = LocalizationHelper.localizedAchievementName(context, achievement)
        val displayDesc = LocalizationHelper.localizedAchievementDescription(context, achievement)

        val shareText = context.getString(
            R.string.share_achievement_body,
            displayName,
            displayDesc
        )

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }

        val shareIntent = Intent.createChooser(
            sendIntent,
            context.getString(R.string.share_achievement_chooser)
        )
        context.startActivity(shareIntent)
    }
}
