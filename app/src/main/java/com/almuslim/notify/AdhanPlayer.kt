package com.almuslim.app.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.almuslim.app.MainActivity
import com.almuslim.app.R

/**
 * الأذان بيتشغّل هنا بـMediaPlayer جوه خدمة.
 * الصوت كله بييجى من المشغّل ده، ومفيش أى صوت من قناة الإشعارات، عشان أى زرار إيقاف يشتغل فورًا.
 */
data class AdhanVoice(val id: String, val name: String, val res: Int, val credit: String)

/** أصوات الأذان المضمّنة، كلها بترخيص واضح (المصدر والترخيص مكتوبين فى شاشة الإعدادات). */
val adhanVoices = listOf(
    AdhanVoice("qatami", com.almuslim.app.data.Strings.t("الشيخ ناصر القطامي"), R.raw.adhan_qatami, com.almuslim.app.data.Strings.t("تسجيل التطبيق الأصلى")),
    AdhanVoice("aaqib", com.almuslim.app.data.Strings.t("أذان مكة"), R.raw.adhan_aaqib, "CC0 · Aaqib Azeez · Wikimedia Commons"),
    AdhanVoice("fakhry", com.almuslim.app.data.Strings.t("أذان شامي"), R.raw.adhan_fakhry, com.almuslim.app.data.Strings.t("ملكية عامة · Sabah Fakhri · Wikimedia Commons")),
    AdhanVoice("rec1", com.almuslim.app.data.Strings.t("أذان · تسجيل ١"), R.raw.adhan_rec1, "CC BY-SA 4.0 · Andrewler · Wikimedia Commons"),
    AdhanVoice("rec2", com.almuslim.app.data.Strings.t("أذان · تسجيل ٢"), R.raw.adhan_rec2, "CC0 · Adam-synagda · Wikimedia Commons"),
    AdhanVoice("rec3", com.almuslim.app.data.Strings.t("أذان · تسجيل ٣"), R.raw.adhan_rec3, "CC BY-SA 4.0 · Mahfoudou · Wikimedia Commons")
)

object AdhanPlayer {

    var playing by mutableStateOf(false)
        internal set

    /** الصوت الشغال دلوقتي — عشان كل صف فى الإعدادات يعرض حالته هو بس. */
    var playingVoice by mutableStateOf<String?>(null)
        internal set

    /**
     * تشغيل الصوت. الإشعار بيتعمل بره (فى المستقبل) قبل النداء ده،
     * فلو الخدمة اترفضت يبقى الإشعار موجود برضه.
     */
    fun start(
        context: Context,
        label: String,
        full: Boolean,
        preview: Boolean = false,
        voice: String? = null,
        prayer: String? = null,
        reminder: Boolean = false
    ): Boolean {
        val intent = Intent(context, AdhanService::class.java)
            .putExtra(AdhanService.EXTRA_LABEL, label)
            .putExtra(AdhanService.EXTRA_FULL, full)
            .putExtra(AdhanService.EXTRA_PREVIEW, preview)
            .putExtra(AdhanService.EXTRA_VOICE, voice)
            .putExtra(AdhanService.EXTRA_PRAYER, prayer)
            .putExtra(AdhanService.EXTRA_REMINDER, reminder)
        playingVoice = voice
        return runCatching { ContextCompat.startForegroundService(context, intent) }.isSuccess
    }

    /** إيقاف فورى من أى مسار: أمر للخدمة، وبعدين إغلاقها، وبعدين إلغاء الإشعار. */
    fun stop(context: Context) {
        playing = false
        playingVoice = null
        val app = context.applicationContext
        runCatching { app.startService(Intent(app, AdhanService::class.java).setAction(AdhanService.ACTION_STOP)) }
        runCatching { app.stopService(Intent(app, AdhanService::class.java)) }
        runCatching { NotificationManagerCompat.from(app).cancel(AdhanService.NID) }
        runCatching { NotificationManagerCompat.from(app).cancel(AdhanService.NID_REMINDER) }
    }

    /** إشعار الأذان/التنبيه، واحد للاتنين وبنفس شكل زرار الإيقاف. */
    fun buildNotification(
        context: Context,
        label: String,
        reminder: Boolean,
        preview: Boolean = false,
        showPlayAction: Boolean = false,
        channel: String = AdhanReceiver.SILENT_CHANNEL
    ): Notification {
        val nid = if (reminder) AdhanService.NID_REMINDER else AdhanService.NID
        val open = PendingIntent.getActivity(
            context, nid,
            Intent(context, MainActivity::class.java)
                .putExtra("stopAdhan", true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        // الإيقاف عبر broadcast: بيشتغل حتى لو الخدمة مش شغالة، وبيشيل الإشعار فورًا
        val stop = PendingIntent.getBroadcast(
            context, nid,
            Intent(context, AdhanStopReceiver::class.java).setAction(AdhanService.ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val play = PendingIntent.getActivity(
            context, nid + 1,
            Intent(context, MainActivity::class.java)
                .putExtra("playAdhan", true)
                .putExtra("playAdhanLabel", label)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = when {
            preview -> com.almuslim.app.data.Strings.t("معاينة صوت الأذان")
            reminder -> com.almuslim.app.data.Strings.t("اقتربت صلاة $label")
            else -> com.almuslim.app.data.Strings.t("حان الآن وقت صلاة $label")
        }
        val body = if (reminder) com.almuslim.app.data.Strings.t("باقي عشر دقايق على أذان $label") else "الله أكبر — حي على الصلاة"
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            // إشعار التنبيه قبل الصلاة بيفضل معروض لحد ما المستخدم يشيله أو يدوس إيقاف
            .setAutoCancel(!reminder)
            .setOngoing(reminder)
            .setOnlyAlertOnce(false)
            .setContentIntent(open)
            .setDeleteIntent(stop)
            .addAction(android.R.drawable.ic_media_pause, com.almuslim.app.data.Strings.t("إيقاف"), stop)
        if (showPlayAction) builder.addAction(android.R.drawable.ic_media_play, com.almuslim.app.data.Strings.t("تشغيل الأذان"), play)
        return builder.build()
    }
}

class AdhanService : Service() {

    private var player: MediaPlayer? = null
    private var label = com.almuslim.app.data.Strings.t("الصلاة")
    private var preview = false
    private var reminder = false
    private var prayerKey = "fajr"
    /** إشعار التنبيه بيفضل على الشاشة بعد ما المقطع يخلص لحد ما المستخدم يشيله. */
    private var keepNotification = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopByUser()
            return START_NOT_STICKY
        }
        label = intent?.getStringExtra(EXTRA_LABEL) ?: com.almuslim.app.data.Strings.t("الصلاة")
        preview = intent?.getBooleanExtra(EXTRA_PREVIEW, false) ?: false
        reminder = intent?.getBooleanExtra(EXTRA_REMINDER, false) ?: false
        prayerKey = intent?.getStringExtra(EXTRA_PRAYER) ?: "fajr"
        val full = intent?.getBooleanExtra(EXTRA_FULL, true) ?: true
        val nid = if (reminder) NID_REMINDER else NID
        if (!reminder) {
            // الأذان بدأ: إشعار التنبيه القديم بيتشال ومكانه إشعار الأذان
            runCatching { NotificationManagerCompat.from(this).cancel(NID_REMINDER) }
        }
        channel()
        // الإشعار أول حاجة، ومحمى: لو الخدمة اترفضت مفيش صوت بس الإشعار بيفضل
        runCatching {
            startForeground(nid, AdhanPlayer.buildNotification(this, label, reminder, preview, channel = AdhanReceiver.ALERT_CHANNEL))
        }.onFailure {
            stopSelf()
            return START_NOT_STICKY
        }
        stopPlayer()
        val mp = MediaPlayer()
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK)
            val voiceId = intent?.getStringExtra(EXTRA_VOICE)
                ?: com.almuslim.app.data.Settings(this).adhanVoice
            // تنبيه قبل الصلاة (وكذلك «أذان قصير») بيشغّل مقطع صوتى بيقول اسم الصلاة.
            // الملفات reminder_fajr/dhuhr/asr/maghrib/isha جوّه res/raw.
            // «تكبير فقط» = مقطع التكبيرة reminder_takbir، والتنبيه قبل الأذان = مقطع اسم الصلاة (reminder_<prayer>).
            val takbirId = resources.getIdentifier("reminder_takbir", "raw", packageName)
            // التنبيه اللي قبل الأذان ليه مقطع مخصوص لكل صلاة بيقول «اقتربت صلاة …»
            val prayerClip = resources.getIdentifier("reminder_$prayerKey", "raw", packageName)
            val res = when {
                reminder && prayerClip != 0 -> prayerClip
                !full -> if (takbirId != 0) takbirId
                else adhanVoices.firstOrNull { it.id == voiceId }?.res ?: R.raw.adhan_qatami
                else -> adhanVoices.firstOrNull { it.id == voiceId }?.res ?: R.raw.adhan_qatami
            }
            resources.openRawResourceFd(res).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.setOnCompletionListener {
                keepNotification = reminder
                stopPlayer()
                stopSelf()
            }
            mp.setOnErrorListener { _, _, _ ->
                keepNotification = reminder
                stopPlayer()
                stopSelf()
                true
            }
            mp.prepare()
            mp.start()
            player = mp
            AdhanPlayer.playing = true
            listenForStopKeys()
        }.onFailure {
            runCatching { mp.release() }
            player = null
            AdhanPlayer.playing = false
            AdhanPlayer.playingVoice = null
            stopSelf()
        }
        return START_NOT_STICKY
    }

    /** أزرار الصوت بتوقف الأذان — التسجيل من جوه الخدمة نفسها. */
    private fun listenForStopKeys() {
        AdhanStopKeys.register(this) { if (player?.isPlaying == true) stopByUser() }
    }

    /** إيقاف نهائي: المشغّل، الإشعار، الحالة، والخدمة. */
    private fun stopByUser() {
        keepNotification = false
        stopPlayer()
        AdhanStopKeys.unregister()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        runCatching { NotificationManagerCompat.from(this).cancel(NID) }
        runCatching { NotificationManagerCompat.from(this).cancel(NID_REMINDER) }
        stopSelf()
    }

    private fun stopPlayer() {
        player?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        player = null
        AdhanPlayer.playing = false
        AdhanPlayer.playingVoice = null
    }

    private fun channel() {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, com.almuslim.app.data.Strings.t("الأذان"), NotificationManager.IMPORTANCE_LOW).apply {
                    setSound(null, null)
                    enableVibration(false)
                }
            )
        }
    }

    override fun onDestroy() {
        AdhanStopKeys.unregister()
        stopPlayer()
        if (keepNotification) {
            // إشعار التنبيه يفضل معروض بعد ما الصوت يخلص، ويتشال بس لما المستخدم يشيله
            runCatching { stopForeground(STOP_FOREGROUND_DETACH) }
        } else {
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            runCatching { NotificationManagerCompat.from(this).cancel(if (reminder) NID_REMINDER else NID) }
        }
        super.onDestroy()
    }

    companion object {
        const val NID = 8105
        const val NID_REMINDER = 8106
        const val CHANNEL = "adhan_play_v2"
        const val ACTION_STOP = "stop_adhan"
        const val EXTRA_LABEL = "label"
        const val EXTRA_FULL = "full"
        const val EXTRA_PREVIEW = "preview"
        const val EXTRA_VOICE = "voice"
        const val EXTRA_PRAYER = "prayer"
        const val EXTRA_REMINDER = "reminder"
    }
}
