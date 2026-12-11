package com.miamo.core5

import com.miamo.core5.model.Exercise
import com.miamo.core5.model.WorkoutSession
import com.miamo.core5.util.ProgressiveOverloadCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class ProgressiveOverloadCalculatorTest {

    private val pushups = Exercise(
        id = 1,
        name = "Push-ups",
        type = "rep",
        description = "Chest",
        gifResName = "pushup_gif",
        displayOrder = 3
    )

    private val plank = Exercise(
        id = 2,
        name = "Plank",
        type = "timed",
        description = "Core",
        gifResName = "plank_gif",
        displayOrder = 5
    )

    private fun timestampFor(year: Int, monthZeroBased: Int, day: Int, hour: Int = 10): Long {
        return Calendar.getInstance(Locale.US).apply {
            set(year, monthZeroBased, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `calculateMostActiveDay returns dash when empty`() {
        assertEquals("-", ProgressiveOverloadCalculator.calculateMostActiveDay(emptyList(), Locale.ENGLISH))
    }

    @Test
    fun `calculateMostActiveDay returns most frequent weekday`() {
        // 2026-01-05 is Monday, 2026-01-07 is Wednesday
        val wed1 = timestampFor(2026, Calendar.JANUARY, 7, 9)
        val wed2 = timestampFor(2026, Calendar.JANUARY, 7, 18)
        val wed3 = timestampFor(2026, Calendar.JANUARY, 14, 10)
        val mon1 = timestampFor(2026, Calendar.JANUARY, 5, 10)

        val sessions = listOf(
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 10, durationSeconds = 0, timestamp = mon1, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 12, durationSeconds = 0, timestamp = wed1, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 12, durationSeconds = 0, timestamp = wed2, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 15, durationSeconds = 0, timestamp = wed3, notes = null)
        )

        assertEquals("Wednesday", ProgressiveOverloadCalculator.calculateMostActiveDay(sessions, Locale.ENGLISH))
        assertEquals("Mittwoch", ProgressiveOverloadCalculator.calculateMostActiveDay(sessions, Locale.GERMAN))
    }

    @Test
    fun `calculateWeeklyWorkoutDays counts unique days within last 7 days`() {
        val now = timestampFor(2026, Calendar.JANUARY, 20, 12)
        val twoDaysAgoMorning = timestampFor(2026, Calendar.JANUARY, 18, 8)
        val twoDaysAgoEvening = timestampFor(2026, Calendar.JANUARY, 18, 20)
        val fiveDaysAgo = timestampFor(2026, Calendar.JANUARY, 15, 14)
        val tenDaysAgo = timestampFor(2026, Calendar.JANUARY, 10, 14)

        val sessions = listOf(
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 10, durationSeconds = 0, timestamp = twoDaysAgoMorning, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 10, durationSeconds = 0, timestamp = twoDaysAgoEvening, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 2, reps = 0, durationSeconds = 60, timestamp = fiveDaysAgo, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 10, durationSeconds = 0, timestamp = tenDaysAgo, notes = null)
        )

        assertEquals(2, ProgressiveOverloadCalculator.calculateWeeklyWorkoutDays(sessions, now))
    }

    @Test
    fun `calculateAverageSetsPerWorkoutDay averages sets across distinct days`() {
        val day1a = timestampFor(2026, Calendar.JANUARY, 1, 9)
        val day1b = timestampFor(2026, Calendar.JANUARY, 1, 9) + 60_000L
        val day1c = timestampFor(2026, Calendar.JANUARY, 1, 9) + 120_000L
        val day2a = timestampFor(2026, Calendar.JANUARY, 2, 10)

        val sessions = listOf(day1a, day1b, day1c, day2a).map { ts ->
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 10, durationSeconds = 0, timestamp = ts, notes = null)
        }

        // 4 sets across 2 unique days = 2.0 sets/day
        assertEquals(2.0f, ProgressiveOverloadCalculator.calculateAverageSetsPerWorkoutDay(sessions), 0.001f)
    }

    @Test
    fun `calculatePersonalRecords extracts max reps and max duration separately`() {
        val t1 = timestampFor(2026, Calendar.JANUARY, 1)
        val t2 = timestampFor(2026, Calendar.JANUARY, 5)
        val t3 = timestampFor(2026, Calendar.JANUARY, 10)

        val sessions = listOf(
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 15, durationSeconds = 0, timestamp = t1, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 24, durationSeconds = 0, timestamp = t2, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 18, durationSeconds = 0, timestamp = t3, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 2, reps = 0, durationSeconds = 45, timestamp = t1, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 2, reps = 0, durationSeconds = 90, timestamp = t3, notes = null)
        )

        val prs = ProgressiveOverloadCalculator.calculatePersonalRecords(listOf(pushups, plank), sessions)
        assertEquals(2, prs.size)

        val plankPr = prs.first { it.exerciseId == 2 }
        assertTrue(plankPr.isTimed)
        assertEquals(90, plankPr.bestValue)
        assertEquals(t3, plankPr.achievedAt)

        val pushupPr = prs.first { it.exerciseId == 1 }
        assertEquals(false, pushupPr.isTimed)
        assertEquals(24, pushupPr.bestValue)
        assertEquals(t2, pushupPr.achievedAt)
    }

    @Test
    fun `calculateOverloadSuggestions requires at least two sessions and scales step by level`() {
        val t1 = timestampFor(2026, Calendar.JANUARY, 1)
        val t2 = timestampFor(2026, Calendar.JANUARY, 3)
        val t3 = timestampFor(2026, Calendar.JANUARY, 5)

        // Push-ups >= 20 -> +2 reps; Plank < 60s -> +5s
        val sessions = listOf(
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 20, durationSeconds = 0, timestamp = t1, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 22, durationSeconds = 0, timestamp = t2, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 24, durationSeconds = 0, timestamp = t3, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 2, reps = 0, durationSeconds = 40, timestamp = t1, notes = null),
            WorkoutSession(profileId = 1, exerciseId = 2, reps = 0, durationSeconds = 40, timestamp = t2, notes = null)
        )

        val suggestions = ProgressiveOverloadCalculator.calculateOverloadSuggestions(listOf(pushups, plank), sessions)
        assertEquals(2, suggestions.size)

        val pushupSuggestion = suggestions.first { it.exerciseId == 1 }
        assertEquals(22, pushupSuggestion.recentAverage)
        assertEquals(26, pushupSuggestion.suggestedTarget) // max(22, 24) + 2
        assertEquals(4, pushupSuggestion.increment)

        val plankSuggestion = suggestions.first { it.exerciseId == 2 }
        assertEquals(40, plankSuggestion.recentAverage)
        assertEquals(45, plankSuggestion.suggestedTarget) // max(40, 40) + 5
        assertEquals(5, plankSuggestion.increment)
    }

    @Test
    fun `calculateOverloadSuggestions ignores exercises with fewer than two valid sessions`() {
        val sessions = listOf(
            WorkoutSession(profileId = 1, exerciseId = 1, reps = 15, durationSeconds = 0, timestamp = timestampFor(2026, Calendar.JANUARY, 1), notes = null)
        )
        val suggestions = ProgressiveOverloadCalculator.calculateOverloadSuggestions(listOf(pushups, plank), sessions)
        assertTrue(suggestions.isEmpty())
    }
}
