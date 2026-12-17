package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.data.Settings
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.QuranScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MushafPagesShotTest {
    private fun shoot(page: Int, band: Boolean = true, tag: String = "", demo: String? = null, image: Boolean = true, sel: Pair<Int, Int>? = null, word: Triple<Int, Int, Int>? = null) {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        Settings(ctx).mushafImagePages = image
        Settings(ctx).tajweed = !image
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}, initialPage = page, previewSelect = sel, showSurahBand = band, demoHighlight = demo, demoWord = word) } }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        decor.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY))
        decor.layout(0, 0, 1080, 2400)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File("/tmp/native/shots").mkdirs()
        File("/tmp/native/shots/mushaf-page-$page$tag.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        controller.pause().stop().destroy()
    }

    @Test
    fun dumpAll() {
        val rf = java.io.File("/tmp/native/dump-range.txt")
        val pages = if (rf.exists()) {
            val (a, b) = rf.readText().trim().split("-").map { it.toInt() }
            (a..b).toList()
        } else (1..604).toList()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        Settings(ctx).mushafImagePages = false
        Settings(ctx).tajweed = true
        com.almuslim.app.ui.MUSHAF_DUMP_WORDS = true
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val pageState = androidx.compose.runtime.mutableStateOf(pages.first())
        activity.setContent {
            com.almuslim.app.ui.AlMuslimTheme {
                androidx.compose.runtime.key(pageState.value) {
                    QuranScreen(onSelectTab = {}, initialPage = pageState.value, showSurahBand = true)
                }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val bmp = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        pages.forEach { p ->
            pageState.value = p
            shadowOf(Looper.getMainLooper()).idle()
            decor.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY))
            decor.layout(0, 0, 1080, 2400)
            shadowOf(Looper.getMainLooper()).idle()
            canvas.drawColor(android.graphics.Color.WHITE)
            decor.draw(canvas)
            if (p % 5 == 0) { System.gc(); System.runFinalization() }
        }
        com.almuslim.app.ui.MUSHAF_DUMP_WORDS = false
        bmp.recycle()
        controller.pause().stop().destroy()
    }

    @Test
    fun measure() {
        // القياس اتاخد خلاص
    }

    @Test
    fun pages() {
        shoot(187, true, "")
    }
}
