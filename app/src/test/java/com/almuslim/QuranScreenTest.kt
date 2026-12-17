package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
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
class QuranScreenTest {

    @Test
    fun captureQuranReader() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}, initialSurah = com.almuslim.app.data.SURAHS[1]) } }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val width = if (decor.width > 0) decor.width else 1233
        val height = if (decor.height > 0) decor.height else 2673
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        for ((name, h) in listOf("quran-reader.png" to height, "quran-reader-tall.png" to (height * 1.45).toInt())) {
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, width, h)
            shadowOf(Looper.getMainLooper()).idle()
            val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(bmp))
            File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test
    fun captureQuranScreen() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}) } }
        shadowOf(Looper.getMainLooper()).idle()

        val decor: View = activity.window.decorView
        val width = if (decor.width > 0) decor.width else 1233
        val height = if (decor.height > 0) decor.height else 2673
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        for ((name, h) in listOf("quran.png" to height, "quran-tall.png" to (height * 1.45).toInt())) {
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, width, h)
            shadowOf(Looper.getMainLooper()).idle()
            val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(bmp))
            File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            println("SHOT ${File(dir, name).absolutePath} ${bmp.width}x${bmp.height}")
        }
    }
}
