package com.almuslim.app.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.almuslim.app.MainActivity

/**
 * أدوات مشتركة لكل تذكيرات التطبيق: أقوى طريقة جدولة متاحة، قنوات الإشعارات،
 * وحالة الصلاحيات. كل تذكير بيستخدم arm() بدل ما يكتب منطق AlarmManager بنفسه.
 */
object Reminders {

    // قنوات منفصلة: كل تذكير بيتكتم لوحده من غير ما يأثر على الباقى
    const val CH_ADHKAR = "adhkar_reminder_v2"
    const val CH_KAHF = "kahf_reminder_v1"
    const val CH_KHATMA = "khatma_reminder_v1"
    const val CH_SALAWAT = "salawat_reminder_v1"

    private const val PREFS = "almuslim"
    private const val SHOW_CODE = 9000

    fun notificationsAllowed(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun exactAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return true
        return am.canScheduleExactAlarms()
    }

    /**
     * بيسجّل منبّه على الوقت المطلوب بأقوى طريقة متاحة:
     * setAlarmClock (بيعدّى وضع النوم وتوفير البطارية وبيبان كـ«المنبه الجاى»)
     * وبعدها exact، وبعدها غير دقيق. بيرجّع false لو كل المحاولات فشلت.
     */
    fun arm(context: Context, atMillis: Long, pending: PendingIntent): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        if (exactAllowed(context)) {
            val show = PendingIntent.getActivity(
                context, SHOW_CODE,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (runCatching { am.setAlarmClock(AlarmManager.AlarmClockInfo(atMillis, show), pending) }.isSuccess) return true
            if (runCatching { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending) }.isSuccess) return true
        }
        return runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending) }.isSuccess
    }

    fun ensureChannel(
        context: Context,
        id: String,
        name: String,
        description: String = "",
        importance: Int = NotificationManager.IMPORTANCE_HIGH
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(id) != null) return
        manager.createNotificationChannel(
            NotificationChannel(id, name, importance).apply {
                if (description.isNotEmpty()) this.description = description
                enableVibration(importance >= NotificationManager.IMPORTANCE_HIGH)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
        )
    }

    /** رقم اليوم اللى اتنشر فيه التذكير — عشان التعويض مايكررش نفس التنبيه. */
    fun lastFired(context: Context, key: String): Int =
        context.getSharedPreferences(PREFS, 0).getInt("fired_day_$key", -1)

    fun markFired(context: Context, key: String, day: Int) {
        context.getSharedPreferences(PREFS, 0).edit().putInt("fired_day_$key", day).apply()
    }
}
