package com.miamo.core5.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PullUpCounterWidgetTest {

    private val orderedCore5 = listOf("Pull-ups", "Squats", "Push-ups", "Dead Bug", "Plank")

    @Test
    fun nextExerciseNameCyclesThroughAllExercisesInOrder() {
        assertEquals("Squats", PullUpCounterWidget.nextExerciseName(orderedCore5, "Pull-ups"))
        assertEquals("Push-ups", PullUpCounterWidget.nextExerciseName(orderedCore5, "Squats"))
        assertEquals("Dead Bug", PullUpCounterWidget.nextExerciseName(orderedCore5, "Push-ups"))
        assertEquals("Plank", PullUpCounterWidget.nextExerciseName(orderedCore5, "Dead Bug"))
        assertEquals("Pull-ups", PullUpCounterWidget.nextExerciseName(orderedCore5, "Plank"))
    }

    @Test
    fun nextExerciseNameHandlesCaseInsensitiveAndUnknownValues() {
        assertEquals("Squats", PullUpCounterWidget.nextExerciseName(orderedCore5, "pull-ups"))
        assertEquals("Pull-ups", PullUpCounterWidget.nextExerciseName(orderedCore5, "Unknown"))
        assertNull(PullUpCounterWidget.nextExerciseName(emptyList(), "Pull-ups"))
    }
}
