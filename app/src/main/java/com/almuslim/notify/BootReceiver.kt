package com.almuslim.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import java.time.ZonedDateTime

/**
 * بعد إعادة تشغيل التليفون أو تحديث التطبيق، جدول المنبهات بيتفضّى،
 * فلازم نرجّع كل التذكيرات: الأذان، الأذكار، الكهف، ورد الختمة، والصلاة على النبي.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in HANDLED) return
        val settings = Settings(context)
        // المنطقة الزمنية بتتحفظ في الإعدادات، وبعد إعادة التشغيل لازم تتقرا قبل أي جدولة
        PrayerCalc.ZONE = settings.zone
        val now = ZonedDateTime.now(settings.zone)
        AdhanScheduler.reschedule(context, settings, now)
        AdhkarReminder.rescheduleAll(context, settings, now)
        KahfReminder.reschedule(context, settings, now)
        KhatmaReminder.reschedule(context, settings, now)
        SalawatReminder.reschedule(context, settings, now)
    }

    companion object {
        private val HANDLED = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}
