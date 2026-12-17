package com.almuslim.app

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.CustomAdhkar
import com.almuslim.app.data.Settings
import com.almuslim.app.notify.AdhkarReminder
import com.almuslim.app.notify.AdhkarReminderReceiver
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.ui.AlColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class FeatureBatchTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun darkToggleAndSettingsButton() {
        AlColors.dark = false
        rule.onAllNodesWithContentDescription("الوضع الليلي").onFirst().performClick()
        rule.waitForIdle()
        println("FEAT dark=" + AlColors.dark + " saved=" + Settings(context).darkMode)
        assertTrue(AlColors.dark && Settings(context).darkMode)
        rule.onAllNodesWithContentDescription("الإعدادات").onFirst().performClick()
        rule.waitForIdle()
        println("FEAT settingsOpen=" + rule.onAllNodesWithText("إعدادات الأذكار").fetchSemanticsNodes().isNotEmpty())
        assertTrue(rule.onAllNodesWithText("إعدادات الأذكار").fetchSemanticsNodes().isNotEmpty())
        AlColors.dark = false
    }

    @Test
    fun reminderAlarmsAndNotification() {
        val s = Settings(context)
        s.setAdhkarOn("morning", true); s.setAdhkarTime("morning", 6, 15)
        s.setAdhkarOn("sleep", true); s.setAdhkarTime("sleep", 22, 45)
        val now = ZonedDateTime.of(2026, 12, 15, 8, 0, 0, 0, PrayerCalc.ZONE)
        AdhkarReminder.rescheduleAll(context, s, now)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val times = shadowOf(am).scheduledAlarms.map { java.time.Instant.ofEpochMilli(it.triggerAtTime).atZone(PrayerCalc.ZONE) }.sortedBy { it.toInstant() }
        println("FEAT alarms=" + times.map { it.dayOfMonth.toString() + "@" + it.hour + ":" + it.minute })
        assertTrue(times.any { it.dayOfMonth == 15 && it.hour == 22 && it.minute == 45 })
        assertTrue(times.any { it.dayOfMonth == 16 && it.hour == 6 && it.minute == 15 })
        assertTrue(times.none { it.hour == 17 && it.minute == 30 })
        AdhkarReminderReceiver().onReceive(context, Intent(context, AdhkarReminderReceiver::class.java).putExtra(AdhkarReminder.EXTRA_KIND, "morning"))
        val posted = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications
        println("FEAT notif=" + posted.size + " title=" + posted.firstOrNull()?.extras?.getString("android.title"))
        val mine = posted.filter { it.extras.getString("android.title") == "أذكار الصباح" }
        assertEquals(1, mine.size)
        val pi = shadowOf(mine[0].contentIntent).savedIntent
        println("FEAT opens=" + pi.getStringExtra("openAdhkar"))
        assertEquals("morning", pi.getStringExtra("openAdhkar"))
    }

    @Test
    fun customAdhkarCrud() {
        val a = CustomAdhkar.Entry(1, "سبحان الله", 100)
        CustomAdhkar.save(context, listOf(a))
        CustomAdhkar.save(context, CustomAdhkar.load(context).map { it.copy(count = 33) } + CustomAdhkar.Entry(2, "الحمد لله", 10))
        var l = CustomAdhkar.load(context)
        assertEquals(listOf(33, 10), l.map { it.count })
        CustomAdhkar.save(context, l.filter { it.id != 1L })
        l = CustomAdhkar.load(context)
        println("FEAT crud=" + l.map { it.text + ":" + it.count })
        assertEquals(1, l.size)
    }
}
