package com.miamo.core5.util

import android.content.Context
import androidx.annotation.StringRes
import com.miamo.core5.R
import com.miamo.core5.model.Achievement
import com.miamo.core5.model.AchievementLevel

object LocalizationHelper {

    @StringRes
    fun achievementNameRes(canonicalName: String): Int? = when (canonicalName) {
        "Dead Bug Beginner" -> R.string.ach_dead_bug_beginner_name
        "Dead Bug Intermediate" -> R.string.ach_dead_bug_intermediate_name
        "Dead Bug Master" -> R.string.ach_dead_bug_master_name
        "Dead Bug Streak" -> R.string.ach_dead_bug_streak_name
        "Dead Bug Form Master" -> R.string.ach_dead_bug_form_master_name

        "Plank Beginner" -> R.string.ach_plank_beginner_name
        "Plank Warrior" -> R.string.ach_plank_warrior_name
        "Plank Master" -> R.string.ach_plank_master_name
        "Plank Streak" -> R.string.ach_plank_streak_name
        "Weighted Plank" -> R.string.ach_weighted_plank_name

        "Push-up Beginner" -> R.string.ach_pushup_beginner_name
        "Push-up Warrior" -> R.string.ach_pushup_warrior_name
        "Push-up Master" -> R.string.ach_pushup_master_name
        "Push-up Streak" -> R.string.ach_pushup_streak_name
        "Pike Push-up Master" -> R.string.ach_pike_pushup_master_name

        "Pull-up Beginner" -> R.string.ach_pullup_beginner_name
        "Pull-up Warrior" -> R.string.ach_pullup_warrior_name
        "Pull-up Master" -> R.string.ach_pullup_master_name

        "Consistent Starter" -> R.string.ach_consistent_starter_name
        "Week Warrior" -> R.string.ach_week_warrior_name
        "Habit Builder" -> R.string.ach_habit_builder_name
        "Unstoppable" -> R.string.ach_unstoppable_name

        "Squat Beginner" -> R.string.ach_squat_beginner_name
        "Squat Warrior" -> R.string.ach_squat_warrior_name
        "Squat Master" -> R.string.ach_squat_master_name
        "Squat Streak" -> R.string.ach_squat_streak_name
        "Pistol Squat" -> R.string.ach_pistol_squat_name
        else -> null
    }

    @StringRes
    fun achievementDescriptionRes(canonicalName: String): Int? = when (canonicalName) {
        "Dead Bug Beginner" -> R.string.ach_dead_bug_beginner_desc
        "Dead Bug Intermediate" -> R.string.ach_dead_bug_intermediate_desc
        "Dead Bug Master" -> R.string.ach_dead_bug_master_desc
        "Dead Bug Streak" -> R.string.ach_dead_bug_streak_desc
        "Dead Bug Form Master" -> R.string.ach_dead_bug_form_master_desc

        "Plank Beginner" -> R.string.ach_plank_beginner_desc
        "Plank Warrior" -> R.string.ach_plank_warrior_desc
        "Plank Master" -> R.string.ach_plank_master_desc
        "Plank Streak" -> R.string.ach_plank_streak_desc
        "Weighted Plank" -> R.string.ach_weighted_plank_desc

        "Push-up Beginner" -> R.string.ach_pushup_beginner_desc
        "Push-up Warrior" -> R.string.ach_pushup_warrior_desc
        "Push-up Master" -> R.string.ach_pushup_master_desc
        "Push-up Streak" -> R.string.ach_pushup_streak_desc
        "Pike Push-up Master" -> R.string.ach_pike_pushup_master_desc

        "Pull-up Beginner" -> R.string.ach_pullup_beginner_desc
        "Pull-up Warrior" -> R.string.ach_pullup_warrior_desc
        "Pull-up Master" -> R.string.ach_pullup_master_desc

        "Consistent Starter" -> R.string.ach_consistent_starter_desc
        "Week Warrior" -> R.string.ach_week_warrior_desc
        "Habit Builder" -> R.string.ach_habit_builder_desc
        "Unstoppable" -> R.string.ach_unstoppable_desc

        "Squat Beginner" -> R.string.ach_squat_beginner_desc
        "Squat Warrior" -> R.string.ach_squat_warrior_desc
        "Squat Master" -> R.string.ach_squat_master_desc
        "Squat Streak" -> R.string.ach_squat_streak_desc
        "Pistol Squat" -> R.string.ach_pistol_squat_desc
        else -> null
    }

    @StringRes
    fun achievementLevelRes(level: AchievementLevel): Int = when (level) {
        AchievementLevel.BRONZE -> R.string.achievement_level_bronze
        AchievementLevel.SILVER -> R.string.achievement_level_silver
        AchievementLevel.GOLD -> R.string.achievement_level_gold
        AchievementLevel.PLATINUM -> R.string.achievement_level_platinum
        AchievementLevel.DIAMOND -> R.string.achievement_level_diamond
    }

    @StringRes
    fun achievementUnitRes(unit: String): Int? = when (unit.lowercase()) {
        "reps" -> R.string.achievement_unit_reps
        "seconds" -> R.string.achievement_unit_seconds
        "days" -> R.string.achievement_unit_days
        "attempts" -> R.string.achievement_unit_attempts
        else -> null
    }

    @StringRes
    fun autoPlanNameRes(planName: String): Int? = when (planName.trim()) {
        "Leicht Workout", "Easy Workout" -> R.string.auto_plan_easy_name
        "Mittel Workout", "Medium Workout" -> R.string.auto_plan_medium_name
        "Schwer Workout", "Hard Workout" -> R.string.auto_plan_hard_name
        else -> null
    }

    @StringRes
    fun autoPlanDescriptionRes(planName: String, description: String?): Int? {
        return when (description?.trim()) {
            "Ein sanftes Workout zum Einstieg.", "A gentle workout to get started." ->
                R.string.auto_plan_easy_desc
            "Ein ausgewogenes Training für Fortgeschrittene.", "A balanced workout for intermediate athletes." ->
                R.string.auto_plan_medium_desc
            "Ein intensives Workout für Profis.", "An intense workout for advanced athletes." ->
                R.string.auto_plan_hard_desc
            else -> when (planName.trim()) {
                "Leicht Workout", "Easy Workout" -> R.string.auto_plan_easy_desc
                "Mittel Workout", "Medium Workout" -> R.string.auto_plan_medium_desc
                "Schwer Workout", "Hard Workout" -> R.string.auto_plan_hard_desc
                else -> null
            }
        }
    }

    fun localizedAchievementName(context: Context, achievement: Achievement): String {
        val resId = achievementNameRes(achievement.name)
        return if (resId != null) context.getString(resId) else achievement.name
    }

    fun localizedAchievementDescription(context: Context, achievement: Achievement): String {
        val resId = achievementDescriptionRes(achievement.name)
        return if (resId != null) context.getString(resId) else achievement.description
    }
}
