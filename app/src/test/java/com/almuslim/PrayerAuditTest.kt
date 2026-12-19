package com.almuslim.app

import com.almuslim.app.data.Governorates
import com.almuslim.app.prayer.CalcMethods
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.formatTime
import java.time.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** تدقيق مواقيت الصلاة: القيم بالثانية، والتقريب، والفرق عن الهيئة المصرية. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PrayerAuditTest {
    @Test
    fun tantaToday() {
        val g = Governorates.all.first { it.name == "الغربية" }
        val date = LocalDate.of(2026, 12, 19)
        val zone = java.time.ZoneId.of("Africa/Cairo")
        val official = mapOf("fajr" to "05:15", "sunrise" to "06:48", "dhuhr" to "11:53",
            "asr" to "14:39", "maghrib" to "16:58", "isha" to "18:22")
        println("AUDIT Tanta lat=" + g.lat + " lng=" + g.lng + " method=" + CalcMethods.EGYPTIAN.name + " angles=" + CalcMethods.EGYPTIAN.fajrAngle + "/" + CalcMethods.EGYPTIAN.ishaAngle)
        val list = PrayerCalc.timesFor(date, g.lat, g.lng, CalcMethods.EGYPTIAN, false, zone)
        for (e in list) {
            val hh = e.at.hour.toString().padStart(2, '0')
            val mm = e.at.minute.toString().padStart(2, '0')
            val ss = e.at.second.toString().padStart(2, '0')
            val off = official[e.key] ?: ""
            val diffMin = if (off.isNotEmpty()) {
                val oh = off.substring(0,2).toInt(); val om = off.substring(3,5).toInt()
                (e.at.hour * 60 + e.at.minute) - (oh * 60 + om)
            } else 0
            println("AUDIT " + e.key.padEnd(8) + " exact=" + hh + ":" + mm + ":" + ss +
                " shown=" + formatTime(e.at) + " official=" + off + " diffMin=" + diffMin +
                " epochMs=" + e.at.toInstant().toEpochMilli())
        }
        // يوم بداية التوقيت الصيفي في مصر: آخر جمعة في أبريل
        val dstDay = LocalDate.of(2026, 4, 24)
        println("AUDIT DST day " + dstDay + " startOfDay=" + dstDay.atStartOfDay(zone))
        PrayerCalc.timesFor(dstDay, g.lat, g.lng, CalcMethods.EGYPTIAN, false, zone).forEach { e ->
            println("AUDIT DST " + e.key + " " + e.at)
        }
        println("AUDIT zoneOffset=" + date.atTime(12,0).atZone(zone).offset + " dst=" + zone.rules.isDaylightSavings(date.atTime(12,0).atZone(zone).toInstant()))
    }
}
