package com.almuslim.app

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.almuslim.app.notify.AdhanPlayer
import com.almuslim.app.notify.AdhanReceiver
import com.almuslim.app.ui.AlColors
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class NotificationShotTest {

    private fun render(name: String, dark: Boolean, label: String, reminder: Boolean) {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        AlColors.dark = dark
        AdhanReceiver.ensureChannel(ctx)
        val n: Notification = AdhanPlayer.buildNotification(
            ctx, label, reminder, preview = false, showPlayAction = false, channel = AdhanReceiver.ALERT_CHANNEL
        )
        val mgr = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mgr.notify(if (reminder) 8106 else 8105, n)
        val posted = shadowOf(mgr).allNotifications.last()
        println("NOTIF title=" + posted.extras.getCharSequence(Notification.EXTRA_TITLE) +
                " text=" + posted.extras.getCharSequence(Notification.EXTRA_TEXT) +
                " channel=" + posted.channelId)
        val rv = posted.contentView ?: posted.bigContentView
        val w = 1000
        val h = 700
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(if (dark) 0xFF101828.toInt() else 0xFFE8E2D2.toInt())
        if (rv != null) {
            val parent = FrameLayout(ctx)
            val v: View = rv.apply(ctx, parent)
            v.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            v.layout(0, 0, v.measuredWidth, v.measuredHeight)
            canvas.save()
            canvas.translate(20f, 20f)
            v.draw(canvas)
            canvas.restore()
            println("NOTIF remoteviews size=${v.measuredWidth}x${v.measuredHeight}")
        } else {
            println("NOTIF no remoteviews on this SDK")
        }
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
    }

    @Test
    fun reminderNotification() = render("ntf-reminder.png", dark = false, label = "الفجر", reminder = true)

    @Test
    fun reminderNotificationDark() = render("ntf-reminder-dark.png", dark = true, label = "الفجر", reminder = true)
}
