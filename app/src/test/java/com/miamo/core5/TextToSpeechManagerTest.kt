package com.miamo.core5

import com.miamo.core5.service.TextToSpeechManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextToSpeechManagerTest {

    @Test
    fun shouldAnnouncePlankTime_announcesEvery10SecondsStartingAt30WithoutUpperLimit() {
        assertFalse(TextToSpeechManager.shouldAnnouncePlankTime(0))
        assertFalse(TextToSpeechManager.shouldAnnouncePlankTime(10))
        assertFalse(TextToSpeechManager.shouldAnnouncePlankTime(20))
        assertFalse(TextToSpeechManager.shouldAnnouncePlankTime(29))
        assertTrue(TextToSpeechManager.shouldAnnouncePlankTime(30))
        assertFalse(TextToSpeechManager.shouldAnnouncePlankTime(35))
        assertTrue(TextToSpeechManager.shouldAnnouncePlankTime(40))
        assertTrue(TextToSpeechManager.shouldAnnouncePlankTime(60))
        assertTrue(TextToSpeechManager.shouldAnnouncePlankTime(70))
        assertTrue(TextToSpeechManager.shouldAnnouncePlankTime(90))
        assertTrue(TextToSpeechManager.shouldAnnouncePlankTime(120))
        assertTrue(TextToSpeechManager.shouldAnnouncePlankTime(180))
        assertTrue(TextToSpeechManager.shouldAnnouncePlankTime(310))
    }

    @Test
    fun formatPlankAnnouncement_formatsGermanCorrectlyAbove60Seconds() {
        assertEquals("30 Sekunden", TextToSpeechManager.formatPlankAnnouncement(30, isGerman = true))
        assertEquals("50 Sekunden", TextToSpeechManager.formatPlankAnnouncement(50, isGerman = true))
        assertEquals("Eine Minute", TextToSpeechManager.formatPlankAnnouncement(60, isGerman = true))
        assertEquals("Eine Minute 10", TextToSpeechManager.formatPlankAnnouncement(70, isGerman = true))
        assertEquals("Eine Minute 30", TextToSpeechManager.formatPlankAnnouncement(90, isGerman = true))
        assertEquals("2 Minuten", TextToSpeechManager.formatPlankAnnouncement(120, isGerman = true))
        assertEquals("2 Minuten 20", TextToSpeechManager.formatPlankAnnouncement(140, isGerman = true))
    }

    @Test
    fun formatPlankAnnouncement_formatsEnglishCorrectlyAbove60Seconds() {
        assertEquals("30 seconds", TextToSpeechManager.formatPlankAnnouncement(30, isGerman = false))
        assertEquals("One minute", TextToSpeechManager.formatPlankAnnouncement(60, isGerman = false))
        assertEquals("One minute 10", TextToSpeechManager.formatPlankAnnouncement(70, isGerman = false))
        assertEquals("2 minutes", TextToSpeechManager.formatPlankAnnouncement(120, isGerman = false))
        assertEquals("2 minutes 30", TextToSpeechManager.formatPlankAnnouncement(150, isGerman = false))
    }
}
