package com.almuslim.app

import com.almuslim.app.prayer.PrayerCalc
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PrayerCalcTest {
    @Test
    fun alexandriaTimes() {
        PrayerCalc.timesFor(LocalDate.of(2026, 12, 15), 31.2000924, 29.9187387)
            .forEach { println("TIME ${it.key} ${it.at}") }
    }

    @Test
    fun matchesEgyptianAuthorityForAlexandria() {
        val t = PrayerCalc.timesFor(LocalDate.of(2026, 12, 15), 31.2000924, 29.9187387).associateBy { it.key }
        assertEquals(5, t.getValue("fajr").at.hour)
        assertEquals(17, t.getValue("fajr").at.minute)
        assertEquals(6, t.getValue("sunrise").at.hour)
        assertEquals(51, t.getValue("sunrise").at.minute)
        assertEquals(11, t.getValue("dhuhr").at.hour)
        assertEquals(55, t.getValue("dhuhr").at.minute)
        assertEquals(14, t.getValue("asr").at.hour)
        assertEquals(41, t.getValue("asr").at.minute)
        assertEquals(16, t.getValue("maghrib").at.hour)
        assertEquals(59, t.getValue("maghrib").at.minute)
        assertEquals(18, t.getValue("isha").at.hour)
        assertEquals(23, t.getValue("isha").at.minute)
    }

    @Test
    fun cairoTimes() {
        PrayerCalc.timesFor(LocalDate.of(2026, 6, 21), 30.0444196, 31.2357116)
            .forEach { println("CAIRO ${it.key} ${it.at}") }
    }
}
