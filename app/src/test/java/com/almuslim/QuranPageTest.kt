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
class QuranPageTest {

    private fun shot(page: Int, name: String) {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}, initialPage = page) } }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val width = if (decor.width > 0) decor.width else 1233
        val height = if (decor.height > 0) decor.height else 2673
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun captureMushafPage31() = shot(31, "mushaf31.png")

    @Test
    fun captureMushafPage3() = shot(3, "mushaf3.png")
}
