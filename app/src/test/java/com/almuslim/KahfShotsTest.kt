package com.almuslim.app

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.GlassBackdrop
import com.almuslim.app.ui.QuranScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** رندر شيت إعدادات المصحف بحالة تذكير الكهف (مقفول / مضبوط) + شكل الإشعار. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class KahfShotsTest {

    private fun dir(): File {
        val d = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        d.mkdirs()
        return d
    }

    private fun shot(activity: androidx.activity.ComponentActivity, name: String) {
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val width = if (decor.width > 0) decor.width else 1233
        val height = if (decor.height > 0) decor.height else 2673
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File(dir(), name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
    }

    private fun sheet(name: String, dark: Boolean, hour: Int) {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        val s = com.almuslim.app.data.Settings(app)
        s.darkMode = dark
        AlColors.dark = dark
        if (hour >= 0) s.setKahfTime(hour, 0) else s.clearKahfTime()
        val activity = Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).setup().get()
        activity.setContent {
            AlMuslimTheme {
                Box(Modifier.fillMaxSize()) {
                    GlassBackdrop(Modifier.fillMaxSize())
                    QuranScreen(onSelectTab = {}, previewSheet = "more")
                }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        val width = 1233
        val height = 2673
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        fun drawView(v: View) {
            v.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
            )
            v.layout(0, 0, width, height)
            v.draw(canvas)
        }
        drawView(activity.window.decorView)
        // الشيت حوار فى نافذة تانية: نرسمه فوق الصفحة
        val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        val dv = dialog?.window?.decorView
        if (dv != null) {
            shadowOf(Looper.getMainLooper()).idle()
            drawView(dv)
        } else {
            println("NODIALOG $name")
        }
        File(dir(), name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
    }

    /** شيت إعدادات المصحف بسطر تذكير ورد الختمة: مقفول، ومضبوط على ٩ مساءً. */
    @Test
    fun khatmaRowUnset() {
        com.almuslim.app.data.Settings(org.robolectric.RuntimeEnvironment.getApplication()).clearKhatmaRemind()
        sheet("khatma-unset-day.png", false, 8)
    }

    @Test
    fun khatmaRowSet() {
        com.almuslim.app.data.Settings(org.robolectric.RuntimeEnvironment.getApplication()).setKhatmaRemindTime(21, 0)
        sheet("khatma-set-day.png", false, 8)
    }

    @Test
    fun khatmaNotification() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        com.almuslim.app.data.Settings(ctx).apply { setKhatmaRemindTime(21, 0); khatmaPage = 123 }
        com.almuslim.app.notify.KhatmaReminderReceiver().onReceive(ctx, android.content.Intent())
        val mgr = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted: Notification = shadowOf(mgr).allNotifications.last()
        println("KHATMA title=" + posted.extras.getCharSequence(Notification.EXTRA_TITLE) +
                " text=" + posted.extras.getCharSequence(Notification.EXTRA_TEXT) +
                " channel=" + posted.channelId)
    }

    @Test fun sheetUnsetDay() = sheet("kahf-unset-day.png", false, -1)
    @Test fun sheetSetDay() = sheet("kahf-set-day.png", false, 8)
    @Test fun sheetUnsetNight() = sheet("kahf-unset-night.png", true, -1)
    @Test fun sheetSetNight() = sheet("kahf-set-night.png", true, 8)

    @Test
    fun kahfNotification() {
        val ctx = org.robolectric.RuntimeEnvironment.getApplication()
        com.almuslim.app.data.Settings(ctx).setKahfTime(8, 0)
        com.almuslim.app.notify.KahfReminderReceiver().onReceive(ctx, android.content.Intent())
        val mgr = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted: Notification = shadowOf(mgr).allNotifications.last()
        println("NOTIF title=" + posted.extras.getCharSequence(Notification.EXTRA_TITLE) +
                " text=" + posted.extras.getCharSequence(Notification.EXTRA_TEXT) +
                " channel=" + posted.channelId)
        val w = 1000
        val h = 320
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(0xFF101828.toInt())
        val rv = posted.contentView ?: posted.bigContentView
        if (rv != null) {
            val parent = FrameLayout(ctx)
            val v: View = rv.apply(ctx, parent)
            v.measure(
                View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            v.layout(0, 0, v.measuredWidth, v.measuredHeight)
            canvas.save()
            canvas.translate(20f, 20f)
            v.draw(canvas)
            canvas.restore()
            println("NOTIF size=${v.measuredWidth}x${v.measuredHeight}")
        }
        File(dir(), "kahf-notification.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT kahf-notification.png")
    }
}
