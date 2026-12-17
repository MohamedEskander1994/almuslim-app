package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.almuslim.app.ui.AlColors
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class DarkTabsShotsTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        rule.waitForIdle()
    }

    private fun capture(name: String) {
        idle()
        val decor: View = rule.activity.window.decorView
        val w = 1080
        val h = 2400
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, w, h)
        idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val top = bmp.getPixel(w / 2, 4)
        val mid = bmp.getPixel(w / 2, h / 2)
        println("SHOT $name top=#${Integer.toHexString(top)} mid=#${Integer.toHexString(mid)}")
    }

    private fun walkTabs(prefix: String) {
        val tabs = listOf("الرئيسية" to "home", "الصلاة" to "prayer", "القرآن" to "quran", "الأذكار" to "adhkar", "الإذاعة" to "radio")
        tabs.forEach { (label, slug) ->
            // نرجع للرئيسية الأول لأن شريط المصحف بيغيّر أزراره
            val home = rule.onAllNodesWithContentDescription("الرئيسية").fetchSemanticsNodes()
            if (home.isNotEmpty() && label != "الرئيسية") {
                rule.onAllNodesWithContentDescription("الرئيسية").onFirst().performClick()
                idle()
            }
            rule.onAllNodesWithContentDescription(label).onFirst().performClick()
            idle()
            capture("$prefix-$slug.png")
        }
    }

    @Test
    fun readingCardDay() {
        AlColors.dark = false
        idle()
        rule.onAllNodesWithContentDescription("الرئيسية").onFirst().performClick()
        idle()
        rule.onNodeWithText("كمّل القراءة").performScrollTo()
        idle()
        capture("dt-day-readingcard.png")
    }

    @Test
    fun readingCardNight() {
        AlColors.dark = true
        idle()
        rule.onAllNodesWithContentDescription("الرئيسية").onFirst().performClick()
        idle()
        rule.onNodeWithText("كمّل القراءة").performScrollTo()
        idle()
        capture("dt-night-readingcard.png")
    }

    @Test
    fun tabsDay() {
        AlColors.dark = false
        idle()
        walkTabs("dt-day")
    }

    @Test
    fun tabsNight() {
        AlColors.dark = true
        idle()
        walkTabs("dt-night")
    }
}
