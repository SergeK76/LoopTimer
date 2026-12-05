package io.github.sergek76.looptimer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsLogicTest {

    @Test
    fun formatDuration_showsHoursOnlyWhenNeeded() {
        assertEquals("00:00", formatDuration(0L))
        assertEquals("01:05", formatDuration(65_000L))
        assertEquals("59:59", formatDuration(3_599_000L))
        assertEquals("01:00:00", formatDuration(3_600_000L))
        assertEquals("23:59:59", formatDuration(86_399_000L))
    }

    @Test
    fun formatDuration_neverNegative() {
        assertEquals("00:00", formatDuration(-5_000L))
    }

    @Test
    fun recent_newestFirstAndLimitedToFour() {
        var history = emptyList<Int>()
        for (seconds in listOf(60, 120, 180, 240, 300)) {
            history = mergeRecent(history, seconds)
        }
        assertEquals(listOf(300, 240, 180, 120), history)
    }

    @Test
    fun recent_repeatMovesToFrontWithoutDuplicates() {
        assertEquals(listOf(120, 300, 60), mergeRecent(listOf(300, 120, 60), 120))
    }

    @Test
    fun recent_parseIgnoresBrokenValues() {
        assertEquals(emptyList<Int>(), parseRecent(null))
        assertEquals(emptyList<Int>(), parseRecent(""))
        assertEquals(listOf(900, 60), parseRecent("900,abc,0,60,99999"))
        assertEquals(listOf(1, 2, 3, 4), parseRecent("1,2,3,4,5"))
    }

    @Test
    fun silentOption_doesNotFallBackToAlarmSilently() {
        // Старая «Без звука» хранилась пустой строкой: звук должен быть выключен
        assertFalse(soundEnabledByDefault(""))
        assertTrue(soundEnabledByDefault(null))
        assertTrue(soundEnabledByDefault("content://media/alarm/1"))
    }

    @Test
    fun ringtone_blankUsesDefaultMelody() {
        assertEquals("default", resolveRingtoneUri("") { "default" })
        assertEquals("default", resolveRingtoneUri(null) { "default" })
        assertEquals("chosen", resolveRingtoneUri("chosen") { "default" })
        assertNull(resolveRingtoneUri(null) { null })
    }
}

class WalkSpeedTest {
    @org.junit.Test
    fun speedIsClampedAndLabeled() {
        org.junit.Assert.assertEquals(5, clampWalkSpeed(1))
        org.junit.Assert.assertEquals(20, clampWalkSpeed(35))
        org.junit.Assert.assertEquals("1,2×", walkSpeedLabel(12, ','))
        org.junit.Assert.assertEquals("0.5×", walkSpeedLabel(5, '.'))
        org.junit.Assert.assertEquals("2,0×", walkSpeedLabel(20, ','))
    }
}
