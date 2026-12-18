package com.almuslim.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.activity.compose.setContent
import com.almuslim.app.ui.AlMuslimTheme
import com.almuslim.app.ui.QuranScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * تشخيص حقيقى: بيرسم الصفحة، بيلاقى مكان كل سطر من الحبر، بيدوس على أول كلمة
 * (أقصى اليمين) فى كل سطر، وبيطبع الكلمة اللى التطبيق طلبها فعلاً.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class WordTapTest {

    private fun render(page: Int): Pair<View, Bitmap> {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent { AlMuslimTheme { QuranScreen(onSelectTab = {}, initialPage = page) } }
        shadowOf(Looper.getMainLooper()).idle()
        val decor: View = activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1233
        val h = if (decor.height > 0) decor.height else 2673
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, w, h)
        shadowOf(Looper.getMainLooper()).idle()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        File("/tmp/native/shots").mkdirs()
        File("/tmp/native/shots/tap-page$page.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return decor to bmp
    }

    private fun lines(bmp: Bitmap): List<IntArray> {
        val w = bmp.width; val h = bmp.height
        val rowInk = IntArray(h)
        for (y in 0 until h) {
            var c = 0
            for (x in 0 until w) {
                val p = bmp.getPixel(x, y)
                if ((p shr 16 and 0xFF) < 110 && (p shr 8 and 0xFF) < 110 && (p and 0xFF) < 110) c++
            }
            rowInk[y] = c
        }
        val bands = ArrayList<IntArray>()
        var s = -1
        for (y in 0 until h) {
            if (rowInk[y] > 3 && s < 0) s = y
            else if (rowInk[y] <= 3 && s >= 0) { if (y - s >= 8) bands.add(intArrayOf(s, y)); s = -1 }
        }
        return bands
    }

    private fun tap(decor: View, x: Int, y: Int) {
        val t = SystemClock.uptimeMillis()
        decor.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x.toFloat(), y.toFloat(), 0))
        decor.dispatchTouchEvent(MotionEvent.obtain(t, t + 20, MotionEvent.ACTION_UP, x.toFloat(), y.toFloat(), 0))
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun gridProbe() {
        val page = System.getProperty("tapPage")?.toIntOrNull() ?: 1
        val (decor, bmp) = render(page)
        var hits = 0; var first: String? = null
        for (gy in 1..10) {
            for (gx in 1..8) {
                val x = bmp.width * gx / 9
                val y = bmp.height * gy / 12
                com.almuslim.app.quran.QuranAudio.lastWord = null
                tap(decor, x, y)
                val w = com.almuslim.app.quran.QuranAudio.lastWord
                if (w != null) { hits++; if (first == null) first = "$w at $x,$y" }
            }
        }
        println("GRID hits=$hits first=$first")
    }

    @Test
    fun printWhichWordEachLineHits() {
        val page = System.getProperty("tapPage")?.toIntOrNull() ?: 1
        val (decor, bmp) = render(page)
        val bands = lines(bmp).filter { it[1] - it[0] > 12 }
        // المتوقع: أول كلمة (أقصى يمين) فى كل سطر من سطور الصفحة بالترتيب
        val expected = run {
            val wds = org.json.JSONArray(File("/tmp/native/almuslim-native/app/src/main/assets/mushaf/words/" + page.toString().padStart(3, '0') + ".json").readText())
            val byLine = sortedMapOf<Int, MutableList<org.json.JSONArray>>()
            for (i in 0 until wds.length()) {
                val r = wds.getJSONArray(i)
                byLine.getOrPut(r.getInt(3)) { ArrayList() }.add(r)
            }
            byLine.values.map { line -> line.maxByOrNull { it.getDouble(5) }!!.let { Triple(it.getInt(0), it.getInt(1), it.getInt(2)) } }
        }
        println("PAGE $page bands=${bands.size} lines=${expected.size} size=${bmp.width}x${bmp.height}")
        // أول شريط فى الصفحة هو إطار اسم السورة (مفيش فيه كلمات)، وآخر شريطين تذييل الصفحة.
        // فبنطابق شرائط الكلمات بس: من الشريط التانى، بعدد سطور الكلمات.
        val wordBands = bands.drop(1).take(expected.size)
        wordBands.forEachIndexed { i, b ->
            // أقصى نقطة حبر على اليمين فى السطر ده
            var rx = -1
            for (x in bmp.width - 1 downTo 0) {
                var hit = false
                for (y in b[0] until b[1]) {
                    val p = bmp.getPixel(x, y)
                    if ((p shr 16 and 0xFF) < 110 && (p shr 8 and 0xFF) < 110 && (p and 0xFF) < 110) { hit = true; break }
                }
                if (hit) { rx = x; break }
            }
            if (rx < 0) return@forEachIndexed
            val cy = (b[0] + b[1]) / 2
            com.almuslim.app.quran.QuranAudio.lastWord = null
            tap(decor, rx - 25, cy)
            val got = com.almuslim.app.quran.QuranAudio.lastWord
            val want = expected.getOrNull(i)
            val mark = if (got == want) "OK" else "WRONG"
            println("LINE ${i + 1} band=${b[0]}..${b[1]} tap=${rx - 25},$cy -> $got want=$want $mark")
        }
    }
}
