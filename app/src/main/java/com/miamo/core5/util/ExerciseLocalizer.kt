package com.miamo.core5.util

import android.content.Context
import com.miamo.core5.R
import java.util.Locale

object ExerciseLocalizer {
    
    fun getLocalizedDescription(context: Context, exerciseName: String): String {
        val locale = Locale.getDefault()
        return when (exerciseName.lowercase()) {
            "dead bug", "dead bugs" -> {
                if (locale.language == "de") {
                    context.getString(R.string.exercise_deadbug_description)
                } else {
                    context.getString(R.string.exercise_deadbug_description)
                }
            }
            "pull-ups", "pull ups" -> {
                if (locale.language == "de") {
                    context.getString(R.string.exercise_pullup_description)
                } else {
                    context.getString(R.string.exercise_pullup_description)
                }
            }
            "push-ups", "push ups" -> {
                if (locale.language == "de") {
                    context.getString(R.string.exercise_pushup_description)
                } else {
                    context.getString(R.string.exercise_pushup_description)
                }
            }
            "squats" -> {
                if (locale.language == "de") {
                    context.getString(R.string.exercise_squat_description)
                } else {
                    context.getString(R.string.exercise_squat_description)
                }
            }
            "plank" -> {
                if (locale.language == "de") {
                    context.getString(R.string.exercise_plank_description)
                } else {
                    context.getString(R.string.exercise_plank_description)
                }
            }
            else -> exerciseName
        }
    }
    
    fun getLocalizedTips(context: Context, exerciseName: String): List<String> {
        val locale = Locale.getDefault()
        return when (exerciseName.lowercase()) {
            "dead bug", "dead bugs" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_deadbug_tip_1),
                        context.getString(R.string.exercise_deadbug_tip_2),
                        context.getString(R.string.exercise_deadbug_tip_3),
                        context.getString(R.string.exercise_deadbug_tip_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_deadbug_tip_1),
                        context.getString(R.string.exercise_deadbug_tip_2),
                        context.getString(R.string.exercise_deadbug_tip_3),
                        context.getString(R.string.exercise_deadbug_tip_4)
                    )
                }
            }
            "pull-ups", "pull ups" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_pullup_tip_1),
                        context.getString(R.string.exercise_pullup_tip_2),
                        context.getString(R.string.exercise_pullup_tip_3),
                        context.getString(R.string.exercise_pullup_tip_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_pullup_tip_1),
                        context.getString(R.string.exercise_pullup_tip_2),
                        context.getString(R.string.exercise_pullup_tip_3),
                        context.getString(R.string.exercise_pullup_tip_4)
                    )
                }
            }
            "push-ups", "push ups" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_pushup_tip_1),
                        context.getString(R.string.exercise_pushup_tip_2),
                        context.getString(R.string.exercise_pushup_tip_3),
                        context.getString(R.string.exercise_pushup_tip_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_pushup_tip_1),
                        context.getString(R.string.exercise_pushup_tip_2),
                        context.getString(R.string.exercise_pushup_tip_3),
                        context.getString(R.string.exercise_pushup_tip_4)
                    )
                }
            }
            "squats" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_squat_tip_1),
                        context.getString(R.string.exercise_squat_tip_2),
                        context.getString(R.string.exercise_squat_tip_3),
                        context.getString(R.string.exercise_squat_tip_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_squat_tip_1),
                        context.getString(R.string.exercise_squat_tip_2),
                        context.getString(R.string.exercise_squat_tip_3),
                        context.getString(R.string.exercise_squat_tip_4)
                    )
                }
            }
            "plank" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_plank_tip_1),
                        context.getString(R.string.exercise_plank_tip_2),
                        context.getString(R.string.exercise_plank_tip_3),
                        context.getString(R.string.exercise_plank_tip_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_plank_tip_1),
                        context.getString(R.string.exercise_plank_tip_2),
                        context.getString(R.string.exercise_plank_tip_3),
                        context.getString(R.string.exercise_plank_tip_4)
                    )
                }
            }
            else -> emptyList()
        }
    }
    
    fun getLocalizedMistakes(context: Context, exerciseName: String): List<String> {
        val locale = Locale.getDefault()
        return when (exerciseName.lowercase()) {
            "dead bug", "dead bugs" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_deadbug_mistake_1),
                        context.getString(R.string.exercise_deadbug_mistake_2),
                        context.getString(R.string.exercise_deadbug_mistake_3),
                        context.getString(R.string.exercise_deadbug_mistake_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_deadbug_mistake_1),
                        context.getString(R.string.exercise_deadbug_mistake_2),
                        context.getString(R.string.exercise_deadbug_mistake_3),
                        context.getString(R.string.exercise_deadbug_mistake_4)
                    )
                }
            }
            "pull-ups", "pull ups" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_pullup_mistake_1),
                        context.getString(R.string.exercise_pullup_mistake_2),
                        context.getString(R.string.exercise_pullup_mistake_3),
                        context.getString(R.string.exercise_pullup_mistake_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_pullup_mistake_1),
                        context.getString(R.string.exercise_pullup_mistake_2),
                        context.getString(R.string.exercise_pullup_mistake_3),
                        context.getString(R.string.exercise_pullup_mistake_4)
                    )
                }
            }
            "push-ups", "push ups" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_pushup_mistake_1),
                        context.getString(R.string.exercise_pushup_mistake_2),
                        context.getString(R.string.exercise_pushup_mistake_3),
                        context.getString(R.string.exercise_pushup_mistake_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_pushup_mistake_1),
                        context.getString(R.string.exercise_pushup_mistake_2),
                        context.getString(R.string.exercise_pushup_mistake_3),
                        context.getString(R.string.exercise_pushup_mistake_4)
                    )
                }
            }
            "squats" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_squat_mistake_1),
                        context.getString(R.string.exercise_squat_mistake_2),
                        context.getString(R.string.exercise_squat_mistake_3),
                        context.getString(R.string.exercise_squat_mistake_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_squat_mistake_1),
                        context.getString(R.string.exercise_squat_mistake_2),
                        context.getString(R.string.exercise_squat_mistake_3),
                        context.getString(R.string.exercise_squat_mistake_4)
                    )
                }
            }
            "plank" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_plank_mistake_1),
                        context.getString(R.string.exercise_plank_mistake_2),
                        context.getString(R.string.exercise_plank_mistake_3),
                        context.getString(R.string.exercise_plank_mistake_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_plank_mistake_1),
                        context.getString(R.string.exercise_plank_mistake_2),
                        context.getString(R.string.exercise_plank_mistake_3),
                        context.getString(R.string.exercise_plank_mistake_4)
                    )
                }
            }
            else -> emptyList()
        }
    }

    fun getAgeBenchmarks(context: Context, exerciseName: String): List<String> {
        val ageRanges = listOf(
            context.getString(R.string.range_18_30),
            context.getString(R.string.range_31_40),
            context.getString(R.string.range_41_50),
            context.getString(R.string.range_51_60),
            context.getString(R.string.range_61_plus)
        )

        val benchmarks = when (exerciseName.lowercase()) {
            "push-ups", "push ups" -> listOf("25–35", "20–30", "15–25", "10–20", "5–15")
            "pull-ups", "pull ups" -> listOf("5–10", "4–8", "3–6", "2–4", "1–2")
            "squats" -> listOf("40–50", "35–45", "30–40", "25–35", "20–30")
            "plank" -> listOf("90–120s", "75–100s", "60–90s", "45–75s", "30–60s")
            "dead bug", "dead bugs" -> listOf("20–30", "15–25", "10–20", "5–15", "3–10")
            else -> return emptyList()
        }

        return ageRanges.zip(benchmarks).map { (range, value) ->
            context.getString(R.string.benchmark_format, range, value)
        }
    }
}
