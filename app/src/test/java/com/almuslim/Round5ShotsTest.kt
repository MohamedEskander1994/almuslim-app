package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.almuslim.app.data.Governorates
import com.almuslim.app.data.MushafPaper
import com.almuslim.app.data.Settings
import com.almuslim.app.prayer.PrayerCalc
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.HomeScreen
import com.almuslim.app.ui.MushafMoreSheet
import com.almuslim.app.ui.MushafPage
import java.io.File
import java.time.ZonedDateTime
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** ريندرز جولة خلفيات المصحف + الرئيسية كاملة لتحت. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class Round5ShotsTest {

    private fun nowAt(hour: Int): ZonedDateTime =
        ZonedDateTime.now(PrayerCalc.ZONE).withHour(hour).withMinute(10).withSecond(0).withNano(0)

    private fun shot(
        name: String,
        dark: Boolean,
        height: Int = 2400,
        prepare: (android.content.Context) -> Unit = {},
        content: @Composable () -> Unit
    ) {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almuslim", 0).edit().clear().commit()
        ctx.getSharedPreferences("adhkar_state", 0).edit().clear().commit()
        AlColors.palette = null
        MushafPaper.select(ctx, "cream")
        prepare(ctx)
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { AlColors.dark = dark }
        activity.setContent { AlMuslimTheme { content() } }
        repeat(30) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(30) }
        val decor: View = activity.window.decorView
        val width = 1080
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        decor.draw(canvas)
        val dlg = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        if (dlg != null && dlg.isShowing) {
            val dv = dlg.window?.decorView
            if (dv != null) {
                dv.measure(
                    View.MeasureSpec.makeMeasureSpec(width * 95 / 100, View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(height * 95 / 100, View.MeasureSpec.AT_MOST)
                )
                dv.layout(0, 0, dv.measuredWidth, dv.measuredHeight)
                repeat(6) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
                canvas.save()
                canvas.translate((width - dv.measuredWidth) / 2f, (height - dv.measuredHeight) / 2f)
                dv.draw(canvas)
                canvas.restore()
            }
        }
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun homeFullDay() {
        val t = nowAt(9)
        shot("r5-home-full-day.png", dark = false, height = 4300) {
            HomeScreen(governorate = Governorates.all.first { it.name == "الغربية" }, now = t, onOpenPrayer = {}, onSelectTab = {}, onOpenSection = {})
        }
    }

    @Test
    fun homeFullNight() {
        val t = nowAt(19)
        shot("r5-home-full-night.png", dark = true, height = 4300) {
            HomeScreen(governorate = Governorates.all.first { it.name == "الغربية" }, now = t, onOpenPrayer = {}, onSelectTab = {}, onOpenSection = {})
        }
    }

    @Test
    fun paperPickerDay() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        shot("r5-paper-picker.png", dark = false) { MushafMoreSheet(Settings(ctx), onClose = {}, onOpenReciters = {}) }
    }

    @Test
    fun paperPickerNight() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        shot("r5-paper-picker-night.png", dark = true) { MushafMoreSheet(Settings(ctx), onClose = {}, onOpenReciters = {}) }
    }

    @Test
    fun pageWhite() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        shot("r5-page-white.png", dark = false, prepare = { MushafPaper.select(it, "white") }) {
            MushafPage(page = 3, previewSelect = null, onPrev = {}, onNext = {})
        }
    }

    @Test
    fun pageGreen() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        shot("r5-page-green.png", dark = false, prepare = { MushafPaper.select(it, "green") }) {
            MushafPage(page = 3, previewSelect = null, onPrev = {}, onNext = {})
        }
    }

    @Test
    fun pageParchmentNight() {
        shot("r5-page-parchment-night.png", dark = true, prepare = { MushafPaper.select(it, "parchment") }) {
            MushafPage(page = 3, previewSelect = null, onPrev = {}, onNext = {})
        }
    }
}
