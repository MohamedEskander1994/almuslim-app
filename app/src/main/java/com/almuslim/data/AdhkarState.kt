package com.almuslim.app.data

import android.content.Context
import java.time.ZonedDateTime

/**
 * حالة أذكار الصباح/المساء لكارت الرئيسية: الفترة الحالية، هل بدأ، فين وصل، وهل خلّص.
 * الفترة بتتغير الساعة ٣ العصر، والحالة محفوظة بتاريخ اليوم فبتبدأ من الأول بكرة.
 */
object AdhkarState {

    enum class Period { MORNING, EVENING }

    data class Snapshot(
        val period: Period,
        val index: Int,
        val total: Int,
        val done: Boolean
    ) {
        val started: Boolean get() = index > 0 && !done
    }

    private const val PREFS = "adhkar_state"
    private const val EVENING_FROM_HOUR = 15

    private fun key(period: Period) = if (period == Period.MORNING) "morning" else "evening"

    fun periodAt(now: ZonedDateTime): Period =
        if (now.hour >= EVENING_FROM_HOUR) Period.EVENING else Period.MORNING

    fun of(context: Context, now: ZonedDateTime = ZonedDateTime.now(com.almuslim.app.prayer.PrayerCalc.ZONE)): Snapshot {
        val period = periodAt(now)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val date = now.toLocalDate().toString()
        val cat = Adhkar.categories.firstOrNull { it.id == key(period) }
        val total = cat?.items?.size ?: 0
        val done = prefs.getBoolean("done_" + key(period) + "_" + date, false)
        val index = if (done) total else prefs.getInt("pos_" + key(period) + "_" + date, 0)
        return Snapshot(period, index, total, done)
    }


    /** الموضع المحفوظ النهارده لمجموعة معيّنة، عشان الكارت يفتح على الذكر اللي وقف عنده. */
    fun savedIndex(context: Context, categoryId: String, now: ZonedDateTime = ZonedDateTime.now(com.almuslim.app.prayer.PrayerCalc.ZONE)): Int {
        if (categoryId != "morning" && categoryId != "evening") return 0
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val date = now.toLocalDate().toString()
        if (prefs.getBoolean("done_" + categoryId + "_" + date, false)) return 0
        val total = Adhkar.categories.firstOrNull { it.id == categoryId }?.items?.size ?: 0
        return prefs.getInt("pos_" + categoryId + "_" + date, 0).coerceIn(0, total)
    }

    /** بيتنادى من قارئ الأذكار لما يخلص عنصر أو يخلص المجموعة. */
    fun record(context: Context, categoryId: String, index: Int, total: Int, now: ZonedDateTime = ZonedDateTime.now(com.almuslim.app.prayer.PrayerCalc.ZONE)) {
        val period = when (categoryId) {
            "morning" -> Period.MORNING
            "evening" -> Period.EVENING
            else -> return
        }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val date = now.toLocalDate().toString()
        prefs.edit()
            .putInt("pos_" + key(period) + "_" + date, index.coerceIn(0, total))
            .putBoolean("done_" + key(period) + "_" + date, total > 0 && index >= total)
            .apply()
    }
}
