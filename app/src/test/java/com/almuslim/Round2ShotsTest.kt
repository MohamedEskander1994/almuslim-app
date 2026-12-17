package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.CompassDial
import com.almuslim.app.ui.TasbeehScreen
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
class Round2ShotsTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        rule.waitForIdle()
    }

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { AlColors.dark = dark }
        rule.activity.setContent { AlMuslimTheme { content() } }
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
        val dlg = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        if (dlg != null && dlg.isShowing) {
            val dv = dlg.window?.decorView
            if (dv != null) {
                dv.measure(
                    View.MeasureSpec.makeMeasureSpec(w * 95 / 100, View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(h * 95 / 100, View.MeasureSpec.AT_MOST)
                )
                dv.layout(0, 0, dv.measuredWidth, dv.measuredHeight)
                idle()
                val c = Canvas(bmp)
                c.save()
                c.translate((w - dv.measuredWidth) / 2f, (h - dv.measuredHeight) / 2f)
                dv.draw(c)
                c.restore()
            }
        }
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
    }

    @Test
    fun dialRotatedDay() = shot("r2-dial-45-day.png", dark = false) {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) { CompassDial(needleDegrees = 45.0, hasSensor = true) }
    }

    @Test
    fun dialRotatedNight() = shot("r2-dial-45-night.png", dark = true) {
        Box(Modifier.fillMaxSize().background(AlColors.bg)) { CompassDial(needleDegrees = 45.0, hasSensor = true) }
    }

    @Test
    fun tasbihWithCustom() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        val prefs = ctx.getSharedPreferences("tasbeeh", android.content.Context.MODE_PRIVATE)
        prefs.edit().putString(
            "customs",
            "[{\"id\":\"custom_test\",\"text\":\"لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِالله\",\"label\":\"لا حول ولا قوة إلا بالله\",\"target\":50}]"
        ).putString("chosen", "custom_test").putInt("target_custom_test", 50).putInt("count_custom_test", 12).apply()
        shot("r2-tasbih-custom.png", dark = false) { TasbeehScreen(onBack = {}) }
        prefs.edit().clear().apply()
    }

    @Test
    fun tasbihAddDialogStandalone() = shot("r2-tasbih-add.png", dark = false) {
        com.almuslim.app.ui.AddDhikrDialog(onClose = {}, onAdd = { _, _, _ -> })
    }

    @Test
    fun tasbihAddDialog() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        val prefs = ctx.getSharedPreferences("tasbeeh", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { AlColors.dark = false }
        rule.activity.setContent { AlMuslimTheme { TasbeehScreen(onBack = {}) } }
        idle()
        rule.onNodeWithText("+ أضف ذكر").performScrollTo().performClick()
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
        val canvas = Canvas(bmp)
        decor.draw(canvas)
        val dlg = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        if (dlg != null && dlg.isShowing) {
            val dv = dlg.window?.decorView
            if (dv != null) {
                dv.measure(
                    View.MeasureSpec.makeMeasureSpec(w * 95 / 100, View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(h * 95 / 100, View.MeasureSpec.AT_MOST)
                )
                dv.layout(0, 0, dv.measuredWidth, dv.measuredHeight)
                idle()
                canvas.save()
                canvas.translate((w - dv.measuredWidth) / 2f, (h - dv.measuredHeight) / 2f)
                dv.draw(canvas)
                canvas.restore()
            }
        }
        val dir = File(System.getProperty("shotDir") ?: "/tmp/native/shots")
        dir.mkdirs()
        File(dir, "r2-tasbih-add.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT r2-tasbih-add.png")
    }
}
