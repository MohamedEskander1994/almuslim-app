package com.almuslim.app.data

import java.time.LocalDate

/** Tabular Islamic (civil) calendar conversion, the same approximation the web app uses. */
object Hijri {
    private val months = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun of(date: LocalDate): Triple<Int, String, Int> {
        val jd = julianDay(date.year, date.monthValue, date.dayOfMonth)
        val l: Long = jd - 1948440 + 10632
        val n = (l - 1) / 10631
        val l2 = l - 10631 * n + 354
        val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) + (l2 / 5670) * ((43 * l2) / 15238)
        val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val month = (24 * l3 / 709).toInt()
        val day = (l3 - (709L * month / 24)).toInt()
        val year = (30 * n + j - 30).toInt()
        return Triple(year, months[(month - 1).coerceIn(0, 11)], day)
    }

    private fun julianDay(y0: Int, m0: Int, d: Int): Long {
        var y = y0
        var m = m0
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        return (365.25 * (y + 4716)).toLong() + (30.6001 * (m + 1)).toLong() + d + b - 1524
    }
}
