package com.almuslim.app.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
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

/** تذكير يومى حقيقى (AlarmManager) لأذكار الصباح والمساء والنوم. */
object AdhkarReminder {
    data class Kind(val key: String, val categoryId: String, val title: String, val body: String, val code: Int, val defHour: Int, val defMin: Int)

    val kinds = listOf(
        Kind("morning", "morning", com.almuslim.app.data.Strings.t("أذكار الصباح"), com.almuslim.app.data.Strings.t("حان وقت أذكار الصباح"), 2001, 6, 0),
        Kind("evening", "evening", com.almuslim.app.data.Strings.t("أذكار المساء"), com.almuslim.app.data.Strings.t("حان وقت أذكار المساء"), 2002, 17, 30),
        Kind("sleep", "sleep", com.almuslim.app.data.Strings.t("أذكار النوم"), com.almuslim.app.data.Strings.t("حان وقت أذكار النوم"), 2003, 22, 30),
        Kind("tasbeeh", "tasbeeh", com.almuslim.app.data.Strings.t("إشعار التسبيح"), com.almuslim.app.data.Strings.t("حان وقت التسبيح"), 2004, 20, 0)
    )
    const val CHANNEL = "adhkar_reminder_v1"
    const val EXTRA_KIND = "adhkar_kind"

    fun rescheduleAll(context: Context, settings: Settings = Settings(context), now: ZonedDateTime = ZonedDateTime.now(PrayerCalc.ZONE)) {
        kinds.forEach { schedule(context, settings, it, now) }
    }

    fun schedule(context: Context, settings: Settings, kind: Kind, now: ZonedDateTime = ZonedDateTime.now(PrayerCalc.ZONE)) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingFor(context, kind)
        alarm.cancel(pending)
        if (!settings.adhkarOn(kind.key)) return
        val (h, m) = settings.adhkarTime(kind.key, kind.defHour, kind.defMin)
        var at = now.withHour(h).withMinute(m).withSecond(0).withNano(0)
        if (!at.isAfter(now)) at = at.plusDays(1)
        val ms = at.toInstant().toEpochMilli()
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms()
        if (exact) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pending)
        else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pending)
    }

    private fun pendingFor(context: Context, kind: Kind): PendingIntent =
        PendingIntent.getBroadcast(
            context, kind.code,
            Intent(context, AdhkarReminderReceiver::class.java).putExtra(EXTRA_KIND, kind.key),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, com.almuslim.app.data.Strings.t("تذكير الأذكار"), NotificationManager.IMPORTANCE_DEFAULT))
        }
    }
}

class AdhkarReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = AdhkarReminder.kinds.firstOrNull { it.key == intent.getStringExtra(AdhkarReminder.EXTRA_KIND) } ?: return
        val settings = Settings(context)
        if (settings.adhkarOn(kind.key)) {
            AdhkarReminder.ensureChannel(context)
            val open = PendingIntent.getActivity(
                context, kind.code,
                Intent(context, MainActivity::class.java).apply {
                    if (kind.key != "tasbeeh") putExtra("openAdhkar", kind.categoryId)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(context, AdhkarReminder.CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentTitle(kind.title).setContentText(kind.body)
                .setAutoCancel(true).setContentIntent(open).build()
            try { NotificationManagerCompat.from(context).notify(kind.code, n) } catch (_: SecurityException) {}
        }
        AdhkarReminder.schedule(context, settings, kind)
    }
}
