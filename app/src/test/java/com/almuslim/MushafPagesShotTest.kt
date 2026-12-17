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
    fun drawn() {
        val f = java.io.File("/tmp/native/audit-pages.txt")
        if (f.exists()) {
            com.almuslim.app.ui.MUSHAF_BASMALA_IN_FRAME = false
            f.readLines().mapNotNull { it.trim().toIntOrNull() }.forEach { shoot(it, true, "-audit", image = false) }
            return
        }
        val f = java.io.File("/tmp/native/audit-pages.txt")
        if (f.exists()) {
            com.almuslim.app.ui.MUSHAF_BASMALA_IN_FRAME = false
            f.readLines().mapNotNull { it.trim().toIntOrNull() }.forEach { shoot(it, true, "-audit", image = false) }
            return
        }
        shoot(520, true, "-approved", image = false)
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
