package com.almuslim.app

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.Settings
import com.almuslim.app.notify.AdhanReceiver
import com.almuslim.app.notify.AdhanScheduler
import com.almuslim.app.prayer.PrayerCalc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AdhanNotificationTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun schedulesOneAlarmPerEnabledPrayer() {
        val settings = Settings(context)
        settings.enabled = setOf("fajr", "dhuhr")
        settings.remindBefore = false
        val now = ZonedDateTime.of(2026, 12, 15, 8, 0, 0, 0, PrayerCalc.ZONE)

        AdhanScheduler.reschedule(context, settings, now)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val alarms = shadowOf(alarmManager).scheduledAlarms
        val times = alarms.map { it.triggerAtTime }.sorted()
        println("ALARM_COUNT ${alarms.size}")
        println("ALARM_TIMES $times")
        // الجدولة بقت ٧ أيام: النهاردة الضهر بس (الفجر عدّى) + ٦ أيام كاملة فجر وضهر = ١٣
        assertEquals(13, alarms.size)
        // الوقت المتوقع من نفس حساب المواقيت اللى التطبيق بيستخدمه (مش رقم ثابت)
        val dhuhr = PrayerCalc.timesFor(
            now.toLocalDate(), settings.place.lat, settings.place.lng,
            settings.calcMethod, settings.asrHanafi, settings.zone
        ).first { it.key == "dhuhr" }.at
        assertEquals(dhuhr.toInstant().toEpochMilli(), times.first())
    }

    @Test
    fun reminderAlarmsAreTenMinutesEarlier() {
        val settings = Settings(context)
        settings.enabled = setOf("dhuhr")
        settings.remindBefore = true
        val now = ZonedDateTime.of(2026, 12, 15, 8, 0, 0, 0, PrayerCalc.ZONE)

        AdhanScheduler.reschedule(context, settings, now)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val times = shadowOf(alarmManager).scheduledAlarms.map { it.triggerAtTime }.sorted()
        println("REMINDER_TIMES $times")
        val dhuhr = PrayerCalc.timesFor(
            now.toLocalDate(), settings.place.lat, settings.place.lng,
            settings.calcMethod, settings.asrHanafi, settings.zone
        ).first { it.key == "dhuhr" }.at
        assertEquals(dhuhr.minusMinutes(10).toInstant().toEpochMilli(), times.first())
    }

    @Test
    fun firesNotificationWhenAlarmArrives() {
        val settings = Settings(context)
        settings.enabled = setOf("maghrib")
        settings.remindBefore = false
        settings.adhanOn = true
        settings.adhanSound = "full"
        AdhanReceiver.ensureChannel(context)

        val intent = Intent(context, AdhanReceiver::class.java).apply {
            putExtra(AdhanScheduler.EXTRA_KEY, "maghrib")
            putExtra(AdhanScheduler.EXTRA_LABEL, "المغرب")
            putExtra(AdhanScheduler.EXTRA_REMINDER, false)
        }
        AdhanReceiver().onReceive(context, intent)

        val started = shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>()).nextStartedService
        println("ADHAN_SERVICE " + started?.component?.className + " full=" + started?.getBooleanExtra(com.almuslim.app.notify.AdhanService.EXTRA_FULL, false))
        assertEquals(com.almuslim.app.notify.AdhanService::class.java.name, started?.component?.className)
        assertTrue(started!!.getBooleanExtra(com.almuslim.app.notify.AdhanService.EXTRA_FULL, false))
    }
    @Test
    fun adhanModesUseDistinctChannelsWithExpectedAudio() {
        val prefs = Settings(context)
        prefs.adhanOn = true
        val app = shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>())

        fun fire(key: String) {
            val i = Intent(context, AdhanReceiver::class.java)
            i.putExtra(AdhanScheduler.EXTRA_KEY, key)
            i.putExtra(AdhanScheduler.EXTRA_LABEL, key)
            i.putExtra(AdhanScheduler.EXTRA_REMINDER, false)
            AdhanReceiver().onReceive(context, i)
        }

        prefs.adhanSound = "full"
        fire("fajr")
        val full = app.nextStartedService
        println("MODE full=" + full.getBooleanExtra(com.almuslim.app.notify.AdhanService.EXTRA_FULL, false))
        assertTrue(full.getBooleanExtra(com.almuslim.app.notify.AdhanService.EXTRA_FULL, false))

        prefs.adhanSound = "short"
        fire("dhuhr")
        val short = app.nextStartedService
        println("MODE short full=" + short.getBooleanExtra(com.almuslim.app.notify.AdhanService.EXTRA_FULL, true))
        assertTrue(!short.getBooleanExtra(com.almuslim.app.notify.AdhanService.EXTRA_FULL, true))

        prefs.adhanSound = "silent"
        fire("asr")
        val manager = context.getSystemService(NotificationManager::class.java)
        println("MODE silent channel=" + shadowOf(manager).allNotifications.lastOrNull()?.channelId)
        assertEquals(AdhanReceiver.SILENT_CHANNEL, shadowOf(manager).allNotifications.last().channelId)
    }


}
