package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.activity.compose.setContent
import androidx.test.core.app.ApplicationProvider
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.QuranScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * اختبار ضغط حقيقي على وضع النص: بيرسم الشاشة، بيلاقى مكان الحبر في كل سطر،
 * بيدوس على أقصى اليمين (أول كلمة في السطر) وبيراجع الكلمة اللي التطبيق رجّعها
 * مقابل أول كلمة في نفس السطر من بيانات المصحف.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TextTapRenderTest {

    private fun run(page: Int, label: String) {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}, initialPage = page) } }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1080
        val h = if (decor.height > 0) decor.height else 2400
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))

        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val refs = com.almuslim.app.data.Quran.pageRefs(ctx).getOrNull(page - 1) ?: emptyList()
        val lines = com.almuslim.app.data.Quran.pageLines(ctx).getOrNull(page - 1) ?: emptyList()

        // شرائط الحبر في الرسم الفعلي
        val rowInk = IntArray(h)
        for (y in 0 until h) {
            var c = 0
            for (x in 0 until w) {
                val p = bmp.getPixel(x, y)
                val lum = ((p shr 16 and 0xFF) + (p shr 8 and 0xFF) + (p and 0xFF)) / 3
                if (lum < 120) c++
            }
            rowInk[y] = c
        }
        val bands = ArrayList<IntArray>()
        var s = -1
        for (y in 0 until h) {
            if (rowInk[y] > 4 && s < 0) s = y
            else if (rowInk[y] <= 4 && s >= 0) { if (y - s >= 10) bands.add(intArrayOf(s, y)); s = -1 }
        }

        println("== $label page=$page size=${w}x$h bands=${bands.size} refLines=${refs.size} lines=${lines.size}")
        var checked = 0; var ok = 0
        bands.forEachIndexed { bi, b ->
            var rx = -1
            for (x in w - 1 downTo 0) {
                var hit = false
                for (y in b[0] until b[1]) {
                    val p = bmp.getPixel(x, y)
                    val lum = ((p shr 16 and 0xFF) + (p shr 8 and 0xFF) + (p and 0xFF)) / 3
                    if (lum < 120) { hit = true; break }
                }
                if (hit) { rx = x; break }
            }
            if (rx < 0) return@forEachIndexed
            val cy = (b[0] + b[1]) / 2
            com.almuslim.app.quran.QuranAudio.lastWord = null
            val t = SystemClock.uptimeMillis()
            decor.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, (rx - 12).toFloat(), cy.toFloat(), 0))
            decor.dispatchTouchEvent(MotionEvent.obtain(t, t + 20, MotionEvent.ACTION_UP, (rx - 12).toFloat(), cy.toFloat(), 0))
            shadowOf(Looper.getMainLooper()).idle()
            val got = com.almuslim.app.quran.QuranAudio.lastWord
            // أول كلمة في السطر من البيانات (أول ref فيه word > 0)
            val lineRefs = refs.getOrNull(bi) ?: emptyList()
            val firstWord = lineRefs.firstOrNull { it.word > 0 }
            val want = firstWord?.let { Triple(it.surah, it.ayah, it.word) }
            checked++
            if (got == want) ok++
            println("  band${bi} ${b[0]}..${b[1]} tap=${rx - 12},$cy got=$got want=$want")
        }
        println("RESULT $label page=$page ok=$ok/$checked")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
    fun tap1080x2400() { run(5, "1080x2400") }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h800dp-hdpi")
    fun tap720x1600() { run(5, "720x1600") }
}
