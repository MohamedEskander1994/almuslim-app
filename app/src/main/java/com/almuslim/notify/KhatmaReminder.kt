package com.almuslim.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.almuslim.app.MainActivity
import com.almuslim.app.R
import com.almuslim.app.data.Settings
import java.time.ZonedDateTime

/**
 * تذكير ورد الختمة: منبّه يومى حقيقى (AlarmManager) فى الوقت اللى المستخدم يختاره.
 * الضغط عليه بيفتح المصحف على صفحة الختمة.
 * افتراضيًا مقفول (الساعة = -1) لحد ما المستخدم يظبط الوقت من شيت إعدادات المصحف.
 */
object KhatmaReminder {
    const val CODE = 2020
    const val CHANNEL = Reminders.CH_KHATMA
    const val EXTRA_OPEN = "openKhatma"
    private const val CATCH_UP_SECONDS = 6 * 3600L

    fun reschedule(
        context: Context,
        settings: Settings = Settings(context),
        now: ZonedDateTime = ZonedDateTime.now(settings.zone)
    ) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingFor(context)
        alarm.cancel(pending)
        if (!settings.khatmaRemindOn) return
        val (h, m) = settings.khatmaRemindTime()
        var at = now.withHour(h).withMinute(m).withSecond(0).withNano(0)
        if (!at.isAfter(now)) at = at.plusDays(1)
        Reminders.arm(context, at.toInstant().toEpochMilli(), pending)

        // تعويض: الوقت عدّى النهاردة والمنبه ما شنطش — بنلحقه أول ما التطبيق يتفتح
        if (Reminders.notificationsAllowed(context)) {
            val todayAt = now.withHour(h).withMinute(m).withSecond(0).withNano(0)
            val day = now.toLocalDate().toEpochDay().toInt()
            val missed = !todayAt.isAfter(now) && now.toEpochSecond() - todayAt.toEpochSecond() <= CATCH_UP_SECONDS
            if (missed && Reminders.lastFired(context, "khatma") != day) post(context, settings, day)
        }
    }

    fun post(context: Context, settings: Settings, day: Int) {
        Reminders.ensureChannel(
            context, CHANNEL,
            com.almuslim.app.data.Strings.t("تذكير ورد الختمة"),
            com.almuslim.app.data.Strings.t("وردك اليومى من المصحف"),
            android.app.NotificationManager.IMPORTANCE_DEFAULT
        )
        val page = pageFor(settings)
        val open = PendingIntent.getActivity(
            context, CODE,
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = com.almuslim.app.data.Strings.t("حان وقت ورد الختمة — صفحة ") + arabicNumber(page)
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(com.almuslim.app.data.Strings.t("ورد الختمة"))
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true).setContentIntent(open).build()
        try {
            NotificationManagerCompat.from(context).notify(CODE, n)
            Reminders.markFired(context, "khatma", day)
        } catch (_: SecurityException) {
        }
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

    fun arabicNumber(value: Int): String =
        value.toString().map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")
}

class KhatmaReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = Settings(context)
        if (settings.khatmaRemindOn) {
            KhatmaReminder.post(context, settings, ZonedDateTime.now(settings.zone).toLocalDate().toEpochDay().toInt())
        }
        KhatmaReminder.reschedule(context, settings)
    }
}
