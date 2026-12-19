package com.almuslim.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * ضغطة زرار الصوت بتوقف الأذان — على أى تليفون، مش على ماركة معينة.
 *
 * بنغطّى المسارات القياسية كلها مع بعض:
 * 1) ContentObserver على Settings.System لكل مفاتيح الصوت (ميديا/رنة/إشعار/منبّه/مكالمة/نظام).
 *    ده أضمن مسار لأنه بيشتغل من غير إذن خاص وبيوصل حتى والشاشة مقفولة، والخدمة شغالة فى المقدمة.
 * 2) BroadcastReceiver لـ android.media.VOLUME_CHANGED_ACTION كمسار تانى (بعض الأجهزة بتبعته).
 * 3) MediaSession بـ VolumeProvider لأزرار الوسائط لو الجهاز حوّلها للجلسة.
 *
 * بيتسجّل من جوه خدمة الأذان نفسها (مش من الشاشة) وبيتشال أول ما الأذان يقف.
 */
object AdhanStopKeys {

    const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"

    /** كل مفاتيح الصوت المعروفة فى Settings.System — أى واحد يتغيّر يوقف. */
    private val KEYS = listOf(
        "volume_music", "volume_ring", "volume_notification", "volume_alarm",
        "volume_voice", "volume_system", "volume_bluetooth_sco", "volume_dtmf"
    )

    private var appContext: Context? = null
    private var receiver: BroadcastReceiver? = null
    private var observer: ContentObserver? = null
    private var session: MediaSession? = null

    fun register(context: Context, onStop: () -> Unit) {
        unregister()
        val app = context.applicationContext
        appContext = app
        val resolver = app.contentResolver
        val before = snapshot(resolver)
        var fired = false
        val fire = {
            if (!fired) {
                fired = true
                onStop()
            }
        }

        // 1) مراقب إعدادات الصوت
        runCatching {
            val obs = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    val now = snapshot(resolver)
                    if (now.any { (k, v) -> before[k] != v }) fire()
                }
            }
            KEYS.forEach { key ->
                runCatching { resolver.registerContentObserver(Settings.System.getUriFor(key), false, obs) }
            }
            observer = obs
        }

        // 2) بث تغيّر الصوت (مسار إضافى)
        runCatching {
            val r = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    if (intent?.action == VOLUME_CHANGED_ACTION) fire()
                }
            }
            ContextCompat.registerReceiver(
                app, r, IntentFilter(VOLUME_CHANGED_ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiver = r
        }

        // 3) أزرار الوسائط لو الجهاز حوّلها لجلسة الإعلام
        runCatching {
            val s = MediaSession(app, "almuslim_adhan")
            s.setCallback(object : MediaSession.Callback() {
                override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                    fire()
                    return true
                }
            })
            s.setPlaybackToRemote(object : VolumeProvider(
                VolumeProvider.VOLUME_CONTROL_RELATIVE, 100, 50
            ) {
                override fun onAdjustVolume(direction: Int) {
                    fire()
                }
            })
            s.isActive = true
            session = s
        }
    }

    private fun snapshot(resolver: android.content.ContentResolver): Map<String, Int> =
        KEYS.associateWith { key ->
            runCatching { Settings.System.getInt(resolver, key, -1) }.getOrDefault(-1)
        }

    fun unregister() {
        val app = appContext
        val r = receiver
        if (app != null && r != null) runCatching { app.unregisterReceiver(r) }
        receiver = null
        val obs = observer
        if (app != null && obs != null) runCatching { app.contentResolver.unregisterContentObserver(obs) }
        observer = null
        session?.let { s ->
            runCatching { s.isActive = false }
            runCatching { s.release() }
        }
        session = null
        appContext = null
    }
}
