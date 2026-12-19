package com.almuslim.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.almuslim.app.MainActivity
import com.almuslim.app.R
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import java.time.ZonedDateTime

/**
 * تنبيه «الصلاة على النبي ﷺ»: عدد مرات يحدده المستخدم فى اليوم، موزّعة بالتساوى
 * بين أول اليوم وآخره، كل واحد بإشعار على قناة الأذكار + مقطع صوتى بيقول «صلى على محمد».
 * الضغط على الإشعار بيفتح بند الصلاة على النبي فى «المزيد ← الأذكار».
 */
object SalawatReminder {
    const val BASE_CODE = 3100
    const val MAX_PER_DAY = 20
    const val CHANNEL = Reminders.CH_SALAWAT
    const val EXTRA_OPEN = "salawat"

    /** مواعيد اليوم (ساعة، دقيقة) موزّعة بالتساوى بين من/إلى. */
    fun slots(fromHour: Int, toHour: Int, count: Int): List<Pair<Int, Int>> {
        val n = count.coerceIn(1, MAX_PER_DAY)
        val startMin = fromHour.coerceIn(0, 23) * 60
        val endMin = toHour.coerceIn(0, 23) * 60
        if (n == 1) return listOf(startMin / 60 to startMin % 60)
        val span = (endMin - startMin).coerceAtLeast(n - 1)
        return (0 until n).map { i ->
            val m = startMin + span * i / (n - 1)
            (m / 60) to (m % 60)
        }
    }

    fun reschedule(context: Context, settings: Settings = Settings(context), now: ZonedDateTime = ZonedDateTime.now(PrayerCalc.ZONE)) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (i in 0 until MAX_PER_DAY) alarm.cancel(pending(context, i))
        if (!settings.salawatOn) return
        val times = slots(settings.salawatFromHour, settings.salawatToHour, settings.salawatPerDay)
        times.forEachIndexed { i, (h, m) ->
            var at = now.withHour(h).withMinute(m).withSecond(0).withNano(0)
            if (!at.isAfter(now)) at = at.plusDays(1)
            Reminders.arm(context, at.toInstant().toEpochMilli(), pending(context, i))
        }
    }

    private fun pending(context: Context, index: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, BASE_CODE + index,
            Intent(context, SalawatReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** أقرب موعد جاى — للعرض فى الشاشة. */
    fun nextTime(settings: Settings, now: ZonedDateTime): Pair<Int, Int>? {
        if (!settings.salawatOn) return null
        val times = slots(settings.salawatFromHour, settings.salawatToHour, settings.salawatPerDay)
        val nowMin = now.hour * 60 + now.minute
        return times.firstOrNull { it.first * 60 + it.second > nowMin } ?: times.first()
    }
}

class SalawatReminderReceiver : BroadcastReceiver() {
    private var player: MediaPlayer? = null

    override fun onReceive(context: Context, intent: Intent) {
        val settings = Settings(context)
        if (!settings.salawatOn) {
            SalawatReminder.reschedule(context, settings)
            return
        }
        Reminders.ensureChannel(
            context, SalawatReminder.CHANNEL,
            com.almuslim.app.data.Strings.t("الصلاة على النبي ﷺ"),
            com.almuslim.app.data.Strings.t("تنبيهات الصلاة على النبي ﷺ"),
            android.app.NotificationManager.IMPORTANCE_DEFAULT
        )
        val open = PendingIntent.getActivity(
            context, SalawatReminder.BASE_CODE,
            Intent(context, MainActivity::class.java).apply {
                putExtra("openAdhkar", SalawatReminder.EXTRA_OPEN)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(context, SalawatReminder.CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(com.almuslim.app.data.Strings.t("الصلاة على النبي ﷺ"))
            .setContentText(com.almuslim.app.data.Strings.t("صلِّ على محمد ﷺ"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try { NotificationManagerCompat.from(context).notify(SalawatReminder.BASE_CODE, n) } catch (_: SecurityException) {}

        // المقطع الصوتى «صلى على محمد» — لو الملف مش موجود، الإشعار لوحده يكفى
        runCatching {
            val id = context.resources.getIdentifier("salawat", "raw", context.packageName)
            if (id != 0) {
                val mp = MediaPlayer()
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                context.resources.openRawResourceFd(id).use { afd ->
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                mp.setOnCompletionListener { runCatching { it.release() } }
                mp.prepare()
                mp.start()
                player = mp
            }
        }
        SalawatReminder.reschedule(context, settings)
    }
}
