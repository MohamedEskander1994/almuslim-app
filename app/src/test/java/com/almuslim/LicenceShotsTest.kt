package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class LicenceShotsTest {

    private fun shot(name: String, height: Int = 2400, content: @Composable () -> Unit) {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almuslim", 0).edit().clear().commit()
        AlColors.palette = null
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { content() } }
        repeat(30) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(30) }
        val decor: View = activity.window.decorView
        val w = 1080
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, w, height)
        repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
        val bmp = Bitmap.createBitmap(w, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        decor.draw(canvas)
        val dlg = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        if (dlg != null && dlg.isShowing) {
            val dv = dlg.window?.decorView
            if (dv != null) {
                dv.measure(
                    View.MeasureSpec.makeMeasureSpec(w * 95 / 100, View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(height * 95 / 100, View.MeasureSpec.AT_MOST)
                )
                dv.layout(0, 0, dv.measuredWidth, dv.measuredHeight)
                repeat(6) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
                canvas.save()
                canvas.translate((w - dv.measuredWidth) / 2f, (height - dv.measuredHeight) / 2f)
                dv.draw(canvas)
                canvas.restore()
            }
        }
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun tajweedLegend() = shot("lic-tajweed-legend.png") {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) {
            com.almuslim.app.ui.TajweedLegendPage(onClose = {})
        }
    }

    @Test
    fun aboutSection() = shot("lic-settings-about.png", height = 4300) {
        com.almuslim.app.ui.SettingsScreen(onBack = {})
    }
}
