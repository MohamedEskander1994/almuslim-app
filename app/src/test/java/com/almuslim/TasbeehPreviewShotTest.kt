package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.TasbeehScreen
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
class TasbeehPreviewShotTest {

    @Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
    @Test fun tasbeehTab() = shot("tasbeeh-tab.png", false)

    @Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
    @Test fun moreTab() = shot("tasbeeh-more.png", true)

    @Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
    @Test fun addTab() = shot("tasbeeh-add.png", false, true)

    private fun seed() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val p = ctx.getSharedPreferences("tasbeeh", android.content.Context.MODE_PRIVATE)
        val arr = org.json.JSONArray()
        arr.put(org.json.JSONObject().put("id", "custom_1").put("text", "لا إله إلا الله وحده لا شريك له").put("label", "لا إله إلا الله").put("target", 100))
        arr.put(org.json.JSONObject().put("id", "custom_2").put("text", "أستغفر الله العظيم وأتوب إليه").put("label", "أستغفر الله").put("target", 70))
        p.edit().putString("customs", arr.toString()).apply()
    }

    private fun shot(name: String, more: Boolean, manage: Boolean = false) {
        seed()
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { TasbeehScreen(onBack = {}, initialMore = more, initialManage = manage) } }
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
        println("SHOT $name ${w}x$h")
    }
}
