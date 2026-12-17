package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.almuslim.app.data.MushafPaper
import com.almuslim.app.data.Settings
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.QuranScreen
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** مراجعة تشكيل المصحف على صفحات مختلفة + لون الشريط السفلي على خلفيتين. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MushafReviewShotsTest {

    private fun shot(name: String, paper: String, page: Int) {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("almuslim", 0).edit().clear().commit()
        AlColors.palette = null
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        MushafPaper.select(activity, paper)
        activity.setContent {
            AlMuslimTheme {
                val context = LocalContext.current
                remember(context) { Settings(context).quranFontSize = 19 }
                QuranScreen(onSelectTab = {}, initialPage = page)
            }
        }
        repeat(30) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(30) }
        val decor: View = activity.window.decorView
        val w = 1080
        val h = 2400
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, w, h)
        repeat(10) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20) }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun p2white() = shot("mq-p2-white.png", "white", 2)
    @Test fun p100cream() = shot("mq-p100-cream.png", "cream", 100)
    @Test fun p300green() = shot("mq-p300-green.png", "green", 300)
    @Test fun p450parchment() = shot("mq-p450-parchment.png", "parchment", 450)
    @Test fun p600grey() = shot("mq-p600-grey.png", "grey", 600)
    @Test fun audit1() {
        shot("audit1-p112.png", "white", 112)
    }

    @Test fun audit3() {
        intArrayOf(112, 599, 604, 407).forEach { p -> shot("audit3-p$p.png", "white", p) }
    }

    @Test fun audit12() {
        intArrayOf(1, 2, 22, 50, 77, 112, 128, 151, 293, 400, 599, 604).forEach { p ->
            shot("audit-p$p.png", "white", p)
        }
    }

    @Test fun surahHead599() = shot("mq-599.png", "white", 599)
    @Test fun surahHead600() = shot("mq-600.png", "white", 600)
    @Test fun surahHead601() = shot("mq-601.png", "white", 601)
    @Test fun surahHead597() = shot("mq-597.png", "white", 597)
    @Test fun surahHead77() = shot("mq-77.png", "white", 77)
    @Test fun surahHead112() = shot("mq-112.png", "white", 112)
    @Test fun surahHead604() = shot("mq-604.png", "white", 604)
    @Test fun surahHead2() = shot("mq-2.png", "white", 2)
}
