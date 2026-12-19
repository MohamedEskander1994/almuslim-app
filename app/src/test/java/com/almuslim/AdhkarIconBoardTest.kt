package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import com.almuslim.app.ui.AlColors
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** رندر كارت الأذكار بكل أيقونة مرشحة من الأصول ثلاثية الأبعاد الموجودة. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AdhkarIconBoardTest {

    private fun shot(activity: androidx.activity.ComponentActivity, name: String) {
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val width = if (decor.width > 0) decor.width else 1233
        val height = if (decor.height > 0) decor.height else 2673
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, width, height)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
    }

    private fun card(name: String, iconRes: Int, dark: Boolean) {
        com.almuslim.app.data.Settings(org.robolectric.RuntimeEnvironment.getApplication()).darkMode = dark
        AlColors.dark = dark
        com.almuslim.app.ui.adhkarCardIconOverride = iconRes
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        shot(activity, name)
        com.almuslim.app.ui.adhkarCardIconOverride = null
    }

    @Test fun candMisbaha() = card("cand-misbaha.png", R.drawable.ic_obj_tasbeeh, false)
    @Test fun candSabah() = card("cand-sabah.png", R.drawable.ic_adhkar_sabah, false)
    @Test fun candMasa() = card("cand-masa.png", R.drawable.ic_adhkar_masa, false)
    @Test fun candNawm() = card("cand-nawm.png", R.drawable.ic_adhkar_nawm, false)
    @Test fun candBook() = card("cand-book.png", R.drawable.ic_obj_adhkar, false)
    @Test fun candHandsA() = card("cand-hands-a.png", R.drawable.ic_hands_a, false)
    @Test fun candHandsB() = card("cand-hands-b.png", R.drawable.ic_hands_b, false)
    @Test fun candHandsC() = card("cand-hands-c.png", R.drawable.ic_hands_c, false)
    @Test fun candHandsBNight() = card("cand-hands-b-night.png", R.drawable.ic_hands_b, true)
    @Test fun candSabahNight() = card("cand-sabah-night.png", R.drawable.ic_adhkar_sabah, true)
}
