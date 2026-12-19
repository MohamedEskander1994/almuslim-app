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

    /** الجزء في مصحف المدينة ٢٠ صفحة. */
    const val PAGES_PER_JUZ = 20

    /** عدد الأيام اللي تخلص فيها المصحف بالورد ده. */
    fun daysFor(pagesPerDay: Int): Int =
        if (pagesPerDay <= 0) 0 else (TOTAL + pagesPerDay - 1) / pagesPerDay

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

    data class Wird(val key: String, val label: String, val slotAt: Long, val pages: IntRange)

    /** Select the latest due, unfinished configured slot, or the next one. */
    fun currentWird(now: java.time.ZonedDateTime, settings: Settings, completedPage: Int): Wird? {
        val local = now.withZoneSameInstant(settings.zone)
        val place = settings.governorate
        val date = local.toLocalDate()
        val prayerOrder = PRAYERS.toMap()
        val slots = (0L..2L).flatMap { days ->
            com.almuslim.app.prayer.PrayerCalc.timesFor(
                date.plusDays(days), place.lat, place.lng, settings.calcMethod, settings.asrHanafi, settings.zone
            )
        }.filter { it.key in prayerOrder && settings.khatmaWird(it.key) > 0 && it.at.toEpochSecond() > settings.khatmaCompletedSlot }
            .sortedBy { it.at.toInstant() }
        val slot = slots.lastOrNull { !it.at.isAfter(local) } ?: slots.firstOrNull() ?: return null
        val range = currentWirdRange(settings, completedPage, slot.key) ?: return null
        return Wird(slot.key, prayerOrder.getValue(slot.key), slot.at.toEpochSecond(), range)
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
        settings.markKhatmaPlanCustom()
        settings.khatmaStartPage = page.coerceIn(1, TOTAL)
        settings.khatmaStartDay = LocalDate.now(settings.zone).toEpochDay()
        settings.resetKhatmaProgress(page.coerceIn(0, TOTAL))
    }

    fun reset(settings: Settings) {
        settings.khatmaDaily = 0
        settings.khatmaStartDay = 0L
        settings.khatmaStartPage = 1
        settings.resetKhatmaProgress()
    }

    // ===== حدود الأجزاء الحقيقية فى المصحف (مش ٢٠ صفحة ثابتة) =====

    /** جزء -> أول صفحة فيه، من بيانات المصحف نفسه. */
    fun juzStartPages(context: android.content.Context): Map<Int, Int> {
        val meta = com.almuslim.app.data.Quran.pageMeta(context)
        val out = LinkedHashMap<Int, Int>()
        meta.toSortedMap().forEach { (page, m) -> if (!out.containsKey(m.juz)) out[m.juz] = page }
        return out
    }

    /** موقع الصفحة جوه الجزء: (رقمها في الجزء، عدد صفحات الجزء). */
    fun juzPagePosition(starts: Map<Int, Int>, page: Int): Pair<Int, Int> {
        val juz = juzOfPage(starts, page)
        val start = starts[juz] ?: 1
        val total = pagesInJuz(starts, juz)
        return (page - start + 1).coerceIn(1, total) to total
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
