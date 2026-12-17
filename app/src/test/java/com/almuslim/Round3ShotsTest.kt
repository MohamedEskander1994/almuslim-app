package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.almuslim.app.data.Settings
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.MushafMoreSheet
import com.almuslim.app.ui.QuranScreen
import com.almuslim.app.ui.SettingsScreen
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
class Round3ShotsTest {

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
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name")
    }

    @Test
    fun mushafSheetDay() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        shot("r3-sheet-day.png", dark = false) { MushafMoreSheet(Settings(ctx), onClose = {}, onOpenReciters = {}) }
    }

    @Test
    fun mushafSheetNight() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        shot("r3-sheet-night.png", dark = true) { MushafMoreSheet(Settings(ctx), onClose = {}, onOpenReciters = {}) }
    }

    @Test
    fun settingsDay() {
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { AlColors.dark = false }
        rule.activity.setContent { AlMuslimTheme { SettingsScreen(onBack = {}) } }
        idle()
        rule.onAllNodesWithText("صوت الأذان").onFirst().performScrollTo()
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
        File(dir, "r3-settings-day.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT r3-settings-day.png")
    }

    @Test
    fun mushafPageDay() = shot("r3-mushaf-day.png", dark = false) { QuranScreen(onSelectTab = {}, initialPage = 3) }

    @Test
    fun mushafPageNight() = shot("r3-mushaf-night.png", dark = true) { QuranScreen(onSelectTab = {}, initialPage = 3) }
}
