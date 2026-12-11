package com.miamo.core5

import com.miamo.core5.model.AchievementCategory
import com.miamo.core5.model.AchievementLevel
import com.miamo.core5.model.AchievementType
import com.miamo.core5.model.Converters
import com.miamo.core5.model.WorkoutLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun `date conversion round-trips and handles null`() {
        val now = Date(1_700_000_000_000L)
        assertEquals(1_700_000_000_000L, converters.fromDate(now))
        assertEquals(now, converters.toDate(1_700_000_000_000L))
        assertNull(converters.fromDate(null))
        assertNull(converters.toDate(null))
    }

    @Test
    fun `enum converters round-trip valid values and fallback safely on unknown values`() {
        assertEquals(WorkoutLevel.ADVANCED, converters.toWorkoutLevel(converters.fromWorkoutLevel(WorkoutLevel.ADVANCED)))
        assertEquals(WorkoutLevel.BEGINNER, converters.toWorkoutLevel("UNKNOWN_LEVEL"))

        assertEquals(
            AchievementCategory.STREAK,
            converters.toAchievementCategory(converters.fromAchievementCategory(AchievementCategory.STREAK))
        )
        assertEquals(AchievementCategory.MILESTONE, converters.toAchievementCategory("INVALID"))

        assertEquals(
            AchievementType.TIME_BASED,
            converters.toAchievementType(converters.fromAchievementType(AchievementType.TIME_BASED))
        )
        assertEquals(AchievementType.REP_BASED, converters.toAchievementType("INVALID"))

        assertEquals(
            AchievementLevel.GOLD,
            converters.toAchievementLevel(converters.fromAchievementLevel(AchievementLevel.GOLD))
        )
        assertEquals(AchievementLevel.BRONZE, converters.toAchievementLevel("INVALID"))
    }

    @Test
    fun `json collection converters round-trip and survive malformed json`() {
        val tips = listOf("Keep core tight", "Breathe steadily")
        assertEquals(tips, converters.toStringList(converters.fromStringList(tips)))
        assertEquals(emptyList<String>(), converters.toStringList("not-valid-json"))

        val map = mapOf("Squats" to 50, "Plank" to 120)
        assertEquals(map, converters.toStringIntMap(converters.fromStringIntMap(map)))
        assertEquals(emptyMap<String, Int>(), converters.toStringIntMap("{broken"))
    }
}
