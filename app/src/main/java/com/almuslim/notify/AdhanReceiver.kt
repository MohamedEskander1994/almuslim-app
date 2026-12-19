package com.almuslim.app.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import java.time.ZonedDateTime

/**
 * المنبّه بيوصل هنا. الترتيب: الإشعار الأول (وده مسموح دايمًا)، وبعد كده محاولة تشغيل الصوت.
 * عشان لو أندرويد رفض تشغيل الخدمة فى الخلفية، المستخدم يبقى عنده إشعار بزرار إيقاف،
 * ومفيش صوت بيتشغّل من قناة الإشعارات أصلاً.
 */
class AdhanReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val label = intent.getStringExtra(AdhanScheduler.EXTRA_LABEL) ?: com.almuslim.app.data.Strings.t("الصلاة")
        val isReminder = intent.getBooleanExtra(AdhanScheduler.EXTRA_REMINDER, false)
        val key = intent.getStringExtra(AdhanScheduler.EXTRA_KEY) ?: "prayer"

        val settings = Settings(context)
        if (!isReminder && !settings.adhanOn) {
            AdhanScheduler.rescheduleAsync(context, settings)
            return
        }
        if (isReminder && !settings.remindBefore) {
            AdhanScheduler.rescheduleAsync(context, settings)
            return
        }
        ensureChannel(context)

        // حماية من التكرار: نفس الصلاة ونفس اليوم مايتنفذوش مرتين
        val prefs = context.getSharedPreferences("almuslim", 0)
        val today = ZonedDateTime.now(PrayerCalc.ZONE).toLocalDate().toString()
        val stampKey = "fire_" + key + "_" + isReminder + "_" + today
        if (prefs.getBoolean(stampKey, false)) {
            AdhanScheduler.rescheduleAsync(context, settings)
            return
        }
        prefs.edit().putBoolean(stampKey, true).apply()

        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringer = audio?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        // الأذان بيحترم الوضع الصامت، لكن تنبيه «اقتربت صلاة» لازم يتسمع حتى لو الموبايل على اهتزاز
        val quiet = ringer != AudioManager.RINGER_MODE_NORMAL && !isReminder
        val soundOff = !isReminder && settings.adhanSound == "silent"
        val playSound = !quiet && !soundOff

        // التنبيه اللي قبل الأذان ليه قناته المستقلة (heads-up عالي)، والأذان ليه قناته
        val channel = when {
            isReminder -> BEFORE_CHANNEL
            playSound -> ALERT_CHANNEL
            else -> SILENT_CHANNEL
        }
        if (!isReminder) {
            // وقت الصلاة: إشعار التنبيه بيتشال ومكانه إشعار الأذان
            runCatching { NotificationManagerCompat.from(context).cancel(AdhanService.NID_REMINDER) }
        }
        post(context, label, isReminder, channel, showPlayAction = false)

        if (playSound) {
            val full = !isReminder && settings.adhanSound != "short"
            val started = AdhanPlayer.start(
                context, label, full, preview = false, prayer = key, reminder = isReminder
            )
            if (!started) {
                // الخدمة اترفضت: الإشعار بيفضل، ونضيف زرار يفتح التطبيق ويشغّل الصوت
                post(context, label, isReminder, channel, showPlayAction = true)
            }
        }

        AdhanScheduler.rescheduleAsync(context, settings)
    }

    private fun post(context: Context, label: String, reminder: Boolean, channel: String, showPlayAction: Boolean) {
        val notif = AdhanPlayer.buildNotification(context, label, reminder, preview = false, showPlayAction = showPlayAction, channel = channel)
        val nid = if (reminder) AdhanService.NID_REMINDER else AdhanService.NID
        runCatching { NotificationManagerCompat.from(context).notify(nid, notif) }
    }

    companion object {
        const val ALERT_CHANNEL = "adhan_alert_v4"
        const val SILENT_CHANNEL = "adhan_silent_v4"
        const val BEFORE_CHANNEL = "adhan_before_v1"

        @Deprecated("اسم قديم، سايب للتوافق")
        const val CHANNEL_ID = ALERT_CHANNEL

        @Deprecated("اسم قديم، سايب للتوافق")
        const val SHORT_CHANNEL = ALERT_CHANNEL

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java)
            val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build()
            if (manager.getNotificationChannel(ALERT_CHANNEL) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(ALERT_CHANNEL, com.almuslim.app.data.Strings.t("تنبيه الأذان"), NotificationManager.IMPORTANCE_HIGH).apply {
                        setSound(null, attrs)
                        enableVibration(true)
                        lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                        setShowBadge(true)
                    }
                )
            }
            if (manager.getNotificationChannel(BEFORE_CHANNEL) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(BEFORE_CHANNEL, com.almuslim.app.data.Strings.t("اقتربت الصلاة"), NotificationManager.IMPORTANCE_HIGH).apply {
                        setSound(null, attrs)
                        enableVibration(true)
                        lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                        setShowBadge(true)
                    }
                )
            }
            if (manager.getNotificationChannel(SILENT_CHANNEL) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(SILENT_CHANNEL, com.almuslim.app.data.Strings.t("تنبيه صامت"), NotificationManager.IMPORTANCE_HIGH).apply {
                        setSound(null, attrs)
                        enableVibration(false)
                        lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    }
                )
            }
        }
    }
}
