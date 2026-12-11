package com.miamo.core5

import com.miamo.core5.util.GamificationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GamificationUtilsTest {

    @Test
    fun `zero points starts at level 1 Einsteiger with zero progress`() {
        val info = GamificationUtils.calculateLevelInfo(0)
        assertEquals(1, info.currentLevel)
        assertEquals(0, info.currentLevelXP)
        assertEquals(100, info.nextLevelXP)
        assertEquals(0f, info.progress, 0.0001f)
        assertEquals("Einsteiger", info.rank)
    }

    @Test
    fun `negative points are clamped to level 1 with non-negative progress`() {
        val info = GamificationUtils.calculateLevelInfo(-250)
        assertEquals(1, info.currentLevel)
        assertEquals(0, info.currentLevelXP)
        assertEquals(100, info.nextLevelXP)
        assertEquals(0f, info.progress, 0.0001f)
    }

    @Test
    fun `exact threshold 100 points advances to level 2`() {
        val info = GamificationUtils.calculateLevelInfo(100)
        assertEquals(2, info.currentLevel)
        assertEquals(0, info.currentLevelXP)
        assertEquals(200, info.nextLevelXP)
        assertEquals(0f, info.progress, 0.0001f)
    }

    @Test
    fun `mid-level progress calculates fractional progress accurately`() {
        // Level 1 needs 100, Level 2 needs 200 -> 200 total = Level 2 with 100/200 XP (50%)
        val info = GamificationUtils.calculateLevelInfo(200)
        assertEquals(2, info.currentLevel)
        assertEquals(100, info.currentLevelXP)
        assertEquals(200, info.nextLevelXP)
        assertEquals(0.5f, info.progress, 0.0001f)
    }

    @Test
    fun `rank transitions match expected level milestones`() {
        // Sum of 100*(1+2+3+4) = 1000 -> Level 5 (Athlet)
        val athlet = GamificationUtils.calculateLevelInfo(1000)
        assertEquals(5, athlet.currentLevel)
        assertEquals("Athlet", athlet.rank)

        // Sum of 100*(1..9) = 4500 -> Level 10 (Krieger)
        val krieger = GamificationUtils.calculateLevelInfo(4500)
        assertEquals(10, krieger.currentLevel)
        assertEquals("Krieger", krieger.rank)

        // Sum of 100*(1..19) = 19000 -> Level 20 (Meister)
        val meister = GamificationUtils.calculateLevelInfo(19000)
        assertEquals(20, meister.currentLevel)
        assertEquals("Meister", meister.rank)

        // Sum of 100*(1..49) = 122500 -> Level 50 (Legende)
        val legende = GamificationUtils.calculateLevelInfo(122500)
        assertEquals(50, legende.currentLevel)
        assertEquals("Legende", legende.rank)
        assertTrue(legende.progress in 0f..1f)
    }
}
