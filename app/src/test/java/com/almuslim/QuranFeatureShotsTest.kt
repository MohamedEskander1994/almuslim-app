package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.compose.runtime.Composable
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.almuslim.app.data.Settings
import com.almuslim.app.quran.QuranAudio
import com.almuslim.app.ui.AlColors
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.QuranDownloadsDialog
import com.almuslim.app.ui.MushafMoreSheet
import com.almuslim.app.ui.ReciterDialog
import com.almuslim.app.ui.QuranScreen
import com.almuslim.app.ui.TajweedLegendPage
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
class QuranFeatureShotsTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        rule.waitForIdle()
    }

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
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
    fun tajweedDay() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        Settings(ctx).tajweed = true
        shot("qj-tajweed-day.png", dark = false) { QuranScreen(onSelectTab = {}, initialPage = 2) }
        Settings(ctx).tajweed = false
    }

    @Test
    fun tajweedDark() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        Settings(ctx).tajweed = true
        shot("qj-tajweed-dark.png", dark = true) { QuranScreen(onSelectTab = {}, initialPage = 2) }
        Settings(ctx).tajweed = false
    }

    @Test
    fun highlightDay() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        Settings(ctx).tajweed = false
        QuranAudio.markPlaying(2 to 5)
        shot("qj-highlight-day.png", dark = false) { QuranScreen(onSelectTab = {}, initialPage = 2) }
        QuranAudio.markPlaying(null)
    }

    @Test
    fun highlightDark() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        Settings(ctx).tajweed = false
        QuranAudio.markPlaying(2 to 5)
        shot("qj-highlight-dark.png", dark = true) { QuranScreen(onSelectTab = {}, initialPage = 2) }
        QuranAudio.markPlaying(null)
    }

    @Test
    fun downloadSheetDay() {
        shot("qj-downloads-day.png", dark = false) { QuranDownloadsDialog(onClose = {}) }
    }

    @Test
    fun downloadSheetDark() {
        shot("qj-downloads-dark.png", dark = true) { QuranDownloadsDialog(onClose = {}) }
    }

    @Test
    fun downloadSheetPartialDay() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        QuranAudio.loadReciter(ctx)
        QuranAudio.selectReciter(ctx, "Alafasy_128kbps")
        // الفاتحة كاملة + البقرة ١٠ آيات = صفوف مكتملة وجزئية
        (1..7).forEach { a ->
            val f = com.almuslim.app.quran.QuranDownloads.ayahFile(ctx, "Alafasy_128kbps", 1, a)
            f.parentFile?.mkdirs(); f.writeBytes(ByteArray(4096))
        }
        (1..10).forEach { a ->
            val f = com.almuslim.app.quran.QuranDownloads.ayahFile(ctx, "Alafasy_128kbps", 2, a)
            f.parentFile?.mkdirs(); f.writeBytes(ByteArray(4096))
        }
        shot("qj-downloads-partial-day.png", dark = false) { QuranDownloadsDialog(onClose = {}) }
    }

    @Test
    fun downloadSheetPartialDark() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        QuranAudio.loadReciter(ctx)
        QuranAudio.selectReciter(ctx, "Alafasy_128kbps")
        (1..7).forEach { a ->
            val f = com.almuslim.app.quran.QuranDownloads.ayahFile(ctx, "Alafasy_128kbps", 1, a)
            f.parentFile?.mkdirs(); f.writeBytes(ByteArray(4096))
        }
        (1..10).forEach { a ->
            val f = com.almuslim.app.quran.QuranDownloads.ayahFile(ctx, "Alafasy_128kbps", 2, a)
            f.parentFile?.mkdirs(); f.writeBytes(ByteArray(4096))
        }
        shot("qj-downloads-partial-dark.png", dark = true) { QuranDownloadsDialog(onClose = {}) }
    }

    @Test
    fun tajweedDayP3() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        Settings(ctx).tajweed = true
        shot("qj-tajweed-p3-day.png", dark = false) { QuranScreen(onSelectTab = {}, initialPage = 3) }
        Settings(ctx).tajweed = false
    }

    @Test
    fun tajweedDarkP3() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        Settings(ctx).tajweed = true
        shot("qj-tajweed-p3-dark.png", dark = true) { QuranScreen(onSelectTab = {}, initialPage = 3) }
        Settings(ctx).tajweed = false
    }

    @Test
    fun tajweedFatihaDay() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        Settings(ctx).tajweed = true
        shot("qj-tajweed-fatiha-day.png", dark = false) { QuranScreen(onSelectTab = {}, initialPage = 1) }
        Settings(ctx).tajweed = false
    }

    @Test
    fun tajweedFatihaDark() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        Settings(ctx).tajweed = true
        shot("qj-tajweed-fatiha-dark.png", dark = true) { QuranScreen(onSelectTab = {}, initialPage = 1) }
        Settings(ctx).tajweed = false
    }

    @Test
    fun tajweedPanelDay() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        shot("qj-tajweed-panel-day.png", dark = false) {
            MushafMoreSheet(Settings(ctx), onClose = {}, onOpenReciters = {})
        }
    }

    @Test
    fun tajweedPanelDark() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        shot("qj-tajweed-panel-dark.png", dark = true) {
            MushafMoreSheet(Settings(ctx), onClose = {}, onOpenReciters = {})
        }
    }

    @Test
    fun tajweedLegendDay() {
        shot("qj-tajweed-legend-day.png", dark = false) { TajweedLegendPage(onClose = {}) }
    }

    @Test
    fun tajweedLegendDark() {
        shot("qj-tajweed-legend-dark.png", dark = true) { TajweedLegendPage(onClose = {}) }
    }

    @Test
    fun reciterDialogDay() {
        shot("qj-reciter-dialog-day.png", dark = false) { ReciterDialog(onClose = {}) }
    }
}
