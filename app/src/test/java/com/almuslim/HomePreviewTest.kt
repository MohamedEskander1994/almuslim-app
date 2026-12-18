package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.HomeScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** معاينة الصفحة الرئيسية الجديدة (كارت مواقيت الصلاة). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class HomePreviewTest {

    @Test
    fun renderHome() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            AlMuslimTheme {
                HomeScreen(
                    governorate = com.almuslim.app.data.Governorates.default,
                    now = java.time.ZonedDateTime.now(com.almuslim.app.prayer.PrayerCalc.ZONE),
                    onOpenPrayer = {},
                    onSelectTab = {},
                    placeLabel = com.almuslim.app.data.Governorates.default.name
                )
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1233
        val h = if (decor.height > 0) decor.height else 2673
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        val dir = File("/downloads")
        dir.mkdirs()
        File(dir, "home-preview.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun nowFor(key: String, gov: com.almuslim.app.data.Governorate): java.time.ZonedDateTime {
        val zone = com.almuslim.app.prayer.PrayerCalc.ZONE
        val keys = setOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
        var t = java.time.ZonedDateTime.now(zone).withHour(0).withMinute(0).withSecond(0).withNano(0)
        repeat(24 * 60) {
            val entries = com.almuslim.app.prayer.PrayerCalc.timesFor(
                t.toLocalDate(), gov.lat, gov.lng, com.almuslim.app.prayer.CalcMethods.EGYPTIAN, false
            )
            val upcoming = entries.filter { it.key in keys && it.at.isAfter(t) }.minByOrNull { it.at }
            if (upcoming?.key == key) return t
            t = t.plusMinutes(1)
        }
        return java.time.ZonedDateTime.now(zone)
    }

    @Test
    fun renderHomeSimple() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            AlMuslimTheme {
                HomeScreen(
                    governorate = com.almuslim.app.data.Governorates.default,
                    now = java.time.ZonedDateTime.now(com.almuslim.app.prayer.PrayerCalc.ZONE),
                    onOpenPrayer = {},
                    onSelectTab = {},
                    placeLabel = com.almuslim.app.data.Governorates.default.name
                )
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1233
        val h = if (decor.height > 0) decor.height else 2673
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File("/downloads").mkdirs()
        File("/downloads/home-preview-simple.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun renderHomeDark() {
        // لازم الوضع الليلي يتسجل قبل ما الـActivity تقوم، وإلا onCreate بترجّعه للنهاري
        com.almuslim.app.data.Settings(org.robolectric.RuntimeEnvironment.getApplication()).darkMode = true
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        com.almuslim.app.ui.AlColors.palette = null
        com.almuslim.app.ui.AlColors.dark = true
        activity.setContent {
            AlMuslimTheme {
                HomeScreen(
                    governorate = com.almuslim.app.data.Governorates.default,
                    now = java.time.ZonedDateTime.now(com.almuslim.app.prayer.PrayerCalc.ZONE),
                    onOpenPrayer = {},
                    onSelectTab = {},
                    placeLabel = com.almuslim.app.data.Governorates.default.name
                )
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1233
        val h = if (decor.height > 0) decor.height else 2673
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File("/downloads").mkdirs()
        File("/downloads/home-preview-dark.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        var sum = 0L
        val stepX = (w / 40).coerceAtLeast(1)
        val stepY = (h / 80).coerceAtLeast(1)
        var n = 0
        var y = 0
        while (y < h) { var x = 0; while (x < w) {
            val c = bmp.getPixel(x, y); sum += ((c shr 16 and 0xFF) + (c shr 8 and 0xFF) + (c and 0xFF)) / 3; n++
            x += stepX }; y += stepY }
        val mean = sum / n.coerceAtLeast(1)
        println("DARK MEAN $mean")
        check(mean < 110) { "الوضع الليلي مش غامق: mean=$mean" }
        com.almuslim.app.ui.AlColors.dark = false
    }

    @Test
    fun renderBackdrops() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val gov = com.almuslim.app.data.Governorates.default
        for (key in listOf("fajr", "dhuhr", "asr", "maghrib", "isha")) {
            val now = nowFor(key, gov)
            activity.setContent {
                AlMuslimTheme {
                    HomeScreen(
                        governorate = gov,
                        now = now,
                        onOpenPrayer = {},
                        onSelectTab = {},
                        placeLabel = gov.name
                    )
                }
            }
            shadowOf(Looper.getMainLooper()).idle()
            val decor: View = activity.window.decorView
            val w = if (decor.width > 0) decor.width else 1233
            val h = if (decor.height > 0) decor.height else 2673
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, w, h)
            shadowOf(Looper.getMainLooper()).idle()
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(bmp))
            val dir = File("/downloads")
            dir.mkdirs()
            File(dir, "home-bg-$key.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            println("RENDERED $key at $now")
        }
    }
}
