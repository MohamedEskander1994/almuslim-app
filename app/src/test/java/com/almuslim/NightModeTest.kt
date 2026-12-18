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

/** الوضع الليلى فى المصحف: خلفية سودا وكتابة بيضا. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class NightModeTest {

    private fun shot(dark: Boolean, name: String): Bitmap {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        com.almuslim.app.data.Settings(activity).darkMode = dark
        com.almuslim.app.data.MushafPaper.load(activity)
        activity.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}, initialPage = 6) } }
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
        File("/tmp/native/shots").mkdirs()
        File("/tmp/native/shots/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return bmp
    }

    private fun stats(bmp: Bitmap): Triple<Double, Double, Int> {
        var sum = 0.0; var n = 0; var bright = 0
        for (y in bmp.height * 15 / 100 until bmp.height * 55 / 100 step 3) {
            for (x in 0 until bmp.width step 3) {
                val c = bmp.getPixel(x, y)
                val r = c shr 16 and 0xFF; val g = c shr 8 and 0xFF; val b = c and 0xFF
                sum += (r + g + b) / 3.0; n++
                if (r > 200 && g > 200 && b > 200) bright++
            }
        }
        return Triple(sum / n, bright.toDouble() / n, n)
    }

    @Test
    fun nightIsBlackWithWhiteText() {
        val light = stats(shot(false, "night-off"))
        val dark = stats(shot(true, "night-on"))
        println("LIGHT mean=${light.first} brightFrac=${light.second}")
        println("DARK mean=${dark.first} brightFrac=${dark.second}")
        assertTrue("night background must be near black", dark.first < 60.0)
        assertTrue("night must have white text", dark.second > 0.02)
        assertTrue("day must be bright", light.first > 150.0)
    }
}
