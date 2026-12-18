package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import com.almuslim.app.ui.AdhkarScreen
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.AlTab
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
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class AdhkarHeaderShotTest {
    @Test fun reader() = shot("morning", "adhkar-back.png")

    @Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
    @Test fun sleeper() = shot("sleep", "adhkar-back-sleep.png")

    @Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
    @Test fun hub() = shot(null, "adhkar-hub.png")

    // الوضع الليلي زي ما بيشوفه على الموبايل
    @Test fun hubDark() = shot(null, "adhkar-hub-dark.png", dark = true)

    @Test fun readerDark() = shot("morning", "adhkar-back-dark.png", dark = true)

    private fun shot(cat: String?, name: String, dark: Boolean = false) {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        if (dark) {
            com.almuslim.app.ui.AlColors.dark = true
        }
        activity.setContent { AlMuslimTheme { AdhkarScreen(onSelectTab = {}, startCategory = cat) } }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1080
        val h = if (decor.height > 0) decor.height else 2400
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        decor.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File("/downloads").mkdirs()
        File("/downloads/" + name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT adhkar ${w}x$h")
    }
}
