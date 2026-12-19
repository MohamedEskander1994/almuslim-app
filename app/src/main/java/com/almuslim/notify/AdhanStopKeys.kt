package com.almuslim.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.VolumeProvider
import android.media.session.MediaSession
import androidx.core.content.ContextCompat

/**
 * أزرار الصوت والوسائط بتوقف الأذان.
 *
 * بيتسجّل من جوه خدمة التشغيل نفسها (مش من الشاشة)، فبيشتغل والشاشة مقفولة والتطبيق مقفول،
 * وبيتشال أول ما الأذان يقف، فضغطة الصوت العادية بعد كده مالهاش أى علاقة بالأذان.
 */
object AdhanStopKeys {

    const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"

    private var appContext: Context? = null
    private var receiver: BroadcastReceiver? = null
    private var session: MediaSession? = null

    fun register(context: Context, onStop: () -> Unit) {
        unregister()
        val app = context.applicationContext
        appContext = app
        val r = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == VOLUME_CHANGED_ACTION) onStop()
            }
        }
        runCatching {
            ContextCompat.registerReceiver(
                app, r, IntentFilter(VOLUME_CHANGED_ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiver = r
        }
        runCatching {
            val s = MediaSession(app, "almuslim_adhan")
            s.setCallback(object : MediaSession.Callback() {
                override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                    onStop()
                    return true
                }
            })
            // أزرار الصوت بتروح للجلسة وقت الأذان: أى ضغطة فوق أو تحت توقف
            s.setPlaybackToRemote(object : VolumeProvider(
                VolumeProvider.VOLUME_CONTROL_RELATIVE, 100, 50
            ) {
                override fun onAdjustVolume(direction: Int) {
                    onStop()
                }
            })
            s.isActive = true
            session = s
        }
    }

    fun unregister() {
        val app = appContext
        val r = receiver
        if (app != null && r != null) runCatching { app.unregisterReceiver(r) }
        receiver = null
        session?.let { s ->
            runCatching { s.isActive = false }
            runCatching { s.release() }
        }
        session = null
        appContext = null
    }
}
