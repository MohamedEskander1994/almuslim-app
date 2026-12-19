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
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/** تذكير أسبوعى حقيقى (AlarmManager) بقراءة سورة الكهف يوم الجمعة. */
object KahfReminder {
    const val CODE = 2010
    const val CHANNEL = Reminders.CH_KAHF
    const val EXTRA_OPEN = "openKahf"
    private const val CATCH_UP_SECONDS = 6 * 3600L

    fun reschedule(context: Context, settings: Settings = Settings(context), now: ZonedDateTime = ZonedDateTime.now(settings.zone)) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingFor(context)
        alarm.cancel(pending)
        if (!settings.kahfOn) return
        val (h, m) = settings.kahfTime()
        var at = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY)).withHour(h).withMinute(m).withSecond(0).withNano(0)
        if (!at.isAfter(now)) at = at.plusWeeks(1)
        Reminders.arm(context, at.toInstant().toEpochMilli(), pending)

        // تعويض: الجمعة ووقت التذكير عدّى والمنبه ما شنطش (بطارية/وضع نوم) — بنلحقه
        if (now.dayOfWeek == DayOfWeek.FRIDAY && Reminders.notificationsAllowed(context)) {
            val todayAt = now.withHour(h).withMinute(m).withSecond(0).withNano(0)
            val day = now.toLocalDate().toEpochDay().toInt()
            val missed = !todayAt.isAfter(now) && now.toEpochSecond() - todayAt.toEpochSecond() <= CATCH_UP_SECONDS
            if (missed && Reminders.lastFired(context, "kahf") != day) post(context, day)
        }
    }

    fun post(context: Context, day: Int) {
        Reminders.ensureChannel(
            context, CHANNEL,
            com.almuslim.app.data.Strings.t("تذكير سورة الكهف"),
            com.almuslim.app.data.Strings.t("كل جمعة"),
            android.app.NotificationManager.IMPORTANCE_DEFAULT
        )
        val open = PendingIntent.getActivity(
            context, CODE,
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(com.almuslim.app.data.Strings.t("سورة الكهف"))
            .setContentText(com.almuslim.app.data.Strings.t("حان وقت قراءة سورة الكهف"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true).setContentIntent(open).build()
        try {
            NotificationManagerCompat.from(context).notify(CODE, n)
            Reminders.markFired(context, "kahf", day)
        } catch (_: SecurityException) {
        }
    }

    private fun pendingFor(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, CODE,
            Intent(context, KahfReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}

class KahfReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = Settings(context)
        if (settings.kahfOn) {
            KahfReminder.post(context, ZonedDateTime.now(settings.zone).toLocalDate().toEpochDay().toInt())
        }
        KahfReminder.reschedule(context, settings)
    }
}
