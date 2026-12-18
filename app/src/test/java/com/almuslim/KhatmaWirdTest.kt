package com.almuslim.app

import com.almuslim.app.data.Khatma
import com.almuslim.app.data.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KhatmaWirdTest {
    private fun settings(): Settings {
        val s = Settings(RuntimeEnvironment.getApplication())
        Khatma.reset(s)
        Khatma.start(s, daily = 20, page = 1)
        for (p in Khatma.PRAYERS) s.setKhatmaWird(p.first, 4)
        return s
    }

    private fun at(hour: Int, minute: Int = 0, s: Settings): ZonedDateTime =
        ZonedDateTime.of(LocalDate.of(2026, 12, 18), LocalTime.of(hour, minute), s.zone)

    @Test fun showsTheDueWirdNotAFixedLabel() {
        val s = settings()
        val evening = Khatma.currentWird(at(21, 30, s), s, 18)!!
        assertEquals("isha", evening.key)
        assertEquals("العشاء", evening.label)
        assertEquals(19..22, evening.pages)
        val morning = Khatma.currentWird(at(10, 0, s), s, 18)!!
        assertEquals("fajr", morning.key)
        assertEquals(19..22, morning.pages)
        val noon = Khatma.currentWird(at(14, 0, s), s, 18)!!
        assertEquals("dhuhr", noon.key)
        val afternoon = Khatma.currentWird(at(16, 30, s), s, 18)!!
        assertEquals("asr", afternoon.key)
        val sunset = Khatma.currentWird(at(17, 30, s), s, 18)!!
        assertEquals("maghrib", sunset.key)
    }

    @Test fun completingAWirdMovesToTheNextPrayerAndKeepsPagesContinuous() {
        val s = settings()
        val evening = Khatma.currentWird(at(21, 30, s), s, 18)!!
        assertTrue(s.completeKhatmaWird(evening.slotAt, evening.pages.last))
        val next = Khatma.currentWird(at(21, 30, s), s, 22)!!
        assertEquals("fajr", next.key)
        assertEquals("الفجر", next.label)
        assertEquals(23..26, next.pages)
        // the same slot never completes twice
        assertFalse(s.completeKhatmaWird(evening.slotAt, 26))
        assertEquals("fajr", Khatma.currentWird(at(21, 30, s), s, 26)!!.key)
    }

    @Test fun unconfiguredPrayerIsSkipped() {
        val s = settings()
        s.setKhatmaWird("isha", 0)
        assertEquals("maghrib", Khatma.currentWird(at(23, 0, s), s, 18)!!.key)
        for (p in Khatma.PRAYERS) s.setKhatmaWird(p.first, 0)
        assertEquals(null, Khatma.currentWird(at(23, 0, s), s, 18))
    }

    @Test fun finishedKhatmaHasNoWird() {
        val s = settings()
        assertEquals(null, Khatma.currentWird(at(23, 0, s), s, Khatma.TOTAL))
    }
}
