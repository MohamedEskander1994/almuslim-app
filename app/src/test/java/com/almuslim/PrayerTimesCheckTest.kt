package com.almuslim.app

import com.almuslim.app.prayer.CalcMethods
import com.almuslim.app.prayer.PrayerCalc
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PrayerTimesCheckTest {
    @Test
    fun compareWithReference() {
        val date = LocalDate.of(2026, 12, 16)
        val cases = listOf(
            Triple("London", 51.5074 to -0.1278, "Europe/London") to "mwl",
            Triple("Makkah", 21.4225 to 39.8262, "Asia/Riyadh") to "umm_alqura",
            Triple("Cairo", 30.0444 to 31.2357, "Africa/Cairo") to "egypt"
        )
        cases.forEach { (info, method) ->
            val (name, coords, tz) = info
            PrayerCalc.ZONE = ZoneId.of(tz)
            val t = PrayerCalc.timesFor(date, coords.first, coords.second, CalcMethods.byId(method), false)
            println("CHECK " + name + " -> " + t.joinToString(" ") { it.key + "=" + it.at.toLocalTime().toString().take(5) })
        }
    }
}
