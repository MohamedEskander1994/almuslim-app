package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.QuranScreen
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** بيتأكد إن اختيار خلفية الصفحة بيغيّر لون الصفحة المصورة فعلاً. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PaperTintTest {

    private fun shot(paper: String, name: String): Bitmap {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        com.almuslim.app.data.MushafPaper.select(activity, paper)
        activity.setContent {
            AlMuslimTheme { QuranScreen(onSelectTab = {}, initialPage = 6) }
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
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return bmp
    }

    private fun meanOf(bmp: Bitmap): Triple<Double, Double, Double> {
        var r = 0.0; var g = 0.0; var b = 0.0; var n = 0
        for (y in bmp.height / 4 until bmp.height * 3 / 4 step 4) {
            for (x in 0 until bmp.width step 4) {
                val c = bmp.getPixel(x, y)
                r += (c shr 16 and 0xFF); g += (c shr 8 and 0xFF); b += (c and 0xFF); n++
            }
        }
        return Triple(r / n, g / n, b / n)
    }

    /** لون منطقة فاضية تحت النص (بره حدود الكلمات) — المفروض تتلوّن هى كمان. */
    private fun cornerOf(bmp: Bitmap): Triple<Double, Double, Double> {
        var r = 0.0; var g = 0.0; var b = 0.0; var n = 0
        for (y in bmp.height * 55 / 100 until bmp.height * 62 / 100 step 2) {
            for (x in bmp.width * 8 / 100 until bmp.width * 20 / 100 step 2) {
                val c = bmp.getPixel(x, y)
                r += (c shr 16 and 0xFF); g += (c shr 8 and 0xFF); b += (c and 0xFF); n++
            }
        }
        return Triple(r / n, g / n, b / n)
    }

    @Test
    fun paperColoursTheWholePageNotJustTheText() {
        val whiteCorner = cornerOf(shot("white", "corner-white.png"))
        val creamCorner = cornerOf(shot("cream", "corner-cream.png"))
        println("CORNER white=$whiteCorner cream=$creamCorner")
        assertTrue("empty page area must take the paper colour", kotlin.math.abs(creamCorner.third - whiteCorner.third) > 4.0)
        assertTrue("paper must actually be creamy (blue < red)", creamCorner.third < creamCorner.first)
    }

    @Test
    fun paperChoiceChangesPagePixels() {
        val white = meanOf(shot("white", "paper-white.png"))
        val cream = meanOf(shot("cream", "paper-cream.png"))
        val green = meanOf(shot("green", "paper-green.png"))
        val corner = cornerOf(shot("cream", "paper-cream-corner.png"))
        println("PAPER white=$white cream=$cream green=$green")
        assertTrue("cream should differ from white", kotlin.math.abs(cream.second - white.second) > 2.0)
        assertTrue("green should differ from cream", kotlin.math.abs(green.second - cream.second) > 2.0)
    }
}
