package com.almuslim.app.data

import java.time.LocalDate

/**
 * خطة الختمة مبنية على موضع القراءة الفعلى:
 * الورد اليومى = الصفحات اللى بعد آخر صفحة وصلها، والنسبة = الصفحات اللى خلصت.
 */
object Khatma {

    const val TOTAL = 604

    fun percent(page: Int): Int = (page.coerceIn(0, TOTAL) * 100 / TOTAL)

    fun remaining(page: Int): Int = (TOTAL - page).coerceAtLeast(0)

    fun daysLeft(daily: Int, page: Int): Int =
        if (daily <= 0) 0 else (remaining(page) + daily - 1) / daily

    fun started(settings: Settings): Boolean = settings.khatmaDaily > 0

    /** ورد النهاردة: أول [daily] صفحة بعد آخر صفحة وصلها. */
    fun todayRange(settings: Settings, currentPage: Int): IntRange? {
        val daily = settings.khatmaDaily
        if (daily <= 0) return null
        val from = currentPage.coerceIn(0, TOTAL) + 1
        if (from > TOTAL) return null
        return from..minOf(TOTAL, from + daily - 1)
    }

    /** الصلوات الخمس بترتيب اليوم، وكل واحدة ليها وردها. */
    val PRAYERS = listOf(
        "fajr" to "الفجر",
        "dhuhr" to "الظهر",
        "asr" to "العصر",
        "maghrib" to "المغرب",
        "isha" to "العشاء"
    )

    /** آخر صلاة دخل وقتها دلوقتى (الورد اللي المفروض تقراه). */
    fun currentWirdKey(now: java.time.ZonedDateTime, settings: Settings): String {
        val gov = settings.governorate
        val entries = com.almuslim.app.prayer.PrayerCalc.timesFor(
            now.toLocalDate(), gov.lat, gov.lng, settings.calcMethod, settings.asrHanafi
        )
        var key = "fajr"
        for (e in entries) {
            if (e.key in setOf("fajr", "dhuhr", "asr", "maghrib", "isha") && !e.at.isAfter(now)) key = e.key
        }
        return key
    }

    /** ورد الصلاة الحالية، أو null لو مفيش صفحات محددة. */
    fun currentWirdRange(settings: Settings, currentPage: Int, key: String): IntRange? {
        val n = settings.khatmaWird(key)
        if (n <= 0) return null
        val from = currentPage.coerceIn(0, TOTAL) + 1
        if (from > TOTAL) return null
        return from..minOf(TOTAL, from + n - 1)
    }

    fun start(settings: Settings, daily: Int, page: Int = 1) {
        settings.khatmaDaily = daily
        settings.khatmaStartPage = page.coerceIn(1, TOTAL)
        settings.khatmaStartDay = LocalDate.now().toEpochDay()
    }

    fun reset(settings: Settings) {
        settings.khatmaDaily = 0
        settings.khatmaStartDay = 0L
        settings.khatmaStartPage = 1
    }

    // ===== حدود الأجزاء الحقيقية فى المصحف (مش ٢٠ صفحة ثابتة) =====

    /** جزء -> أول صفحة فيه، من بيانات المصحف نفسه. */
    fun juzStartPages(context: android.content.Context): Map<Int, Int> {
        val meta = com.almuslim.app.data.Quran.pageMeta(context)
        val out = LinkedHashMap<Int, Int>()
        meta.toSortedMap().forEach { (page, m) -> if (!out.containsKey(m.juz)) out[m.juz] = page }
        return out
    }

    /** الجزء اللى الصفحة دى واقعة فيه. */
    fun juzOfPage(starts: Map<Int, Int>, page: Int): Int =
        starts.entries.lastOrNull { it.value <= page }?.key ?: 1

    /** عدد صفحات الجزء ده بالظبط. */
    fun pagesInJuz(starts: Map<Int, Int>, juz: Int): Int {
        val start = starts[juz] ?: return 0
        val next = starts[juz + 1] ?: (TOTAL + 1)
        return next - start
    }

    /** صفحات أول [count] جزء بداية من الجزء [firstJuz]. */
    fun pagesForJuzs(starts: Map<Int, Int>, firstJuz: Int, count: Int): Int {
        if (count <= 0) return 0
        var sum = 0
        for (i in 0 until count) sum += pagesInJuz(starts, firstJuz + i)
        return sum
    }

    /** كام جزء كامل داخل [pages] بداية من [firstJuz]. */
    fun fullJuzs(starts: Map<Int, Int>, firstJuz: Int, pages: Int): Int {
        if (pages <= 0) return 0
        var acc = 0
        var n = 0
        while (true) {
            val len = pagesInJuz(starts, firstJuz + n)
            if (len <= 0 || acc + len > pages) return n
            acc += len
            n++
        }
    }

    /** قيمة الأجزاء اللى بتغطيها [pages] (مثلاً ١٫٥ جزء) — بالحدود الحقيقية. */
    fun juzValue(starts: Map<Int, Int>, firstJuz: Int, pages: Int): Double {
        if (pages <= 0) return 0.0
        var acc = 0
        var n = 0
        while (true) {
            val len = pagesInJuz(starts, firstJuz + n)
            if (len <= 0) return n.toDouble()
            if (acc + len >= pages) {
                val rest = pages - acc
                return n + rest.toDouble() / len
            }
            acc += len
            n++
        }
    }
}
