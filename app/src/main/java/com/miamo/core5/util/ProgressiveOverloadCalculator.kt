package com.miamo.core5.util

import com.miamo.core5.model.Exercise
import com.miamo.core5.model.WorkoutSession
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class PersonalRecord(
    val exerciseId: Int,
    val exerciseName: String,
    val isTimed: Boolean,
    val bestValue: Int,
    val achievedAt: Long
)

data class OverloadSuggestion(
    val exerciseId: Int,
    val exerciseName: String,
    val isTimed: Boolean,
    val recentAverage: Int,
    val suggestedTarget: Int,
    val increment: Int
)

object ProgressiveOverloadCalculator {

    private const val SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L

    /**
     * Returns the localized weekday name with the highest number of sessions, or "-" when empty.
     */
    fun calculateMostActiveDay(
        sessions: List<WorkoutSession>,
        locale: Locale = Locale.getDefault()
    ): String {
        if (sessions.isEmpty()) return "-"

        val calendar = Calendar.getInstance(locale)
        val countsByDayOfWeek = mutableMapOf<Int, Int>()
        for (session in sessions) {
            calendar.timeInMillis = session.timestamp
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
            countsByDayOfWeek[dayOfWeek] = (countsByDayOfWeek[dayOfWeek] ?: 0) + 1
        }

        val topDay = countsByDayOfWeek.maxByOrNull { it.value }?.key ?: return "-"
        calendar.set(Calendar.DAY_OF_WEEK, topDay)
        return calendar.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, locale) ?: "-"
    }

    /**
     * Counts distinct workout days within the last 7 days relative to [nowMillis].
     */
    fun calculateWeeklyWorkoutDays(
        sessions: List<WorkoutSession>,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (sessions.isEmpty()) return 0
        val cutoff = nowMillis - SEVEN_DAYS_MILLIS
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sessions
            .asSequence()
            .filter { it.timestamp in cutoff..nowMillis }
            .map { dayFormat.format(Date(it.timestamp)) }
            .distinct()
            .count()
    }

    /**
     * Computes average logged sets per distinct training day.
     */
    fun calculateAverageSetsPerWorkoutDay(sessions: List<WorkoutSession>): Float {
        if (sessions.isEmpty()) return 0f
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val uniqueDays = sessions.map { dayFormat.format(Date(it.timestamp)) }.distinct().size
        return if (uniqueDays > 0) sessions.size.toFloat() / uniqueDays else 0f
    }

    /**
     * Calculates the best single-set Personal Record (reps or seconds) per exercise.
     */
    fun calculatePersonalRecords(
        exercises: List<Exercise>,
        sessions: List<WorkoutSession>
    ): List<PersonalRecord> {
        if (exercises.isEmpty() || sessions.isEmpty()) return emptyList()

        val sessionsByExercise = sessions.groupBy { it.exerciseId }
        return exercises.mapNotNull { exercise ->
            val isTimed = exercise.type.equals("timed", ignoreCase = true)
            val exerciseSessions = sessionsByExercise[exercise.id].orEmpty()
            val bestSession = exerciseSessions
                .mapNotNull { session ->
                    val value = if (isTimed) session.durationSeconds else session.reps
                    if (value != null && value > 0) session to value else null
                }
                .maxByOrNull { it.second }
                ?: return@mapNotNull null

            PersonalRecord(
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                isTimed = isTimed,
                bestValue = bestSession.second,
                achievedAt = bestSession.first.timestamp
            )
        }.sortedByDescending { it.achievedAt }
    }

    /**
     * Generates progressive overload targets based on the last 2..5 sessions for each exercise.
     */
    fun calculateOverloadSuggestions(
        exercises: List<Exercise>,
        sessions: List<WorkoutSession>,
        recentWindowSize: Int = 5
    ): List<OverloadSuggestion> {
        if (exercises.isEmpty() || sessions.isEmpty()) return emptyList()

        val sessionsByExercise = sessions.groupBy { it.exerciseId }
        return exercises.mapNotNull { exercise ->
            val isTimed = exercise.type.equals("timed", ignoreCase = true)
            val recentValues = sessionsByExercise[exercise.id].orEmpty()
                .sortedByDescending { it.timestamp }
                .mapNotNull { session ->
                    val value = if (isTimed) session.durationSeconds else session.reps
                    if (value != null && value > 0) value else null
                }
                .take(recentWindowSize)

            if (recentValues.size < 2) return@mapNotNull null

            val recentAverage = recentValues.average().roundToInt()
            if (recentAverage <= 0) return@mapNotNull null

            val latestValue = recentValues.first()
            val baseTarget = maxOf(recentAverage, latestValue)
            val step = if (isTimed) {
                if (baseTarget >= 60) 10 else 5
            } else {
                if (baseTarget >= 20) 2 else 1
            }

            val suggestedTarget = baseTarget + step
            val deltaVsAverage = (suggestedTarget - recentAverage).coerceAtLeast(step)

            OverloadSuggestion(
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                isTimed = isTimed,
                recentAverage = recentAverage,
                suggestedTarget = suggestedTarget,
                increment = deltaVsAverage
            )
        }
    }
}
