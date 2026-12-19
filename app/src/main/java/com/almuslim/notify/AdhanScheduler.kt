package com.almuslim.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.prayer.PrayerEntry
import android.os.Handler
import android.os.Looper
import java.time.LocalDate
import java.util.concurrent.Executors
import java.time.ZonedDateTime

/**
 * Schedules the real adhan alarms: one at the prayer time for every enabled prayer,
 * plus a ten-minute reminder when that option is on. Alarms are set for the coming week
 * and refreshed whenever the app starts or an alarm fires.
 *
 * الترتيب هنا مقصود: بنجدول الجديد الأول، وبعدين نلغي القديم اللي مش محتاجينه، وبعدين نسجّل الأكواد.
 * كده لو حصل قطع في النص، السلسلة القديمة تفضل شغالة ومفيش صلاة بتضيع.
 */
object AdhanScheduler {

    const val EXTRA_KEY = "prayer_key"
    const val EXTRA_LABEL = "prayer_label"
    const val EXTRA_REMINDER = "is_reminder"
    private const val DAYS_AHEAD = 7

    private const val PREFS = "almuslim"
    private const val CODES = "adhan_codes"
    private const val SWEPT = "adhan_swept"
    private const val NEXT_LABEL = "next_label"
    private const val NEXT_AT = "next_at"
    private const val NEXT_REMINDER = "next_reminder"
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var pendingRun: Runnable? = null

    /** جدولة على خيط خلفى مع دمج الطلبات المتتالية (مش على الـmain thread). */
    fun rescheduleAsync(context: Context, settings: Settings, place: com.almuslim.app.data.Governorate? = null) {
        val app = context.applicationContext
        pendingRun?.let { main.removeCallbacks(it) }
        val r = Runnable { io.execute { runCatching { reschedule(app, settings, place = place) } } }
        pendingRun = r
        main.postDelayed(r, 350L)
    }

    private val PRAYER_ORDER = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

    /** كود ثابت لكل (يوم، صلاة، تنبيه) عشان إعادة الجدولة تستبدل الألارم بدل ما تكرره. */
    private fun codeFor(date: LocalDate, key: String, reminder: Boolean): Int {
        val day = (date.toEpochDay() % 60L).toInt()
        val idx = PRAYER_ORDER.indexOf(key).coerceAtLeast(0)
        return 1000 + day * 20 + idx * 2 + if (reminder) 1 else 0
    }

    @Synchronized
    fun reschedule(
        context: Context,
        settings: Settings,
        now: ZonedDateTime = ZonedDateTime.now(PrayerCalc.ZONE),
        place: com.almuslim.app.data.Governorate? = null
    ) {
        val used = HashSet<Int>()
        // نفس المكان اللي الشاشة بتعرضه بالظبط: اللي جاي من الواجهة لو موجود،
        // وإلا المخزّن. ده بيمنع إن الأذان يتجدول على مكان تانى غير اللي مكتوب على الكارت
        val governorate = place ?: settings.place
        val enabled = settings.enabled
        val method = settings.calcMethod
        val hanafi = settings.asrHanafi
        var nextEntry: PrayerEntry? = null
        var nextReminder = false

        for (dayOffset in 0 until DAYS_AHEAD) {
            val date = now.toLocalDate().plusDays(dayOffset.toLong())
            val entries = PrayerCalc.timesFor(date, governorate.lat, governorate.lng, method, hanafi, settings.zone)
            for (entry in entries) {
                if (entry.key !in enabled) continue
                if (settings.adhanOn && entry.at.isAfter(now)) {
                    val code = codeFor(date, entry.key, false)
                    schedule(context, entry, entry.at, code, reminder = false)
                    used.add(code)
                    if (nextEntry == null || entry.at.isBefore(nextEntry.at)) {
                        nextEntry = entry
                        nextReminder = false
                    }
                }
                if (settings.remindBefore) {
                    val remindAt = entry.at.minusMinutes(settings.remindBeforeMinutes.toLong())
                    if (remindAt.isAfter(now)) {
                        val code = codeFor(date, entry.key, true)
                        schedule(context, entry, remindAt, code, reminder = true)
                        used.add(code)
                        if (nextEntry == null || remindAt.isBefore(nextEntry.at)) {
                            nextEntry = entry.copy(at = remindAt)
                            nextReminder = true
                        }
                    }
                }
            }
        }

        cancelStale(context, used)
        storeCodes(context, used)
        val prefs = context.getSharedPreferences(PREFS, 0)
        val n = nextEntry
        prefs.edit()
            .putString(NEXT_LABEL, n?.label ?: "")
            .putLong(NEXT_AT, n?.at?.toInstant()?.toEpochMilli() ?: 0L)
            .putBoolean(NEXT_REMINDER, nextReminder)
            .apply()
    }

    /** أقرب منبّه مسجّل فعليًا: (التسمية، الوقت، هل هو تنبيه قبل الأذان). */
    fun nextAlarm(context: Context): Triple<String, Long, Boolean>? {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val label = prefs.getString(NEXT_LABEL, "") ?: ""
        val at = prefs.getLong(NEXT_AT, 0L)
        if (label.isEmpty() || at <= System.currentTimeMillis()) return null
        return Triple(label, at, prefs.getBoolean(NEXT_REMINDER, false))
    }

    private fun storeCodes(context: Context, used: Set<Int>) {
        context.getSharedPreferences(PREFS, 0).edit()
            .putStringSet(CODES, used.map { it.toString() }.toSet())
            .apply()
    }

    private fun schedule(context: Context, entry: PrayerEntry, at: ZonedDateTime, requestCode: Int, reminder: Boolean) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AdhanReceiver::class.java).apply {
            putExtra(EXTRA_KEY, entry.key)
            putExtra(EXTRA_LABEL, entry.label)
            putExtra(EXTRA_REMINDER, reminder)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = at.toInstant().toEpochMilli()
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }
    }

    /** يلغي الأكواد القديمة اللي مش من ضمن الجدول الجديد، ومعاهم كنْس واحد للنطاق القديم. */
    private fun cancelStale(context: Context, keep: Set<Int>) {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val stored = prefs.getStringSet(CODES, emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }
        val swept = prefs.getBoolean(SWEPT, false)
        // أول مرة بعد التحديث: نكنس النطاق القديم مرة واحدة بس، وبعدها بنلغى الأكواد المسجّلة فقط
        val legacy = if (!swept) (1000..2200).toList() else emptyList()
        val codes = (stored + legacy).filter { it !in keep }.distinct()
        for (requestCode in codes) {
            val intent = Intent(context, AdhanReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pending)
            pending.cancel()
        }
        prefs.edit().putBoolean(SWEPT, true).apply()
    }

    /** إلغاء كل المنبّهات (للاستخدام اليدوى فقط). */
    @Synchronized
    fun cancelAll(context: Context) {
        cancelStale(context, emptySet())
        storeCodes(context, emptySet())
        context.getSharedPreferences(PREFS, 0).edit()
            .putString(NEXT_LABEL, "").putLong(NEXT_AT, 0L).apply()
    }
}
