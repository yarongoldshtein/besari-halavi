package app.besari

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plain JVM tests: no Android framework needed. */
class FormatAndModeTest {

    @Test
    fun formatDuration_readableHoursAndMinutes() {
        assertEquals("1 hour", formatDuration(60))
        assertEquals("6 hours", formatDuration(360))
        assertEquals("15 min", formatDuration(15))
        assertEquals("2 h 30 min", formatDuration(150))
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
