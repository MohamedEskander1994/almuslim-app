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
import com.almuslim.app.ui.SettingsScreen
import java.io.File
import java.time.ZonedDateTime
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * إثبات بصري لدفعة «إعدادات التطبيق من اللوحة»:
 * الرئيسية والشريط السفلي قبل وبعد تعديل الإعدادات، وشاشة الإعدادات بعد تغيير سطر التواصل.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AppConfigShotsTest {

    private val config = """
        {
          "version": 7,
          "app": {
            "name": "تطبيق المسلم",
            "contactName": "محمد السيد إسكندر",
            "contactPhone": "01013940384",
            "privacyUrl": "https://mohamedeskander1994.github.io/almuslim-app/privacy.html"
          },
          "circles": [
            {"key": "tasmee", "label": "التسميع", "on": true},
            {"key": "prayer", "label": "الصلاة", "on": true},
            {"key": "quran", "label": "القرآن", "on": true},
            {"key": "hadith", "label": "السنّة النبوية", "on": true},
            {"key": "adhkar", "label": "الأذكار", "on": true},
            {"key": "tasbeeh", "label": "المسبحة", "on": true},
            {"key": "qibla", "label": "القبلة", "on": true},
            {"key": "library", "label": "المكتبة", "on": false}
          ],
          "tabs": [
            {"key": "home", "label": "الرئيسية", "on": true},
            {"key": "prayer", "label": "الصلاة", "on": true},
            {"key": "quran", "label": "القرآن", "on": true},
            {"key": "adhkar", "label": "الأذكار", "on": true},
            {"key": "radio", "label": "الإذاعة", "on": false}
          ],
          "strings": {"القرآن": "المصحف الشريف"},
          "announce": ""
        }
    """.trimIndent()

    private fun shot(name: String, content: @Composable () -> Unit) {
        androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("almuslim", 0).edit().clear().commit()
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
    fun homeBeforeConfig() {
        com.almuslim.app.data.AppConfig.resetForTest()
        shot("cfg-home-before.png") { home() }
    }

    @Test
    fun homeAfterConfig() {
        com.almuslim.app.data.AppConfig.resetForTest()
        com.almuslim.app.data.AppConfig.useForTest(config)
        shot("cfg-home-after.png") { home() }
    }

    @Test
    fun settingsAfterConfig() {
        com.almuslim.app.data.AppConfig.resetForTest()
        com.almuslim.app.data.AppConfig.useForTest(config)
        shot("cfg-settings-after.png") { SettingsScreen(onBack = {}) }
    }
}
