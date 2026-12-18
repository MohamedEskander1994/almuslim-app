package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.almuslim.app.data.Governorates
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.HomeScreen
import java.io.File
import java.time.ZonedDateTime
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** إثبات بصري لشريط الإعلان فوق الرئيسية. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AppConfigAnnounceShotsTest {

    private val doc = """
        [
          {"title": "بداية الأسبوع", "body": "تم إضافة تفسير ابن كثير وتحديث صفحات المصحف. حدّث التطبيق للنسخة الأخيرة.", "level": "info", "starts_at": "", "ends_at": ""},
          {"title": "تنبيه", "body": "الإذاعة هتتوقف للصيانة يوم الجمعة من ١٠ لـ١٢ بالليل.", "level": "warn", "starts_at": "", "ends_at": ""}
        ]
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

    @Composable
    private fun home() {
        val g = Governorates.all.first { it.name == "الغربية" }
        HomeScreen(governorate = g, now = ZonedDateTime.now(PrayerCalc.ZONE), onOpenPrayer = {}, onSelectTab = {}, onOpenSection = {})
    }

    @Test
    fun homeBeforeAnnouncements() {
        com.almuslim.app.data.AppConfig.resetForTest()
        shot("cfg-ann-before.png") { home() }
    }

    @Test
    fun homeAfterAnnouncements() {
        com.almuslim.app.data.AppConfig.resetForTest()
        com.almuslim.app.data.AppConfig.useAnnouncementsForTest(doc)
        println("ANN count=" + com.almuslim.app.data.AppConfig.announcements(null).size)
        shot("cfg-ann-after.png") { home() }
    }
}
