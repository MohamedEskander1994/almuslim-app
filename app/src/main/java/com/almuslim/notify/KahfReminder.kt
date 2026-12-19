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
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/** تذكير أسبوعى حقيقى (AlarmManager) بقراءة سورة الكهف يوم الجمعة. */
object KahfReminder {
    const val CODE = 2010
    const val CHANNEL = AdhkarReminder.CHANNEL
    const val EXTRA_OPEN = "openKahf"

    fun reschedule(context: Context, settings: Settings = Settings(context), now: ZonedDateTime = ZonedDateTime.now(PrayerCalc.ZONE)) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingFor(context)
        alarm.cancel(pending)
        if (!settings.kahfOn) return
        val (h, m) = settings.kahfTime()
        var at = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY)).withHour(h).withMinute(m).withSecond(0).withNano(0)
        if (!at.isAfter(now)) at = at.plusWeeks(1)
        val ms = at.toInstant().toEpochMilli()
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms()
        if (exact) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pending)
        else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pending)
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
            AdhkarReminder.ensureChannel(context)
            val open = PendingIntent.getActivity(
                context, KahfReminder.CODE,
                Intent(context, MainActivity::class.java).apply {
                    putExtra(KahfReminder.EXTRA_OPEN, true)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(context, KahfReminder.CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentTitle(com.almuslim.app.data.Strings.t("سورة الكهف"))
                .setContentText(com.almuslim.app.data.Strings.t("حان وقت قراءة سورة الكهف"))
                .setAutoCancel(true).setContentIntent(open).build()
            try { NotificationManagerCompat.from(context).notify(KahfReminder.CODE, n) } catch (_: SecurityException) {}
        }
        KahfReminder.reschedule(context, settings)
    }
}
