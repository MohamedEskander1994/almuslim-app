package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.HadithScreen
import com.almuslim.app.ui.RadioScreen
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** إثبات بصري لدفعة «كتب الحديث ومحطات الإذاعة من اللوحة». */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AppConfigListsShotsTest {

    private val doc = """
        {
          "version": 12,
          "hadith": [
            {"key": "bukhari", "label": "صحيح البخاري", "on": true},
            {"key": "muslim", "label": "صحيح مسلم", "on": true},
            {"key": "riyad", "label": "رياض الصالحين · مختار", "on": true}
          ],
          "stations": [
            {"id": "cairo", "name": "إذاعة القرآن الكريم من القاهرة", "group": "idhaat", "badge": "ق", "urls": ["https://stream.surfernetwork.com/tv0x28xvyc9uv"]},
            {"id": "hussary", "name": "الشيخ محمود خليل الحصري", "group": "tilawat", "badge": "ح", "urls": ["https://example.invalid/hussary"]},
            {"id": "makkah", "name": "قناة القرآن الكريم · الحرم المكي", "group": "qanawat", "badge": "ك", "urls": ["https://example.invalid/makkah"]}
          ]
        }
    """.trimIndent()

    private fun shot(name: String, content: @Composable () -> Unit) {
        AlColors.palette = null
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { AlColors.dark = false }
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
    fun hadithBefore() {
        com.almuslim.app.data.AppConfig.resetForTest()
        shot("cfg-hadith-before.png") { HadithScreen(onBack = {}) }
    }

    @Test
    fun hadithAfter() {
        com.almuslim.app.data.AppConfig.resetForTest()
        com.almuslim.app.data.AppConfig.useForTest(doc)
        shot("cfg-hadith-after.png") { HadithScreen(onBack = {}) }
    }

    @Test
    fun radioBefore() {
        com.almuslim.app.data.AppConfig.resetForTest()
        shot("cfg-radio-before.png") { RadioScreen(onBack = {}, onSelectTab = {}) }
    }

    @Test
    fun radioAfter() {
        com.almuslim.app.data.AppConfig.resetForTest()
        com.almuslim.app.data.AppConfig.useForTest(doc)
        shot("cfg-radio-after.png") { RadioScreen(onBack = {}, onSelectTab = {}) }
    }
}
