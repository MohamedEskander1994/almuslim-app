package com.almuslim.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.almuslim.app.MainActivity
import com.almuslim.app.R
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import java.time.ZonedDateTime

/**
 * تذكير ورد الختمة: منبّه يومى حقيقى (AlarmManager) فى الوقت اللى المستخدم يختاره.
 * الإشعار على نفس قناة تذكيرات الأذكار، والضغط عليه بيفتح المصحف على صفحة الختمة.
 * افتراضيًا مقفول (الساعة = -1) لحد ما المستخدم يظبط الوقت من شيت إعدادات المصحف.
 */
object KhatmaReminder {
    const val CODE = 2020
    const val CHANNEL = AdhkarReminder.CHANNEL
    const val EXTRA_OPEN = "openKhatma"

    fun reschedule(
        context: Context,
        settings: Settings = Settings(context),
        now: ZonedDateTime = ZonedDateTime.now(PrayerCalc.ZONE)
    ) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingFor(context)
        alarm.cancel(pending)
        if (!settings.khatmaRemindOn) return
        val (h, m) = settings.khatmaRemindTime()
        var at = now.withHour(h).withMinute(m).withSecond(0).withNano(0)
        if (!at.isAfter(now)) at = at.plusDays(1)
        val ms = at.toInstant().toEpochMilli()
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms()
        if (exact) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pending)
        else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pending)
    }

    private fun pendingFor(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, CODE,
            Intent(context, KhatmaReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** صفحة الختمة اللى المفروض يتفتح عليها المصحف، أو صفحة القراءة لو الختمة لسه ما بدأتش. */
    fun pageFor(settings: Settings): Int {
        val khatma = settings.khatmaPage
        return if (khatma in 1..604) khatma else settings.lastPage.coerceIn(1, 604)
    }
}

class KhatmaReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = Settings(context)
        if (settings.khatmaRemindOn) {
            AdhkarReminder.ensureChannel(context)
            val page = KhatmaReminder.pageFor(settings)
            val open = PendingIntent.getActivity(
                context, KhatmaReminder.CODE,
                Intent(context, MainActivity::class.java).apply {
                    putExtra(KhatmaReminder.EXTRA_OPEN, true)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val body = com.almuslim.app.data.Strings.t("حان وقت ورد الختمة — صفحة ") + arabicNumber(page)
            val n = NotificationCompat.Builder(context, KhatmaReminder.CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentTitle(com.almuslim.app.data.Strings.t("ورد الختمة"))
                .setContentText(body)
                .setAutoCancel(true).setContentIntent(open).build()
            try { NotificationManagerCompat.from(context).notify(KhatmaReminder.CODE, n) } catch (_: SecurityException) {}
        }
        KhatmaReminder.reschedule(context, settings)
    }

    private fun arabicNumber(value: Int): String =
        value.toString().map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")
}
