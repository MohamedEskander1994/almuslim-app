package com.almuslim.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import java.time.ZonedDateTime

/** After a reboot the alarm table is empty, so put the adhan alarms back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val settings = Settings(context)
        // المنطقة الزمنية بتتحفظ في الإعدادات، وبعد إعادة التشغيل لازم تتقرا قبل أي جدولة
        PrayerCalc.ZONE = settings.zone
        AdhanScheduler.reschedule(context, settings, ZonedDateTime.now(PrayerCalc.ZONE))
        AdhkarReminder.rescheduleAll(context)
        KahfReminder.reschedule(context)
    }
}
