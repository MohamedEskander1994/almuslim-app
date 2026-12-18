package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.MushafImagePage
import com.almuslim.app.ui.TasmeeMask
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
class TasmeeMaskShotTest {
    private fun shot(name: String, mask: TasmeeMask) {
        com.almuslim.app.ui.AlColors.palette = null
        com.almuslim.app.ui.AlColors.dark = false
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            AlMuslimTheme {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(Color.White)) {
                    MushafImagePage(page = 523, onPrev = {}, onNext = {}, tasmee = mask, bottomPad = androidx.compose.ui.unit.Dp(2f))
                }
            }
        }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1233
        val h = if (decor.height > 0) decor.height else 2673
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        decor.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File("/downloads").mkdirs()
        File("/downloads/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
    }

    @Test fun hidden() = shot("tasmee-hidden", TasmeeMask(0, emptySet()))
    @Test fun revealed() = shot("tasmee-revealed", TasmeeMask(0, emptySet(), emptySet(), true))
}
