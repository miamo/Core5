package com.miamo.core5.util

import android.content.Context
import com.miamo.core5.R
import java.util.Locale

object ExerciseLocalizer {
    
    fun getLocalizedDescription(context: Context, exerciseName: String): String {
        val locale = Locale.getDefault()
        return when (exerciseName.lowercase()) {
            "handstand" -> {
                if (locale.language == "de") {
                    context.getString(R.string.exercise_handstand_description)
                } else {
                    context.getString(R.string.exercise_handstand_description)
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
            "handstand" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_handstand_tip_1),
                        context.getString(R.string.exercise_handstand_tip_2),
                        context.getString(R.string.exercise_handstand_tip_3),
                        context.getString(R.string.exercise_handstand_tip_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_handstand_tip_1),
                        context.getString(R.string.exercise_handstand_tip_2),
                        context.getString(R.string.exercise_handstand_tip_3),
                        context.getString(R.string.exercise_handstand_tip_4)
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
            "handstand" -> {
                if (locale.language == "de") {
                    listOf(
                        context.getString(R.string.exercise_handstand_mistake_1),
                        context.getString(R.string.exercise_handstand_mistake_2),
                        context.getString(R.string.exercise_handstand_mistake_3),
                        context.getString(R.string.exercise_handstand_mistake_4)
                    )
                } else {
                    listOf(
                        context.getString(R.string.exercise_handstand_mistake_1),
                        context.getString(R.string.exercise_handstand_mistake_2),
                        context.getString(R.string.exercise_handstand_mistake_3),
                        context.getString(R.string.exercise_handstand_mistake_4)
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
}
