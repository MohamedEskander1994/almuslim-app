package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.MushafImagePage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** عدّاد الهيدر (صفحة + جزء) لازم يتغيّر مع الصفحة: بنرندر صفحتين ونقارن. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class HeaderCounterTest {

    private fun shot(page: Int) {
        val activity = Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).setup().get()
        activity.setContent {
            AlMuslimTheme {
                Box(Modifier.fillMaxSize()) { MushafImagePage(page = page) }
            }
        }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val decor = activity.window.decorView
        decor.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1233, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(2673, android.view.View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, 1233, 2673)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(1233, 2673, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        val dir = File("/tmp/native/shots"); dir.mkdirs()
        File(dir, "header-page-$page.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun indexSheet() {
        val activity = Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).setup().get()
        activity.setContent {
            AlMuslimTheme {
                Box(Modifier.fillMaxSize()) {
                    com.almuslim.app.ui.GlassBackdrop(Modifier.fillMaxSize())
                    com.almuslim.app.ui.QuranScreen(onSelectTab = {}, previewSheet = "index")
                }
            }
        }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val w = 1233; val h = 2673
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val decor = activity.window.decorView
        decor.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY))
        decor.layout(0, 0, w, h)
        decor.draw(canvas)
        val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        dialog?.window?.decorView?.let { dv ->
            dv.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY))
            dv.layout(0, 0, w, h)
            dv.draw(canvas)
        }
        File("/tmp/native/shots").mkdirs()
        File("/tmp/native/shots/index-sheet-2112.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun headerPage6() = shot(6)
    @Test fun headerPage7() = shot(7)
    @Test fun headerPage120() = shot(120)
}
