package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.almuslim.app.ui.AdhkarSettingsScreen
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

/** رندر حقيقى لشاشة إعدادات الأذكار: بند «الصلاة على النبي ﷺ» مقفول ومفتوح. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SalawatShotsTest {

    private fun shot(name: String, setup: (MainActivity) -> Unit = {}, content: @Composable () -> Unit) {
        AlColors.palette = null
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { AlColors.dark = false }
        // الجهاز العادى: صلاحية المنبهات الدقيقة ممنوحة (USE_EXACT_ALARM)
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        setup(activity)
        activity.setContent { AlMuslimTheme { content() } }
        repeat(30) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(30) }
        val decor: View = activity.window.decorView
        val width = 1080
        val height = 2400
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun salawatOff() {
        shot("salawat-off.png", setup = { a ->
            val s = com.almuslim.app.data.Settings(a)
            s.salawatOn = false
        }) { AdhkarSettingsScreen() }
    }

    @Test
    fun salawatOn() {
        shot("salawat-on.png", setup = { a ->
            val s = com.almuslim.app.data.Settings(a)
            s.salawatOn = true
            s.salawatPerDay = 5
        }) { AdhkarSettingsScreen() }
    }
}
