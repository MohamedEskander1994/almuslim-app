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
import org.json.JSONArray
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * ضغط حقيقي على وضع الصفحات: بيرسم الشاشة، بيلاقى شرائط الحبر، بيدوس على أقصى اليمين
 * (أول كلمة) في كل شريط، ويتأكد إن الكلمة اللي رجعت بتاعة نفس الشريط بالترتيب —
 * لو رجعت كلمة من السطر اللي تحت يبقى فيه إزاحة سطر.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PagesTapRenderTest {

    private fun wordLine(page: Int): Map<Triple<Int, Int, Int>, Int> {
        val f = File("/tmp/native/almuslim-native/app/src/main/assets/mushaf/words/" + page.toString().padStart(3, '0') + ".json")
        val arr = JSONArray(f.readText())
        val out = HashMap<Triple<Int, Int, Int>, Int>()
        for (i in 0 until arr.length()) {
            val r = arr.getJSONArray(i)
            out[Triple(r.getInt(0), r.getInt(1), r.getInt(2))] = r.getInt(3)
        }
        return out
    }

    private fun run(page: Int, label: String) {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}, initialPage = page) } }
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

        val lineOf = wordLine(page)
        val rowInk = IntArray(h)
        for (y in 0 until h) {
            var c = 0
            for (x in 0 until w) {
                val p = bmp.getPixel(x, y)
                val lum = ((p shr 16 and 0xFF) + (p shr 8 and 0xFF) + (p and 0xFF)) / 3
                if (lum < 110) c++
            }
            rowInk[y] = c
        }
        val bands = ArrayList<IntArray>()
        var s = -1
        for (y in 0 until h) {
            if (rowInk[y] > 4 && s < 0) s = y
            else if (rowInk[y] <= 4 && s >= 0) { if (y - s >= 12) bands.add(intArrayOf(s, y)); s = -1 }
        }
        println("== $label page=$page size=${w}x$h bands=${bands.size}")
        var audioOk = 0; var audioBad = 0
        var prevLine = -1
        var ordered = 0; var bad = 0; var nulls = 0
        bands.forEachIndexed { bi, b ->
            var rx = -1
            for (x in w - 1 downTo 0) {
                var hit = false
                for (y in b[0] until b[1]) {
                    val p = bmp.getPixel(x, y)
                    val lum = ((p shr 16 and 0xFF) + (p shr 8 and 0xFF) + (p and 0xFF)) / 3
                    if (lum < 110) { hit = true; break }
                }
                if (hit) { rx = x; break }
            }
            if (rx < 0) return@forEachIndexed
            val cy = (b[0] + b[1]) / 2
            com.almuslim.app.quran.QuranAudio.lastWord = null
            val t = SystemClock.uptimeMillis()
            decor.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, (rx - 14).toFloat(), cy.toFloat(), 0))
            decor.dispatchTouchEvent(MotionEvent.obtain(t, t + 20, MotionEvent.ACTION_UP, (rx - 14).toFloat(), cy.toFloat(), 0))
            shadowOf(Looper.getMainLooper()).idle()
            val got = com.almuslim.app.quran.QuranAudio.lastWord
            val pa = com.almuslim.app.quran.QuranAudio.playingAyah
            if (pa != null) audioOk++ else audioBad++
            val ln = got?.let { lineOf[it] }
            val verdict = when {
                got == null -> { nulls++; "NULL" }
                ln == null -> { bad++; "?" }
                ln > prevLine -> { ordered++; prevLine = ln; "OK" }
                else -> { bad++; "SHIFT" }
            }
            println("  band$bi ${b[0]}..${b[1]} tap=${rx - 14},$cy got=$got line=$ln $verdict")
        }
        println("RESULT $label page=$page ordered=$ordered bad=$bad nulls=$nulls")
        println("AUDIO $label playingAyah==tapped ayah: ok=$audioOk bad=$audioBad")
        // التفسير: ضغط مطوّل على الآية لازم يفتح الورقة
        val yy = (bands[0][0] + bands[0][1]) / 2
        var rx0 = w / 2
        val t2 = SystemClock.uptimeMillis()
        decor.dispatchTouchEvent(MotionEvent.obtain(t2, t2, MotionEvent.ACTION_DOWN, rx0.toFloat(), yy.toFloat(), 0))
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(900))
        shadowOf(Looper.getMainLooper()).idle()
        decor.dispatchTouchEvent(MotionEvent.obtain(t2, t2 + 800, MotionEvent.ACTION_UP, rx0.toFloat(), yy.toFloat(), 0))
        shadowOf(Looper.getMainLooper()).idle()
        val after = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(after))
        var changed = 0; var total = 0
        for (y in (h * 6 / 10) until h) for (x in 0 until w) {
            total++
            if (after.getPixel(x, y) != bmp.getPixel(x, y)) changed++
        }
        println("LONGPRESS $label changed-bottom=%.1f%%".format(100.0 * changed / total))
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
    fun pages1080x2400() { run(5, "1080x2400") }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h800dp-hdpi")
    fun pages720x1600() { run(5, "720x1600") }
}
