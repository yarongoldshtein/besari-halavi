package com.yarongoldshtein.parve

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plain JVM tests: no Android framework needed. */
class FormatAndModeTest {

    @Test
    fun formatDuration_hebrewHoursAndMinutes() {
        assertEquals("שעה", formatDuration(60))
        assertEquals("שעתיים", formatDuration(120))
        assertEquals("6 שעות", formatDuration(360))
        assertEquals("דקה", formatDuration(1))
        assertEquals("15 דקות", formatDuration(15))
        assertEquals("שעה ו-30 דקות", formatDuration(90))
        assertEquals("שעתיים ו-30 דקות", formatDuration(150))
        assertEquals("3 שעות ודקה", formatDuration(181))
    }

    @Test
    fun formatClock_is24Hour() {
        fun at(hour: Int, minute: Int) = java.util.Calendar.getInstance().apply {
            set(2026, 0, 1, hour, minute, 0)
        }.timeInMillis
        assertEquals("18:42", formatClock(at(18, 42)))
        assertEquals("09:05", formatClock(at(9, 5)))
        assertEquals("00:00", formatClock(at(0, 0)))
        assertEquals("23:59", formatClock(at(23, 59)))
    }

    @Test
    fun formatRemaining_roundsUpAndNeverGoesNegative() {
        assertEquals("0:00:00", formatRemaining(0))
        assertEquals("0:00:00", formatRemaining(-5_000))
        assertEquals("0:00:01", formatRemaining(1))
        assertEquals("1:02:03", formatRemaining(3_723_000))
        assertEquals("6:00:00", formatRemaining(6 * 3_600_000L))
    }

    @Test
    fun defaultWaits_beef6hChicken3hDairy30m() {
        assertEquals(180, Mode.CHICKEN.defaultMinutes)
        assertEquals(360, Mode.BEEF.defaultMinutes)
        assertEquals(30, Mode.DAIRY.defaultMinutes)
    }

    @Test
    fun presets_meatInHoursDairyInMinutes() {
        val meat = listOf(60, 180, 240, 300, 360)
        assertEquals(meat, Mode.CHICKEN.presetMinutes)
        assertEquals(meat, Mode.BEEF.presetMinutes)
        assertEquals(listOf(15, 30, 60), Mode.DAIRY.presetMinutes)
    }

    @Test
    fun chickenAndBeefAreBesari_dairyIsHalavi() {
        assertTrue(Mode.CHICKEN.isBesari)
        assertTrue(Mode.BEEF.isBesari)
        assertFalse(Mode.DAIRY.isBesari)
        assertEquals(R.string.besari, Mode.BEEF.stateRes)
        assertEquals(R.string.halavi, Mode.DAIRY.stateRes)
    }

    @Test
    fun eachModeHasItsOwnPicture() {
        assertEquals(R.drawable.art_chicken, Mode.CHICKEN.artRes)
        assertEquals(R.drawable.art_cow, Mode.BEEF.artRes)
        assertEquals(R.drawable.art_milk, Mode.DAIRY.artRes)
        assertEquals(R.drawable.ic_stat_chicken, Mode.CHICKEN.statIconRes)
        assertEquals(R.drawable.ic_stat_cow, Mode.BEEF.statIconRes)
        assertEquals(R.drawable.ic_stat_halavi, Mode.DAIRY.statIconRes)
    }

    @Test
    fun fromKey_knownKeysOnly() {
        Mode.entries.forEach { assertEquals(it, Mode.fromKey(it.key)) }
        assertNull(Mode.fromKey("pork"))
        assertNull(Mode.fromKey(null))
    }
}
